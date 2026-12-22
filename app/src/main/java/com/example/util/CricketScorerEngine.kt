package com.example.util

import com.example.data.model.AuctionPlayer
import com.example.data.model.BallEvent
import com.example.data.model.BatterComputedLine
import com.example.data.model.BowlerComputedLine
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType
import com.example.data.model.FallOfWicketLine
import com.example.data.model.FixtureMatch
import com.example.data.model.InningsComputedSummary
import com.example.data.model.InningsSetup
import com.example.data.model.MatchHeroCard
import com.example.data.model.MatchHeroRole
import com.example.data.model.MatchHeroesSummary
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.OverSummaryLine
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.PlayerMatchStatLine
import com.example.data.model.ScoringRulesConfig
import com.example.data.model.TeamInfo
import com.example.data.model.TournamentLeaderboardState
import com.example.data.model.sameTeam
import com.example.data.model.shortTeamName
import com.example.data.seed.SrplSeedData
import java.util.Locale

object CricketScorerEngine {

    /**
     * Returns the full 11-player squad (Captain + 10 auction players) for a team.
     */
    fun getSquadForTeam(teamName: String, teams: List<TeamInfo>): List<String> {
        val short = shortTeamName(teamName).lowercase()
        val teamInfo = teams.find { shortTeamName(it.name).equals(short, ignoreCase = true) }
        val captainName = teamInfo?.captain?.takeIf { it.isNotBlank() }?.let { "$it (C)" }
        val customPlayers = teamInfo?.players.orEmpty().filter { it.isNotBlank() }
        val auctionPlayers = if (customPlayers.isNotEmpty()) {
            customPlayers
        } else {
            SrplSeedData.rosters[short]?.map { it.name }
                ?: SrplSeedData.demoRosters[short]?.map { it.name }
                ?: emptyList()
        }
        val combined = buildList {
            if (captainName != null) add(captainName)
            auctionPlayers.forEach { p ->
                val rawCaptain = teamInfo?.captain.orEmpty()
                if (!p.equals(rawCaptain, ignoreCase = true)) {
                    add(p)
                }
            }
        }
        return if (combined.isNotEmpty()) {
            combined
        } else {
            (1..11).map { "${shortTeamName(teamName)} Player $it" }
        }
    }

    fun computeInnings(
        setup: InningsSetup,
        maxOvers: Int = 4,
        targetRuns: Int? = null,
        rules: ScoringRulesConfig? = null
    ): InningsComputedSummary {
        var totalRuns = 0
        var wickets = 0
        var legalBalls = 0
        var wides = 0
        var noBalls = 0
        var byes = 0
        var legByes = 0

        val batterOrder = mutableListOf<String>()
        val batterStats = mutableMapOf<String, MutableBatter>()
        val bowlerOrder = mutableListOf<String>()
        val bowlerStats = mutableMapOf<String, MutableBowler>()
        val fowList = mutableListOf<FallOfWicketLine>()

        fun ensureBatter(name: String): MutableBatter {
            if (name !in batterStats) {
                batterOrder.add(name)
                batterStats[name] = MutableBatter(name)
            }
            return batterStats.getValue(name)
        }

        fun ensureBowler(name: String): MutableBowler {
            if (name !in bowlerStats) {
                bowlerOrder.add(name)
                bowlerStats[name] = MutableBowler(name)
            }
            return bowlerStats.getValue(name)
        }

        var striker = setup.openingStriker
        var nonStriker = setup.openingNonStriker
        var activeBowler = setup.openingBowler
        ensureBatter(striker)
        ensureBatter(nonStriker)
        ensureBowler(activeBowler)

        val overMap = linkedMapOf<Int, MutableOver>()
        var needsNewBowler = false
        val bowlerStreak = mutableMapOf<String, Int>()
        var lastBallWasHattrick = false
        var lastBallOutRuns: Int? = null
        var lastBallOutBalls: Int? = null

        setup.balls.forEach { ball ->
            lastBallOutRuns = null
            lastBallOutBalls = null
            val currentOverIdx = (legalBalls / 6) + 1
            val overBucket = overMap.getOrPut(currentOverIdx) {
                MutableOver(currentOverIdx, ball.bowler)
            }
            overBucket.facedBy.add(displayPlayerName(ball.striker))

            val bStriker = ensureBatter(ball.striker)
            val bBowler = ensureBowler(ball.bowler)
            ensureBatter(ball.nonStriker)

            val isLegal = ball.extraType != ExtraType.WIDE && ball.extraType != ExtraType.NO_BALL
            val ballTotalRuns = ball.runsOffBat + ball.extraRuns
            totalRuns += ballTotalRuns

            when (ball.extraType) {
                ExtraType.NONE -> {
                    bStriker.balls += 1
                    bStriker.runs += ball.runsOffBat
                    if (ball.runsOffBat == 4) bStriker.fours += 1
                    if (ball.runsOffBat == 6) bStriker.sixes += 1
                    bBowler.runsConceded += ball.runsOffBat
                }
                ExtraType.WIDE -> {
                    wides += ball.extraRuns
                    if (rules?.wideCountsBatterBall == true) {
                        bStriker.balls += 1
                    }
                    bBowler.runsConceded += ball.extraRuns
                }
                ExtraType.NO_BALL -> {
                    noBalls += ball.extraRuns
                    // No Ball rule: defaults to counting batter's ball (dot included); only bat runs go to batter
                    if (rules?.noBallCountsBatterBall != false) {
                        bStriker.balls += 1
                    }
                    bStriker.runs += ball.runsOffBat
                    if (ball.runsOffBat == 4) bStriker.fours += 1
                    if (ball.runsOffBat == 6) bStriker.sixes += 1
                    bBowler.runsConceded += ball.runsOffBat + ball.extraRuns
                }
                ExtraType.BYE -> {
                    byes += ball.extraRuns
                    bStriker.balls += 1
                }
                ExtraType.LEG_BYE -> {
                    legByes += ball.extraRuns
                    bStriker.balls += 1
                }
            }

            if (isLegal) {
                legalBalls += 1
                bBowler.legalBalls += 1
                overBucket.legalBalls += 1
            }

            val bowlerRunsThisBall = when (ball.extraType) {
                ExtraType.NONE -> ball.runsOffBat
                ExtraType.WIDE -> ball.extraRuns
                ExtraType.NO_BALL -> ball.runsOffBat + ball.extraRuns
                ExtraType.BYE, ExtraType.LEG_BYE -> 0
            }
            overBucket.runs += ballTotalRuns
            overBucket.bowlerRuns += bowlerRunsThisBall
            overBucket.chips.add(formatBallChip(ball))

            if (ball.isWicket) {
                wickets += 1
                overBucket.wickets += 1
                val dismissed = ball.outBatter ?: ball.striker
                val bOut = ensureBatter(dismissed)
                bOut.isOut = true
                bOut.dismissalText = formatDismissal(ball)
                lastBallOutRuns = bOut.runs
                lastBallOutBalls = bOut.balls
                if (ball.dismissalType?.creditedToBowler == true) {
                    bBowler.wickets += 1
                }
                val overDisp = "${legalBalls / 6}.${legalBalls % 6}"
                fowList.add(
                    FallOfWicketLine(
                        wicketNumber = wickets,
                        score = totalRuns,
                        batterName = dismissed,
                        overDisplay = overDisp
                    )
                )
            }

            if (isLegal) {
                if (ball.isWicket && ball.dismissalType?.creditedToBowler == true) {
                    val nextStreak = (bowlerStreak[ball.bowler] ?: 0) + 1
                    bowlerStreak[ball.bowler] = nextStreak
                    lastBallWasHattrick = nextStreak >= 3
                } else {
                    bowlerStreak[ball.bowler] = 0
                    lastBallWasHattrick = false
                }
            } else {
                lastBallWasHattrick = false
            }

            overBucket.scoreAfterOver = "$totalRuns-$wickets"

            if (overBucket.legalBalls == 6 && overBucket.bowlerRuns == 0) {
                bBowler.maidens += 1
            }

            // Determine next striker / non-striker
            var nextS = ball.striker
            var nextNS = ball.nonStriker

            if (ball.isWicket) {
                val dismissed = ball.outBatter ?: ball.striker
                val incoming = ball.nextBatter
                if (!incoming.isNullOrBlank()) {
                    ensureBatter(incoming)
                    if (dismissed == nextS) nextS = incoming else nextNS = incoming
                }
            }

            // Rotate strike on odd runs completed
            val runsForRotation = when (ball.extraType) {
                ExtraType.NONE -> ball.runsOffBat
                ExtraType.NO_BALL -> ball.runsOffBat + (ball.extraRuns - 1).coerceAtLeast(0)
                ExtraType.WIDE -> (ball.extraRuns - 1).coerceAtLeast(0)
                ExtraType.BYE, ExtraType.LEG_BYE -> ball.extraRuns
            }
            if (runsForRotation % 2 == 1) {
                val tmp = nextS
                nextS = nextNS
                nextNS = tmp
            }

            // End of over strike rotation
            val overJustFinished = isLegal && (legalBalls % 6 == 0)
            if (overJustFinished) {
                val tmp = nextS
                nextS = nextNS
                nextNS = tmp
            }

            if (ball.manualStrikeSwapAfter) {
                val tmp = nextS
                nextS = nextNS
                nextNS = tmp
            }

            striker = nextS
            nonStriker = nextNS
            activeBowler = ball.bowler

            val inningsEndedNow =
                legalBalls >= maxOvers * 6 ||
                    wickets >= 10 ||
                    (targetRuns != null && totalRuns >= targetRuns)

            needsNewBowler = overJustFinished && !inningsEndedNow
        }

        if (setup.manualStrikeSwaps % 2 == 1) {
            val tmp = striker
            striker = nonStriker
            nonStriker = tmp
        }

        if (!setup.pendingBowlerOverride.isNullOrBlank()) {
            activeBowler = setup.pendingBowlerOverride
            ensureBowler(activeBowler)
            needsNewBowler = false
        }

        val isComplete =
            legalBalls >= maxOvers * 6 ||
                wickets >= 10 ||
                (targetRuns != null && totalRuns >= targetRuns)

        val currentOverNumber = if (isComplete && legalBalls % 6 == 0) {
            (legalBalls / 6)
        } else {
            (legalBalls / 6) + 1
        }
        val currentOverChips = overMap[currentOverNumber]?.chips ?: emptyList()
        val isHattrickBall = !isComplete && !needsNewBowler && (bowlerStreak[activeBowler] ?: 0) >= 2
        val hattrickBowler = when {
            isHattrickBall -> activeBowler
            lastBallWasHattrick -> setup.balls.lastOrNull()?.bowler ?: activeBowler
            else -> ""
        }

        val batPpOvers = rules?.battingPpOvers ?: if (maxOvers >= 5) 1 else 0
        val bowlPpEnabled = (rules?.bowlingPpCount ?: if (maxOvers >= 5) 1 else 0) > 0
        val bowlPpOver = if (bowlPpEnabled) setup.bowlingPowerplayOver else null
        val isActiveBattingPp = batPpOvers > 0 && currentOverNumber in 1..batPpOvers
        val isActiveBowlingPp = bowlPpEnabled && bowlPpOver != null && currentOverNumber == bowlPpOver

        var consecutiveDots = 0
        setup.balls.reversed().takeWhile {
            it.extraType == ExtraType.NONE && it.runsOffBat == 0 && !it.isWicket
        }.forEach { _ -> consecutiveDots += 1 }
        val livePi = if (isComplete) {
            1.0
        } else {
            computePressureIndex(
                currentRuns = totalRuns,
                wicketsLost = wickets,
                legalBalls = legalBalls,
                maxOvers = maxOvers,
                targetRuns = targetRuns,
                consecutiveDots = consecutiveDots,
                isHattrickBall = isHattrickBall
            )
        }

        return InningsComputedSummary(
            battingTeam = setup.battingTeam,
            bowlingTeam = setup.bowlingTeam,
            totalRuns = totalRuns,
            wickets = wickets,
            legalBalls = legalBalls,
            maxOvers = maxOvers,
            wides = wides,
            noBalls = noBalls,
            byes = byes,
            legByes = legByes,
            batOrder = batterOrder.map { batterStats.getValue(it).toLine() },
            bowlOrder = bowlerOrder.map { bowlerStats.getValue(it).toLine() },
            fallOfWickets = fowList,
            overSummaries = overMap.values.map {
                OverSummaryLine(
                    overNumber = it.overNumber,
                    bowlerName = it.bowlerName,
                    ballChips = it.chips.toList(),
                    runsInOver = it.runs,
                    wicketsInOver = it.wickets,
                    facedBy = it.facedBy.toList(),
                    scoreAfterOver = it.scoreAfterOver,
                    isBattingPowerplay = batPpOvers > 0 && it.overNumber in 1..batPpOvers,
                    isBowlingPowerplay = bowlPpEnabled && bowlPpOver == it.overNumber
                )
            },
            currentStriker = striker,
            currentNonStriker = nonStriker,
            currentBowler = activeBowler,
            needsNewBowler = needsNewBowler,
            isComplete = isComplete,
            currentOverChips = currentOverChips,
            isHattrickBall = isHattrickBall,
            isHattrickCompleted = lastBallWasHattrick,
            hattrickBowler = hattrickBowler,
            lastBall = setup.balls.lastOrNull(),
            lastBallOutBatterRuns = lastBallOutRuns,
            lastBallOutBatterBalls = lastBallOutBalls,
            currentOverNumber = currentOverNumber,
            isBattingPowerplay = isActiveBattingPp,
            isBowlingPowerplay = isActiveBowlingPp,
            bowlingPowerplayOver = bowlPpOver,
            currentPressureIndex = livePi
        )
    }

    fun evaluateResult(record: MatchScorecardRecord): Pair<String, String> {
        val i1 = record.innings1 ?: return "" to ""
        val i2 = record.innings2 ?: return "" to ""
        val s1 = computeInnings(i1, record.maxOvers)
        val s2 = computeInnings(i2, record.maxOvers, targetRuns = s1.totalRuns + 1)

        return when {
            s2.totalRuns > s1.totalRuns -> {
                val wicketsLeft = (10 - s2.wickets).coerceAtLeast(1)
                val winner = s2.battingTeam
                winner to "${shortTeamName(winner)} won by $wicketsLeft wicket${if (wicketsLeft > 1) "s" else ""}"
            }
            s1.totalRuns > s2.totalRuns -> {
                val margin = s1.totalRuns - s2.totalRuns
                val winner = s1.battingTeam
                winner to "${shortTeamName(winner)} won by $margin run${if (margin > 1) "s" else ""}"
            }
            else -> "" to "Match Tied (${s1.totalRuns}-${s2.totalRuns})"
        }
    }

    fun formatScoreShort(summary: InningsComputedSummary): String =
        "${summary.totalRuns}/${summary.wickets} (${summary.oversDisplay})"

    fun buildShareableScorecard(record: MatchScorecardRecord): String {
        val i1 = record.innings1 ?: return "Match not started"
        val s1 = computeInnings(i1, record.maxOvers)
        val s2 = record.innings2?.let { computeInnings(it, record.maxOvers, s1.totalRuns + 1) }

        val sb = StringBuilder("🏏 SRPL Season 4 – Match Scorecard\n")
        sb.append("${shortTeamName(s1.battingTeam)} vs ${shortTeamName(s1.bowlingTeam)}\n")
        if (record.resultSummary.isNotBlank()) {
            sb.append("🏆 ${record.resultSummary}\n")
        }
        appendInningsShare(sb, 1, s1)
        if (s2 != null) {
            appendInningsShare(sb, 2, s2)
        }
        return sb.toString()
    }

    private fun appendInningsShare(sb: StringBuilder, num: Int, s: InningsComputedSummary) {
        sb.append("\nInnings $num · ${shortTeamName(s.battingTeam)}: ${s.totalRuns}/${s.wickets} (${s.oversDisplay} ov)\n")
        sb.append("Batting:\n")
        s.batOrder.forEach { b ->
            val status = if (b.isOut) b.dismissalText else "not out"
            sb.append("• ${b.name}: ${b.runs} (${b.balls}b, ${b.fours}x4, ${b.sixes}x6) [$status]\n")
        }
        sb.append("Extras: ${s.extrasTotal} (WD ${s.wides}, NB ${s.noBalls}, B ${s.byes}, LB ${s.legByes})\n")
        sb.append("Bowling:\n")
        s.bowlOrder.forEach { bw ->
            sb.append("• ${bw.name}: ${bw.oversDisplay}-${bw.maidens}-${bw.runsConceded}-${bw.wickets}\n")
        }
    }

    private fun formatBallChip(ball: BallEvent): String {
        if (ball.isWicket) {
            return when (ball.extraType) {
                ExtraType.NO_BALL -> "NB+W"
                ExtraType.WIDE -> "WD+W"
                else -> if (ball.runsOffBat > 0) "${ball.runsOffBat}+W" else "W"
            }
        }
        return when (ball.extraType) {
            ExtraType.NONE -> ball.runsOffBat.toString()
            ExtraType.WIDE -> if (ball.extraRuns > 1) "WD+${ball.extraRuns - 1}" else "WD"
            ExtraType.NO_BALL -> {
                val totalExtra = ball.runsOffBat + (ball.extraRuns - 1)
                if (totalExtra > 0) "NB+$totalExtra" else "NB"
            }
            ExtraType.BYE -> "${ball.extraRuns}B"
            ExtraType.LEG_BYE -> "${ball.extraRuns}LB"
        }
    }

    private fun formatDismissal(ball: BallEvent): String {
        val bowlerShort = ball.bowler.replace(" (C)", "")
        val fielderShort = ball.fielder.replace(" (C)", "").trim()
        val fielder2Short = ball.fielder2.replace(" (C)", "").trim()
        return when (ball.dismissalType) {
            DismissalType.BOWLED -> "b $bowlerShort"
            DismissalType.CAUGHT -> if (fielderShort.isNotBlank()) "c $fielderShort b $bowlerShort" else "c & b $bowlerShort"
            DismissalType.RUN_OUT -> when {
                ball.isDirectHit && fielderShort.isNotBlank() -> "run out (Direct Hit · $fielderShort)"
                fielderShort.isNotBlank() && fielder2Short.isNotBlank() && !fielderShort.equals(fielder2Short, ignoreCase = true) ->
                    "run out ($fielderShort / $fielder2Short)"
                fielderShort.isNotBlank() -> "run out ($fielderShort)"
                else -> "run out"
            }
            DismissalType.STUMPED -> if (fielderShort.isNotBlank()) "st $fielderShort b $bowlerShort" else "st b $bowlerShort"
            DismissalType.LBW -> "lbw b $bowlerShort"
            DismissalType.HIT_WICKET -> "hit wkt b $bowlerShort"
            DismissalType.NET_OUT -> "top net out b $bowlerShort"
            null -> "out"
        }
    }

    fun formatDecimal(v: Double): String = String.format(Locale.US, "%.2f", v)

    fun formatMvp(v: Double): String = String.format(Locale.US, "%.2f", v)

    fun formatPressure(pi: Double): String = String.format(Locale.US, "%.1f", pi.coerceIn(0.0, 10.0))

    fun pressureLabel(pi: Double): String = when {
        pi >= 7.5 -> "CRITICAL"
        pi >= 5.5 -> "HIGH"
        pi >= 3.5 -> "MEDIUM"
        else -> "LOW"
    }

    /**
     * CricHeroes MVP 2.0 Pressure Index (1.0 - 10.0) computed from live match context
     * before a delivery: wickets collapse, match phase/death overs, chase RRR vs par,
     * dot-ball buildup, and hat-trick tension.
     */
    fun computePressureIndex(
        currentRuns: Int,
        wicketsLost: Int,
        legalBalls: Int,
        maxOvers: Int,
        targetRuns: Int?,
        consecutiveDots: Int = 0,
        isHattrickBall: Boolean = false
    ): Double {
        val totalBalls = (maxOvers * 6).coerceAtLeast(6)
        val ballsRemaining = (totalBalls - legalBalls).coerceAtLeast(0)
        val phaseProgress = (legalBalls.toDouble() / totalBalls.toDouble()).coerceIn(0.0, 1.0)

        // Wicket collapse pressure (e.g., 52/5 or 3+ down in a 4-over game spikes heavily)
        val wicketPts = (wicketsLost.toDouble() / 7.0).coerceIn(0.0, 1.0) * 3.8

        // Phase / Death over tension (final 25% of overs carries peak tension)
        val phasePts = when {
            phaseProgress >= 0.75 -> 2.4 + (phaseProgress - 0.75) * 2.4
            phaseProgress >= 0.50 -> 1.5 + (phaseProgress - 0.50) * 3.6
            else -> 0.5 + phaseProgress * 2.0
        }

        // Run-rate / Chase tension
        val ratePts = if (targetRuns != null) {
            val runsNeeded = (targetRuns - currentRuns).coerceAtLeast(0)
            if (runsNeeded == 0) {
                0.0
            } else if (ballsRemaining == 0) {
                3.2
            } else {
                val rrr = (runsNeeded * 6.0) / ballsRemaining
                val parRrr = ((targetRuns * 6.0) / totalBalls).coerceAtLeast(4.0)
                val ratio = rrr / parRrr
                when {
                    ratio < 0.45 -> 0.25
                    ratio < 0.85 -> 0.9 + (ratio - 0.45) * 2.2
                    ratio <= 1.50 -> 1.8 + (ratio - 0.85) * 2.3
                    ratio <= 2.50 -> 3.3
                    else -> 2.0 // runaway/near-impossible chase capped cleanly
                }
            }
        } else {
            val parRate = when {
                maxOvers <= 6 -> 9.0
                maxOvers <= 12 -> 8.0
                else -> 7.5
            }
            val crr = if (legalBalls == 0) parRate else (currentRuns * 6.0) / legalBalls
            val deficit = ((parRate - crr) / parRate).coerceIn(-0.4, 0.8)
            0.8 + (deficit + 0.2) * 1.6
        }

        val buildUpPts = (consecutiveDots.coerceAtMost(4) * 0.28) + if (isHattrickBall) 1.1 else 0.0
        return (1.2 + wicketPts + phasePts + ratePts + buildUpPts).coerceIn(1.0, 10.0)
    }

    /**
     * Maps Pressure Index (1.0..10.0) to Impact Score multiplier (0.86x..1.85x).
     */
    private fun pressureMultiplier(pi: Double): Double =
        0.75 + (pi.coerceIn(1.0, 10.0) / 10.0) * 1.10

    /**
     * CricHeroes MVP baseline: 10 runs = 1.00 MVP point.
     * Top Order (#1–4) = 1.80 (18 runs), Middle Order (#5–8) = 1.44 (80%), Lower Order (#9–11) = 1.08 (60%).
     */
    private fun baseWicketMvp(battingPosition1Based: Int): Double = when {
        battingPosition1Based <= 4 -> 1.80
        battingPosition1Based <= 8 -> 1.44
        else -> 1.08
    }

    /**
     * CricHeroes short-format Maiden Over bonus (1 maiden = 1 wicket bonus in <=10 over leagues like SRPL).
     */
    private fun maidenOverMvp(maxOvers: Int): Double = when {
        maxOvers <= 10 -> 1.80
        maxOvers <= 20 -> 0.90
        else -> 0.60
    }

    /**
     * CricHeroes 0–20 over SR bonus (8% coefficient; non-negative update).
     */
    private fun battingSrBonus(
        runs: Int,
        balls: Int,
        teamRuns: Int,
        teamBalls: Int
    ): Double {
        if (runs <= 0 || balls <= 0 || teamRuns <= 0 || teamBalls <= 0) return 0.0
        val playerSr = (runs * 100.0) / balls
        val teamSr = (teamRuns * 100.0) / teamBalls
        if (playerSr <= teamSr || teamSr <= 0.0) return 0.0
        return (runs / 10.0) * ((playerSr - teamSr) / teamSr) * 0.08
    }

    /**
     * CricHeroes 0–20 over bowling economy/SR bonus (8% coefficient; skips maidens/0-run spells cleanly).
     */
    private fun bowlingSrBonus(
        runsConceded: Int,
        legalBalls: Int,
        teamBowlRuns: Int,
        teamBowlLegalBalls: Int
    ): Double {
        if (legalBalls <= 0 || runsConceded <= 0 || teamBowlRuns <= 0 || teamBowlLegalBalls <= 0) return 0.0
        val bowlerEcon = (runsConceded * 6.0) / legalBalls
        val teamEcon = (teamBowlRuns * 6.0) / teamBowlLegalBalls
        if (bowlerEcon >= teamEcon || teamEcon <= 0.0) return 0.0
        return ((teamEcon - bowlerEcon) / teamEcon) * (legalBalls / 6.0) * (1.80 * 0.08)
    }

    fun normalizePlayerName(raw: String): String =
        raw.replace(Regex("\\s*\\(C\\)\\s*$", RegexOption.IGNORE_CASE), "")
            .trim()
            .lowercase()

    fun displayPlayerName(raw: String): String =
        raw.replace(Regex("\\s*\\(C\\)\\s*$", RegexOption.IGNORE_CASE), "").trim()

    fun buildPlayerPhotoMap(auctionPlayers: List<AuctionPlayer>): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        SrplSeedData.manualPhoto.forEach { (k, v) ->
            map[normalizePlayerName(k)] = v
        }
        auctionPlayers.forEach { p ->
            if (p.photo.isNotBlank()) {
                val key = normalizePlayerName(p.name)
                if (!SrplSeedData.manualPhoto.containsKey(key)) {
                    map[key] = p.photo
                }
            }
        }
        return map
    }

    fun computeMatchHeroes(record: MatchScorecardRecord): MatchHeroesSummary {
        val inn1 = record.innings1 ?: return MatchHeroesSummary()
        val s1 = computeInnings(inn1, record.maxOvers)
        val s2 = record.innings2?.let { computeInnings(it, record.maxOvers, s1.totalRuns + 1) }

        data class MatchHeroAccum(
            val key: String,
            val name: String,
            var teamFull: String,
            var didBat: Boolean = false,
            var runs: Int = 0,
            var balls: Int = 0,
            var fours: Int = 0,
            var sixes: Int = 0,
            var wasOut: Boolean = false,
            var didBowl: Boolean = false,
            var bowlLegalBalls: Int = 0,
            var maidens: Int = 0,
            var runsConceded: Int = 0,
            var wickets: Int = 0,
            var catches: Int = 0,
            var runOuts: Int = 0,
            var stumpings: Int = 0,
            var directHits: Int = 0,
            var battingMvp: Double = 0.0,
            var bowlingMvp: Double = 0.0,
            var fieldingMvp: Double = 0.0,
            var pressureSum: Double = 0.0,
            var pressureEvents: Int = 0,
            var peakPressure: Double = 0.0
        ) {
            val strikeRate: Double get() = if (balls == 0) 0.0 else (runs * 100.0) / balls
            val economy: Double get() = if (bowlLegalBalls == 0) 0.0 else (runsConceded * 6.0) / bowlLegalBalls
            val oversDisplay: String get() = "${bowlLegalBalls / 6}.${bowlLegalBalls % 6}"
            val fieldingTotal: Int get() = catches + runOuts + stumpings
            val mvp: Double get() = battingMvp + bowlingMvp + fieldingMvp
            val avgPressure: Double get() = if (pressureEvents == 0) 0.0 else pressureSum / pressureEvents

            fun recordPressure(pi: Double) {
                pressureSum += pi
                pressureEvents += 1
                if (pi > peakPressure) peakPressure = pi
            }

            fun batStatsLine(): String {
                val star = if (!wasOut) "*" else ""
                return "$runs$star($balls)  ${fours} 4s  ${sixes} 6s"
            }

            fun bowlStatsLine(): String =
                "$oversDisplay-$maidens-$runsConceded-$wickets"

            fun fieldStatsLine(): String = buildString {
                append("${catches}C · ${runOuts}RO")
                if (directHits > 0) append(" ($directHits DH)")
                append(" · ${stumpings}St")
            }

            fun combinedStatsLine(): String = when {
                didBat && didBowl -> "$runs${if (!wasOut) "*" else ""}($balls) · $oversDisplay-$maidens-$runsConceded-$wickets"
                didBat -> batStatsLine()
                didBowl -> bowlStatsLine()
                fieldingTotal > 0 -> fieldStatsLine()
                else -> "SRPL Season 4"
            }
        }

        val accums = linkedMapOf<String, MatchHeroAccum>()
        fun ensure(raw: String, teamFull: String): MatchHeroAccum {
            val clean = displayPlayerName(raw).ifBlank { raw.trim() }
            val key = normalizePlayerName(clean)
            return accums.getOrPut(key) { MatchHeroAccum(key, clean, teamFull) }.also {
                if (it.teamFull.isBlank() && teamFull.isNotBlank()) it.teamFull = teamFull
            }
        }

        fun consume(setup: InningsSetup, summary: InningsComputedSummary, targetRuns: Int?) {
            val batPosByKey = mutableMapOf<String, Int>()
            summary.batOrder.forEachIndexed { idx, b ->
                batPosByKey[normalizePlayerName(b.name)] = idx + 1
            }
            val teamBatRuns = summary.batOrder.sumOf { it.runs }
            val teamBatBalls = summary.batOrder.sumOf { it.balls }
            val teamBowlRuns = summary.bowlOrder.sumOf { it.runsConceded }
            val teamBowlLegalBalls = summary.bowlOrder.sumOf { it.legalBalls }

            summary.batOrder.forEach { b ->
                val a = ensure(b.name, summary.battingTeam)
                a.didBat = true
                a.runs += b.runs
                a.balls += b.balls
                a.fours += b.fours
                a.sixes += b.sixes
                a.wasOut = b.isOut
                a.battingMvp += battingSrBonus(b.runs, b.balls, teamBatRuns, teamBatBalls)
            }
            summary.bowlOrder.forEach { bw ->
                val a = ensure(bw.name, summary.bowlingTeam)
                a.didBowl = true
                a.bowlLegalBalls += bw.legalBalls
                a.maidens += bw.maidens
                a.runsConceded += bw.runsConceded
                a.wickets += bw.wickets
                val haulBonus = if (bw.wickets > 1) (bw.wickets - 1) * 0.18 else 0.0
                val srBonus = bowlingSrBonus(bw.runsConceded, bw.legalBalls, teamBowlRuns, teamBowlLegalBalls)
                val maidenBonus = bw.maidens * maidenOverMvp(record.maxOvers)
                a.bowlingMvp += haulBonus + srBonus + maidenBonus
            }

            // Ball-by-ball CricHeroes MVP 2.0 Pressure Index & Impact Score replay
            var runSoFar = 0
            var wktSoFar = 0
            var legalSoFar = 0
            var dotsStreak = 0
            val bowlerStreak = mutableMapOf<String, Int>()
            setup.balls.forEach { ball ->
                val isHattrickBall = (bowlerStreak[ball.bowler] ?: 0) >= 2
                val pi = computePressureIndex(
                    currentRuns = runSoFar,
                    wicketsLost = wktSoFar,
                    legalBalls = legalSoFar,
                    maxOvers = record.maxOvers,
                    targetRuns = targetRuns,
                    consecutiveDots = dotsStreak,
                    isHattrickBall = isHattrickBall
                )
                val mult = pressureMultiplier(pi)

                val strikerAcc = ensure(ball.striker, summary.battingTeam)
                val bowlerAcc = ensure(ball.bowler, summary.bowlingTeam)
                strikerAcc.recordPressure(pi)
                bowlerAcc.recordPressure(pi)

                // Pressure-weighted batting impact
                if (ball.runsOffBat > 0) {
                    val boundaryBonus = when (ball.runsOffBat) {
                        6 -> 0.16
                        4 -> 0.08
                        else -> 0.0
                    }
                    strikerAcc.battingMvp += ((ball.runsOffBat / 10.0) + boundaryBonus) * mult
                }

                // Pressure-weighted dot ball impact for bowlers
                if (ball.extraType == ExtraType.NONE && ball.runsOffBat == 0 && !ball.isWicket) {
                    bowlerAcc.bowlingMvp += 0.09 * mult
                    dotsStreak += 1
                } else {
                    dotsStreak = 0
                }

                if (ball.isWicket) {
                    val outKey = normalizePlayerName(ball.outBatter ?: ball.striker)
                    val pos = batPosByKey[outKey] ?: 1
                    val wktImpact = baseWicketMvp(pos) * mult
                    if (ball.dismissalType?.creditedToBowler == true) {
                        bowlerAcc.bowlingMvp += wktImpact
                    }
                    when (ball.dismissalType) {
                        DismissalType.CAUGHT -> {
                            val catcher = ball.fielder.trim().ifBlank { ball.bowler }
                            val c = ensure(catcher, summary.bowlingTeam)
                            c.catches += 1
                            c.recordPressure(pi)
                            c.fieldingMvp += wktImpact * 0.20
                        }
                        DismissalType.RUN_OUT -> {
                            val hasF1 = ball.fielder.isNotBlank()
                            val hasF2 = !ball.isDirectHit && ball.fielder2.isNotBlank() &&
                                normalizePlayerName(ball.fielder2) != normalizePlayerName(ball.fielder)
                            if (hasF1 && hasF2) {
                                val t1 = ensure(ball.fielder, summary.bowlingTeam)
                                val t2 = ensure(ball.fielder2, summary.bowlingTeam)
                                t1.runOuts += 1
                                t2.runOuts += 1
                                t1.recordPressure(pi)
                                t2.recordPressure(pi)
                                t1.fieldingMvp += wktImpact * 0.50
                                t2.fieldingMvp += wktImpact * 0.50
                            } else if (hasF1) {
                                val t = ensure(ball.fielder, summary.bowlingTeam)
                                t.runOuts += 1
                                if (ball.isDirectHit) t.directHits += 1
                                t.recordPressure(pi)
                                t.fieldingMvp += wktImpact
                            }
                        }
                        DismissalType.STUMPED -> {
                            if (ball.fielder.isNotBlank()) {
                                val wk = ensure(ball.fielder, summary.bowlingTeam)
                                wk.stumpings += 1
                                wk.recordPressure(pi)
                                wk.fieldingMvp += wktImpact * 0.20
                            }
                        }
                        else -> Unit
                    }
                }

                // Advance live match state
                val isLegal = ball.extraType != ExtraType.WIDE && ball.extraType != ExtraType.NO_BALL
                runSoFar += ball.runsOffBat + ball.extraRuns
                if (ball.isWicket) wktSoFar += 1
                if (isLegal) {
                    legalSoFar += 1
                    if (ball.isWicket && ball.dismissalType?.creditedToBowler == true) {
                        bowlerStreak[ball.bowler] = (bowlerStreak[ball.bowler] ?: 0) + 1
                    } else {
                        bowlerStreak[ball.bowler] = 0
                    }
                }
            }
        }

        consume(inn1, s1, null)
        if (record.innings2 != null && s2 != null) {
            consume(record.innings2, s2, s1.totalRuns + 1)
        }

        val all = accums.values.toList()
        if (all.isEmpty()) return MatchHeroesSummary()

        val sortedMvp = all.sortedWith(
            compareByDescending<MatchHeroAccum> { it.mvp }
                .thenByDescending { it.runs }
                .thenByDescending { it.wickets }
        )

        val manualKey = normalizePlayerName(record.manOfTheMatch)
        val manualMatch = if (manualKey.isNotBlank()) all.find { it.key == manualKey } else null
        val potmAccum = manualMatch ?: sortedMvp.firstOrNull()

        val bestBatAccum = all.filter { it.didBat && (it.runs > 0 || it.balls > 0) }
            .sortedWith(
                compareByDescending<MatchHeroAccum> { it.battingMvp }
                    .thenByDescending { it.runs }
                    .thenByDescending { it.strikeRate }
            ).firstOrNull()

        val bestBowlAccum = all.filter { it.didBowl && (it.wickets > 0 || it.bowlLegalBalls > 0) }
            .sortedWith(
                compareByDescending<MatchHeroAccum> { it.bowlingMvp }
                    .thenByDescending { it.wickets }
                    .thenBy { it.economy }
            ).firstOrNull()

        val bestFieldAccum = all.filter { it.fieldingTotal > 0 }
            .sortedWith(
                compareByDescending<MatchHeroAccum> { it.fieldingMvp }
                    .thenByDescending { it.fieldingTotal }
                    .thenByDescending { it.directHits }
            ).firstOrNull()

        val fighterAccum = if (record.winnerTeam.isNotBlank()) {
            sortedMvp.firstOrNull { it.teamFull.isNotBlank() && !sameTeam(it.teamFull, record.winnerTeam) }
        } else {
            val topTeam = potmAccum?.teamFull.orEmpty()
            if (topTeam.isNotBlank()) {
                sortedMvp.firstOrNull { it.teamFull.isNotBlank() && !sameTeam(it.teamFull, topTeam) }
            } else null
        }

        return MatchHeroesSummary(
            playerOfTheMatch = potmAccum?.let {
                MatchHeroCard(
                    role = MatchHeroRole.PLAYER_OF_THE_MATCH,
                    playerName = it.name,
                    teamName = it.teamFull,
                    statsLine = it.combinedStatsLine(),
                    mvpPoints = it.mvp,
                    pressureIndex = it.avgPressure,
                    peakPressure = it.peakPressure,
                    isManualOverride = manualMatch != null
                )
            },
            bestBatter = bestBatAccum?.let {
                MatchHeroCard(
                    role = MatchHeroRole.BEST_BATTER,
                    playerName = it.name,
                    teamName = it.teamFull,
                    statsLine = it.batStatsLine(),
                    mvpPoints = it.battingMvp,
                    pressureIndex = it.avgPressure,
                    peakPressure = it.peakPressure
                )
            },
            bestBowler = bestBowlAccum?.let {
                MatchHeroCard(
                    role = MatchHeroRole.BEST_BOWLER,
                    playerName = it.name,
                    teamName = it.teamFull,
                    statsLine = it.bowlStatsLine(),
                    mvpPoints = it.bowlingMvp,
                    pressureIndex = it.avgPressure,
                    peakPressure = it.peakPressure
                )
            },
            bestFielder = bestFieldAccum?.let {
                MatchHeroCard(
                    role = MatchHeroRole.BEST_FIELDER,
                    playerName = it.name,
                    teamName = it.teamFull,
                    statsLine = it.fieldStatsLine(),
                    mvpPoints = it.fieldingMvp,
                    pressureIndex = it.avgPressure,
                    peakPressure = it.peakPressure
                )
            },
            fighterOfTheMatch = fighterAccum?.let {
                MatchHeroCard(
                    role = MatchHeroRole.FIGHTER_OF_THE_MATCH,
                    playerName = it.name,
                    teamName = it.teamFull,
                    statsLine = it.combinedStatsLine(),
                    mvpPoints = it.mvp,
                    pressureIndex = it.avgPressure,
                    peakPressure = it.peakPressure
                )
            }
        )
    }

    fun computeTournamentLeaderboard(
        teams: List<TeamInfo>,
        matches: List<FixtureMatch>,
        scoredMatches: Map<String, MatchScorecardRecord>,
        photoOverrides: Map<String, String> = emptyMap(),
        useSrplPhotos: Boolean = true,
        matchLabelsById: Map<String, String> = emptyMap()
    ): TournamentLeaderboardState {
        val players = linkedMapOf<String, MutablePlayerAccum>()

        fun ensurePlayer(
            rawName: String,
            teamFull: String = "",
            role: String = "",
            isCaptain: Boolean = false
        ): MutablePlayerAccum {
            val cleanName = displayPlayerName(rawName).ifBlank { rawName.trim() }
            val key = normalizePlayerName(cleanName)
            val shortT = if (teamFull.isNotBlank()) shortTeamName(teamFull) else ""
            val photoKey = if (useSrplPhotos) {
                SrplSeedData.manualPhoto[key]
                    ?: photoOverrides[key]?.takeIf { it.isNotBlank() }
                    ?: photoOverrides.entries.firstOrNull { (k, v) ->
                        k.length >= 4 && v.isNotBlank() && (key.startsWith(k) || k.startsWith(key))
                    }?.value
                    ?: ""
            } else ""
            val existing = players[key]
            if (existing != null) {
                if (existing.teamName.isBlank() && shortT.isNotBlank()) {
                    existing.teamName = shortT
                    existing.teamFullName = teamFull
                }
                if (existing.role.isBlank() && role.isNotBlank()) {
                    existing.role = role
                }
                if (isCaptain) existing.isCaptain = true
                return existing
            }
            return MutablePlayerAccum(
                key = key,
                name = cleanName,
                teamName = shortT,
                teamFullName = teamFull,
                role = role.ifBlank { if (isCaptain) "Captain" else "Player" },
                isCaptain = isCaptain || rawName.contains("(C)", ignoreCase = true),
                photoKey = photoKey
            ).also { players[key] = it }
        }

        // Seed all 6 teams (Captain + 10 squad players)
        teams.forEach { team ->
            val shortKey = shortTeamName(team.name).lowercase()
            if (team.captain.isNotBlank()) {
                ensurePlayer(
                    rawName = team.captain,
                    teamFull = team.name,
                    role = "Captain",
                    isCaptain = true
                )
            }
            if (team.players.isNotEmpty()) {
                team.players.filter { it.isNotBlank() }.forEach { playerName ->
                    ensurePlayer(
                        rawName = playerName,
                        teamFull = team.name,
                        role = if (playerName.equals(team.captain, ignoreCase = true)) "Captain" else "Player",
                        isCaptain = playerName.equals(team.captain, ignoreCase = true)
                    )
                }
            } else {
                SrplSeedData.rosters[shortKey].orEmpty().forEach { sp ->
                    ensurePlayer(
                        rawName = sp.name,
                        teamFull = team.name,
                        role = sp.role,
                        isCaptain = sp.name.equals(team.captain, ignoreCase = true)
                    )
                }
            }
        }

        var totalRuns = 0
        var totalWickets = 0
        var totalSixes = 0
        var totalFours = 0
        var scoredCount = 0
        var completedCount = 0

        val sortedRecords = scoredMatches.entries.sortedBy { (id, _) ->
            id.removePrefix("match_").toIntOrNull() ?: Int.MAX_VALUE
        }

        sortedRecords.forEach { (matchId, record) ->
            if (SrplSeedData.isDemoMatchId(matchId)) return@forEach
            if (record.phase == MatchPhase.NOT_STARTED) return@forEach
            scoredCount += 1
            if (record.phase == MatchPhase.COMPLETED) completedCount += 1

            val idx = matchId.removePrefix("match_").toIntOrNull()
            val fixture = idx?.let { matches.getOrNull(it) }
            val matchLabel = matchLabelsById[matchId]
                ?: fixture?.label?.ifBlank { "Match ${idx + 1}" }
                ?: matchId

            val perMatch = mutableMapOf<String, MutableMatchPerf>()
            fun perfFor(rawName: String, team: String, opp: String): MutableMatchPerf {
                val p = ensurePlayer(rawName, teamFull = team)
                return perMatch.getOrPut(p.key) {
                    MutableMatchPerf(
                        player = p,
                        matchId = matchId,
                        matchLabel = matchLabel,
                        opponentTeam = shortTeamName(opp)
                    )
                }
            }

            fun processInnings(setup: InningsSetup, target: Int?) {
                val summary = computeInnings(setup, record.maxOvers, target)
                totalRuns += summary.totalRuns
                totalWickets += summary.wickets

                val batPosByKey = mutableMapOf<String, Int>()
                summary.batOrder.forEachIndexed { idx, b ->
                    batPosByKey[normalizePlayerName(b.name)] = idx + 1
                }
                val teamBatRuns = summary.batOrder.sumOf { it.runs }
                val teamBatBalls = summary.batOrder.sumOf { it.balls }
                val teamBowlRuns = summary.bowlOrder.sumOf { it.runsConceded }
                val teamBowlLegalBalls = summary.bowlOrder.sumOf { it.legalBalls }

                summary.batOrder.forEach { b ->
                    totalFours += b.fours
                    totalSixes += b.sixes
                    val perf = perfFor(b.name, summary.battingTeam, summary.bowlingTeam)
                    perf.didBat = true
                    perf.batRuns += b.runs
                    perf.batBalls += b.balls
                    perf.batFours += b.fours
                    perf.batSixes += b.sixes
                    perf.wasOut = b.isOut
                    perf.dismissalText = b.dismissalText
                    perf.battingMvp += battingSrBonus(b.runs, b.balls, teamBatRuns, teamBatBalls)
                }

                summary.bowlOrder.forEach { bw ->
                    val perf = perfFor(bw.name, summary.bowlingTeam, summary.battingTeam)
                    perf.didBowl = true
                    perf.bowlLegalBalls += bw.legalBalls
                    perf.bowlMaidens += bw.maidens
                    perf.bowlRuns += bw.runsConceded
                    perf.bowlWickets += bw.wickets
                    val haulBonus = if (bw.wickets > 1) (bw.wickets - 1) * 0.18 else 0.0
                    val srBonus = bowlingSrBonus(bw.runsConceded, bw.legalBalls, teamBowlRuns, teamBowlLegalBalls)
                    val maidenBonus = bw.maidens * maidenOverMvp(record.maxOvers)
                    perf.bowlingMvp += haulBonus + srBonus + maidenBonus
                }

                // Ball-by-ball MVP 2.0 Pressure Index & Impact Score replay
                var runSoFar = 0
                var wktSoFar = 0
                var legalSoFar = 0
                var dotsStreak = 0
                val bowlerStreak = mutableMapOf<String, Int>()
                setup.balls.forEach { ball ->
                    val isHattrickBall = (bowlerStreak[ball.bowler] ?: 0) >= 2
                    val pi = computePressureIndex(
                        currentRuns = runSoFar,
                        wicketsLost = wktSoFar,
                        legalBalls = legalSoFar,
                        maxOvers = record.maxOvers,
                        targetRuns = target,
                        consecutiveDots = dotsStreak,
                        isHattrickBall = isHattrickBall
                    )
                    val mult = pressureMultiplier(pi)

                    val strikerPerf = perfFor(ball.striker, summary.battingTeam, summary.bowlingTeam)
                    val bowlerPerf = perfFor(ball.bowler, summary.bowlingTeam, summary.battingTeam)
                    strikerPerf.recordPressure(pi)
                    bowlerPerf.recordPressure(pi)

                    if (ball.runsOffBat > 0) {
                        val boundaryBonus = when (ball.runsOffBat) {
                            6 -> 0.16
                            4 -> 0.08
                            else -> 0.0
                        }
                        strikerPerf.battingMvp += ((ball.runsOffBat / 10.0) + boundaryBonus) * mult
                    }

                    if (ball.extraType == ExtraType.NONE && ball.runsOffBat == 0) {
                        bowlerPerf.dotBalls += 1
                        if (!ball.isWicket) {
                            bowlerPerf.bowlingMvp += 0.09 * mult
                            dotsStreak += 1
                        } else {
                            dotsStreak = 0
                        }
                    } else {
                        dotsStreak = 0
                    }

                    if (ball.isWicket) {
                        val outKey = normalizePlayerName(ball.outBatter ?: ball.striker)
                        val pos = batPosByKey[outKey] ?: 1
                        val wktImpact = baseWicketMvp(pos) * mult
                        if (ball.dismissalType?.creditedToBowler == true) {
                            bowlerPerf.bowlingMvp += wktImpact
                        }
                        when (ball.dismissalType) {
                            DismissalType.CAUGHT -> {
                                val catcherName = ball.fielder.trim().ifBlank { ball.bowler }
                                val catcherPerf = perfFor(catcherName, summary.bowlingTeam, summary.battingTeam)
                                catcherPerf.catches += 1
                                catcherPerf.recordPressure(pi)
                                catcherPerf.fieldingMvp += wktImpact * 0.20
                            }
                            DismissalType.RUN_OUT -> {
                                val hasF1 = ball.fielder.isNotBlank()
                                val hasF2 = !ball.isDirectHit && ball.fielder2.isNotBlank() &&
                                    normalizePlayerName(ball.fielder2) != normalizePlayerName(ball.fielder)
                                if (hasF1 && hasF2) {
                                    val p1 = perfFor(ball.fielder, summary.bowlingTeam, summary.battingTeam)
                                    val p2 = perfFor(ball.fielder2, summary.bowlingTeam, summary.battingTeam)
                                    p1.runOuts += 1
                                    p2.runOuts += 1
                                    p1.recordPressure(pi)
                                    p2.recordPressure(pi)
                                    p1.fieldingMvp += wktImpact * 0.50
                                    p2.fieldingMvp += wktImpact * 0.50
                                } else if (hasF1) {
                                    val throwPerf = perfFor(ball.fielder, summary.bowlingTeam, summary.battingTeam)
                                    throwPerf.runOuts += 1
                                    if (ball.isDirectHit) throwPerf.directHits += 1
                                    throwPerf.recordPressure(pi)
                                    throwPerf.fieldingMvp += wktImpact
                                }
                            }
                            DismissalType.STUMPED -> {
                                if (ball.fielder.isNotBlank()) {
                                    val wkPerf = perfFor(ball.fielder, summary.bowlingTeam, summary.battingTeam)
                                    wkPerf.stumpings += 1
                                    wkPerf.recordPressure(pi)
                                    wkPerf.fieldingMvp += wktImpact * 0.20
                                }
                            }
                            else -> Unit
                        }
                    }

                    val isLegal = ball.extraType != ExtraType.WIDE && ball.extraType != ExtraType.NO_BALL
                    runSoFar += ball.runsOffBat + ball.extraRuns
                    if (ball.isWicket) wktSoFar += 1
                    if (isLegal) {
                        legalSoFar += 1
                        if (ball.isWicket && ball.dismissalType?.creditedToBowler == true) {
                            bowlerStreak[ball.bowler] = (bowlerStreak[ball.bowler] ?: 0) + 1
                        } else {
                            bowlerStreak[ball.bowler] = 0
                        }
                    }
                }
            }

            val i1 = record.innings1
            if (i1 != null) {
                val s1 = computeInnings(i1, record.maxOvers)
                processInnings(i1, null)
                val i2 = record.innings2
                if (i2 != null) {
                    processInnings(i2, s1.totalRuns + 1)
                }
            }

            if (record.manOfTheMatch.isNotBlank()) {
                val motmKey = normalizePlayerName(record.manOfTheMatch)
                val existingPerf = perMatch[motmKey]
                if (existingPerf != null) {
                    existingPerf.isMotm = true
                } else {
                    val p = ensurePlayer(record.manOfTheMatch)
                    perMatch[p.key] = MutableMatchPerf(
                        player = p,
                        matchId = matchId,
                        matchLabel = matchLabel,
                        opponentTeam = "",
                        isMotm = true
                    )
                }
            }

            // Roll up match performances into player career totals
            perMatch.values.forEach { mp ->
                val p = mp.player
                p.matchesPlayed += 1
                if (mp.didBat) {
                    p.batInnings += 1
                    if (!mp.wasOut) p.notOuts += 1
                    p.runs += mp.batRuns
                    p.ballsFaced += mp.batBalls
                    p.fours += mp.batFours
                    p.sixes += mp.batSixes
                    if (mp.batRuns == 0 && mp.wasOut) p.ducks += 1
                    if (mp.batRuns >= 30) p.thirties += 1
                    if (mp.batRuns >= 50) p.fifties += 1
                    if (mp.batRuns > p.highestScore ||
                        (mp.batRuns == p.highestScore && !mp.wasOut && !p.highestNotOut)
                    ) {
                        p.highestScore = mp.batRuns
                        p.highestNotOut = !mp.wasOut
                    }
                }
                if (mp.didBowl) {
                    p.bowlInnings += 1
                    p.legalBalls += mp.bowlLegalBalls
                    p.maidens += mp.bowlMaidens
                    p.runsConceded += mp.bowlRuns
                    p.wickets += mp.bowlWickets
                    p.dotBalls += mp.dotBalls
                    if (mp.bowlWickets > p.bestWickets ||
                        (mp.bowlWickets == p.bestWickets && mp.bowlRuns < p.bestRuns)
                    ) {
                        p.bestWickets = mp.bowlWickets
                        p.bestRuns = mp.bowlRuns
                    }
                }
                p.catches += mp.catches
                p.runOuts += mp.runOuts
                p.stumpings += mp.stumpings
                p.directHits += mp.directHits
                p.battingMvp += mp.battingMvp
                p.bowlingMvp += mp.bowlingMvp
                p.fieldingMvp += mp.fieldingMvp
                p.pressureSum += mp.pressureSum
                p.pressureEvents += mp.pressureEvents
                if (mp.peakPressure > p.peakPressure) p.peakPressure = mp.peakPressure
                if (mp.isMotm) p.motmCount += 1

                val matchAvgPi = if (mp.pressureEvents == 0) 0.0 else mp.pressureSum / mp.pressureEvents
                p.matchHistory.add(
                    PlayerMatchStatLine(
                        matchId = mp.matchId,
                        matchLabel = mp.matchLabel,
                        opponentTeam = mp.opponentTeam,
                        didBat = mp.didBat,
                        batRuns = mp.batRuns,
                        batBalls = mp.batBalls,
                        batFours = mp.batFours,
                        batSixes = mp.batSixes,
                        wasOut = mp.wasOut,
                        dismissalText = mp.dismissalText,
                        didBowl = mp.didBowl,
                        bowlLegalBalls = mp.bowlLegalBalls,
                        bowlMaidens = mp.bowlMaidens,
                        bowlRuns = mp.bowlRuns,
                        bowlWickets = mp.bowlWickets,
                        catches = mp.catches,
                        runOuts = mp.runOuts,
                        stumpings = mp.stumpings,
                        isMotm = mp.isMotm,
                        mvpPoints = mp.battingMvp + mp.bowlingMvp + mp.fieldingMvp,
                        pressureIndex = matchAvgPi,
                        peakPressure = mp.peakPressure
                    )
                )
            }
        }

        val allEntries = players.values.map { it.toEntry() }

        val topBatsmen = allEntries
            .filter { it.batInnings > 0 }
            .sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.runs }
                    .thenByDescending { it.strikeRate }
                    .thenByDescending { it.sixes }
                    .thenByDescending { it.battingAverage }
            )

        val topBowlers = allEntries
            .filter { it.bowlInnings > 0 }
            .sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.wickets }
                    .thenBy { it.economy }
                    .thenBy { it.runsConceded }
                    .thenByDescending { it.dotBalls }
            )

        val topFielders = allEntries
            .filter { it.totalFieldingDismissals > 0 }
            .sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.totalFieldingDismissals }
                    .thenByDescending { it.catches }
                    .thenByDescending { it.runOuts }
                    .thenByDescending { it.directHits }
                    .thenByDescending { it.stumpings }
                    .thenBy { it.name }
            )

        val topMvp = allEntries
            .filter { it.matchesPlayed > 0 }
            .sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.mvpPoints }
                    .thenByDescending { it.runs }
                    .thenByDescending { it.wickets }
            )

        return TournamentLeaderboardState(
            allPlayers = allEntries.sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.mvpPoints }
                    .thenByDescending { it.runs }
                    .thenBy { it.name }
            ),
            topBatsmen = topBatsmen,
            topBowlers = topBowlers,
            topFielders = topFielders,
            topMvp = topMvp,
            bestBatsman = topBatsmen.firstOrNull(),
            bestBowler = topBowlers.firstOrNull(),
            bestFielder = topFielders.firstOrNull(),
            mvpLeader = topMvp.firstOrNull(),
            totalTournamentRuns = totalRuns,
            totalTournamentWickets = totalWickets,
            totalSixes = totalSixes,
            totalFours = totalFours,
            scoredMatchesCount = scoredCount,
            completedMatchesCount = completedCount
        )
    }

    private class MutablePlayerAccum(
        val key: String,
        val name: String,
        var teamName: String,
        var teamFullName: String,
        var role: String,
        var isCaptain: Boolean,
        val photoKey: String
    ) {
        var matchesPlayed = 0
        var batInnings = 0
        var notOuts = 0
        var runs = 0
        var ballsFaced = 0
        var fours = 0
        var sixes = 0
        var highestScore = 0
        var highestNotOut = false
        var ducks = 0
        var thirties = 0
        var fifties = 0

        var bowlInnings = 0
        var legalBalls = 0
        var maidens = 0
        var runsConceded = 0
        var wickets = 0
        var dotBalls = 0
        var bestWickets = 0
        var bestRuns = Int.MAX_VALUE

        var catches = 0
        var runOuts = 0
        var stumpings = 0
        var directHits = 0
        var motmCount = 0
        var battingMvp = 0.0
        var bowlingMvp = 0.0
        var fieldingMvp = 0.0
        var pressureSum = 0.0
        var pressureEvents = 0
        var peakPressure = 0.0
        val matchHistory = mutableListOf<PlayerMatchStatLine>()

        fun toEntry(): PlayerLeaderboardEntry {
            val totalMvp = battingMvp + bowlingMvp + fieldingMvp
            val avgPi = if (pressureEvents == 0) 0.0 else pressureSum / pressureEvents
            return PlayerLeaderboardEntry(
                key = key,
                name = name,
                teamName = teamName,
                teamFullName = teamFullName,
                role = role,
                isCaptain = isCaptain,
                photoKey = photoKey,
                matchesPlayed = matchesPlayed,
                batInnings = batInnings,
                notOuts = notOuts,
                runs = runs,
                ballsFaced = ballsFaced,
                fours = fours,
                sixes = sixes,
                highestScore = highestScore,
                highestNotOut = highestNotOut,
                ducks = ducks,
                thirties = thirties,
                fifties = fifties,
                bowlInnings = bowlInnings,
                legalBalls = legalBalls,
                maidens = maidens,
                runsConceded = runsConceded,
                wickets = wickets,
                dotBalls = dotBalls,
                bestWickets = bestWickets,
                bestRuns = if (bestRuns == Int.MAX_VALUE) 0 else bestRuns,
                catches = catches,
                runOuts = runOuts,
                stumpings = stumpings,
                directHits = directHits,
                motmCount = motmCount,
                battingMvp = battingMvp,
                bowlingMvp = bowlingMvp,
                fieldingMvp = fieldingMvp,
                mvpPoints = totalMvp,
                pressureIndex = avgPi,
                peakPressure = peakPressure,
                matchHistory = matchHistory.toList()
            )
        }
    }

    private class MutableMatchPerf(
        val player: MutablePlayerAccum,
        val matchId: String,
        val matchLabel: String,
        val opponentTeam: String,
        var isMotm: Boolean = false
    ) {
        var didBat = false
        var batRuns = 0
        var batBalls = 0
        var batFours = 0
        var batSixes = 0
        var wasOut = false
        var dismissalText = ""
        var didBowl = false
        var bowlLegalBalls = 0
        var bowlMaidens = 0
        var bowlRuns = 0
        var bowlWickets = 0
        var dotBalls = 0
        var catches = 0
        var runOuts = 0
        var stumpings = 0
        var directHits = 0
        var battingMvp = 0.0
        var bowlingMvp = 0.0
        var fieldingMvp = 0.0
        var pressureSum = 0.0
        var pressureEvents = 0
        var peakPressure = 0.0

        fun recordPressure(pi: Double) {
            pressureSum += pi
            pressureEvents += 1
            if (pi > peakPressure) peakPressure = pi
        }
    }

    private class MutableBatter(val name: String) {
        var runs = 0
        var balls = 0
        var fours = 0
        var sixes = 0
        var isOut = false
        var dismissalText = "not out"
        fun toLine() = BatterComputedLine(name, runs, balls, fours, sixes, isOut, dismissalText)
    }

    private class MutableBowler(val name: String) {
        var legalBalls = 0
        var maidens = 0
        var runsConceded = 0
        var wickets = 0
        fun toLine() = BowlerComputedLine(name, legalBalls, maidens, runsConceded, wickets)
    }

    private class MutableOver(val overNumber: Int, val bowlerName: String) {
        var legalBalls = 0
        var runs = 0
        var bowlerRuns = 0
        var wickets = 0
        val chips = mutableListOf<String>()
        val facedBy = linkedSetOf<String>()
        var scoreAfterOver = ""
    }
}
