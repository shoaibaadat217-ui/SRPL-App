package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AuctionState
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.StoryLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.srplDataStore by preferencesDataStore(name = "srpl_prefs")

class SrplPreferences(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private object Keys {
        val STORY_LANG = stringPreferencesKey("srpl_story_lang")
        val AUCTION_AUTH = booleanPreferencesKey("srpl_auction_auth")
        val LIVE_PASS = stringPreferencesKey("srpl_live_pass")
        val AUCTION_STATE = stringPreferencesKey("srpl_auction_state")
        val CAPTAIN_TEAM = stringPreferencesKey("srpl_captain_team")
        val SCORED_MATCHES = stringPreferencesKey("srpl_scored_matches_v1")
    }

    val storyLanguageFlow: Flow<StoryLanguage> = context.srplDataStore.data.map { prefs ->
        if (prefs[Keys.STORY_LANG] == StoryLanguage.ROMAN_URDU.code) {
            StoryLanguage.ROMAN_URDU
        } else {
            StoryLanguage.ENGLISH
        }
    }

    val scoredMatchesFlow: Flow<Map<String, MatchScorecardRecord>> = context.srplDataStore.data.map { prefs ->
        val raw = prefs[Keys.SCORED_MATCHES] ?: return@map emptyMap()
        runCatching { json.decodeFromString<Map<String, MatchScorecardRecord>>(raw) }
            .getOrDefault(emptyMap())
    }

    val isAuctionAuthenticatedFlow: Flow<Boolean> = context.srplDataStore.data.map { prefs ->
        prefs[Keys.AUCTION_AUTH] ?: false
    }

    val livePasswordFlow: Flow<String> = context.srplDataStore.data.map { prefs ->
        prefs[Keys.LIVE_PASS].orEmpty()
    }

    val selectedCaptainTeamFlow: Flow<String> = context.srplDataStore.data.map { prefs ->
        prefs[Keys.CAPTAIN_TEAM].orEmpty()
    }

    suspend fun setStoryLanguage(lang: StoryLanguage) {
        context.srplDataStore.edit { it[Keys.STORY_LANG] = lang.code }
    }

    suspend fun saveScoredMatches(records: Map<String, MatchScorecardRecord>) {
        val encoded = json.encodeToString(records)
        context.srplDataStore.edit { it[Keys.SCORED_MATCHES] = encoded }
    }

    suspend fun setAuctionAuthenticated(ok: Boolean) {
        context.srplDataStore.edit { it[Keys.AUCTION_AUTH] = ok }
    }

    suspend fun setLivePassword(pass: String) {
        context.srplDataStore.edit { it[Keys.LIVE_PASS] = pass.trim() }
    }

    suspend fun setSelectedCaptainTeam(teamShortName: String) {
        context.srplDataStore.edit { it[Keys.CAPTAIN_TEAM] = teamShortName }
    }

    suspend fun loadAuctionState(): AuctionState? {
        val raw = context.srplDataStore.data.first()[Keys.AUCTION_STATE] ?: return null
        return runCatching { json.decodeFromString<AuctionState>(raw) }.getOrNull()
    }

    suspend fun saveAuctionState(state: AuctionState) {
        val encoded = json.encodeToString(state)
        context.srplDataStore.edit { it[Keys.AUCTION_STATE] = encoded }
    }
}
