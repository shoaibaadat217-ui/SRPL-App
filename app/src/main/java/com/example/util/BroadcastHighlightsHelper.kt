package com.example.util

import com.example.data.model.BallEvent
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType

enum class BroadcastTone {
    SIX, FOUR, RUN, WICKET, DUCK, HATTRICK, EXTRA, DOT
}

data class BallBroadcastHighlight(
    val badgeTitle: String,
    val shotTag: String,
    val playerFullName: String,
    val quote: String,
    val subText: String,
    val tone: BroadcastTone,
    val isDuck: Boolean = false,
    val isGoldenDuck: Boolean = false,
    val outBatterName: String = ""
)

object BroadcastHighlightsHelper {

    private val sixShots = listOf(
        "HELICOPTER SIX",
        "MONSTER HIT",
        "SKY LAUNCH",
        "CLEAN STRIKE",
        "UPPER CUT",
        "MID-WICKET BLAST",
        "STAND & DELIVER"
    )

    private val sixQuotes = listOf(
        "Gagan Chummi Chakka!",
        "Umda Six! Behtareen Shot!",
        "Taaliyaan Bajti Rahein!",
        "Classical Hit!",
        "It's a Bird... It's a Plane... It's a SIX!"
    )

    private val fourShots = listOf(
        "COVER DRIVE",
        "BULLET FOUR",
        "FLICK SHOT",
        "STRAIGHT DRIVE",
        "RACING BOUNDARY"
    )

    private val fourQuotes = listOf(
        "Shaandaar Chauka! Rocket Shot!",
        "Gap Me Teer! Behtareen Four!",
        "Classical Four! Seedha Boundary!",
        "Fielder Dekhta Reh Gaya — 4 Runs!"
    )

    private val catchQuotes = listOf(
        "Shaandaar Catch!",
        "Brilliant Catch! Kya Lapka Hai!",
        "Hawa Me Udta Catch! Out!",
        "Safe Hands! Zabardast Catch!"
    )

    private val catchTags = listOf(
        "SAFE HANDS",
        "FLYING CATCH",
        "SUPER GRAB",
        "SHARP CATCH"
    )

    private val runQuotes = listOf(
        "Tez Daud! Smart Cricket!",
        "Strike Rotated — Scoreboard Chalta Hua!",
        "Gap Me Push & Quick Running!"
    )

    private val dotQuotes = listOf(
        "Kasa Hua Over — Solid Dot Ball!",
        "Pressure Build Ho Raha Hai!"
    )

    private val duckQuotes = listOf(
        "Zero Par Out! Duck Leke Wapas Ja Rahe Hain!",
        "Khata Bhi Nahi Khula — Sad Duck Walk!",
        "Aaj Bat Khamosh Raha — Zero Out!"
    )

    fun buildHighlight(
        ball: BallEvent,
        ballIndex: Int,
        isHattrickCompleted: Boolean = false,
        outBatterRuns: Int? = null,
        outBatterBalls: Int? = null
    ): BallBroadcastHighlight {
        val seed = (ballIndex.coerceAtLeast(0) + ball.striker.hashCode() + ball.bowler.hashCode())
            .let { if (it < 0) -it else it }

        if (isHattrickCompleted) {
            val bowlerFull = CricketScorerEngine.displayPlayerName(ball.bowler)
            return BallBroadcastHighlight(
                badgeTitle = "HAT-TRICK!!",
                shotTag = "HAT-TRICK HERO",
                playerFullName = bowlerFull,
                quote = "3 Balls 3 Wickets! Hat-Trick Completed!",
                subText = "Aag Laga Di Bowling Se!",
                tone = BroadcastTone.HATTRICK
            )
        }

        if (ball.isWicket) {
            val bowlerFull = CricketScorerEngine.displayPlayerName(ball.bowler)
            val fielderFull = CricketScorerEngine.displayPlayerName(ball.fielder)
            val fielder2Full = CricketScorerEngine.displayPlayerName(ball.fielder2)
            val outBatter = CricketScorerEngine.displayPlayerName(ball.outBatter ?: ball.striker)

            val isDuck = outBatterRuns == 0
            val isGoldenDuck = isDuck && (outBatterBalls ?: 0) <= 1

            if (isDuck) {
                val dismissalNote = when (ball.dismissalType) {
                    DismissalType.BOWLED -> "Clean Bowled by $bowlerFull"
                    DismissalType.CAUGHT -> if (fielderFull.isNotBlank()) "c $fielderFull b $bowlerFull" else "c & b $bowlerFull"
                    DismissalType.RUN_OUT -> if (ball.isDirectHit && fielderFull.isNotBlank()) "Direct Hit by $fielderFull" else "Run Out"
                    DismissalType.STUMPED -> if (fielderFull.isNotBlank()) "Stumped by $fielderFull" else "Stumped"
                    DismissalType.NET_OUT -> "Top Net Out b $bowlerFull"
                    else -> "b $bowlerFull"
                }
                return BallBroadcastHighlight(
                    badgeTitle = if (isGoldenDuck) "GOLDEN DUCK!" else "DUCK OUT!",
                    shotTag = if (isGoldenDuck) "FIRST-BALL DUCK" else "ZERO PAR OUT",
                    playerFullName = outBatter,
                    quote = if (isGoldenDuck) {
                        "Golden Duck! Pehli Ball Par 0 Out!"
                    } else {
                        duckQuotes[seed % duckQuotes.size]
                    },
                    subText = "$outBatter · 0 (${outBatterBalls ?: 0}b) · $dismissalNote",
                    tone = BroadcastTone.DUCK,
                    isDuck = true,
                    isGoldenDuck = isGoldenDuck,
                    outBatterName = outBatter
                )
            }

            return when (ball.dismissalType) {
                DismissalType.CAUGHT -> {
                    val hero = fielderFull.ifBlank { bowlerFull }
                    BallBroadcastHighlight(
                        badgeTitle = "CATCH OUT!",
                        shotTag = catchTags[seed % catchTags.size],
                        playerFullName = hero,
                        quote = catchQuotes[seed % catchQuotes.size],
                        subText = "$outBatter Out · b $bowlerFull",
                        tone = BroadcastTone.WICKET,
                        outBatterName = outBatter
                    )
                }
                DismissalType.RUN_OUT -> {
                    val hero = fielderFull.ifBlank { bowlerFull }
                    val detail = when {
                        ball.isDirectHit && fielderFull.isNotBlank() -> "Direct Hit by $fielderFull"
                        fielderFull.isNotBlank() && fielder2Full.isNotBlank() -> "$fielderFull ➔ $fielder2Full"
                        fielderFull.isNotBlank() -> fielderFull
                        else -> "Smart Fielding"
                    }
                    BallBroadcastHighlight(
                        badgeTitle = if (ball.isDirectHit) "DIRECT HIT!" else "RUN OUT!",
                        shotTag = if (ball.isDirectHit) "BULLSEYE HIT" else "ROCKET THROW",
                        playerFullName = hero,
                        quote = if (ball.isDirectHit) "Bullseye Direct Hit! Stumps Ud Gaye!" else "Tez Throw Aur Run Out!",
                        subText = "$outBatter Out · $detail",
                        tone = BroadcastTone.WICKET,
                        outBatterName = outBatter
                    )
                }
                DismissalType.STUMPED -> {
                    val hero = fielderFull.ifBlank { bowlerFull }
                    BallBroadcastHighlight(
                        badgeTitle = "STUMPED!",
                        shotTag = "LIGHTNING STUMP",
                        playerFullName = hero,
                        quote = "Bijli Si Tez Stumping!",
                        subText = "$outBatter Out · b $bowlerFull",
                        tone = BroadcastTone.WICKET,
                        outBatterName = outBatter
                    )
                }
                DismissalType.BOWLED -> BallBroadcastHighlight(
                    badgeTitle = "CLEAN BOWLED!",
                    shotTag = "TIMBER!",
                    playerFullName = bowlerFull,
                    quote = "Timber! Seedha Stumps Ude!",
                    subText = "$outBatter Clean Bowled!",
                    tone = BroadcastTone.WICKET,
                    outBatterName = outBatter
                )
                DismissalType.LBW -> BallBroadcastHighlight(
                    badgeTitle = "LBW OUT!",
                    shotTag = "PLUMB LBW",
                    playerFullName = bowlerFull,
                    quote = "Umpire Ki Ungli Oopar! Plumb Out!",
                    subText = "$outBatter lbw b $bowlerFull",
                    tone = BroadcastTone.WICKET,
                    outBatterName = outBatter
                )
                DismissalType.HIT_WICKET -> BallBroadcastHighlight(
                    badgeTitle = "HIT WICKET!",
                    shotTag = "STUMPS DISTURBED",
                    playerFullName = outBatter,
                    quote = "Bails Gir Gaye — Hit Wicket Out!",
                    subText = "$outBatter Out · b $bowlerFull",
                    tone = BroadcastTone.WICKET,
                    outBatterName = outBatter
                )
                DismissalType.NET_OUT -> BallBroadcastHighlight(
                    badgeTitle = "TOP NET OUT!",
                    shotTag = "POWERPLAY WICKET",
                    playerFullName = bowlerFull,
                    quote = "Bowling PP me upar net laga — OUT!",
                    subText = "$outBatter Top Net Out · b $bowlerFull",
                    tone = BroadcastTone.WICKET,
                    outBatterName = outBatter
                )
                else -> BallBroadcastHighlight(
                    badgeTitle = "WICKET!",
                    shotTag = "BIG BREAKTHROUGH",
                    playerFullName = bowlerFull,
                    quote = "Big Breakthrough! Umpire Ki Ungli Oopar!",
                    subText = "$outBatter Out",
                    tone = BroadcastTone.WICKET,
                    outBatterName = outBatter
                )
            }
        }

        val batterFull = CricketScorerEngine.displayPlayerName(ball.striker)
        val total = ball.runsOffBat + ball.extraRuns

        return when {
            ball.runsOffBat == 6 -> BallBroadcastHighlight(
                badgeTitle = if (ball.extraType == ExtraType.NO_BALL) "NB + 6!" else "MAXIMUM 6!",
                shotTag = sixShots[seed % sixShots.size],
                playerFullName = batterFull,
                quote = sixQuotes[seed % sixQuotes.size],
                subText = "Ball Seedha Boundary Ke Paar!",
                tone = BroadcastTone.SIX
            )
            ball.runsOffBat == 4 -> BallBroadcastHighlight(
                badgeTitle = if (ball.extraType == ExtraType.NO_BALL) "NB + 4!" else "FOUR! 4",
                shotTag = fourShots[seed % fourShots.size],
                playerFullName = batterFull,
                quote = fourQuotes[seed % fourQuotes.size],
                subText = "Zabardast Placement!",
                tone = BroadcastTone.FOUR
            )
            ball.extraType == ExtraType.WIDE -> BallBroadcastHighlight(
                badgeTitle = if (total > 1) "WIDE + ${total - 1}" else "WIDE BALL",
                shotTag = "EXTRA BALL",
                playerFullName = batterFull,
                quote = "+$total Extra Runs · Ball Count Nahi",
                subText = "Free Ball to ${shortBowler(ball.bowler)}",
                tone = BroadcastTone.EXTRA
            )
            ball.extraType == ExtraType.NO_BALL -> BallBroadcastHighlight(
                badgeTitle = if (total > 1) "NO BALL + ${total - 1}" else "NO BALL!",
                shotTag = "NO BALL EXTRA",
                playerFullName = batterFull,
                quote = if (ball.runsOffBat > 0) {
                    "+$total Team (${ball.runsOffBat} Bat + 1 NB)"
                } else {
                    "+$total Extra · Batter Ball Count Hogi"
                },
                subText = "Batter: ${ball.runsOffBat} run (1 ball) · Over ball nahi",
                tone = BroadcastTone.EXTRA
            )
            total > 0 -> BallBroadcastHighlight(
                badgeTitle = "$total RUN${if (total > 1) "S" else ""}!",
                shotTag = when (total) {
                    1 -> "QUICK SINGLE"
                    2 -> "SMART DOUBLE"
                    3 -> "SCAMPERED THREE"
                    else -> "RUNNING RUNS"
                },
                playerFullName = batterFull,
                quote = runQuotes[seed % runQuotes.size],
                subText = if (ball.extraType == ExtraType.BYE || ball.extraType == ExtraType.LEG_BYE) {
                    "${ball.extraType.shortLabel}: +$total Runs"
                } else {
                    "Off the bat by $batterFull"
                },
                tone = BroadcastTone.RUN
            )
            else -> BallBroadcastHighlight(
                badgeTitle = "DOT BALL •",
                shotTag = "LOCKED DOT",
                playerFullName = CricketScorerEngine.displayPlayerName(ball.bowler),
                quote = dotQuotes[seed % dotQuotes.size],
                subText = "0 Runs Scored",
                tone = BroadcastTone.DOT
            )
        }
    }

    private fun shortBowler(raw: String) = CricketScorerEngine.displayPlayerName(raw)
}
