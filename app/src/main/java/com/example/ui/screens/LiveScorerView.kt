package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.ScoringRulesConfig
import com.example.data.model.TeamInfo
import com.example.data.model.shortTeamName
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.PlayerAvatarCircle
import com.example.ui.components.TeamLogoImage
import com.example.ui.components.resolvePhotoKey
import com.example.ui.theme.LocalSrplColors
import com.example.util.BallBroadcastHighlight
import com.example.util.BroadcastHighlightsHelper
import com.example.util.BroadcastTone
import com.example.util.CricketScorerEngine
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveScorerView(
    record: MatchScorecardRecord,
    allTeams: List<TeamInfo>,
    playerPhotosByKey: Map<String, String>,
    canEdit: Boolean,
    isAdmin: Boolean,
    onTakeOverScoring: () -> Unit,
    onRecordBall: (
        runsOffBat: Int,
        extraType: ExtraType,
        extraRuns: Int,
        isWicket: Boolean,
        dismissalType: DismissalType?,
        outBatter: String?,
        fielder: String,
        nextBatter: String?,
        fielder2: String,
        isDirectHit: Boolean
    ) -> Unit,
    onUndoBall: () -> Unit,
    onSwapStrike: () -> Unit,
    onSelectNewBowler: (String) -> Unit,
    onStartSecondInnings: (striker: String, nonStriker: String, bowler: String) -> Unit,
    onEndInningsEarly: () -> Unit,
    onSetManOfTheMatch: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSetBowlingPowerplayOver: (Int?) -> Unit = {},
    rules: ScoringRulesConfig? = null
) {
    val ext = LocalSrplColors.current
    val context = LocalContext.current

    val inn1 = record.innings1 ?: return
    val s1 = CricketScorerEngine.computeInnings(inn1, record.maxOvers, rules = rules)
    val s2 = record.innings2?.let { CricketScorerEngine.computeInnings(it, record.maxOvers, s1.totalRuns + 1, rules = rules) }
    val showPowerplayUi = if (rules != null) (rules.battingPpOvers > 0 || rules.bowlingPpCount > 0) else (record.maxOvers >= 5)
    val showBowlingPpPicker = if (rules != null) rules.bowlingPpCount > 0 else (record.maxOvers >= 5)
    val allowNetOut = rules?.netOutEnabled ?: true

    val isInn2 = record.phase == MatchPhase.INNINGS_2 || record.phase == MatchPhase.COMPLETED
    val activeSummary = if (isInn2 && s2 != null) s2 else s1
    val activeBallsCount = if (isInn2 && record.innings2 != null) record.innings2.balls.size else inn1.balls.size

    var showBowlerDialog by remember { mutableStateOf(false) }
    var showExtraDialog by remember { mutableStateOf<ExtraType?>(null) }
    var showWicketDialog by remember { mutableStateOf(false) }
    var showSecondInningsDialog by remember { mutableStateOf(false) }
    var showEndInningsConfirm by remember { mutableStateOf(false) }
    var showMotmDialog by remember { mutableStateOf(false) }

    val currentHighlight = remember(
        activeSummary.lastBall,
        activeBallsCount,
        activeSummary.isHattrickCompleted,
        activeSummary.lastBallOutBatterRuns,
        activeSummary.lastBallOutBatterBalls
    ) {
        activeSummary.lastBall?.let {
            BroadcastHighlightsHelper.buildHighlight(
                ball = it,
                ballIndex = activeBallsCount,
                isHattrickCompleted = activeSummary.isHattrickCompleted,
                outBatterRuns = activeSummary.lastBallOutBatterRuns,
                outBatterBalls = activeSummary.lastBallOutBatterBalls
            )
        }
    }
    var lastCelebratedCount by remember(record.matchId, isInn2) { mutableIntStateOf(activeBallsCount) }
    var flashHighlight by remember { mutableStateOf<BallBroadcastHighlight?>(null) }
    LaunchedEffect(activeBallsCount, isInn2) {
        if (activeBallsCount > lastCelebratedCount && currentHighlight != null) {
            flashHighlight = currentHighlight
            lastCelebratedCount = activeBallsCount
            delay(if (currentHighlight.isDuck) 5000L else 4200L)
            flashHighlight = null
        } else {
            lastCelebratedCount = activeBallsCount
        }
    }

    val batSquad = remember(activeSummary.battingTeam, allTeams) {
        CricketScorerEngine.getSquadForTeam(activeSummary.battingTeam, allTeams)
    }
    val bowlSquad = remember(activeSummary.bowlingTeam, allTeams) {
        CricketScorerEngine.getSquadForTeam(activeSummary.bowlingTeam, allTeams)
    }

    val outBattersSet = activeSummary.batOrder.filter { it.isOut }.map { it.name }.toSet()
    val availableBatters = batSquad.filter {
        it !in outBattersSet && it != activeSummary.currentStriker && it != activeSummary.currentNonStriker
    }

    val bowlerLegalBallsMap = activeSummary.bowlOrder.associate { it.name to it.legalBalls }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Scoreboard Header Card
        Card(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
            border = BorderStroke(1.5.dp, ext.gold.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            listOf(ext.borderPurple.copy(alpha = 0.55f), ext.cardElevated)
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TeamLogoImage(teamName = activeSummary.battingTeam, size = 34.dp, isCircle = true)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = shortTeamName(activeSummary.battingTeam),
                                style = MaterialTheme.typography.titleLarge,
                                color = ext.inkNavy
                            )
                            Text(
                                text = if (isInn2 && s2 != null) "2nd Innings" else "1st Innings",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.lavender
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${activeSummary.totalRuns}/${activeSummary.wickets}",
                            style = MaterialTheme.typography.displayLarge,
                            color = ext.gold
                        )
                        Text(
                            text = "(${activeSummary.oversDisplay}/${record.maxOvers} Ov) · CRR ${CricketScorerEngine.formatDecimal(activeSummary.crr)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender
                        )
                    }
                }

                if (isInn2 && s2 != null) {
                    val target = s1.totalRuns + 1
                    val need = (target - s2.totalRuns).coerceAtLeast(0)
                    val ballsLeft = (record.maxOvers * 6 - s2.legalBalls).coerceAtLeast(0)
                    val rrr = if (ballsLeft > 0) (need * 6.0) / ballsLeft else 0.0
                    Surface(
                        color = ext.cardInner,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (record.phase == MatchPhase.COMPLETED) {
                                "🏆 ${record.resultSummary}"
                            } else {
                                "Target $target · Need $need runs in $ballsLeft balls · RRR ${CricketScorerEngine.formatDecimal(rrr)}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (record.phase == MatchPhase.COMPLETED) ext.okMint else ext.gold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text(
                        text = "${shortTeamName(record.tossWinner)} won toss & chose to ${record.tossDecision.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender
                    )
                }

                if (record.phase != MatchPhase.COMPLETED && record.phase != MatchPhase.INNINGS_BREAK) {
                    val livePi = activeSummary.currentPressureIndex
                    val piLabel = CricketScorerEngine.pressureLabel(livePi)
                    val piColor = when (piLabel) {
                        "CRITICAL" -> ext.badRed
                        "HIGH" -> ext.gold
                        "MEDIUM" -> Color(0xFF26C6DA)
                        else -> ext.okMint
                    }
                    Surface(
                        color = piColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, piColor.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("live_pressure_index_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "PRESSURE INDEX",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ext.lavender
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(ext.cardInner)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((livePi / 10.0).toFloat().coerceIn(0.08f, 1f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(piColor)
                                )
                            }
                            Text(
                                text = "${CricketScorerEngine.formatPressure(livePi)} · $piLabel",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = piColor
                            )
                        }
                    }
                }

                if (showPowerplayUi && record.phase != MatchPhase.COMPLETED && record.phase != MatchPhase.INNINGS_BREAK) {
                    val ppText = when {
                        activeSummary.isBattingPowerplay -> "⚡ BATTING POWERPLAY · OVER ${activeSummary.currentOverNumber}"
                        activeSummary.isBowlingPowerplay -> if (allowNetOut) {
                            "🔥 BOWLING POWERPLAY · OVER ${activeSummary.currentOverNumber} · TOP NET = OUT"
                        } else {
                            "🔥 BOWLING POWERPLAY · OVER ${activeSummary.currentOverNumber}"
                        }
                        activeSummary.bowlingPowerplayOver != null -> "Powerplay: Bowl PP Over ${activeSummary.bowlingPowerplayOver}"
                        showBowlingPpPicker -> "Powerplay: Bowling PP abhi select nahi hua"
                        else -> "Powerplay: First ${rules?.battingPpOvers ?: 1} Over Batting PP"
                    }
                    val ppColor = when {
                        activeSummary.isBowlingPowerplay -> ext.badRed
                        activeSummary.isBattingPowerplay -> ext.gold
                        else -> ext.okMint
                    }
                    Surface(
                        color = ppColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ppColor.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("active_powerplay_banner")
                    ) {
                        Text(
                            text = ppText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ppColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Hattrick Ball / Hat-trick Completed Alert Banner
        if (activeSummary.isHattrickCompleted || activeSummary.isHattrickBall) {
            val isDoneHat = activeSummary.isHattrickCompleted
            val hatBowler = CricketScorerEngine.displayPlayerName(activeSummary.hattrickBowler)
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDoneHat) ext.gold.copy(alpha = 0.2f) else ext.badDeep.copy(alpha = 0.35f)
                ),
                border = BorderStroke(1.5.dp, if (isDoneHat) ext.gold else ext.badRed)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDoneHat) "HAT-TRICK COMPLETED!" else "⚡ HAT-TRICK BALL! ⚡",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDoneHat) ext.gold else ext.badRed
                        )
                        Text(
                            text = if (isDoneHat) {
                                "$hatBowler ne lagatar 3 wickets liye! Zabardast!"
                            } else {
                                "$hatBowler 2 lagatar wickets par hain — agla ball HAT-TRICK ball hai!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.inkNavy
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDoneHat) ext.gold else ext.badRed
                    ) {
                        Text(
                            text = if (isDoneHat) "HAT-TRICK!" else "2 IN 2!",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDoneHat) Color.Black else Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Persistent Last Ball Broadcast Strip (tap to reopen popup)
        if (currentHighlight != null) {
            BroadcastActionCard(
                highlight = currentHighlight,
                photoId = resolvePhotoKey(currentHighlight.playerFullName, playerPhotosByKey),
                isHeroFlash = false,
                onClick = { flashHighlight = currentHighlight },
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            )
        }

        // Phase banners: Completed or Innings Break
        if (record.phase == MatchPhase.COMPLETED) {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.5.dp, ext.okMint)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "🏆 MATCH COMPLETED",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.okMint
                    )
                    Text(
                        text = record.resultSummary,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ext.inkNavy,
                        textAlign = TextAlign.Center
                    )
                    val autoHeroName = remember(record) {
                        CricketScorerEngine.computeMatchHeroes(record).playerOfTheMatch?.playerName.orEmpty()
                    }
                    val displayMotm = record.manOfTheMatch.ifBlank { autoHeroName }
                    if (displayMotm.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerAvatarCircle(
                                name = displayMotm,
                                photoId = resolvePhotoKey(displayMotm, playerPhotosByKey),
                                size = 28.dp,
                                borderColor = ext.gold
                            )
                            Text(
                                text = "⭐ Player of the Match: $displayMotm${if (record.manOfTheMatch.isBlank()) " (Auto)" else ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.gold
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoldPrimaryButton(
                            text = "Share Scorecard",
                            onClick = {
                                val text = CricketScorerEngine.buildShareableScorecard(record)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Match Scorecard"))
                            }
                        )
                        if (isAdmin || (canEdit && record.manOfTheMatch.isBlank())) {
                            GoldOutlinedButton(
                                text = if (record.manOfTheMatch.isBlank()) "Pick MOTM" else "Change MOTM",
                                onClick = { showMotmDialog = true }
                            )
                        }
                        if (isAdmin) {
                            GoldOutlinedButton(
                                text = "↩ Undo Last Ball",
                                onClick = onUndoBall
                            )
                        }
                    }
                }
            }
            MatchHeroesEmbeddedSection(
                record = record,
                playerPhotosByKey = playerPhotosByKey,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            )
        } else if (record.phase == MatchPhase.INNINGS_BREAK) {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.5.dp, ext.gold)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "1st Innings Complete!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ext.gold
                    )
                    Text(
                        text = "${shortTeamName(s1.battingTeam)}: ${s1.totalRuns}/${s1.wickets} (${s1.oversDisplay} Ov)",
                        style = MaterialTheme.typography.titleLarge,
                        color = ext.inkNavy
                    )
                    Text(
                        text = "${shortTeamName(s1.bowlingTeam)} ko jeetne ke liye ${s1.totalRuns + 1} runs chahiye (${record.maxOvers} overs).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.lavender,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (canEdit) {
                            GoldPrimaryButton(
                                text = "Start 2nd Innings",
                                onClick = { showSecondInningsDialog = true },
                                modifier = Modifier.testTag("start_second_innings_button")
                            )
                            GoldOutlinedButton(
                                text = "↩ Undo",
                                onClick = onUndoBall
                            )
                        } else {
                            Text(
                                text = "Scorer (${record.scorerName.ifBlank { "Official" }}) jald hi 2nd innings shuru karenge...",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.gold
                            )
                        }
                    }
                }
            }
        } else {
            // Active Batters Card
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("BATTERS", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                        if (canEdit) {
                            TextButton(onClick = onSwapStrike) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Swap strike",
                                    tint = ext.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Swap Strike", color = ext.gold, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    val strikerLine = activeSummary.batOrder.find { it.name == activeSummary.currentStriker }
                    val nonStrikerLine = activeSummary.batOrder.find { it.name == activeSummary.currentNonStriker }

                    BatterLiveRow(
                        name = activeSummary.currentStriker,
                        photoId = resolvePhotoKey(activeSummary.currentStriker, playerPhotosByKey),
                        isStriker = true,
                        runs = strikerLine?.runs ?: 0,
                        balls = strikerLine?.balls ?: 0,
                        fours = strikerLine?.fours ?: 0,
                        sixes = strikerLine?.sixes ?: 0
                    )
                    HorizontalDivider(
                        color = ext.borderPurple.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    BatterLiveRow(
                        name = activeSummary.currentNonStriker,
                        photoId = resolvePhotoKey(activeSummary.currentNonStriker, playerPhotosByKey),
                        isStriker = false,
                        runs = nonStrikerLine?.runs ?: 0,
                        balls = nonStrikerLine?.balls ?: 0,
                        fours = nonStrikerLine?.fours ?: 0,
                        sixes = nonStrikerLine?.sixes ?: 0
                    )
                }
            }

            // Active Bowler & This Over Card
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val bowlerLine = activeSummary.bowlOrder.find { it.name == activeSummary.currentBowler }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerAvatarCircle(
                                name = activeSummary.currentBowler,
                                photoId = resolvePhotoKey(activeSummary.currentBowler, playerPhotosByKey),
                                size = 32.dp,
                                borderColor = ext.okMint
                            )
                            Column {
                                Text("BOWLER (Max 1 Over)", style = MaterialTheme.typography.labelSmall, color = ext.lavender)
                                Text(
                                    text = activeSummary.currentBowler,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.inkNavy
                                )
                            }
                        }
                        if (bowlerLine != null) {
                            Text(
                                text = "${bowlerLine.oversDisplay}-${bowlerLine.maidens}-${bowlerLine.runsConceded}-${bowlerLine.wickets}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.gold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (canEdit) {
                            OutlinedButton(
                                onClick = { showBowlerDialog = true },
                                border = BorderStroke(1.dp, ext.gold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.gold)
                            ) {
                                Text("Change", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("This Over:", style = MaterialTheme.typography.labelMedium, color = ext.lavender)
                        if (activeSummary.currentOverChips.isEmpty()) {
                            Text("—", style = MaterialTheme.typography.labelMedium, color = ext.lavender)
                        } else {
                            activeSummary.currentOverChips.forEach { chip -> BallChipBadge(chip) }
                        }
                    }

                    if (showBowlingPpPicker && record.maxOvers >= 2 && canEdit && !activeSummary.isComplete) {
                        val completedOversCount = activeSummary.legalBalls / 6
                        val selectedBowlPp = activeSummary.bowlingPowerplayOver
                        val isSelectedBowlPpStarted = selectedBowlPp != null && (
                            selectedBowlPp <= completedOversCount ||
                                (selectedBowlPp == activeSummary.currentOverNumber && activeSummary.currentOverChips.isNotEmpty())
                            )
                        HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.45f))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isSelectedBowlPpStarted) {
                                    "Bowling Powerplay: Over $selectedBowlPp (Locked)"
                                } else {
                                    "Bowling Powerplay Over chuno (Top Net = OUT):"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (activeSummary.isBowlingPowerplay) ext.badRed else ext.gold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (2..record.maxOvers).forEach { ovNum ->
                                    val isChosen = selectedBowlPp == ovNum
                                    val isPast = ovNum <= completedOversCount
                                    val enabledChip = !isPast && !isSelectedBowlPpStarted
                                    FilterChip(
                                        selected = isChosen,
                                        enabled = enabledChip || isChosen,
                                        onClick = {
                                            if (enabledChip) {
                                                onSetBowlingPowerplayOver(if (isChosen) null else ovNum)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = if (isChosen) "Ov $ovNum ★" else "Ov $ovNum",
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ext.badRed,
                                            selectedLabelColor = Color.White,
                                            containerColor = ext.cardInner,
                                            labelColor = if (isPast) ext.inkLight else ext.inkNavy
                                        ),
                                        border = srplYellowChipBorder(isChosen),
                                        modifier = Modifier.testTag("bowling_pp_over_$ovNum")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!canEdit) {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.okMint.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "● LIVE VIEWER MODE",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.okMint
                        )
                        Text(
                            text = "Live scoring Tournament Admin ke phone se chal rahi hai. Score har ball par yahan auto-update hoga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.lavender,
                            textAlign = TextAlign.Center
                        )
                        if (isAdmin) {
                            GoldOutlinedButton(
                                text = "Take Over Scoring (Admin)",
                                onClick = onTakeOverScoring
                            )
                        }
                    }
                }
            } else if (activeSummary.needsNewBowler) {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(2.dp, ext.gold)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Over Complete! Naya Bowler Chuno",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.gold
                        )
                        Text(
                            text = "SRPL Rule: Ek bowler maximum 1 over (6 balls) dal sakta hai.",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GoldPrimaryButton(
                                text = "Select Next Bowler",
                                onClick = { showBowlerDialog = true },
                                modifier = Modifier.testTag("select_next_bowler_button")
                            )
                            GoldOutlinedButton(
                                text = "↩ Undo Ball",
                                onClick = onUndoBall
                            )
                        }
                    }
                }
            } else {
                // CricHeroes-style Ball Scoring Keypad
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.borderPurple)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScorePadButton("0", Modifier.weight(1f)) {
                                onRecordBall(0, ExtraType.NONE, 0, false, null, null, "", null, "", false)
                            }
                            ScorePadButton("1", Modifier.weight(1f)) {
                                onRecordBall(1, ExtraType.NONE, 0, false, null, null, "", null, "", false)
                            }
                            ScorePadButton("2", Modifier.weight(1f)) {
                                onRecordBall(2, ExtraType.NONE, 0, false, null, null, "", null, "", false)
                            }
                            ScorePadButton("3", Modifier.weight(1f)) {
                                onRecordBall(3, ExtraType.NONE, 0, false, null, null, "", null, "", false)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScorePadButton("4", Modifier.weight(1f), highlightGold = true) {
                                onRecordBall(4, ExtraType.NONE, 0, false, null, null, "", null, "", false)
                            }
                            ScorePadButton("6", Modifier.weight(1f), highlightGold = true) {
                                onRecordBall(6, ExtraType.NONE, 0, false, null, null, "", null, "", false)
                            }
                            ScorePadButton("WD", Modifier.weight(1f), isExtra = true) {
                                showExtraDialog = ExtraType.WIDE
                            }
                            ScorePadButton("NB", Modifier.weight(1f), isExtra = true) {
                                showExtraDialog = ExtraType.NO_BALL
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScorePadButton("BYE", Modifier.weight(1f), isExtra = true) {
                                showExtraDialog = ExtraType.BYE
                            }
                            ScorePadButton("LB", Modifier.weight(1f), isExtra = true) {
                                showExtraDialog = ExtraType.LEG_BYE
                            }
                            Button(
                                onClick = { showWicketDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.badDeep,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("score_wicket_button")
                            ) {
                                Text("OUT", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            }
                            OutlinedButton(
                                onClick = onUndoBall,
                                enabled = activeSummary.overSummaries.isNotEmpty() ||
                                    (isInn2 && record.innings2?.balls?.isEmpty() == true),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, ext.gold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.gold),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("score_undo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo last ball",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("UNDO", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showEndInningsConfirm = true }) {
                                Text(
                                    text = if (isInn2) "Declare / End Match" else "End 1st Innings",
                                    color = ext.lavender,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // TRUE Centered Popup Overlay for 6, 4, 1/2/3, Wicket, Duck/Golden Duck & Hat-trick
    flashHighlight?.let { hl ->
        LiveEventPopupDialog(
            highlight = hl,
            photoId = resolvePhotoKey(hl.playerFullName, playerPhotosByKey),
            onDismiss = { flashHighlight = null }
        )
    }

    // Bowler Picker Dialog (enforcing SRPL Max 1 Over per bowler)
    if (showBowlerDialog) {
        AlertDialog(
            onDismissRequest = { showBowlerDialog = false },
            title = { Text("Select Bowler (Max 1 Over)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    bowlSquad.forEach { bowler ->
                        val ballsBowled = bowlerLegalBallsMap[bowler] ?: 0
                        val maxedOut = ballsBowled >= 6
                        Surface(
                            onClick = {
                                onSelectNewBowler(bowler)
                                showBowlerDialog = false
                            },
                            enabled = !maxedOut,
                            shape = RoundedCornerShape(10.dp),
                            color = if (maxedOut) ext.cardInner.copy(alpha = 0.4f) else ext.cardInner,
                            border = BorderStroke(
                                1.dp,
                                if (bowler == activeSummary.currentBowler) ext.gold else ext.borderPurple
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bowler,
                                    color = if (maxedOut) ext.inkLight else ext.inkNavy,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (maxedOut) "1.0 ov (Max)" else "${ballsBowled / 6}.${ballsBowled % 6} ov",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (maxedOut) ext.badRed else ext.gold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBowlerDialog = false }) { Text("Close") }
            }
        )
    }

    // Extra Runs Dialog (WD, NB, BYE, LB)
    showExtraDialog?.let { extraType ->
        var runsSelected by remember { mutableIntStateOf(0) }
        var isOffBat by remember { mutableStateOf(extraType == ExtraType.NO_BALL) }
        AlertDialog(
            onDismissRequest = { showExtraDialog = null },
            title = {
                Text(
                    when (extraType) {
                        ExtraType.WIDE -> "Wide Ball (+1 extra · Ball count nahi)"
                        ExtraType.NO_BALL -> "No Ball (+1 extra · Ball count hogi)"
                        ExtraType.BYE -> "Bye Runs"
                        ExtraType.LEG_BYE -> "Leg Bye Runs"
                        ExtraType.NONE -> ""
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when (extraType) {
                            ExtraType.NO_BALL -> "No Ball par bat se kitne run liye? (Dot bhi select kar sakte ho)"
                            ExtraType.WIDE -> "Wide +1 ke alawa bhaag ke kitne extra runs bane? (Batsman ball count nahi hogi)"
                            else -> "Kitne runs bane?"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val choices = if (extraType == ExtraType.BYE || extraType == ExtraType.LEG_BYE) {
                        listOf(1, 2, 3, 4)
                    } else {
                        listOf(0, 1, 2, 3, 4, 6)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        choices.forEach { r ->
                            val isSelected = runsSelected == r
                            val chipLabel = when {
                                extraType == ExtraType.NO_BALL && r == 0 -> "0 (Dot)"
                                extraType == ExtraType.NO_BALL -> "$r Bat"
                                else -> "+$r"
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { runsSelected = r },
                                label = {
                                    Text(
                                        text = chipLabel,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                    )
                                },
                                colors = srplYellowChipColors(),
                                border = srplYellowChipBorder(isSelected),
                                modifier = Modifier.testTag("extra_run_chip_$r")
                            )
                        }
                    }
                    if (extraType == ExtraType.NO_BALL && runsSelected > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isOffBat, onCheckedChange = { isOffBat = it })
                            Text("Bat se runs bane (sirf bat wale runs striker ko)")
                        }
                    }
                    if (extraType == ExtraType.NO_BALL) {
                        val batCredit = if (isOffBat) runsSelected else 0
                        val teamTotal = 1 + runsSelected
                        Surface(
                            color = ext.cardInner,
                            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Team & Bowler: $teamTotal ($runsSelected + 1 NB)\n" +
                                    "Batsman ko milenge: $batCredit run${if (batCredit == 1) "" else "s"} · 1 ball count hogi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ext.gold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (extraType) {
                            ExtraType.WIDE -> onRecordBall(0, ExtraType.WIDE, 1 + runsSelected, false, null, null, "", null, "", false)
                            ExtraType.NO_BALL -> {
                                val batRuns = if (isOffBat) runsSelected else 0
                                val extra = if (isOffBat) 1 else 1 + runsSelected
                                onRecordBall(batRuns, ExtraType.NO_BALL, extra, false, null, null, "", null, "", false)
                            }
                            ExtraType.BYE -> onRecordBall(0, ExtraType.BYE, runsSelected.coerceAtLeast(1), false, null, null, "", null, "", false)
                            ExtraType.LEG_BYE -> onRecordBall(0, ExtraType.LEG_BYE, runsSelected.coerceAtLeast(1), false, null, null, "", null, "", false)
                            ExtraType.NONE -> Unit
                        }
                        showExtraDialog = null
                    },
                    modifier = Modifier.testTag("save_extra_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showExtraDialog = null }) { Text("Cancel") }
            }
        )
    }

    // Wicket Dialog (Normal / Wide / No Ball + Direct Hit / Throw + Stump + Running Runs on any wicket)
    if (showWicketDialog) {
        var deliveryExtra by remember { mutableStateOf(ExtraType.NONE) } // NONE, WIDE, NO_BALL
        var dismissalType by remember { mutableStateOf(DismissalType.BOWLED) }
        var outBatter by remember { mutableStateOf(activeSummary.currentStriker) }
        var fielder by remember { mutableStateOf(bowlSquad.firstOrNull().orEmpty()) }
        var fielder2 by remember {
            mutableStateOf(
                bowlSquad.firstOrNull { it != bowlSquad.firstOrNull() }
                    ?: bowlSquad.firstOrNull().orEmpty()
            )
        }
        var isDirectHit by remember { mutableStateOf(false) }
        var nextBatter by remember { mutableStateOf(availableBatters.firstOrNull()) }
        var completedRuns by remember { mutableIntStateOf(0) }

        val allowedTypes = when (deliveryExtra) {
            ExtraType.WIDE -> listOf(DismissalType.STUMPED, DismissalType.RUN_OUT)
            ExtraType.NO_BALL -> listOf(DismissalType.RUN_OUT)
            else -> if (activeSummary.isBowlingPowerplay && allowNetOut) {
                listOf(DismissalType.NET_OUT) + DismissalType.entries.filter { it != DismissalType.NET_OUT }
            } else {
                DismissalType.entries.filter { it != DismissalType.NET_OUT }
            }
        }
        val effectiveDismissalType = if (dismissalType in allowedTypes) {
            dismissalType
        } else {
            allowedTypes.first()
        }
        val effectiveOutBatter = if (effectiveDismissalType == DismissalType.RUN_OUT) {
            outBatter
        } else {
            activeSummary.currentStriker
        }

        AlertDialog(
            onDismissRequest = { showWicketDialog = false },
            title = { Text("Wicket Details") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Ball Type", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = deliveryExtra == ExtraType.NONE,
                            onClick = { deliveryExtra = ExtraType.NONE },
                            label = { Text("Normal Ball", fontWeight = FontWeight.Bold) },
                            colors = srplYellowChipColors(),
                            border = srplYellowChipBorder(deliveryExtra == ExtraType.NONE),
                            modifier = Modifier.testTag("wicket_delivery_normal")
                        )
                        FilterChip(
                            selected = deliveryExtra == ExtraType.WIDE,
                            onClick = { deliveryExtra = ExtraType.WIDE },
                            label = { Text("Wide (St / RO)", fontWeight = FontWeight.Bold) },
                            colors = srplYellowChipColors(),
                            border = srplYellowChipBorder(deliveryExtra == ExtraType.WIDE),
                            modifier = Modifier.testTag("wicket_delivery_wide")
                        )
                        FilterChip(
                            selected = deliveryExtra == ExtraType.NO_BALL,
                            onClick = { deliveryExtra = ExtraType.NO_BALL },
                            label = { Text("No Ball (RO Only)", fontWeight = FontWeight.Bold) },
                            colors = srplYellowChipColors(),
                            border = srplYellowChipBorder(deliveryExtra == ExtraType.NO_BALL),
                            modifier = Modifier.testTag("wicket_delivery_nb")
                        )
                    }
                    if (deliveryExtra == ExtraType.WIDE || deliveryExtra == ExtraType.NO_BALL) {
                        Text(
                            text = if (deliveryExtra == ExtraType.WIDE) {
                                "Wide Ball par sirf Stumped aur Run Out hoga (Batsman ball count nahi hogi)."
                            } else {
                                "No Ball par Stumping nahi, sirf Run Out hoga (Batsman ball count hogi, over ball nahi)."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.gold
                        )
                    } else if (activeSummary.isBowlingPowerplay) {
                        Text(
                            text = "🔥 Bowling Powerplay ON: Upar net par laga to 'Net Out (Top Net)' chuno — bowler ko full Wicket ke barabar Pressure-Weighted Impact Score (MVP 2.0) milega!",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ext.badRed
                        )
                    }

                    Text("Dismissal Type", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allowedTypes.forEach { type ->
                            val isSelected = effectiveDismissalType == type
                            FilterChip(
                                selected = isSelected,
                                onClick = { dismissalType = type },
                                label = { Text(type.label, fontWeight = FontWeight.Bold) },
                                colors = srplYellowChipColors(),
                                border = srplYellowChipBorder(isSelected)
                            )
                        }
                    }

                    Text("Runs bhaag ke liye (completed runs)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 2, 3).forEach { r ->
                            val isSelected = completedRuns == r
                            FilterChip(
                                selected = isSelected,
                                onClick = { completedRuns = r },
                                label = { Text("$r", fontWeight = FontWeight.ExtraBold) },
                                colors = srplYellowChipColors(),
                                border = srplYellowChipBorder(isSelected)
                            )
                        }
                    }

                    if (effectiveDismissalType == DismissalType.RUN_OUT) {
                        Text("Kaun out hua?", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(activeSummary.currentStriker, activeSummary.currentNonStriker).forEach { b ->
                                val isSelected = outBatter == b
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { outBatter = b },
                                    label = { Text(b, fontWeight = FontWeight.Bold) },
                                    colors = srplYellowChipColors(),
                                    border = srplYellowChipBorder(isSelected)
                                )
                            }
                        }
                        Text("Run Out Mode", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !isDirectHit,
                                onClick = { isDirectHit = false },
                                label = { Text("Throw + Stump", fontWeight = FontWeight.Bold) },
                                colors = srplYellowChipColors(),
                                border = srplYellowChipBorder(!isDirectHit),
                                modifier = Modifier.testTag("runout_relay_chip")
                            )
                            FilterChip(
                                selected = isDirectHit,
                                onClick = { isDirectHit = true },
                                label = { Text("Direct Hit", fontWeight = FontWeight.Bold) },
                                colors = srplYellowChipColors(),
                                border = srplYellowChipBorder(isDirectHit),
                                modifier = Modifier.testTag("runout_direct_hit_chip")
                            )
                        }
                        if (isDirectHit) {
                            PlayerDropdown(
                                label = "Direct Hit kisne maara?",
                                selected = fielder,
                                options = bowlSquad,
                                onSelect = { fielder = it }
                            )
                        } else {
                            PlayerDropdown(
                                label = "Throw kisne kiya?",
                                selected = fielder,
                                options = bowlSquad,
                                onSelect = { fielder = it }
                            )
                            PlayerDropdown(
                                label = "Stump par kisne lagaya?",
                                selected = fielder2,
                                options = bowlSquad,
                                onSelect = { fielder2 = it }
                            )
                        }
                    } else if (effectiveDismissalType == DismissalType.CAUGHT ||
                        effectiveDismissalType == DismissalType.STUMPED
                    ) {
                        PlayerDropdown(
                            label = if (effectiveDismissalType == DismissalType.CAUGHT) "Catcher (Fielder)" else "Wicketkeeper",
                            selected = fielder,
                            options = bowlSquad,
                            onSelect = { fielder = it }
                        )
                    }

                    if (availableBatters.isNotEmpty() && activeSummary.wickets < 9) {
                        PlayerDropdown(
                            label = "Next Batter",
                            selected = nextBatter ?: availableBatters.first(),
                            options = availableBatters,
                            onSelect = { nextBatter = it }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val finalBatRuns = if (deliveryExtra == ExtraType.WIDE) 0 else completedRuns
                    val finalExtraRuns = when (deliveryExtra) {
                        ExtraType.WIDE -> 1 + completedRuns
                        ExtraType.NO_BALL -> 1
                        else -> 0
                    }
                    val f1 = when (effectiveDismissalType) {
                        DismissalType.CAUGHT, DismissalType.STUMPED, DismissalType.RUN_OUT -> fielder
                        else -> ""
                    }
                    val f2 = if (effectiveDismissalType == DismissalType.RUN_OUT && !isDirectHit) fielder2 else ""
                    val directFlag = effectiveDismissalType == DismissalType.RUN_OUT && isDirectHit
                    onRecordBall(
                        finalBatRuns,
                        deliveryExtra,
                        finalExtraRuns,
                        true,
                        effectiveDismissalType,
                        effectiveOutBatter,
                        f1,
                        nextBatter,
                        f2,
                        directFlag
                    )
                    showWicketDialog = false
                }) { Text("Confirm OUT") }
            },
            dismissButton = {
                TextButton(onClick = { showWicketDialog = false }) { Text("Cancel") }
            }
        )
    }

    // 2nd Innings Openers Dialog
    if (showSecondInningsDialog) {
        val inn2BatSquad = remember(s1.bowlingTeam, allTeams) {
            CricketScorerEngine.getSquadForTeam(s1.bowlingTeam, allTeams)
        }
        val inn2BowlSquad = remember(s1.battingTeam, allTeams) {
            CricketScorerEngine.getSquadForTeam(s1.battingTeam, allTeams)
        }
        var striker by remember { mutableStateOf(inn2BatSquad.getOrElse(0) { "Batter 1" }) }
        var nonStriker by remember { mutableStateOf(inn2BatSquad.getOrElse(1) { "Batter 2" }) }
        var bowler by remember { mutableStateOf(inn2BowlSquad.getOrElse(0) { "Bowler 1" }) }

        AlertDialog(
            onDismissRequest = { showSecondInningsDialog = false },
            title = { Text("2nd Innings · ${shortTeamName(s1.bowlingTeam)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayerDropdown(
                        label = "Striker *",
                        selected = striker,
                        options = inn2BatSquad.filter { it != nonStriker },
                        onSelect = { striker = it }
                    )
                    PlayerDropdown(
                        label = "Non-Striker",
                        selected = nonStriker,
                        options = inn2BatSquad.filter { it != striker },
                        onSelect = { nonStriker = it }
                    )
                    PlayerDropdown(
                        label = "Opening Bowler (${shortTeamName(s1.battingTeam)})",
                        selected = bowler,
                        options = inn2BowlSquad,
                        onSelect = { bowler = it }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onStartSecondInnings(striker, nonStriker, bowler)
                        showSecondInningsDialog = false
                    }
                ) { Text("Start 2nd Innings") }
            },
            dismissButton = {
                TextButton(onClick = { showSecondInningsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEndInningsConfirm) {
        AlertDialog(
            onDismissRequest = { showEndInningsConfirm = false },
            title = { Text(if (isInn2) "Match Finish Karein?" else "1st Innings Khatam Karein?") },
            text = { Text("Current innings yahin complete mark ho jayegi.") },
            confirmButton = {
                TextButton(onClick = {
                    onEndInningsEarly()
                    showEndInningsConfirm = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showEndInningsConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showMotmDialog) {
        val candidates = (s1.batOrder.map { it.name } + s1.bowlOrder.map { it.name } +
            (s2?.batOrder?.map { it.name } ?: emptyList()) +
            (s2?.bowlOrder?.map { it.name } ?: emptyList())).distinct()
        var chosen by remember { mutableStateOf(record.manOfTheMatch.ifBlank { candidates.firstOrNull().orEmpty() }) }
        AlertDialog(
            onDismissRequest = { showMotmDialog = false },
            title = { Text("Man of the Match") },
            text = {
                if (candidates.isNotEmpty()) {
                    PlayerDropdown(
                        label = "Select Player",
                        selected = chosen,
                        options = candidates,
                        onSelect = { chosen = it }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (chosen.isNotBlank()) onSetManOfTheMatch(chosen)
                    showMotmDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showMotmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun srplYellowChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = LocalSrplColors.current.gold,
    selectedLabelColor = Color(0xFF1A063B),
    containerColor = LocalSrplColors.current.cardInner,
    labelColor = LocalSrplColors.current.inkNavy
)

@Composable
private fun srplYellowChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = LocalSrplColors.current.borderPurple,
    selectedBorderColor = LocalSrplColors.current.gold,
    borderWidth = 1.dp,
    selectedBorderWidth = 2.dp
)

@Composable
private fun BatterLiveRow(
    name: String,
    photoId: String,
    isStriker: Boolean,
    runs: Int,
    balls: Int,
    fours: Int,
    sixes: Int
) {
    val ext = LocalSrplColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerAvatarCircle(
                name = name,
                photoId = photoId,
                size = 30.dp,
                borderColor = if (isStriker) ext.gold else ext.borderPurple
            )
            Text(
                text = if (isStriker) "$name *" else name,
                style = MaterialTheme.typography.titleMedium,
                color = if (isStriker) ext.gold else ext.inkNavy,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$runs ($balls)  •  ${fours}×4  ${sixes}×6",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = ext.inkNavy
        )
    }
}

@Composable
private fun ScorePadButton(
    label: String,
    modifier: Modifier = Modifier,
    highlightGold: Boolean = false,
    isExtra: Boolean = false,
    onClick: () -> Unit
) {
    val ext = LocalSrplColors.current
    val bg = when {
        highlightGold -> ext.gold
        isExtra -> ext.borderPurple
        else -> ext.cardInner
    }
    val fg = if (highlightGold) MaterialTheme.colorScheme.onPrimary else ext.inkNavy

    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
        border = if (!highlightGold) BorderStroke(1.dp, ext.borderPurple) else null,
        modifier = modifier
            .height(54.dp)
            .testTag("score_btn_$label")
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp
        )
    }
}

@Composable
private fun LiveEventPopupDialog(
    highlight: BallBroadcastHighlight,
    photoId: String,
    onDismiss: () -> Unit
) {
    val ext = LocalSrplColors.current
    val accent = when (highlight.tone) {
        BroadcastTone.SIX, BroadcastTone.HATTRICK -> ext.gold
        BroadcastTone.FOUR, BroadcastTone.RUN -> ext.okMint
        BroadcastTone.WICKET, BroadcastTone.DUCK -> ext.badRed
        BroadcastTone.EXTRA, BroadcastTone.DOT -> ext.lavender
    }
    val gradientColors = when (highlight.tone) {
        BroadcastTone.SIX, BroadcastTone.HATTRICK -> listOf(Color(0xFF431687), Color(0xFF190638))
        BroadcastTone.FOUR, BroadcastTone.RUN -> listOf(Color(0xFF0E3E33), Color(0xFF12062B))
        BroadcastTone.WICKET, BroadcastTone.DUCK -> listOf(Color(0xFF4A0D25), Color(0xFF160420))
        else -> listOf(ext.cardElevated, ext.bgDeep)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(onClick = onDismiss)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(2.5.dp, accent),
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .testTag("live_event_popup_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(gradientColors))
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close popup",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = accent
                        ) {
                            Text(
                                text = highlight.shotTag,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = if (highlight.tone == BroadcastTone.WICKET || highlight.tone == BroadcastTone.DUCK) Color.White else Color(0xFF1A063B),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        if (highlight.isDuck) {
                            Image(
                                painter = painterResource(id = R.drawable.img_crying_duck),
                                contentDescription = "Crying duck walking off with bat",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        } else {
                            PlayerAvatarCircle(
                                name = highlight.playerFullName,
                                photoId = photoId,
                                size = 84.dp,
                                borderColor = accent
                            )
                        }

                        Text(
                            text = highlight.badgeTitle,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black,
                            color = accent,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = highlight.quote,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (highlight.isDuck) {
                                PlayerAvatarCircle(
                                    name = highlight.playerFullName,
                                    photoId = photoId,
                                    size = 28.dp,
                                    borderColor = ext.badRed
                                )
                            }
                            Text(
                                text = "${highlight.playerFullName} · ${highlight.subText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.lavender,
                                textAlign = TextAlign.Center
                            )
                        }

                        Text(
                            text = "Tap anywhere to close",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BroadcastActionCard(
    highlight: BallBroadcastHighlight,
    photoId: String,
    isHeroFlash: Boolean,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val accent = when (highlight.tone) {
        BroadcastTone.SIX, BroadcastTone.HATTRICK -> ext.gold
        BroadcastTone.FOUR, BroadcastTone.RUN -> ext.okMint
        BroadcastTone.WICKET, BroadcastTone.DUCK -> ext.badRed
        BroadcastTone.EXTRA, BroadcastTone.DOT -> ext.lavender
    }
    val container = when {
        highlight.tone == BroadcastTone.SIX || highlight.tone == BroadcastTone.HATTRICK ->
            ext.gold.copy(alpha = if (isHeroFlash) 0.24f else 0.12f)
        highlight.tone == BroadcastTone.WICKET || highlight.tone == BroadcastTone.DUCK ->
            ext.badDeep.copy(alpha = if (isHeroFlash) 0.38f else 0.20f)
        highlight.tone == BroadcastTone.FOUR ->
            ext.okMint.copy(alpha = if (isHeroFlash) 0.18f else 0.10f)
        else -> ext.cardInner
    }

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(if (isHeroFlash) 2.dp else 1.dp, accent.copy(alpha = if (isHeroFlash) 0.95f else 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (highlight.isDuck) {
                Image(
                    painter = painterResource(id = R.drawable.img_crying_duck),
                    contentDescription = "Crying duck",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                PlayerAvatarCircle(
                    name = highlight.playerFullName,
                    photoId = photoId,
                    size = 40.dp,
                    borderColor = accent
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent
                    ) {
                        Text(
                            text = highlight.shotTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (highlight.tone == BroadcastTone.WICKET || highlight.tone == BroadcastTone.DUCK) Color.White else Color(0xFF1A063B),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = highlight.badgeTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
                Text(
                    text = highlight.quote,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "${highlight.playerFullName} · ${highlight.subText}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.lavender
                )
            }
        }
    }
}
