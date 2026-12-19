package com.example.data.repository

import android.content.Context
import com.example.data.local.SrplPreferences
import com.example.data.model.AuctionPlayer
import com.example.data.model.AuctionState
import com.example.data.model.FixtureMatch
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.StoryLanguage
import com.example.data.model.TeamInfo
import com.example.data.remote.SrplNetworkClient
import com.example.data.seed.SrplSeedData
import kotlinx.coroutines.flow.Flow

class SrplRepository(
    private val context: Context,
    private val networkClient: SrplNetworkClient = SrplNetworkClient(),
    private val prefs: SrplPreferences = SrplPreferences(context)
) {
    private val bundledPhotoFiles: Set<String> by lazy {
        runCatching { context.assets.list("photos")?.toSet() ?: emptySet() }
            .getOrDefault(emptySet())
    }

    fun resolvePlayerPhotoModel(photo: String): Any? {
        if (photo.isBlank()) return null
        val localName = "$photo.jpg"
        return if (bundledPhotoFiles.contains(localName)) {
            "file:///android_asset/photos/$localName"
        } else {
            "https://drive.google.com/thumbnail?id=$photo&sz=w1000"
        }
    }

    fun resolvePlayerFallbackUrl(photo: String): String? {
        if (photo.isBlank()) return null
        return "https://drive.google.com/thumbnail?id=$photo&sz=w1000"
    }

    val storyLanguageFlow: Flow<StoryLanguage> = prefs.storyLanguageFlow
    val scoredMatchesFlow: Flow<Map<String, MatchScorecardRecord>> = prefs.scoredMatchesFlow
    val isAuctionAuthenticatedFlow: Flow<Boolean> = prefs.isAuctionAuthenticatedFlow
    val livePasswordFlow: Flow<String> = prefs.livePasswordFlow
    val selectedCaptainTeamFlow: Flow<String> = prefs.selectedCaptainTeamFlow

    suspend fun setStoryLanguage(lang: StoryLanguage) = prefs.setStoryLanguage(lang)
    suspend fun saveScoredMatches(records: Map<String, MatchScorecardRecord>) = prefs.saveScoredMatches(records)
    suspend fun setAuctionAuthenticated(ok: Boolean) = prefs.setAuctionAuthenticated(ok)
    suspend fun setLivePassword(pass: String) = prefs.setLivePassword(pass)
    suspend fun setSelectedCaptainTeam(teamShortName: String) = prefs.setSelectedCaptainTeam(teamShortName)

    suspend fun loadAuctionState(): AuctionState? = prefs.loadAuctionState()
    suspend fun saveAuctionState(state: AuctionState) = prefs.saveAuctionState(state)

    suspend fun fetchTeamsOrFallback(): Result<List<TeamInfo>> = runCatching {
        val fetched = networkClient.fetchTeams()
        if (fetched.isNotEmpty()) fetched else SrplSeedData.defaultTeams
    }

    suspend fun fetchMatchesOrFallback(): Result<List<FixtureMatch>> = runCatching {
        val fetched = networkClient.fetchMatches()
        if (fetched.isNotEmpty()) fetched else SrplSeedData.defaultMatches
    }

    suspend fun fetchAllPlayerPhotosOrFallback(): Result<Map<String, String>> = runCatching {
        val fetched = networkClient.fetchAllPlayerPhotos()
        if (fetched.isNotEmpty()) fetched else SrplSeedData.manualPhoto
    }

    suspend fun fetchAuctionPlayersOrFallback(): Result<List<AuctionPlayer>> = runCatching {
        val fetched = networkClient.fetchAuctionPlayers()
        if (fetched.isNotEmpty()) fetched else SrplSeedData.applyAuctionList(emptyList())
    }

    suspend fun fetchLiveState(): Result<AuctionState?> = runCatching {
        networkClient.fetchLiveState()
    }

    suspend fun pushLiveState(pass: String, state: AuctionState): Result<Boolean> = runCatching {
        networkClient.pushLiveState(pass, state)
    }
}
