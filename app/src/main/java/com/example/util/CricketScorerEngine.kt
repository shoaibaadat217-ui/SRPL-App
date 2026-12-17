package com.example.util

import com.example.data.model.BallEvent
import com.example.data.model.BatterComputedLine
import com.example.data.model.BowlerComputedLine
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType
import com.example.data.model.FallOfWicketLine
import com.example.data.model.InningsComputedSummary
import com.example.data.model.InningsSetup
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.OverSummaryLine
import com.example.data.model.TeamInfo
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
        val auctionPlayers = SrplSeedData.rosters[short].orEmpty().map { it.name }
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
        targetRuns: Int? = null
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

        setup.balls.forEach { ball ->
            val currentOverIdx = (legalBalls / 6) + 1
            val overBucket = overMap.getOrPut(currentOverIdx) {
                MutableOver(currentOverIdx, ball.bowler)
            }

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
                    bBowler.runsConceded += ball.extraRuns
                }
                ExtraType.NO_BALL -> {
                    noBalls += ball.extraRuns
                    bStriker.balls += 1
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
                OverSummaryLine(it.overNumber, it.bowlerName, it.chips.toList(), it.runs, it.wickets)
            },
            currentStriker = striker,
            currentNonStriker = nonStriker,
            currentBowler = activeBowler,
            needsNewBowler = needsNewBowler,
            isComplete = isComplete,
            currentOverChips = currentOverChips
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
        return when (ball.dismissalType) {
            DismissalType.BOWLED -> "b $bowlerShort"
            DismissalType.CAUGHT -> if (fielderShort.isNotBlank()) "c $fielderShort b $bowlerShort" else "c & b $bowlerShort"
            DismissalType.RUN_OUT -> if (fielderShort.isNotBlank()) "run out ($fielderShort)" else "run out"
            DismissalType.STUMPED -> if (fielderShort.isNotBlank()) "st $fielderShort b $bowlerShort" else "st b $bowlerShort"
            DismissalType.LBW -> "lbw b $bowlerShort"
            DismissalType.HIT_WICKET -> "hit wkt b $bowlerShort"
            null -> "out"
        }
    }

    fun formatDecimal(v: Double): String = String.format(Locale.US, "%.2f", v)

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
    }
}
