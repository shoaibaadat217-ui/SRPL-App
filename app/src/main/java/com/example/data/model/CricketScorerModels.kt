package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExtraType(val shortLabel: String) {
    NONE(""),
    WIDE("WD"),
    NO_BALL("NB"),
    BYE("B"),
    LEG_BYE("LB")
}

@Serializable
enum class DismissalType(val label: String, val creditedToBowler: Boolean) {
    BOWLED("Bowled", true),
    CAUGHT("Caught", true),
    RUN_OUT("Run Out", false),
    STUMPED("Stumped", true),
    LBW("LBW", true),
    HIT_WICKET("Hit Wicket", true)
}

@Serializable
enum class TossDecision(val label: String) {
    BAT("Bat"),
    BOWL("Bowl")
}

@Serializable
enum class MatchPhase {
    NOT_STARTED,
    INNINGS_1,
    INNINGS_BREAK,
    INNINGS_2,
    COMPLETED
}

@Serializable
data class BallEvent(
    val striker: String,
    val nonStriker: String,
    val bowler: String,
    val runsOffBat: Int = 0,
    val extraType: ExtraType = ExtraType.NONE,
    val extraRuns: Int = 0,
    val isWicket: Boolean = false,
    val dismissalType: DismissalType? = null,
    val outBatter: String? = null,
    val fielder: String = "",
    val nextBatter: String? = null,
    val manualStrikeSwapAfter: Boolean = false
)

@Serializable
data class InningsSetup(
    val battingTeam: String,
    val bowlingTeam: String,
    val openingStriker: String,
    val openingNonStriker: String,
    val openingBowler: String,
    val balls: List<BallEvent> = emptyList(),
    val pendingBowlerOverride: String? = null,
    val manualStrikeSwaps: Int = 0
)

@Serializable
data class MatchScorecardRecord(
    val matchId: String,
    val scorerId: String = "",
    val scorerName: String = "",
    val teamAOverride: String = "",
    val teamBOverride: String = "",
    val maxOvers: Int = 4,
    val tossWinner: String = "",
    val tossDecision: TossDecision = TossDecision.BAT,
    val phase: MatchPhase = MatchPhase.NOT_STARTED,
    val innings1: InningsSetup? = null,
    val innings2: InningsSetup? = null,
    val resultSummary: String = "",
    val winnerTeam: String = "",
    val manOfTheMatch: String = "",
    val updatedAtMs: Long = 0L
)

data class BatterComputedLine(
    val name: String,
    val runs: Int,
    val balls: Int,
    val fours: Int,
    val sixes: Int,
    val isOut: Boolean,
    val dismissalText: String
) {
    val strikeRate: Double
        get() = if (balls == 0) 0.0 else (runs * 100.0) / balls
}

data class BowlerComputedLine(
    val name: String,
    val legalBalls: Int,
    val maidens: Int,
    val runsConceded: Int,
    val wickets: Int
) {
    val oversDisplay: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val economy: Double
        get() = if (legalBalls == 0) 0.0 else (runsConceded * 6.0) / legalBalls
}

data class FallOfWicketLine(
    val wicketNumber: Int,
    val score: Int,
    val batterName: String,
    val overDisplay: String
)

data class OverSummaryLine(
    val overNumber: Int, // 1-based
    val bowlerName: String,
    val ballChips: List<String>,
    val runsInOver: Int,
    val wicketsInOver: Int
)

data class InningsComputedSummary(
    val battingTeam: String,
    val bowlingTeam: String,
    val totalRuns: Int,
    val wickets: Int,
    val legalBalls: Int,
    val maxOvers: Int,
    val wides: Int,
    val noBalls: Int,
    val byes: Int,
    val legByes: Int,
    val batOrder: List<BatterComputedLine>,
    val bowlOrder: List<BowlerComputedLine>,
    val fallOfWickets: List<FallOfWicketLine>,
    val overSummaries: List<OverSummaryLine>,
    val currentStriker: String,
    val currentNonStriker: String,
    val currentBowler: String,
    val needsNewBowler: Boolean,
    val isComplete: Boolean,
    val currentOverChips: List<String>
) {
    val oversDisplay: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val extrasTotal: Int
        get() = wides + noBalls + byes + legByes

    val crr: Double
        get() = if (legalBalls == 0) 0.0 else (totalRuns * 6.0) / legalBalls
}
