package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.FixtureMatch
import com.example.data.model.PointsRow
import com.example.data.model.StoryLanguage
import com.example.data.model.TeamInfo
import com.example.data.model.sameTeam
import com.example.data.model.shortTeamName
import com.example.data.repository.SrplRepository
import com.example.data.seed.SrplSeedData
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CountdownState(
    val days: Long = 0,
    val hours: Long = 0,
    val minutes: Long = 0,
    val seconds: Long = 0
)

data class TournamentUiState(
    val teams: List<TeamInfo> = SrplSeedData.defaultTeams,
    val matches: List<FixtureMatch> = SrplSeedData.defaultMatches,
    val pointsTable: List<PointsRow> = emptyList(),
    val countdown: CountdownState = CountdownState(),
    val storyLanguage: StoryLanguage = StoryLanguage.ENGLISH,
    val isRefreshing: Boolean = false,
    val lastSyncedMs: Long = 0L,
    val usingFallbackData: Boolean = false
)

class TournamentViewModel(application: Application) : AndroidViewModel(application) {
    val repository = SrplRepository(application.applicationContext)

    private val _teams = MutableStateFlow(SrplSeedData.defaultTeams)
    private val _matches = MutableStateFlow(SrplSeedData.defaultMatches)
    private val _countdown = MutableStateFlow(computeCountdown())
    private val _isRefreshing = MutableStateFlow(false)
    private val _lastSyncedMs = MutableStateFlow(0L)
    private val _usingFallback = MutableStateFlow(false)

    val uiState: StateFlow<TournamentUiState> = combine(
        _teams,
        _matches,
        _countdown,
        repository.storyLanguageFlow,
        combine(_isRefreshing, _lastSyncedMs, _usingFallback) { r, ts, fb -> Triple(r, ts, fb) }
    ) { teams, matches, countdown, lang, status ->
        TournamentUiState(
            teams = teams,
            matches = matches,
            pointsTable = calculatePointsTable(teams, matches),
            countdown = countdown,
            storyLanguage = lang,
            isRefreshing = status.first,
            lastSyncedMs = status.second,
            usingFallbackData = status.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TournamentUiState(
            pointsTable = calculatePointsTable(SrplSeedData.defaultTeams, SrplSeedData.defaultMatches),
            countdown = computeCountdown()
        )
    )

    init {
        startCountdownTicker()
        startAutoSheetSync()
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

        teamsRes.onSuccess { if (it.isNotEmpty()) _teams.value = it }
        matchesRes.onSuccess { if (it.isNotEmpty()) _matches.value = it }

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
        matches: List<FixtureMatch>
    ): List<PointsRow> {
        return teams.map { team ->
            val played = matches.filter { m ->
                m.group == "L" && m.winner.isNotBlank() &&
                    (sameTeam(m.teamA, team.name) || sameTeam(m.teamB, team.name))
            }
            val won = played.count { sameTeam(it.winner, team.name) }
            PointsRow(
                teamName = shortTeamName(team.name),
                played = played.size,
                won = won,
                lost = played.size - won,
                points = won * 2
            )
        }.sortedWith(compareByDescending<PointsRow> { it.points }.thenByDescending { it.won })
    }
}
