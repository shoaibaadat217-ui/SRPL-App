package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CUSTOM_TEAM_PALETTE
import com.example.data.model.CustomMatchEntry
import com.example.data.model.CustomTeam
import com.example.data.model.CustomTournament
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType
import com.example.data.model.InningsSetup
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.PlanTier
import com.example.data.model.PointsRow
import com.example.data.model.ScoringRulesConfig
import com.example.data.model.TossDecision
import com.example.data.model.TournamentFormat
import com.example.data.model.TournamentLeaderboardState
import com.example.data.model.sameTeam
import com.example.data.model.shortTeamName
import com.example.data.repository.CustomTournamentRepository
import com.example.data.repository.LiveMatchRepository
import com.example.util.CricketScorerEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GlobalTournamentsUiState(
    val myTournaments: List<CustomTournament> = emptyList(),
    val assignedTournaments: List<CustomTournament> = emptyList(),
    val publicTournaments: List<CustomTournament> = emptyList(),
    val selectedTournamentId: String? = null,
    val activeMatches: List<CustomMatchEntry> = emptyList(),
    val activePointsTable: List<PointsRow> = emptyList(),
    val activeLeaderboard: TournamentLeaderboardState = TournamentLeaderboardState(),
    val isLoadingHub: Boolean = true,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val statusIsError: Boolean = false,
    val currentUserId: String = "",
    val currentUserName: String = "",
    val currentUserEmail: String = ""
) {
    val allKnownTournaments: List<CustomTournament>
        get() = (myTournaments + assignedTournaments + publicTournaments)
            .distinctBy { it.id }
            .sortedByDescending { it.updatedAtMs }

    val selectedTournament: CustomTournament?
        get() = allKnownTournaments.find { it.id == selectedTournamentId }

    fun canManageTournament(tournament: CustomTournament): Boolean =
        tournament.ownerId == currentUserId ||
            currentUserEmail.equals(PRIMARY_OWNER_EMAIL, ignoreCase = true)

    fun canScoreTournament(tournament: CustomTournament): Boolean =
        canManageTournament(tournament) ||
            tournament.scorerEmails.any { it.equals(currentUserEmail.trim(), ignoreCase = true) }

    companion object {
        private const val PRIMARY_OWNER_EMAIL = "shoaibaadat217@gmail.com"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GlobalTournamentsViewModel(
    private val repository: CustomTournamentRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String
) : ViewModel() {

    private val _selectedTournamentId = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _statusIsError = MutableStateFlow(false)

    private val myOwnedFlow: StateFlow<List<CustomTournament>> =
        repository.observeMyOwnedTournaments(currentUserId)
            .catch { error ->
                if (isPureCancel(error)) throw error
                Log.w(TAG, "Error observing owned tournaments", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val assignedFlow: StateFlow<List<CustomTournament>> =
        repository.observeAssignedScorerTournaments(currentUserEmail)
            .catch { error ->
                if (isPureCancel(error)) throw error
                Log.w(TAG, "Error observing assigned tournaments", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val publicFlow: StateFlow<List<CustomTournament>> =
        repository.observePublicTournaments()
            .catch { error ->
                if (isPureCancel(error)) throw error
                Log.w(TAG, "Error observing public tournaments", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val selectedTournamentFlow: StateFlow<CustomTournament?> =
        combine(_selectedTournamentId, myOwnedFlow, assignedFlow, publicFlow) { id, owned, assigned, pub ->
            if (id == null) null else (owned + assigned + pub).find { it.id == id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    private val activeMatchesFlow: StateFlow<List<CustomMatchEntry>> =
        selectedTournamentFlow
            .flatMapLatest { t ->
                if (t == null) {
                    flowOf(emptyList())
                } else {
                    repository.observeTournamentMatches(
                        tournamentId = t.id,
                        isPublic = t.isPublic,
                        ownerId = t.ownerId,
                        userEmail = currentUserEmail
                    ).catch { error ->
                        if (isPureCancel(error)) throw error
                        Log.w(TAG, "Error observing matches for ${t.id}", error)
                        emit(emptyList())
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val metaFlow = combine(_isBusy, _statusMessage, _statusIsError) { busy, msg, err ->
        Triple(busy, msg, err)
    }

    val uiState: StateFlow<GlobalTournamentsUiState> = combine(
        combine(myOwnedFlow, assignedFlow, publicFlow) { mine, assigned, pub ->
            Triple(mine, assigned, pub)
        },
        _selectedTournamentId,
        activeMatchesFlow,
        metaFlow
    ) { lists, selId, matches, meta ->
        val mine = lists.first
        val assigned = lists.second
        val pub = lists.third
        val selected = (mine + assigned + pub).find { it.id == selId }
        val teamInfos = selected?.teamInfos().orEmpty()
        val fixtures = matches.map { it.toFixtureMatch() }
        val recordsMap = matches.associate { it.matchId to it.record }
        val labelsMap = matches.associate { it.matchId to it.label.ifBlank { it.matchId } }

        val pts = if (selected != null) {
            calculatePointsTable(selected, matches)
        } else emptyList()

        val board = if (selected != null) {
            CricketScorerEngine.computeTournamentLeaderboard(
                teams = teamInfos,
                matches = fixtures,
                scoredMatches = recordsMap,
                photoOverrides = emptyMap(),
                useSrplPhotos = false,
                matchLabelsById = labelsMap
            )
        } else TournamentLeaderboardState()

        GlobalTournamentsUiState(
            myTournaments = mine,
            assignedTournaments = assigned,
            publicTournaments = pub,
            selectedTournamentId = selId,
            activeMatches = matches,
            activePointsTable = pts,
            activeLeaderboard = board,
            isLoadingHub = false,
            isBusy = meta.first,
            statusMessage = meta.second,
            statusIsError = meta.third,
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentUserEmail = currentUserEmail
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GlobalTournamentsUiState(
            currentUserId = currentUserId,
            currentUserName = currentUserName,
            currentUserEmail = currentUserEmail
        )
    )

    fun selectTournament(tournamentId: String?) {
        _selectedTournamentId.value = tournamentId
        clearStatus()
    }

    fun clearStatus() {
        _statusMessage.value = null
        _statusIsError.value = false
    }

    fun createTournament(
        name: String,
        city: String,
        venue: String,
        format: TournamentFormat,
        defaultOvers: Int,
        rules: ScoringRulesConfig,
        isPublic: Boolean,
        onCreated: (String) -> Unit = {}
    ) {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            setError("Tournament naam kam se kam 2 letters ka daalein.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            clearStatus()
            val draft = CustomTournament(
                ownerId = currentUserId,
                ownerEmail = currentUserEmail,
                name = cleanName,
                city = city.trim(),
                venue = venue.trim(),
                format = format,
                defaultOvers = defaultOvers.coerceIn(1, 20),
                rules = rules,
                isPublic = isPublic,
                planTier = PlanTier.FREE_TEST
            )
            repository.createTournament(draft).onSuccess { created ->
                _selectedTournamentId.value = created.id
                setSuccess("${created.name} ban gaya! Ab Teams aur Matches add karein.")
                onCreated(created.id)
            }.onFailure { err ->
                setError(err.message ?: "Tournament create nahi ho paya.")
            }
            _isBusy.value = false
        }
    }

    fun startQuickFriendlyMatch(
        teamAName: String,
        teamBName: String,
        overs: Int,
        enableTopNetOut: Boolean,
        onReady: (tournamentId: String, matchId: String) -> Unit
    ) {
        val cleanA = teamAName.trim()
        val cleanB = teamBName.trim()
        if (cleanA.isBlank() || cleanB.isBlank() || cleanA.equals(cleanB, ignoreCase = true)) {
            setError("2 alag team ke naam daalein.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            clearStatus()
            val existingFriendly = uiState.value.myTournaments.find {
                it.format == TournamentFormat.GULLY && it.name.equals("Friendly Matches", ignoreCase = true)
            }
            val rules = ScoringRulesConfig(
                battingPpOvers = if (overs >= 5) 1 else 0,
                bowlingPpCount = if (overs >= 5 || enableTopNetOut) 1 else 0,
                netOutEnabled = enableTopNetOut,
                noBallCountsBatterBall = true,
                wideCountsBatterBall = false
            )
            val tournament = if (existingFriendly != null) {
                val mergedTeams = existingFriendly.teams.toMutableList()
                if (mergedTeams.none { it.name.equals(cleanA, ignoreCase = true) }) {
                    mergedTeams.add(
                        CustomTeam(
                            id = "tm_${System.currentTimeMillis()}_a",
                            name = cleanA,
                            shortName = cleanA.take(12),
                            colorHex = CUSTOM_TEAM_PALETTE[mergedTeams.size % CUSTOM_TEAM_PALETTE.size]
                        )
                    )
                }
                if (mergedTeams.none { it.name.equals(cleanB, ignoreCase = true) }) {
                    mergedTeams.add(
                        CustomTeam(
                            id = "tm_${System.currentTimeMillis()}_b",
                            name = cleanB,
                            shortName = cleanB.take(12),
                            colorHex = CUSTOM_TEAM_PALETTE[mergedTeams.size % CUSTOM_TEAM_PALETTE.size]
                        )
                    )
                }
                val updated = existingFriendly.copy(teams = mergedTeams, defaultOvers = overs, rules = rules)
                repository.updateTournament(updated).onFailure { err ->
                    setError(err.message ?: "Friendly tournament update fail.")
                    _isBusy.value = false
                    return@launch
                }
                updated
            } else {
                val draft = CustomTournament(
                    ownerId = currentUserId,
                    ownerEmail = currentUserEmail,
                    name = "Friendly Matches",
                    city = "Local Turf",
                    venue = "Quick Match",
                    format = TournamentFormat.GULLY,
                    defaultOvers = overs.coerceIn(1, 20),
                    rules = rules,
                    isPublic = true,
                    planTier = PlanTier.FREE_TEST,
                    teams = listOf(
                        CustomTeam(id = "tm_quick_a", name = cleanA, shortName = cleanA.take(12), colorHex = CUSTOM_TEAM_PALETTE[0]),
                        CustomTeam(id = "tm_quick_b", name = cleanB, shortName = cleanB.take(12), colorHex = CUSTOM_TEAM_PALETTE[2])
                    )
                )
                val res = repository.createTournament(draft)
                if (res.isFailure) {
                    setError(res.exceptionOrNull()?.message ?: "Quick match tournament create fail.")
                    _isBusy.value = false
                    return@launch
                }
                res.getOrThrow()
            }

            val matchId = "q_${System.currentTimeMillis()}_${(100..999).random()}"
            val entry = CustomMatchEntry(
                matchId = matchId,
                tournamentId = tournament.id,
                ownerId = tournament.ownerId,
                isPublic = tournament.isPublic,
                scorerEmails = tournament.scorerEmails,
                label = "Quick Friendly · $overs Ov",
                group = "FRIENDLY",
                timeLabel = "Now",
                record = MatchScorecardRecord(
                    matchId = matchId,
                    scorerId = currentUserId,
                    scorerName = currentUserName.ifBlank { currentUserEmail.ifBlank { "Scorer" } },
                    teamAOverride = cleanA,
                    teamBOverride = cleanB,
                    maxOvers = overs.coerceIn(1, 20),
                    tossWinner = cleanA,
                    tossDecision = TossDecision.BAT,
                    phase = MatchPhase.NOT_STARTED
                )
            )
            repository.saveCustomMatch(tournament, entry, isNew = true).onSuccess {
                _selectedTournamentId.value = tournament.id
                onReady(tournament.id, matchId)
            }.onFailure { err ->
                setError(err.message ?: "Quick match create nahi ho paya.")
            }
            _isBusy.value = false
        }
    }

    fun deleteTournament(tournament: CustomTournament, onDeleted: () -> Unit = {}) {
        if (!uiState.value.canManageTournament(tournament)) {
            setError("Sirf tournament owner isko delete kar sakta hai.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteTournament(tournament.id).onSuccess {
                if (_selectedTournamentId.value == tournament.id) _selectedTournamentId.value = null
                setSuccess("${tournament.name} delete ho gaya.")
                onDeleted()
            }.onFailure { err ->
                setError(err.message ?: "Delete nahi ho paya.")
            }
            _isBusy.value = false
        }
    }

    fun updateTournamentRules(
        tournament: CustomTournament,
        defaultOvers: Int,
        rules: ScoringRulesConfig,
        isPublic: Boolean
    ) {
        if (!uiState.value.canManageTournament(tournament)) return
        viewModelScope.launch {
            _isBusy.value = true
            val updated = tournament.copy(
                defaultOvers = defaultOvers.coerceIn(1, 20),
                rules = rules,
                isPublic = isPublic
            )
            repository.updateTournament(updated).onSuccess {
                if (isPublic != tournament.isPublic) {
                    val ids = uiState.value.activeMatches.map { it.matchId }
                    if (ids.isNotEmpty()) {
                        repository.syncMatchAccessMetadata(tournament.id, ids, isPublic, tournament.scorerEmails)
                    }
                }
                setSuccess("Tournament rules update ho gaye!")
            }.onFailure { err ->
                setError(err.message ?: "Rules update nahi ho paye.")
            }
            _isBusy.value = false
        }
    }

    fun addOrUpdateTeam(tournament: CustomTournament, team: CustomTeam) {
        if (!uiState.value.canManageTournament(tournament)) {
            setError("Sirf owner teams add/edit kar sakta hai.")
            return
        }
        val cleanName = team.name.trim()
        if (cleanName.isBlank()) {
            setError("Team ka naam daalein.")
            return
        }
        val newList = tournament.teams.toMutableList()
        val existingIdx = newList.indexOfFirst {
            (team.id.isNotBlank() && it.id == team.id) || it.name.equals(cleanName, ignoreCase = true)
        }
        val savedTeam = team.copy(
            id = team.id.ifBlank { "tm_${System.currentTimeMillis()}_${(10..99).random()}" },
            name = cleanName,
            shortName = team.shortName.trim().ifBlank { cleanName.take(12) },
            captain = team.captain.trim(),
            players = team.players.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        )
        if (existingIdx >= 0) newList[existingIdx] = savedTeam else newList.add(savedTeam)

        viewModelScope.launch {
            _isBusy.value = true
            repository.updateTournament(tournament.copy(teams = newList)).onSuccess {
                setSuccess("${savedTeam.name} saved!")
            }.onFailure { err ->
                setError(err.message ?: "Team save nahi ho payi.")
            }
            _isBusy.value = false
        }
    }

    fun removeTeam(tournament: CustomTournament, teamId: String) {
        if (!uiState.value.canManageTournament(tournament)) return
        val newList = tournament.teams.filterNot { it.id == teamId }
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateTournament(tournament.copy(teams = newList)).onSuccess {
                setSuccess("Team remove ho gayi.")
            }.onFailure { err ->
                setError(err.message ?: "Team remove nahi ho payi.")
            }
            _isBusy.value = false
        }
    }

    fun addScorerEmail(tournament: CustomTournament, email: String) {
        if (!uiState.value.canManageTournament(tournament)) return
        val norm = LiveMatchRepository.normalizeEmail(email)
        if (!LiveMatchRepository.isValidEmailFormat(norm)) {
            setError("Valid Gmail address daalein.")
            return
        }
        val updatedEmails = (tournament.scorerEmails + norm).distinct().take(25)
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateTournament(tournament.copy(scorerEmails = updatedEmails)).onSuccess {
                val ids = uiState.value.activeMatches.map { it.matchId }
                if (ids.isNotEmpty()) {
                    repository.syncMatchAccessMetadata(tournament.id, ids, tournament.isPublic, updatedEmails)
                }
                setSuccess("$norm ko is tournament ka scoring access mil gaya!")
            }.onFailure { err ->
                setError(err.message ?: "Scorer add nahi ho paya.")
            }
            _isBusy.value = false
        }
    }

    fun removeScorerEmail(tournament: CustomTournament, email: String) {
        if (!uiState.value.canManageTournament(tournament)) return
        val norm = LiveMatchRepository.normalizeEmail(email)
        val updatedEmails = tournament.scorerEmails.filterNot { it.equals(norm, ignoreCase = true) }
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateTournament(tournament.copy(scorerEmails = updatedEmails)).onSuccess {
                val ids = uiState.value.activeMatches.map { it.matchId }
                if (ids.isNotEmpty()) {
                    repository.syncMatchAccessMetadata(tournament.id, ids, tournament.isPublic, updatedEmails)
                }
                setSuccess("$norm ka access hata diya gaya.")
            }.onFailure { err ->
                setError(err.message ?: "Scorer remove nahi ho paya.")
            }
            _isBusy.value = false
        }
    }

    fun scheduleMatch(
        tournament: CustomTournament,
        teamA: String,
        teamB: String,
        label: String,
        group: String,
        timeLabel: String,
        maxOvers: Int
    ) {
        if (!uiState.value.canScoreTournament(tournament)) {
            setError("Sirf owner ya assigned scorer match schedule kar sakta hai.")
            return
        }
        if (teamA.isBlank() || teamB.isBlank() || sameTeam(teamA, teamB)) {
            setError("2 alag teams select karein.")
            return
        }
        val matchId = "m_${System.currentTimeMillis()}_${(100..999).random()}"
        val entry = CustomMatchEntry(
            matchId = matchId,
            tournamentId = tournament.id,
            ownerId = tournament.ownerId,
            isPublic = tournament.isPublic,
            scorerEmails = tournament.scorerEmails,
            label = label.trim().ifBlank { "Match ${uiState.value.activeMatches.size + 1}" },
            group = group.takeIf { it in setOf("L", "PO", "FRIENDLY") } ?: "L",
            timeLabel = timeLabel.trim().ifBlank { "Scheduled" },
            record = MatchScorecardRecord(
                matchId = matchId,
                scorerId = currentUserId,
                scorerName = currentUserName.ifBlank { currentUserEmail.ifBlank { "Scorer" } },
                teamAOverride = teamA.trim(),
                teamBOverride = teamB.trim(),
                maxOvers = maxOvers.coerceIn(1, 20),
                tossWinner = teamA.trim(),
                tossDecision = TossDecision.BAT,
                phase = MatchPhase.NOT_STARTED
            )
        )
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCustomMatch(tournament, entry, isNew = true).onSuccess {
                setSuccess("${entry.label} add ho gaya!")
            }.onFailure { err ->
                setError(err.message ?: "Match add nahi ho paya.")
            }
            _isBusy.value = false
        }
    }

    fun deleteMatch(tournament: CustomTournament, matchId: String) {
        if (!uiState.value.canScoreTournament(tournament)) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteCustomMatch(tournament.id, matchId).onSuccess {
                setSuccess("Match delete ho gaya.")
            }.onFailure { err ->
                setError(err.message ?: "Match delete nahi ho paya.")
            }
            _isBusy.value = false
        }
    }

    fun startMatch(
        tournament: CustomTournament,
        entry: CustomMatchEntry,
        teamA: String,
        teamB: String,
        tossWinner: String,
        tossDecision: TossDecision,
        openingStriker: String,
        openingNonStriker: String,
        openingBowler: String
    ) {
        val battingFirst = if (tossDecision == TossDecision.BAT) tossWinner else {
            if (sameTeam(tossWinner, teamA)) teamB else teamA
        }
        val bowlingFirst = if (sameTeam(battingFirst, teamA)) teamB else teamA
        val updated = entry.copy(
            record = entry.record.copy(
                scorerId = currentUserId,
                scorerName = currentUserName.ifBlank { currentUserEmail.ifBlank { "Scorer" } },
                teamAOverride = teamA,
                teamBOverride = teamB,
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
        )
        saveEntry(tournament, updated)
    }

    fun startSecondInnings(
        tournament: CustomTournament,
        entry: CustomMatchEntry,
        striker: String,
        nonStriker: String,
        bowler: String
    ) {
        val inn1 = entry.record.innings1 ?: return
        val updated = entry.copy(
            record = entry.record.copy(
                phase = MatchPhase.INNINGS_2,
                innings2 = InningsSetup(
                    battingTeam = inn1.bowlingTeam,
                    bowlingTeam = inn1.battingTeam,
                    openingStriker = striker,
                    openingNonStriker = nonStriker,
                    openingBowler = bowler
                ),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        saveEntry(tournament, updated)
    }

    fun recordBall(
        tournament: CustomTournament,
        entry: CustomMatchEntry,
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
        val rec = entry.record
        val isInn1 = rec.phase == MatchPhase.INNINGS_1
        val isInn2 = rec.phase == MatchPhase.INNINGS_2
        if (!isInn1 && !isInn2) return
        val setup = if (isInn1) rec.innings1 ?: return else rec.innings2 ?: return
        val rules = tournament.rules
        val target = if (isInn2) {
            rec.innings1?.let { CricketScorerEngine.computeInnings(it, rec.maxOvers, rules = rules).totalRuns + 1 }
        } else null
        val pre = CricketScorerEngine.computeInnings(setup, rec.maxOvers, target, rules)
        if (pre.isComplete || pre.needsNewBowler) return

        val ball = com.example.data.model.BallEvent(
            striker = pre.currentStriker,
            nonStriker = pre.currentNonStriker,
            bowler = pre.currentBowler,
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
        val updatedSetup = setup.copy(balls = setup.balls + ball, pendingBowlerOverride = null, manualStrikeSwaps = 0)
        val post = CricketScorerEngine.computeInnings(updatedSetup, rec.maxOvers, target, rules)

        val updatedRec = if (isInn1) {
            rec.copy(
                phase = if (post.isComplete) MatchPhase.INNINGS_BREAK else MatchPhase.INNINGS_1,
                innings1 = updatedSetup,
                updatedAtMs = System.currentTimeMillis()
            )
        } else {
            val draft = rec.copy(innings2 = updatedSetup)
            if (post.isComplete) {
                val (winner, resText) = CricketScorerEngine.evaluateResult(draft)
                val done = draft.copy(
                    phase = MatchPhase.COMPLETED,
                    winnerTeam = winner,
                    resultSummary = resText,
                    updatedAtMs = System.currentTimeMillis()
                )
                val autoMotm = done.manOfTheMatch.ifBlank {
                    CricketScorerEngine.computeMatchHeroes(done).playerOfTheMatch?.playerName.orEmpty()
                }
                done.copy(manOfTheMatch = autoMotm)
            } else {
                draft.copy(phase = MatchPhase.INNINGS_2, updatedAtMs = System.currentTimeMillis())
            }
        }
        saveEntry(tournament, entry.copy(record = updatedRec))
    }

    fun undoLastBall(tournament: CustomTournament, entry: CustomMatchEntry) {
        val rec = entry.record
        val updatedRec = when (rec.phase) {
            MatchPhase.INNINGS_1, MatchPhase.INNINGS_BREAK -> {
                val inn1 = rec.innings1 ?: return
                if (inn1.balls.isEmpty()) return
                rec.copy(
                    phase = MatchPhase.INNINGS_1,
                    innings1 = inn1.copy(balls = inn1.balls.dropLast(1), pendingBowlerOverride = null, manualStrikeSwaps = 0),
                    updatedAtMs = System.currentTimeMillis()
                )
            }
            MatchPhase.INNINGS_2, MatchPhase.COMPLETED -> {
                val inn2 = rec.innings2 ?: return
                if (inn2.balls.isEmpty()) {
                    rec.copy(phase = MatchPhase.INNINGS_BREAK, innings2 = null, winnerTeam = "", resultSummary = "", updatedAtMs = System.currentTimeMillis())
                } else {
                    rec.copy(
                        phase = MatchPhase.INNINGS_2,
                        innings2 = inn2.copy(balls = inn2.balls.dropLast(1), pendingBowlerOverride = null, manualStrikeSwaps = 0),
                        winnerTeam = "",
                        resultSummary = "",
                        updatedAtMs = System.currentTimeMillis()
                    )
                }
            }
            else -> return
        }
        saveEntry(tournament, entry.copy(record = updatedRec))
    }

    fun swapStrike(tournament: CustomTournament, entry: CustomMatchEntry) {
        val rec = entry.record
        val updatedRec = when (rec.phase) {
            MatchPhase.INNINGS_1 -> rec.innings1?.let {
                rec.copy(innings1 = it.copy(manualStrikeSwaps = it.manualStrikeSwaps + 1), updatedAtMs = System.currentTimeMillis())
            }
            MatchPhase.INNINGS_2 -> rec.innings2?.let {
                rec.copy(innings2 = it.copy(manualStrikeSwaps = it.manualStrikeSwaps + 1), updatedAtMs = System.currentTimeMillis())
            }
            else -> null
        } ?: return
        saveEntry(tournament, entry.copy(record = updatedRec))
    }

    fun selectNewBowler(tournament: CustomTournament, entry: CustomMatchEntry, bowler: String) {
        val rec = entry.record
        val updatedRec = when (rec.phase) {
            MatchPhase.INNINGS_1 -> rec.innings1?.let {
                rec.copy(innings1 = it.copy(pendingBowlerOverride = bowler), updatedAtMs = System.currentTimeMillis())
            }
            MatchPhase.INNINGS_2 -> rec.innings2?.let {
                rec.copy(innings2 = it.copy(pendingBowlerOverride = bowler), updatedAtMs = System.currentTimeMillis())
            }
            else -> null
        } ?: return
        saveEntry(tournament, entry.copy(record = updatedRec))
    }

    fun setBowlingPowerplayOver(tournament: CustomTournament, entry: CustomMatchEntry, overNum: Int?) {
        val rec = entry.record
        val norm = overNum?.coerceIn(2, rec.maxOvers)
        val updatedRec = when (rec.phase) {
            MatchPhase.INNINGS_1 -> rec.innings1?.let {
                rec.copy(innings1 = it.copy(bowlingPowerplayOver = norm), updatedAtMs = System.currentTimeMillis())
            }
            MatchPhase.INNINGS_2 -> rec.innings2?.let {
                rec.copy(innings2 = it.copy(bowlingPowerplayOver = norm), updatedAtMs = System.currentTimeMillis())
            }
            else -> null
        } ?: return
        saveEntry(tournament, entry.copy(record = updatedRec))
    }

    fun endInningsEarly(tournament: CustomTournament, entry: CustomMatchEntry) {
        val rec = entry.record
        val updatedRec = when (rec.phase) {
            MatchPhase.INNINGS_1 -> rec.copy(phase = MatchPhase.INNINGS_BREAK, updatedAtMs = System.currentTimeMillis())
            MatchPhase.INNINGS_2 -> {
                val (winner, resText) = CricketScorerEngine.evaluateResult(rec)
                val done = rec.copy(phase = MatchPhase.COMPLETED, winnerTeam = winner, resultSummary = resText, updatedAtMs = System.currentTimeMillis())
                val autoMotm = done.manOfTheMatch.ifBlank {
                    CricketScorerEngine.computeMatchHeroes(done).playerOfTheMatch?.playerName.orEmpty()
                }
                done.copy(manOfTheMatch = autoMotm)
            }
            else -> return
        }
        saveEntry(tournament, entry.copy(record = updatedRec))
    }

    fun setManOfTheMatch(tournament: CustomTournament, entry: CustomMatchEntry, playerName: String) {
        saveEntry(tournament, entry.copy(record = entry.record.copy(manOfTheMatch = playerName, updatedAtMs = System.currentTimeMillis())))
    }

    fun resetMatchScorecard(tournament: CustomTournament, entry: CustomMatchEntry) {
        val resetRec = entry.record.copy(
            phase = MatchPhase.NOT_STARTED,
            innings1 = null,
            innings2 = null,
            resultSummary = "",
            winnerTeam = "",
            manOfTheMatch = "",
            updatedAtMs = System.currentTimeMillis()
        )
        saveEntry(tournament, entry.copy(record = resetRec))
    }

    private fun saveEntry(tournament: CustomTournament, entry: CustomMatchEntry) {
        if (!uiState.value.canScoreTournament(tournament)) {
            setError("Aapke paas is tournament ka scoring access nahi hai.")
            return
        }
        viewModelScope.launch {
            repository.saveCustomMatch(tournament, entry, isNew = false).onFailure { err ->
                setError(err.message ?: "Live sync write fail.")
            }
        }
    }

    private fun calculatePointsTable(
        tournament: CustomTournament,
        matches: List<CustomMatchEntry>
    ): List<PointsRow> {
        val runsScored = mutableMapOf<String, Int>()
        val ballsFaced = mutableMapOf<String, Int>()
        val runsConceded = mutableMapOf<String, Int>()
        val ballsBowled = mutableMapOf<String, Int>()
        val playedCount = mutableMapOf<String, Int>()
        val winCount = mutableMapOf<String, Int>()

        fun keyOf(name: String) = shortTeamName(name).lowercase()

        matches.forEach { entry ->
            if (entry.group != "L") return@forEach
            val rec = entry.record
            if (rec.phase == MatchPhase.COMPLETED && rec.innings1 != null && rec.innings2 != null) {
                val s1 = CricketScorerEngine.computeInnings(rec.innings1, rec.maxOvers, rules = tournament.rules)
                val s2 = CricketScorerEngine.computeInnings(rec.innings2, rec.maxOvers, s1.totalRuns + 1, rules = tournament.rules)
                val k1 = keyOf(s1.battingTeam)
                val k2 = keyOf(s2.battingTeam)
                playedCount[k1] = (playedCount[k1] ?: 0) + 1
                playedCount[k2] = (playedCount[k2] ?: 0) + 1
                if (rec.winnerTeam.isNotBlank()) {
                    val wk = keyOf(rec.winnerTeam)
                    winCount[wk] = (winCount[wk] ?: 0) + 1
                }
                val b1 = if (s1.wickets >= 10) rec.maxOvers * 6 else s1.legalBalls
                val b2 = if (s2.wickets >= 10) rec.maxOvers * 6 else s2.legalBalls
                runsScored[k1] = (runsScored[k1] ?: 0) + s1.totalRuns
                ballsFaced[k1] = (ballsFaced[k1] ?: 0) + b1
                runsConceded[k1] = (runsConceded[k1] ?: 0) + s2.totalRuns
                ballsBowled[k1] = (ballsBowled[k1] ?: 0) + b2
                runsScored[k2] = (runsScored[k2] ?: 0) + s2.totalRuns
                ballsFaced[k2] = (ballsFaced[k2] ?: 0) + b2
                runsConceded[k2] = (runsConceded[k2] ?: 0) + s1.totalRuns
                ballsBowled[k2] = (ballsBowled[k2] ?: 0) + b1
            }
        }

        return tournament.teams.map { tm ->
            val k = keyOf(tm.name)
            val p = playedCount[k] ?: 0
            val w = winCount[k] ?: 0
            val bf = ballsFaced[k] ?: 0
            val bb = ballsBowled[k] ?: 0
            val forRate = if (bf > 0) ((runsScored[k] ?: 0) * 6.0) / bf else 0.0
            val againstRate = if (bb > 0) ((runsConceded[k] ?: 0) * 6.0) / bb else 0.0
            PointsRow(
                teamName = shortTeamName(tm.name),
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

    private fun setSuccess(msg: String) {
        _statusMessage.value = msg
        _statusIsError.value = false
    }

    private fun setError(msg: String) {
        _statusMessage.value = msg
        _statusIsError.value = true
    }

    private fun isPureCancel(error: Throwable): Boolean {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return fsErr == null && error is CancellationException
    }

    companion object {
        private const val TAG = "GlobalTournamentsVM"
    }
}
