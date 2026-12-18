package com.example.util

import com.example.data.model.BallEvent
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType

enum class BroadcastTone {
    SIX, FOUR, RUN, WICKET, HATTRICK, EXTRA, DOT
}

data class BallBroadcastHighlight(
    val badgeTitle: String,
    val iplPlayerTag: String,
    val playerFullName: String,
    val quote: String,
    val subText: String,
    val tone: BroadcastTone
)

object BroadcastHighlightsHelper {

    private val sixQuotes = listOf(
        "Gagan Chummi Chakka!",
        "Umda Six! Behtareen Shot!",
        "Taaliyaan Bajti Rahein!",
        "Classical Hit!",
        "It's a Bird... It's a Plane... It's a SIX!"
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

    private val runQuotes = listOf(
        "Tez Daud! Smart Cricket!",
        "Strike Rotated — Scoreboard Chalta Hua!",
        "Gap Me Push & Quick Running!"
    )

    private val dotQuotes = listOf(
        "Kasa Hua Over — Solid Dot Ball!",
        "Pressure Build Ho Raha Hai!"
    )

    private val prefixes = setOf("shaikh", "mohammad", "mohammed", "abdul", "md")

    /**
     * Generates an IPL-style punchy player name tag (e.g., "Rohit yadav" -> "RO-HIT!")
     * for EVERY player in SRPL Season 4.
     */
    fun formatIplPlayerTag(rawName: String): String {
        val clean = CricketScorerEngine.displayPlayerName(rawName)
            .replace(Regex("[^a-zA-Z ]"), " ")
            .trim()
        if (clean.isBlank()) return "SRPL!"
        val tokens = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        val heroWord = if (tokens.size >= 2 && tokens[0].lowercase() in prefixes && tokens[1].length >= 3) {
            tokens[1]
        } else {
            tokens[0]
        }.uppercase()

        if (heroWord == "ROHIT") return "RO-HIT!"
        if (heroWord.length <= 3) return "$heroWord!"
        if (heroWord.length == 4) return "${heroWord.substring(0, 2)}-${heroWord.substring(2)}!"
        val splitIdx = when {
            heroWord.length == 5 -> 2
            heroWord.length <= 7 -> 3
            else -> 4
        }
        return "${heroWord.substring(0, splitIdx)}-${heroWord.substring(splitIdx)}!"
    }

    fun buildHighlight(
        ball: BallEvent,
        ballIndex: Int,
        isHattrickCompleted: Boolean = false
    ): BallBroadcastHighlight {
        val seed = (ballIndex.coerceAtLeast(0) + ball.striker.hashCode() + ball.bowler.hashCode())
            .let { if (it < 0) -it else it }

        if (isHattrickCompleted) {
            val bowlerFull = CricketScorerEngine.displayPlayerName(ball.bowler)
            return BallBroadcastHighlight(
                badgeTitle = "HAT-TRICK!!",
                iplPlayerTag = formatIplPlayerTag(bowlerFull),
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

            return when (ball.dismissalType) {
                DismissalType.CAUGHT -> {
                    val hero = fielderFull.ifBlank { bowlerFull }
                    BallBroadcastHighlight(
                        badgeTitle = "CATCH OUT!",
                        iplPlayerTag = formatIplPlayerTag(hero),
                        playerFullName = hero,
                        quote = catchQuotes[seed % catchQuotes.size],
                        subText = "$outBatter Out · b $bowlerFull",
                        tone = BroadcastTone.WICKET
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
                        iplPlayerTag = formatIplPlayerTag(hero),
                        playerFullName = hero,
                        quote = if (ball.isDirectHit) "Bullseye Direct Hit! Stumps Ud Gaye!" else "Tez Throw Aur Run Out!",
                        subText = "$outBatter Out · $detail",
                        tone = BroadcastTone.WICKET
                    )
                }
                DismissalType.STUMPED -> {
                    val hero = fielderFull.ifBlank { bowlerFull }
                    BallBroadcastHighlight(
                        badgeTitle = "STUMPED!",
                        iplPlayerTag = formatIplPlayerTag(hero),
                        playerFullName = hero,
                        quote = "Bijli Si Tez Stumping!",
                        subText = "$outBatter Out · b $bowlerFull",
                        tone = BroadcastTone.WICKET
                    )
                }
                DismissalType.BOWLED -> BallBroadcastHighlight(
                    badgeTitle = "CLEAN BOWLED!",
                    iplPlayerTag = formatIplPlayerTag(bowlerFull),
                    playerFullName = bowlerFull,
                    quote = "Timber! Seedha Stumps Ude!",
                    subText = "$outBatter Clean Bowled!",
                    tone = BroadcastTone.WICKET
                )
                else -> BallBroadcastHighlight(
                    badgeTitle = "WICKET!",
                    iplPlayerTag = formatIplPlayerTag(bowlerFull),
                    playerFullName = bowlerFull,
                    quote = "Big Breakthrough! Umpire Ki Ungli Oopar!",
                    subText = "$outBatter Out",
                    tone = BroadcastTone.WICKET
                )
            }
        }

        val batterFull = CricketScorerEngine.displayPlayerName(ball.striker)
        val total = ball.runsOffBat + ball.extraRuns

        return when {
            ball.runsOffBat == 6 -> BallBroadcastHighlight(
                badgeTitle = if (ball.extraType == ExtraType.NO_BALL) "NB + 6!" else "MAXIMUM 6!",
                iplPlayerTag = formatIplPlayerTag(batterFull),
                playerFullName = batterFull,
                quote = sixQuotes[seed % sixQuotes.size],
                subText = "Ball Seedha Boundary Ke Paar!",
                tone = BroadcastTone.SIX
            )
            ball.runsOffBat == 4 -> BallBroadcastHighlight(
                badgeTitle = if (ball.extraType == ExtraType.NO_BALL) "NB + 4!" else "FOUR! 4",
                iplPlayerTag = formatIplPlayerTag(batterFull),
                playerFullName = batterFull,
                quote = fourQuotes[seed % fourQuotes.size],
                subText = "Zabardast Placement!",
                tone = BroadcastTone.FOUR
            )
            ball.extraType == ExtraType.WIDE -> BallBroadcastHighlight(
                badgeTitle = if (total > 1) "WIDE + ${total - 1}" else "WIDE BALL",
                iplPlayerTag = formatIplPlayerTag(batterFull),
                playerFullName = batterFull,
                quote = "+$total Extra Runs · Ball Count Nahi",
                subText = "Free Ball to ${shortBowler(ball.bowler)}",
                tone = BroadcastTone.EXTRA
            )
            ball.extraType == ExtraType.NO_BALL -> BallBroadcastHighlight(
                badgeTitle = if (total > 1) "NO BALL + ${total - 1}" else "NO BALL!",
                iplPlayerTag = formatIplPlayerTag(batterFull),
                playerFullName = batterFull,
                quote = "+$total Runs · Ball Count Nahi",
                subText = "Batter Balls Count Nahi Hogi",
                tone = BroadcastTone.EXTRA
            )
            total > 0 -> BallBroadcastHighlight(
                badgeTitle = "$total RUN${if (total > 1) "S" else ""}!",
                iplPlayerTag = formatIplPlayerTag(batterFull),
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
                iplPlayerTag = formatIplPlayerTag(ball.bowler),
                playerFullName = CricketScorerEngine.displayPlayerName(ball.bowler),
                quote = dotQuotes[seed % dotQuotes.size],
                subText = "0 Runs Scored",
                tone = BroadcastTone.DOT
            )
        }
    }

    private fun shortBowler(raw: String) = CricketScorerEngine.displayPlayerName(raw)
}
