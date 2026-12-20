package com.example.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
enum class TournamentFormat(val label: String, val shortTag: String) {
    BOX_TURF("Box / Turf", "TURF"),
    TENNIS_BALL("Tennis Ball", "TENNIS"),
    TAPE_BALL("Tape Ball", "TAPE"),
    LEATHER_BALL("Leather Ball", "LEATHER"),
    GULLY("Gully / Friendly", "GULLY")
}

@Serializable
enum class PlanTier(val label: String, val priceTag: String) {
    FREE_TEST("Free Testing Mode", "₹0"),
    TOURNAMENT_PASS("Tournament Pass", "₹49"),
    MEGA_LEAGUE("Mega League Pass", "₹99")
}

@Serializable
data class ScoringRulesConfig(
    val battingPpOvers: Int = 1,
    val bowlingPpCount: Int = 1,
    val netOutEnabled: Boolean = true,
    val noBallCountsBatterBall: Boolean = true,
    val wideCountsBatterBall: Boolean = false
)

@Serializable
data class CustomTeam(
    val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val captain: String = "",
    val group: String = "A",
    val colorHex: Long = 0xFFFFC61AL,
    val players: List<String> = emptyList()
) {
    fun toTeamInfo(): TeamInfo = TeamInfo(
        name = name,
        captain = captain,
        group = group,
        color = Color(colorHex),
        players = players
    )
}

@Serializable
data class CustomTournament(
    val id: String = "",
    val ownerId: String = "",
    val ownerEmail: String = "",
    val name: String = "",
    val city: String = "",
    val venue: String = "",
    val format: TournamentFormat = TournamentFormat.BOX_TURF,
    val defaultOvers: Int = 5,
    val rules: ScoringRulesConfig = ScoringRulesConfig(),
    val isPublic: Boolean = true,
    val planTier: PlanTier = PlanTier.FREE_TEST,
    val scorerEmails: List<String> = emptyList(),
    val teams: List<CustomTeam> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    fun teamInfos(): List<TeamInfo> = teams.map { it.toTeamInfo() }
}

@Serializable
data class CustomMatchEntry(
    val matchId: String = "",
    val tournamentId: String = "",
    val ownerId: String = "",
    val isPublic: Boolean = true,
    val scorerEmails: List<String> = emptyList(),
    val label: String = "",
    val group: String = "L", // "L", "PO", "FRIENDLY"
    val timeLabel: String = "",
    val record: MatchScorecardRecord
) {
    fun toFixtureMatch(): FixtureMatch = FixtureMatch(
        time = timeLabel.ifBlank { "Scheduled" },
        group = group,
        label = label.ifBlank { matchId },
        teamA = record.teamAOverride,
        teamB = record.teamBOverride,
        winner = record.winnerTeam,
        score = record.resultSummary
    )
}

val CUSTOM_TEAM_PALETTE: List<Long> = listOf(
    0xFFFFC61AL, // Championship Gold
    0xFF22C55EL, // Emerald Green
    0xFF38BDF8L, // Sky Blue
    0xFFEF4444L, // Crimson Red
    0xFFA855F7L, // Royal Purple
    0xFF06B6D4L, // Cyan
    0xFFF97316L, // Blaze Orange
    0xFFEC4899L  // Electric Rose
)
