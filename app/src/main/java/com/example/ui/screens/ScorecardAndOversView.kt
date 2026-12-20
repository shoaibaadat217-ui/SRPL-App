package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.InningsComputedSummary
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.ScoringRulesConfig
import com.example.data.model.TeamInfo
import com.example.data.model.shortTeamName
import com.example.ui.components.PlayerAvatarCircle
import com.example.ui.components.TeamLogoImage
import com.example.ui.components.resolvePhotoKey
import com.example.ui.theme.LocalSrplColors
import com.example.util.CricketScorerEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScorecardTabView(
    record: MatchScorecardRecord?,
    allTeams: List<TeamInfo>,
    playerPhotosByKey: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier,
    rules: ScoringRulesConfig? = null
) {
    val ext = LocalSrplColors.current
    if (record == null || record.innings1 == null) {
        EmptyMatchInfoBox("Abhi match start nahi hua. Live tab se toss aur openers set karke scoring shuru karein.")
        return
    }

    val s1 = CricketScorerEngine.computeInnings(record.innings1, record.maxOvers, rules = rules)
    val s2 = record.innings2?.let { CricketScorerEngine.computeInnings(it, record.maxOvers, s1.totalRuns + 1, rules = rules) }

    var selectedInnings by rememberSaveable(record.matchId, s2 != null) {
        mutableIntStateOf(if (s2 != null) 2 else 1)
    }

    val activeSummary = if (selectedInnings == 2 && s2 != null) s2 else s1
    val squad = CricketScorerEngine.getSquadForTeam(activeSummary.battingTeam, allTeams)
    val battedNames = activeSummary.batOrder.map { it.name }.toSet()
    val yetToBat = squad.filter { it !in battedNames }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (record.resultSummary.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ext.okMint.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ext.okMint)
                ) {
                    Text(
                        text = "🏆 ${record.resultSummary}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.okMint,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (s2 != null) {
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = selectedInnings == 1,
                        onClick = { selectedInnings = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ext.gold,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = ext.cardElevated,
                            inactiveContentColor = ext.lavender
                        )
                    ) {
                        Text(
                            "${shortTeamName(s1.battingTeam)} ${s1.totalRuns}/${s1.wickets}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    SegmentedButton(
                        selected = selectedInnings == 2,
                        onClick = { selectedInnings = 2 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ext.gold,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = ext.cardElevated,
                            inactiveContentColor = ext.lavender
                        )
                    ) {
                        Text(
                            "${shortTeamName(s2.battingTeam)} ${s2.totalRuns}/${s2.wickets}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Batting Table
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.borderPurple)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamLogoImage(teamName = activeSummary.battingTeam, size = 24.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Batter",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.gold,
                            modifier = Modifier.weight(2.2f)
                        )
                        ScoreHeaderCell("R", Modifier.weight(0.55f))
                        ScoreHeaderCell("B", Modifier.weight(0.55f))
                        ScoreHeaderCell("4s", Modifier.weight(0.5f))
                        ScoreHeaderCell("6s", Modifier.weight(0.5f))
                        ScoreHeaderCell("SR", Modifier.weight(0.8f))
                    }

                    activeSummary.batOrder.forEachIndexed { idx, batter ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(2.2f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlayerAvatarCircle(
                                    name = batter.name,
                                    photoId = resolvePhotoKey(batter.name, playerPhotosByKey),
                                    size = 28.dp,
                                    borderColor = if (!batter.isOut) ext.gold else ext.borderPurple
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = batter.name + if (!batter.isOut) " *" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!batter.isOut) ext.gold else ext.inkNavy
                                    )
                                    Text(
                                        text = batter.dismissalText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                            }
                            ScoreValCell(batter.runs.toString(), Modifier.weight(0.55f), bold = true)
                            ScoreValCell(batter.balls.toString(), Modifier.weight(0.55f))
                            ScoreValCell(batter.fours.toString(), Modifier.weight(0.5f))
                            ScoreValCell(batter.sixes.toString(), Modifier.weight(0.5f))
                            ScoreValCell(
                                CricketScorerEngine.formatDecimal(batter.strikeRate),
                                Modifier.weight(0.8f)
                            )
                        }
                        if (idx < activeSummary.batOrder.lastIndex) {
                            HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.55f))
                        }
                    }

                    HorizontalDivider(color = ext.borderPurple)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Extras", style = MaterialTheme.typography.labelLarge, color = ext.lavender)
                        Text(
                            text = "${activeSummary.extrasTotal} (wd ${activeSummary.wides}, nb ${activeSummary.noBalls}, b ${activeSummary.byes}, lb ${activeSummary.legByes})",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.inkNavy
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.cardInner)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("TOTAL", style = MaterialTheme.typography.titleMedium, color = ext.gold)
                        Text(
                            text = "${activeSummary.totalRuns}/${activeSummary.wickets} (${activeSummary.oversDisplay} Ov) · CRR ${CricketScorerEngine.formatDecimal(activeSummary.crr)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.gold
                        )
                    }
                }
            }
        }

        // Fall of Wickets & Yet to Bat
        if (activeSummary.fallOfWickets.isNotEmpty() || yetToBat.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.borderPurple)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeSummary.fallOfWickets.isNotEmpty()) {
                            Text("Fall of Wickets", style = MaterialTheme.typography.labelLarge, color = ext.gold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeSummary.fallOfWickets.forEach { fow ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ext.cardInner,
                                        border = BorderStroke(1.dp, ext.borderPurple)
                                    ) {
                                        Text(
                                            text = "${fow.score}-${fow.wicketNumber} (${fow.batterName}, ${fow.overDisplay})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.inkNavy,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (yetToBat.isNotEmpty()) {
                            Text("Yet to Bat", style = MaterialTheme.typography.labelLarge, color = ext.gold)
                            Text(
                                text = yetToBat.joinToString(", "),
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.lavender
                            )
                        }
                    }
                }
            }
        }

        // Bowling Table
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ext.borderPurple)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bowler",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.gold,
                            modifier = Modifier.weight(2.2f)
                        )
                        ScoreHeaderCell("O", Modifier.weight(0.55f))
                        ScoreHeaderCell("M", Modifier.weight(0.5f))
                        ScoreHeaderCell("R", Modifier.weight(0.55f))
                        ScoreHeaderCell("W", Modifier.weight(0.5f))
                        ScoreHeaderCell("Eco", Modifier.weight(0.8f))
                    }

                    activeSummary.bowlOrder.forEachIndexed { idx, bowler ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(2.2f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlayerAvatarCircle(
                                    name = bowler.name,
                                    photoId = resolvePhotoKey(bowler.name, playerPhotosByKey),
                                    size = 28.dp,
                                    borderColor = ext.okMint.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = bowler.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ext.inkNavy,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            ScoreValCell(bowler.oversDisplay, Modifier.weight(0.55f))
                            ScoreValCell(bowler.maidens.toString(), Modifier.weight(0.5f))
                            ScoreValCell(bowler.runsConceded.toString(), Modifier.weight(0.55f))
                            ScoreValCell(bowler.wickets.toString(), Modifier.weight(0.5f), bold = true)
                            ScoreValCell(
                                CricketScorerEngine.formatDecimal(bowler.economy),
                                Modifier.weight(0.8f)
                            )
                        }
                        if (idx < activeSummary.bowlOrder.lastIndex) {
                            HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OversTabView(
    record: MatchScorecardRecord?,
    playerPhotosByKey: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier,
    rules: ScoringRulesConfig? = null
) {
    val ext = LocalSrplColors.current
    if (record == null || record.innings1 == null) {
        EmptyMatchInfoBox("Abhi koi over record nahi hua hai.")
        return
    }

    val s1 = CricketScorerEngine.computeInnings(record.innings1, record.maxOvers, rules = rules)
    val s2 = record.innings2?.let { CricketScorerEngine.computeInnings(it, record.maxOvers, s1.totalRuns + 1, rules = rules) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (s2 != null && s2.overSummaries.isNotEmpty()) {
            item {
                Text(
                    text = "2nd Innings · ${shortTeamName(s2.battingTeam)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.gold,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
            items(s2.overSummaries.reversed(), key = { "i2_${it.overNumber}" }) { over ->
                OverTimelineCard(
                    over = over,
                    bowlerPhotoId = resolvePhotoKey(over.bowlerName, playerPhotosByKey),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }

        if (s1.overSummaries.isNotEmpty()) {
            item {
                Text(
                    text = "1st Innings · ${shortTeamName(s1.battingTeam)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.gold,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
            items(s1.overSummaries.reversed(), key = { "i1_${it.overNumber}" }) { over ->
                OverTimelineCard(
                    over = over,
                    bowlerPhotoId = resolvePhotoKey(over.bowlerName, playerPhotosByKey),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverTimelineCard(
    over: com.example.data.model.OverSummaryLine,
    bowlerPhotoId: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val bowlerClean = CricketScorerEngine.displayPlayerName(over.bowlerName)
    val facedText = if (over.facedBy.isNotEmpty()) {
        "$bowlerClean to ${over.facedBy.joinToString(", ")}"
    } else {
        "Over ${over.overNumber} · $bowlerClean"
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(56.dp)
            ) {
                Text(
                    text = "Ov ${over.overNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = ext.inkNavy
                )
                if (over.scoreAfterOver.isNotBlank()) {
                    Text(
                        text = over.scoreAfterOver,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender
                    )
                }
                if (over.isBattingPowerplay || over.isBowlingPowerplay) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = (if (over.isBowlingPowerplay) ext.badRed else ext.gold).copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = if (over.isBowlingPowerplay) "BOWL PP" else "BAT PP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (over.isBowlingPowerplay) ext.badRed else ext.gold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerAvatarCircle(
                        name = bowlerClean,
                        photoId = bowlerPhotoId,
                        size = 24.dp,
                        borderColor = ext.gold.copy(alpha = 0.7f)
                    )
                    Text(
                        text = facedText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.inkNavy,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    over.ballChips.forEach { chip ->
                        BallChipBadge(chip)
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(46.dp)
            ) {
                Text(
                    text = "${over.runsInOver}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = ext.gold
                )
                Text(
                    text = if (over.runsInOver == 1) "Run" else "Runs",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.lavender
                )
            }
        }
    }
}

@Composable
fun BallChipBadge(chip: String) {
    val ext = LocalSrplColors.current
    val displayText = if (chip == "0") "•" else chip
    val bg: Color
    val fg: Color
    when {
        chip.contains("W") && chip != "WD" && !chip.startsWith("WD+") -> {
            bg = ext.badRed
            fg = Color.White
        }
        chip == "WD+W" || chip == "NB+W" -> {
            bg = ext.badRed
            fg = Color.White
        }
        chip == "4" || chip == "6" || chip.endsWith("+4") || chip.endsWith("+6") -> {
            bg = ext.gold
            fg = MaterialTheme.colorScheme.onPrimary
        }
        chip.startsWith("WD") || chip.startsWith("NB") -> {
            bg = ext.amber.copy(alpha = 0.28f)
            fg = ext.gold
        }
        else -> {
            bg = ext.cardInner
            fg = ext.inkNavy
        }
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = fg
        )
    }
}

@Composable
fun EmptyMatchInfoBox(text: String) {
    val ext = LocalSrplColors.current
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
            border = BorderStroke(1.dp, ext.borderPurple)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = ext.lavender,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(20.dp)
            )
        }
    }
}

@Composable
private fun ScoreHeaderCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalSrplColors.current.gold,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun ScoreValCell(text: String, modifier: Modifier = Modifier, bold: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = LocalSrplColors.current.inkNavy,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}
