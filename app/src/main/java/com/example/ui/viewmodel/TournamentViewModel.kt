package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BallEvent
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType
import com.example.data.model.FixtureMatch
import com.example.data.model.InningsSetup
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.PointsRow
import com.example.data.model.StoryLanguage
import com.example.data.model.TeamInfo
import com.example.data.model.TossDecision
import com.example.data.model.TournamentLeaderboardState
import com.example.data.model.sameTeam
import com.example.data.model.shortTeamName
import com.example.data.repository.LiveMatchRepository
import com.example.data.repository.ScorerEmailEntry
import com.example.data.repository.SrplRepository
import com.example.data.seed.SrplSeedData
import com.example.util.CricketScorerEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CountdownState(
    val days: Long = 0,
    val hours: Long = 0,
    val minutes: Long = 0,
    val seconds: Long = 0
)

sealed interface CloudSyncState {
    data object Connecting : CloudSyncState
    data object Live : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

data class TournamentUiState(
    val teams: List<TeamInfo> = SrplSeedData.defaultTeams,
    val matches: List<FixtureMatch> = SrplSeedData.defaultMatches,
    val scoredMatches: Map<String, MatchScorecardRecord> = emptyMap(),
    val cloudSyncState: CloudSyncState = CloudSyncState.Connecting,
    val pointsTable: List<PointsRow> = emptyList(),
    val leaderboard: TournamentLeaderboardState = TournamentLeaderboardState(),
    val countdown: CountdownState = CountdownState(),
    val storyLanguage: StoryLanguage = StoryLanguage.ENGLISH,
    val isRefreshing: Boolean = false,
    val lastSyncedMs: Long = 0L,
    val usingFallbackData: Boolean = false,
    val currentUserId: String = "",
    val currentUserName: String = "",
    val currentUserEmail: String = "",
    val isTournamentAdmin: Boolean = false,
    val isPrimaryOwner: Boolean = false,
    val scorerEmails: List<ScorerEmailEntry> = emptyList(),
    val scorerStatusMessage: String? = null,
    val scorerStatusIsError: Boolean = false,
    val isUpdatingScorers: Boolean = false,
    val actionError: String? = null,
    val playerPhotosByKey: Map<String, String> = SrplSeedData.manualPhoto
)

class TournamentViewModel(
    private val repository: SrplRepository,
    private val liveMatchRepository: LiveMatchRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String
) : ViewModel() {

    private val isEmailAdmin: Boolean =
        currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true)
    private val _isAdminAllowlisted = MutableStateFlow(false)
    private val _isEmailScorerAllowlisted = MutableStateFlow(false)
    private val _scorerEmails = MutableStateFlow<List<ScorerEmailEntry>>(emptyList())
    private val _scorerStatusMessage = MutableStateFlow<String?>(null)
    private val _scorerStatusIsError = MutableStateFlow(false)
    private val _isUpdatingScorers = MutableStateFlow(false)

    val isTournamentAdmin: Boolean
        get() = isEmailAdmin || _isAdminAllowlisted.value || _isEmailScorerAllowlisted.value

    private val _teams = MutableStateFlow(SrplSeedData.defaultTeams)
    private val _matches = MutableStateFlow(SrplSeedData.defaultMatches + SrplSeedData.demoMatches)
    private val _playerPhotos = MutableStateFlow<Map<String, String>>(SrplSeedData.manualPhoto)
    private val _countdown = MutableStateFlow(computeCountdown())
    private val _isRefreshing = MutableStateFlow(false)
    private val _lastSyncedMs = MutableStateFlow(0L)
    private val _usingFallback = MutableStateFlow(false)
    private val _actionError = MutableStateFlow<String?>(null)

    private val liveMatchesStream: StateFlow<Pair<Map<String, MatchScorecardRecord>, CloudSyncState>> =
        liveMatchRepository.observeLiveMatches()
            .map<Map<String, MatchScorecardRecord>, Pair<Map<String, MatchScorecardRecord>, CloudSyncState>> { records ->
                records to CloudSyncState.Live
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing live matches", rootError)
                emit(emptyMap<String, MatchScorecardRecord>() to CloudSyncState.Error(rootError.message ?: "Live sync error"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyMap<String, MatchScorecardRecord>() to CloudSyncState.Connecting
            )

    private val scorerMetaFlow = combine(
        _scorerEmails,
        _scorerStatusMessage,
        _scorerStatusIsError,
        _isUpdatingScorers
    ) { list, msg, isErr, busy ->
        ScorerMetaState(list, msg, isErr, busy)
    }

    val uiState: StateFlow<TournamentUiState> = combine(
        _teams,
        _matches,
        liveMatchesStream,
        _countdown,
        combine(
            combine(
                repository.storyLanguageFlow,
                _isRefreshing,
                _lastSyncedMs,
                _usingFallback
            ) { lang, ref, ts, fb -> SyncMetaState(lang, ref, ts, fb) },
            combine(
                _actionError,
                _isAdminAllowlisted,
                _isEmailScorerAllowlisted,
                _playerPhotos
            ) { err, adminDoc, emailScorer, photos ->
                AccessMetaState(err, isEmailAdmin || adminDoc || emailScorer, photos)
            },
            scorerMetaFlow
        ) { syncMeta, accessMeta, scorerMeta ->
            MetaState(syncMeta, accessMeta, scorerMeta)
        }
    ) { teams, matches, livePair, countdown, meta ->
        val scored = livePair.first
        TournamentUiState(
            teams = teams,
            matches = matches,
            scoredMatches = scored,
            cloudSyncState = livePair.second,
            pointsTable = calculatePointsTable(teams, matches, scored),
            leaderboard = CricketScorerEngine.computeTournamentLeaderboard(
                teams,
                matches,
                scored,
                meta.access.playerPhotos
            ),
            countdown = countdown,
            storyLanguage = meta.sync.lang,
            isRefreshing = meta.sync.isRefreshing,
            lastSyncedMs = meta.sync.lastSyncedMs,
            usingFallbackData = meta.sync.usingFallback,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentUserEmail = currentUserEmail,
            isTournamentAdmin = meta.access.isAdmin,
            isPrimaryOwner = isEmailAdmin,
            scorerEmails = meta.scorer.entries,
            scorerStatusMessage = meta.scorer.statusMessage,
            scorerStatusIsError = meta.scorer.statusIsError,
            isUpdatingScorers = meta.scorer.isUpdating,
            actionError = meta.access.actionError,
            playerPhotosByKey = meta.access.playerPhotos
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TournamentUiState(
            pointsTable = calculatePointsTable(
                SrplSeedData.defaultTeams,
                SrplSeedData.defaultMatches,
                emptyMap()
            ),
            leaderboard = CricketScorerEngine.computeTournamentLeaderboard(
                SrplSeedData.defaultTeams,
                SrplSeedData.defaultMatches,
                emptyMap()
            ),
            countdown = computeCountdown(),
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentUserEmail = currentUserEmail,
            isTournamentAdmin = isEmailAdmin,
            isPrimaryOwner = isEmailAdmin
        )
    )

    init {
        startCountdownTicker()
        startAutoSheetSync()
        checkAdminDoc()
        observeScorerAccess()
    }

    private fun checkAdminDoc() {
        if (isEmailAdmin || currentUserId.isBlank()) return
        viewModelScope.launch {
            _isAdminAllowlisted.value = liveMatchRepository.isAdminAllowlisted(currentUserId)
        }
    }

    private fun observeScorerAccess() {
        if (isEmailAdmin) {
            viewModelScope.launch {
                liveMatchRepository.observeScorerEmails()
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Error observing scorer emails", error)
                    }
                    .collect { entries ->
                        _scorerEmails.value = entries
                    }
            }
        } else if (currentUserEmail.isNotBlank()) {
            viewModelScope.launch {
                liveMatchRepository.observeIsScorerEmailAllowlisted(currentUserEmail)
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Error observing own scorer status", error)
                    }
                    .collect { allowed ->
                        _isEmailScorerAllowlisted.value = allowed
                    }
            }
        }
    }

    fun clearScorerStatus() {
        _scorerStatusMessage.value = null
        _scorerStatusIsError.value = false
    }

    fun addScorerEmail(email: String, label: String) {
        if (!isEmailAdmin) {
            _scorerStatusMessage.value = "Sirf primary owner scorers add kar sakte hain."
            _scorerStatusIsError.value = true
            return
        }
        val normEmail = LiveMatchRepository.normalizeEmail(email)
        if (!LiveMatchRepository.isValidEmailFormat(normEmail)) {
            _scorerStatusMessage.value = "Valid Gmail / email address daalein (e.g. name@gmail.com)."
            _scorerStatusIsError.value = true
            return
        }
        if (normEmail.equals(ADMIN_EMAIL, ignoreCase = true)) {
            _scorerStatusMessage.value = "Yeh aapka apna Owner email hai — full access pehle se hai."
            _scorerStatusIsError.value = false
            return
        }
        viewModelScope.launch {
            _isUpdatingScorers.value = true
            _scorerStatusMessage.value = null
            val res = liveMatchRepository.addScorerEmail(normEmail, label)
            res.onSuccess {
                _scorerStatusMessage.value = "$normEmail ko full scoring access mil gaya!"
                _scorerStatusIsError.value = false
            }.onFailure { err ->
                _scorerStatusMessage.value = err.message ?: "Scorer add nahi ho paya."
                _scorerStatusIsError.value = true
            }
            _isUpdatingScorers.value = false
        }
    }

    fun removeScorerEmail(email: String) {
        if (!isEmailAdmin) return
        val normEmail = LiveMatchRepository.normalizeEmail(email)
        viewModelScope.launch {
            _isUpdatingScorers.value = true
            _scorerStatusMessage.value = null
            val res = liveMatchRepository.removeScorerEmail(normEmail)
            res.onSuccess {
                _scorerStatusMessage.value = "$normEmail ka scoring access hata diya gaya."
                _scorerStatusIsError.value = false
            }.onFailure { err ->
                _scorerStatusMessage.value = err.message ?: "Scorer remove nahi ho paya."
                _scorerStatusIsError.value = true
            }
            _isUpdatingScorers.value = false
        }
    }

    fun canEditMatch(@Suppress("UNUSED_PARAMETER") record: MatchScorecardRecord?): Boolean {
        return isTournamentAdmin
    }

    private fun requireAdminAction(): Boolean {
        if (isTournamentAdmin) return true
        _actionError.value = "Sirf Tournament Admin scorecard aur fixture edit kar sakte hain."
        return false
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun refreshNow() {
        viewModelScope.launch {
            fetchSheetOnce()
        }
    }

    fun setStoryLanguage(lang: StoryLanguage) {
        viewModelScope.launch {
            repository.setStoryLanguage(lang)
        }
    }

    fun matchIdFor(index: Int): String =
        SrplSeedData.matchIdFor(uiState.value.matches.getOrNull(index), index)

    fun startMatch(
        matchId: String,
        teamA: String,
        teamB: String,
        tossWinner: String,
        tossDecision: TossDecision,
        openingStriker: String,
        openingNonStriker: String,
        openingBowler: String,
        maxOvers: Int = 4
    ) {
        val battingFirst = if (tossDecision == TossDecision.BAT) tossWinner else {
            if (sameTeam(tossWinner, teamA)) teamB else teamA
        }
        val bowlingFirst = if (sameTeam(battingFirst, teamA)) teamB else teamA

        val record = MatchScorecardRecord(
            matchId = matchId,
            scorerId = currentUserId,
            scorerName = currentUserName.ifBlank { currentUserEmail.ifBlank { "SRPL Scorer" } },
            teamAOverride = teamA,
            teamBOverride = teamB,
            maxOvers = maxOvers,
            tossWinner = tossWinner,
            tossDecision = tossDecision,
            phase = MatchPhase.INNINGS_1,
            innings1 = InningsSetup(
                battingTeam = battingFirst,
                bowlingTeam = bowlingFirst,
                openingStriker = openingStriker,
                openingNonStriker = openingNonStriker,
                openingBowler = openingBowler
            ),
            updatedAtMs = System.currentTimeMillis()
        )
        saveMatchRecord(matchId, record)
    }

    fun startSecondInnings(
        matchId: String,
        openingStriker: String,
        openingNonStriker: String,
        openingBowler: String
    ) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        val inn1 = existing.innings1 ?: return
        val updated = existing.copy(
            phase = MatchPhase.INNINGS_2,
            innings2 = InningsSetup(
                battingTeam = inn1.bowlingTeam,
                bowlingTeam = inn1.battingTeam,
                openingStriker = openingStriker,
                openingNonStriker = openingNonStriker,
                openingBowler = openingBowler
            ),
            updatedAtMs = System.currentTimeMillis()
        )
        saveMatchRecord(matchId, updated)
    }

    fun recordBall(
        matchId: String,
        runsOffBat: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        isWicket: Boolean = false,
        dismissalType: DismissalType? = null,
        outBatter: String? = null,
        fielder: String = "",
        nextBatter: String? = null,
        fielder2: String = "",
        isDirectHit: Boolean = false
    ) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        val isInn1 = existing.phase == MatchPhase.INNINGS_1
        val isInn2 = existing.phase == MatchPhase.INNINGS_2
        if (!isInn1 && !isInn2) return

        val setup = if (isInn1) existing.innings1 ?: return else existing.innings2 ?: return
        val target = if (isInn2) {
            existing.innings1?.let { CricketScorerEngine.computeInnings(it, existing.maxOvers).totalRuns + 1 }
        } else null

        val preSummary = CricketScorerEngine.computeInnings(setup, existing.maxOvers, target)
        if (preSummary.isComplete || preSummary.needsNewBowler) return

        val ball = BallEvent(
            striker = preSummary.currentStriker,
            nonStriker = preSummary.currentNonStriker,
            bowler = preSummary.currentBowler,
            runsOffBat = runsOffBat,
            extraType = extraType,
            extraRuns = extraRuns,
            isWicket = isWicket,
            dismissalType = dismissalType,
            outBatter = outBatter,
            fielder = fielder,
            fielder2 = fielder2,
            isDirectHit = isDirectHit,
            nextBatter = nextBatter
        )
        val updatedSetup = setup.copy(
            balls = setup.balls + ball,
            pendingBowlerOverride = null,
            manualStrikeSwaps = 0
        )
        val postSummary = CricketScorerEngine.computeInnings(updatedSetup, existing.maxOvers, target)

        val updatedRecord = if (isInn1) {
            val nextPhase = if (postSummary.isComplete) MatchPhase.INNINGS_BREAK else MatchPhase.INNINGS_1
            existing.copy(
                phase = nextPhase,
                innings1 = updatedSetup,
                updatedAtMs = System.currentTimeMillis()
            )
        } else {
            val draft = existing.copy(innings2 = updatedSetup)
            if (postSummary.isComplete) {
                val (winner, resText) = CricketScorerEngine.evaluateResult(draft)
                val completedDraft = draft.copy(
                    phase = MatchPhase.COMPLETED,
                    winnerTeam = winner,
                    resultSummary = resText,
                    updatedAtMs = System.currentTimeMillis()
                )
                val autoMotm = completedDraft.manOfTheMatch.ifBlank {
                    CricketScorerEngine.computeMatchHeroes(completedDraft).playerOfTheMatch?.playerName.orEmpty()
                }
                completedDraft.copy(manOfTheMatch = autoMotm)
            } else {
                draft.copy(
                    phase = MatchPhase.INNINGS_2,
                    updatedAtMs = System.currentTimeMillis()
                )
            }
        }
        saveMatchRecord(matchId, updatedRecord)
    }

    fun undoLastBall(matchId: String) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        when (existing.phase) {
            MatchPhase.INNINGS_1, MatchPhase.INNINGS_BREAK -> {
                val inn1 = existing.innings1 ?: return
                if (inn1.balls.isEmpty()) return
                val updated = existing.copy(
                    phase = MatchPhase.INNINGS_1,
                    innings1 = inn1.copy(
                        balls = inn1.balls.dropLast(1),
                        pendingBowlerOverride = null,
                        manualStrikeSwaps = 0
                    ),
                    updatedAtMs = System.currentTimeMillis()
                )
                saveMatchRecord(matchId, updated)
            }
            MatchPhase.INNINGS_2, MatchPhase.COMPLETED -> {
                val inn2 = existing.innings2 ?: return
                if (inn2.balls.isEmpty()) {
                    val updated = existing.copy(
                        phase = MatchPhase.INNINGS_BREAK,
                        innings2 = null,
                        winnerTeam = "",
                        resultSummary = "",
                        updatedAtMs = System.currentTimeMillis()
                    )
                    saveMatchRecord(matchId, updated)
                    return
                }
                val updated = existing.copy(
                    phase = MatchPhase.INNINGS_2,
                    innings2 = inn2.copy(
                        balls = inn2.balls.dropLast(1),
                        pendingBowlerOverride = null,
                        manualStrikeSwaps = 0
                    ),
                    winnerTeam = "",
                    resultSummary = "",
                    updatedAtMs = System.currentTimeMillis()
                )
                saveMatchRecord(matchId, updated)
            }
            MatchPhase.NOT_STARTED -> Unit
        }
    }

    fun swapStrike(matchId: String) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        when (existing.phase) {
            MatchPhase.INNINGS_1 -> {
                val inn1 = existing.innings1 ?: return
                saveMatchRecord(
                    matchId,
                    existing.copy(
                        innings1 = inn1.copy(manualStrikeSwaps = inn1.manualStrikeSwaps + 1),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            MatchPhase.INNINGS_2 -> {
                val inn2 = existing.innings2 ?: return
                saveMatchRecord(
                    matchId,
                    existing.copy(
                        innings2 = inn2.copy(manualStrikeSwaps = inn2.manualStrikeSwaps + 1),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            else -> Unit
        }
    }

    fun selectNewBowler(matchId: String, bowlerName: String) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        when (existing.phase) {
            MatchPhase.INNINGS_1 -> {
                val inn1 = existing.innings1 ?: return
                saveMatchRecord(
                    matchId,
                    existing.copy(
                        innings1 = inn1.copy(pendingBowlerOverride = bowlerName),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            MatchPhase.INNINGS_2 -> {
                val inn2 = existing.innings2 ?: return
                saveMatchRecord(
                    matchId,
                    existing.copy(
                        innings2 = inn2.copy(pendingBowlerOverride = bowlerName),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            else -> Unit
        }
    }

    fun setBowlingPowerplayOver(matchId: String, overNumber: Int?) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        val normalizedOver = overNumber?.coerceIn(2, existing.maxOvers)
        when (existing.phase) {
            MatchPhase.INNINGS_1 -> {
                val inn1 = existing.innings1 ?: return
                saveMatchRecord(
                    matchId,
                    existing.copy(
                        innings1 = inn1.copy(bowlingPowerplayOver = normalizedOver),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            MatchPhase.INNINGS_2 -> {
                val inn2 = existing.innings2 ?: return
                saveMatchRecord(
                    matchId,
                    existing.copy(
                        innings2 = inn2.copy(bowlingPowerplayOver = normalizedOver),
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            else -> Unit
        }
    }

    fun endInningsEarly(matchId: String) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        when (existing.phase) {
            MatchPhase.INNINGS_1 -> {
                saveMatchRecord(
                    matchId,
                    existing.copy(
                        phase = MatchPhase.INNINGS_BREAK,
                        updatedAtMs = System.currentTimeMillis()
                    )
                )
            }
            MatchPhase.INNINGS_2 -> {
                val (winner, resText) = CricketScorerEngine.evaluateResult(existing)
                val completedDraft = existing.copy(
                    phase = MatchPhase.COMPLETED,
                    winnerTeam = winner,
                    resultSummary = resText,
                    updatedAtMs = System.currentTimeMillis()
                )
                val autoMotm = completedDraft.manOfTheMatch.ifBlank {
                    CricketScorerEngine.computeMatchHeroes(completedDraft).playerOfTheMatch?.playerName.orEmpty()
                }
                saveMatchRecord(
                    matchId,
                    completedDraft.copy(manOfTheMatch = autoMotm)
                )
            }
            else -> Unit
        }
    }

    fun setManOfTheMatch(matchId: String, playerName: String) {
        val existing = uiState.value.scoredMatches[matchId] ?: return
        saveMatchRecord(
            matchId,
            existing.copy(manOfTheMatch = playerName, updatedAtMs = System.currentTimeMillis())
        )
    }

    fun takeOverMatchScoring(matchId: String) {
        if (!requireAdminAction()) return
        viewModelScope.launch {
            val res = liveMatchRepository.takeOverScoring(
                matchId = matchId,
                scorerDisplayName = currentUserName.ifBlank { currentUserEmail.ifBlank { "Tournament Admin" } }
            )
            res.onFailure { err ->
                _actionError.value = err.message ?: "Unable to take over scoring"
            }
        }
    }

    fun resetMatchScorecard(matchId: String) {
        if (!requireAdminAction()) return
        viewModelScope.launch {
            val res = liveMatchRepository.deleteMatchRecord(matchId)
            res.onFailure { err ->
                _actionError.value = err.message ?: "Unable to reset match"
            }
        }
    }

    private fun saveMatchRecord(matchId: String, record: MatchScorecardRecord) {
        if (!requireAdminAction()) return
        viewModelScope.launch {
            val res = liveMatchRepository.saveMatchRecord(
                matchId = matchId,
                record = record,
                scorerDisplayName = currentUserName.ifBlank { currentUserEmail.ifBlank { "SRPL Admin" } }
            )
            res.onFailure { err ->
                _actionError.value = err.message ?: "Live sync write failed"
            }
        }
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (true) {
                _countdown.value = computeCountdown()
                delay(1_000L)
            }
        }
    }

    private fun startAutoSheetSync() {
        viewModelScope.launch {
            while (true) {
                fetchSheetOnce()
                delay(30_000L)
            }
        }
    }

    private suspend fun fetchSheetOnce() {
        _isRefreshing.value = true
        val teamsRes = repository.fetchTeamsOrFallback()
        val matchesRes = repository.fetchMatchesOrFallback()
        val photosRes = repository.fetchAllPlayerPhotosOrFallback()

        teamsRes.onSuccess { if (it.isNotEmpty()) _teams.value = it }
        matchesRes.onSuccess { fetched ->
            if (fetched.isNotEmpty()) {
                val withoutDupDemo = fetched.filterNot { it.group.equals("DEMO", ignoreCase = true) }
                _matches.value = withoutDupDemo + SrplSeedData.demoMatches
            }
        }
        photosRes.onSuccess { photos ->
            if (photos.isNotEmpty()) {
                _playerPhotos.value = photos
            }
        }

        if (teamsRes.isSuccess && matchesRes.isSuccess) {
            _lastSyncedMs.value = System.currentTimeMillis()
            _usingFallback.value = false
        } else {
            _usingFallback.value = true
        }
        _isRefreshing.value = false
    }

    private fun computeCountdown(): CountdownState {
        var diff = (SrplSeedData.EVENT_START_EPOCH_MS - System.currentTimeMillis()).coerceAtLeast(0L)
        val days = diff / 86_400_000L
        diff %= 86_400_000L
        val hours = diff / 3_600_000L
        diff %= 3_600_000L
        val minutes = diff / 60_000L
        val seconds = (diff % 60_000L) / 1_000L
        return CountdownState(days, hours, minutes, seconds)
    }

    private fun calculatePointsTable(
        teams: List<TeamInfo>,
        matches: List<FixtureMatch>,
        scoredMatches: Map<String, MatchScorecardRecord>
    ): List<PointsRow> {
        val runsScored = mutableMapOf<String, Int>()
        val ballsFaced = mutableMapOf<String, Int>()
        val runsConceded = mutableMapOf<String, Int>()
        val ballsBowled = mutableMapOf<String, Int>()
        val playedCount = mutableMapOf<String, Int>()
        val winCount = mutableMapOf<String, Int>()

        fun keyOf(name: String) = shortTeamName(name).lowercase()

        matches.forEachIndexed { idx, match ->
            if (match.group != "L") return@forEachIndexed
            val local = scoredMatches["match_$idx"]
            if (local != null && local.phase == MatchPhase.COMPLETED &&
                local.innings1 != null && local.innings2 != null
            ) {
                val s1 = CricketScorerEngine.computeInnings(local.innings1, local.maxOvers)
                val s2 = CricketScorerEngine.computeInnings(local.innings2, local.maxOvers, s1.totalRuns + 1)

                val k1 = keyOf(s1.battingTeam)
                val k2 = keyOf(s2.battingTeam)

                playedCount[k1] = (playedCount[k1] ?: 0) + 1
                playedCount[k2] = (playedCount[k2] ?: 0) + 1

                if (local.winnerTeam.isNotBlank()) {
                    val wk = keyOf(local.winnerTeam)
                    winCount[wk] = (winCount[wk] ?: 0) + 1
                }

                val b1 = if (s1.wickets >= 10) local.maxOvers * 6 else s1.legalBalls
                val b2 = if (s2.wickets >= 10) local.maxOvers * 6 else s2.legalBalls

                runsScored[k1] = (runsScored[k1] ?: 0) + s1.totalRuns
                ballsFaced[k1] = (ballsFaced[k1] ?: 0) + b1
                runsConceded[k1] = (runsConceded[k1] ?: 0) + s2.totalRuns
                ballsBowled[k1] = (ballsBowled[k1] ?: 0) + b2

                runsScored[k2] = (runsScored[k2] ?: 0) + s2.totalRuns
                ballsFaced[k2] = (ballsFaced[k2] ?: 0) + b2
                runsConceded[k2] = (runsConceded[k2] ?: 0) + s1.totalRuns
                ballsBowled[k2] = (ballsBowled[k2] ?: 0) + b1
            } else if (match.winner.isNotBlank()) {
                val ka = keyOf(match.teamA)
                val kb = keyOf(match.teamB)
                val kw = keyOf(match.winner)
                playedCount[ka] = (playedCount[ka] ?: 0) + 1
                playedCount[kb] = (playedCount[kb] ?: 0) + 1
                winCount[kw] = (winCount[kw] ?: 0) + 1
            }
        }

        return teams.map { team ->
            val k = keyOf(team.name)
            val p = playedCount[k] ?: 0
            val w = winCount[k] ?: 0
            val bf = ballsFaced[k] ?: 0
            val bb = ballsBowled[k] ?: 0
            val forRate = if (bf > 0) ((runsScored[k] ?: 0) * 6.0) / bf else 0.0
            val againstRate = if (bb > 0) ((runsConceded[k] ?: 0) * 6.0) / bb else 0.0
            PointsRow(
                teamName = shortTeamName(team.name),
                played = p,
                won = w,
                lost = p - w,
                points = w * 2,
                nrr = if (bf > 0 && bb > 0) forRate - againstRate else 0.0
            )
        }.sortedWith(
            compareByDescending<PointsRow> { it.points }
                .thenByDescending { it.won }
                .thenByDescending { it.nrr }
        )
    }

    private data class SyncMetaState(
        val lang: StoryLanguage,
        val isRefreshing: Boolean,
        val lastSyncedMs: Long,
        val usingFallback: Boolean
    )

    private data class AccessMetaState(
        val actionError: String?,
        val isAdmin: Boolean,
        val playerPhotos: Map<String, String>
    )

    private data class ScorerMetaState(
        val entries: List<ScorerEmailEntry>,
        val statusMessage: String?,
        val statusIsError: Boolean,
        val isUpdating: Boolean
    )

    private data class MetaState(
        val sync: SyncMetaState,
        val access: AccessMetaState,
        val scorer: ScorerMetaState
    )

    companion object {
        private const val TAG = "TournamentVM"
        private const val ADMIN_EMAIL = "shoaibaadat217@gmail.com"
    }
}
