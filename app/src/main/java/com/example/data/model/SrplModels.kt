package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SrplGold
import com.example.ui.theme.TeamKings
import com.example.ui.theme.TeamMaharaja
import com.example.ui.theme.TeamNawab
import com.example.ui.theme.TeamPrince
import com.example.ui.theme.TeamRoyal
import com.example.ui.theme.TeamSultan
import kotlinx.serialization.Serializable

data class TeamInfo(
    val name: String,
    val captain: String,
    val group: String = "",
    val color: Color = SrplGold,
    val players: List<String> = emptyList()
)

data class SquadPlayer(
    val name: String,
    val role: String,
    val price: Int
)

data class FixtureMatch(
    val time: String,
    val group: String, // "L" for League, "PO" for Playoffs
    val label: String,
    val teamA: String,
    val teamB: String,
    val winner: String = "",
    val score: String = ""
)

data class PointsRow(
    val teamName: String,
    val played: Int,
    val won: Int,
    val lost: Int,
    val points: Int,
    val nrr: Double = 0.0
)

enum class StoryLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    ROMAN_URDU("ur", "Roman Urdu")
}

data class SeasonChapter(
    val title: String,
    val body: String
)

data class TeamStoryLocalized(
    val subtitle: String,
    val seasons: List<SeasonChapter>,
    val quote: String
)

data class TeamStory(
    val key: String,
    val teamName: String,
    val english: TeamStoryLocalized,
    val romanUrdu: TeamStoryLocalized
)

data class PastChampion(
    val season: String,
    val winner: String,
    val runnerUp: String
)

data class OrganiserContact(
    val name: String,
    val phoneDisplay: String,
    val phoneRaw: String
)

data class OrganiserMember(
    val role: String,
    val name: String
)

data class AuctionPlayer(
    val key: String,
    val name: String,
    val category: String,
    val jerseyName: String,
    val jerseyNumber: String,
    val photo: String,
    val previousTeam: String,
    val slot: String
)

@Serializable
data class AuctionSettings(
    val purse: Int = 100_000,
    val base: Int = 5_000,
    val step: Int = 1_000,
    val perTeam: Int = 10
)

@Serializable
data class AuctionResultEntry(
    val status: String, // "sold" or "unsold"
    val team: String? = null,
    val price: Int = 0
)

@Serializable
data class BidHistoryItem(
    val bid: Int,
    val team: String? = null
)

@Serializable
data class CurrentBidState(
    val key: String,
    val bid: Int = 0,
    val team: String? = null,
    val hist: List<BidHistoryItem> = emptyList()
)

@Serializable
data class SpinState(
    val ts: Long,
    val slot: String,
    val seq: List<String>,
    val key: String
)

@Serializable
data class StampState(
    val type: String, // "sold" or "unsold"
    val name: String,
    val team: String? = null,
    val price: Int = 0,
    val photo: String = ""
)

@Serializable
data class AuctionState(
    val ts: Long = 0L,
    val settings: AuctionSettings = AuctionSettings(),
    val results: Map<String, AuctionResultEntry> = emptyMap(),
    val log: List<String> = emptyList(),
    val cur: CurrentBidState? = null,
    val spin: SpinState? = null,
    val stamp: StampState? = null,
    val view: String = "player", // "player" or "rosters"
    val mul: Int = 1,
    val slot: String? = null,
    val autoSlot: String? = null,
    val lastSlot: String? = null,
    val syncTs: Long = 0L
)

data class TeamAuctionStat(
    val team: TeamInfo,
    val soldPlayers: List<Pair<AuctionPlayer, Int>>,
    val spent: Int,
    val balance: Int,
    val count: Int,
    val remainingSlots: Int,
    val maxBid: Int
)

enum class AuctionMode {
    HUB,
    CONTROL,
    SCREEN,
    CAPTAIN
}

fun shortTeamName(fullName: String): String =
    fullName.replace(Regex("^Sahakar Road'?s\\s*", RegexOption.IGNORE_CASE), "").trim()

fun teamColorFor(name: String): Color {
    return when (shortTeamName(name).lowercase()) {
        "nawab" -> TeamNawab
        "royal" -> TeamRoyal
        "kings" -> TeamKings
        "maharaja" -> TeamMaharaja
        "prince" -> TeamPrince
        "sultan" -> TeamSultan
        else -> SrplGold
    }
}

fun sameTeam(a: String, b: String): Boolean =
    shortTeamName(a).equals(shortTeamName(b), ignoreCase = true)
