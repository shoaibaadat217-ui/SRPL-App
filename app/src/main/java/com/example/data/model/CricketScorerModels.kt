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
    HIT_WICKET("Hit Wicket", true),
    NET_OUT("Net Out (Top Net)", true)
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
    val fielder2: String = "",
    val isDirectHit: Boolean = false,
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
    val manualStrikeSwaps: Int = 0,
    val bowlingPowerplayOver: Int? = null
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
    val wicketsInOver: Int,
    val facedBy: List<String> = emptyList(),
    val scoreAfterOver: String = "",
    val isBattingPowerplay: Boolean = false,
    val isBowlingPowerplay: Boolean = false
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
    val currentOverChips: List<String>,
    val isHattrickBall: Boolean = false,
    val isHattrickCompleted: Boolean = false,
    val hattrickBowler: String = "",
    val lastBall: BallEvent? = null,
    val lastBallOutBatterRuns: Int? = null,
    val lastBallOutBatterBalls: Int? = null,
    val currentOverNumber: Int = 1,
    val isBattingPowerplay: Boolean = false,
    val isBowlingPowerplay: Boolean = false,
    val bowlingPowerplayOver: Int? = null,
    val currentPressureIndex: Double = 1.0
) {
    val oversDisplay: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val extrasTotal: Int
        get() = wides + noBalls + byes + legByes

    val crr: Double
        get() = if (legalBalls == 0) 0.0 else (totalRuns * 6.0) / legalBalls
}

data class PlayerMatchStatLine(
    val matchId: String,
    val matchLabel: String,
    val opponentTeam: String,
    val didBat: Boolean = false,
    val batRuns: Int = 0,
    val batBalls: Int = 0,
    val batFours: Int = 0,
    val batSixes: Int = 0,
    val wasOut: Boolean = false,
    val dismissalText: String = "",
    val didBowl: Boolean = false,
    val bowlLegalBalls: Int = 0,
    val bowlMaidens: Int = 0,
    val bowlRuns: Int = 0,
    val bowlWickets: Int = 0,
    val catches: Int = 0,
    val runOuts: Int = 0,
    val stumpings: Int = 0,
    val isMotm: Boolean = false,
    val mvpPoints: Double = 0.0,
    val pressureIndex: Double = 0.0,
    val peakPressure: Double = 0.0
)

data class PlayerLeaderboardEntry(
    val key: String,
    val name: String,
    val teamName: String,
    val teamFullName: String,
    val role: String,
    val isCaptain: Boolean = false,
    val photoKey: String = "",
    val matchesPlayed: Int = 0,
    // Batting
    val batInnings: Int = 0,
    val notOuts: Int = 0,
    val runs: Int = 0,
    val ballsFaced: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val highestScore: Int = 0,
    val highestNotOut: Boolean = false,
    val ducks: Int = 0,
    val thirties: Int = 0,
    val fifties: Int = 0,
    // Bowling
    val bowlInnings: Int = 0,
    val legalBalls: Int = 0,
    val maidens: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val dotBalls: Int = 0,
    val bestWickets: Int = 0,
    val bestRuns: Int = 0,
    // Fielding & Awards
    val catches: Int = 0,
    val runOuts: Int = 0,
    val stumpings: Int = 0,
    val directHits: Int = 0,
    val motmCount: Int = 0,
    // Impact & Match Log (CricHeroes MVP 2.0: Pressure Index & Impact Score)
    val battingMvp: Double = 0.0,
    val bowlingMvp: Double = 0.0,
    val fieldingMvp: Double = 0.0,
    val mvpPoints: Double = 0.0,
    val pressureIndex: Double = 0.0,
    val peakPressure: Double = 0.0,
    val matchHistory: List<PlayerMatchStatLine> = emptyList()
) {
    val battingAverage: Double
        get() {
            val dismissals = (batInnings - notOuts).coerceAtLeast(0)
            return if (dismissals == 0) runs.toDouble() else runs.toDouble() / dismissals
        }

    val strikeRate: Double
        get() = if (ballsFaced == 0) 0.0 else (runs * 100.0) / ballsFaced

    val oversDisplay: String
        get() = "${legalBalls / 6}.${legalBalls % 6}"

    val economy: Double
        get() = if (legalBalls == 0) 0.0 else (runsConceded * 6.0) / legalBalls

    val bowlingAverage: Double
        get() = if (wickets == 0) 0.0 else runsConceded.toDouble() / wickets

    val bowlingStrikeRate: Double
        get() = if (wickets == 0) 0.0 else legalBalls.toDouble() / wickets

    val highScoreDisplay: String
        get() = if (batInnings == 0) "—" else if (highestNotOut) "$highestScore*" else "$highestScore"

    val bestBowlingDisplay: String
        get() = if (bowlInnings == 0) "—" else "$bestWickets/$bestRuns"

    val totalFieldingDismissals: Int
        get() = catches + runOuts + stumpings
}

data class TournamentLeaderboardState(
    val allPlayers: List<PlayerLeaderboardEntry> = emptyList(),
    val topBatsmen: List<PlayerLeaderboardEntry> = emptyList(),
    val topBowlers: List<PlayerLeaderboardEntry> = emptyList(),
    val topFielders: List<PlayerLeaderboardEntry> = emptyList(),
    val topMvp: List<PlayerLeaderboardEntry> = emptyList(),
    val bestBatsman: PlayerLeaderboardEntry? = null,
    val bestBowler: PlayerLeaderboardEntry? = null,
    val bestFielder: PlayerLeaderboardEntry? = null,
    val mvpLeader: PlayerLeaderboardEntry? = null,
    val totalTournamentRuns: Int = 0,
    val totalTournamentWickets: Int = 0,
    val totalSixes: Int = 0,
    val totalFours: Int = 0,
    val scoredMatchesCount: Int = 0,
    val completedMatchesCount: Int = 0
)

enum class MatchHeroRole(val label: String, val ctaLabel: String) {
    PLAYER_OF_THE_MATCH("Player of the match", "Congratulate"),
    BEST_BATTER("Best batter", "Congratulate"),
    BEST_BOWLER("Best bowler", "Congratulate"),
    BEST_FIELDER("Best fielder", "Congratulate"),
    FIGHTER_OF_THE_MATCH("Fighter of the match", "Show respect")
}

data class MatchHeroCard(
    val role: MatchHeroRole,
    val playerName: String,
    val teamName: String,
    val statsLine: String,
    val mvpPoints: Double,
    val pressureIndex: Double = 0.0,
    val peakPressure: Double = 0.0,
    val isManualOverride: Boolean = false
)

data class MatchHeroesSummary(
    val playerOfTheMatch: MatchHeroCard? = null,
    val bestBatter: MatchHeroCard? = null,
    val bestBowler: MatchHeroCard? = null,
    val bestFielder: MatchHeroCard? = null,
    val fighterOfTheMatch: MatchHeroCard? = null
) {
    fun orderedCards(): List<MatchHeroCard> = listOfNotNull(
        playerOfTheMatch,
        bestBatter,
        bestBowler,
        bestFielder,
        fighterOfTheMatch
    )
}
