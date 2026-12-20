package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomMatchEntry
import com.example.data.model.CustomTournament
import com.example.data.model.InningsComputedSummary
import com.example.data.model.MatchPhase
import com.example.data.model.shortTeamName
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsUiState
import com.example.util.CricketScorerEngine

@Composable
fun GlobalLiveScreen(
    uiState: GlobalTournamentsUiState,
    contentPadding: PaddingValues,
    onSelectTournament: (String) -> Unit,
    onOpenMatch: (tournamentId: String, matchId: String) -> Unit,
    onOpenTournament: (String) -> Unit,
    onStartQuickMatchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val tournaments = uiState.allKnownTournaments
    val activeTournament = uiState.selectedTournament ?: tournaments.firstOrNull()
    var phaseFilter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Live, 2=Upcoming, 3=Completed

    LaunchedEffect(activeTournament?.id) {
        if (activeTournament != null && uiState.selectedTournamentId != activeTournament.id) {
            onSelectTournament(activeTournament.id)
        }
    }

    val filteredMatches = remember(uiState.activeMatches, phaseFilter) {
        when (phaseFilter) {
            1 -> uiState.activeMatches.filter {
                it.record.phase == MatchPhase.INNINGS_1 ||
                    it.record.phase == MatchPhase.INNINGS_2 ||
                    it.record.phase == MatchPhase.INNINGS_BREAK
            }
            2 -> uiState.activeMatches.filter { it.record.phase == MatchPhase.NOT_STARTED }
            3 -> uiState.activeMatches.filter { it.record.phase == MatchPhase.COMPLETED }
            else -> uiState.activeMatches
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ext.canvas),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Match Center",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ext.inkNavy
                    )
                    Text(
                        text = "Live scores, fixtures & instant results",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.inkMuted
                    )
                }
                Surface(
                    color = ext.mintSoft,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.RadioButtonChecked,
                            contentDescription = null,
                            tint = ext.mintDeep,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "LIVE",
                            color = ext.mintDeep,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Tournament Switcher Pills
        if (tournaments.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tournaments.forEach { t ->
                        val selected = t.id == activeTournament?.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTournament(t.id) },
                            label = {
                                Text(
                                    text = t.name,
                                    maxLines = 1,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) ext.indigo else ext.borderPurple
                            ),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.indigo,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = ext.inkMuted
                            )
                        )
                    }
                }
            }
        }

        // Phase Filter Chips (Design Course style sky-blue active pills)
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Live", "Upcoming", "Final").forEachIndexed { idx, label ->
                    val selected = phaseFilter == idx
                    FilterChip(
                        selected = selected,
                        onClick = { phaseFilter = idx },
                        label = {
                            Text(
                                label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (selected) ext.sky else ext.borderPurple),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.sky,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = ext.inkMuted
                        )
                    )
                }
            }
        }

        if (activeTournament == null) {
            item {
                LiveEmptyCard(
                    title = "No live matches yet",
                    subtitle = "Create a Quick Match or your own league in seconds to start live ball-by-ball scoring.",
                    ctaText = "Start Quick Match",
                    onCtaClick = onStartQuickMatchClick
                )
            }
        } else if (filteredMatches.isEmpty()) {
            item {
                LiveEmptyCard(
                    title = "No matches in this view",
                    subtitle = "Open ${activeTournament.name} to schedule fixtures or start live scoring right away.",
                    ctaText = "Open ${activeTournament.name.take(18)}",
                    onCtaClick = { onOpenTournament(activeTournament.id) }
                )
            }
        } else {
            items(filteredMatches, key = { it.matchId }) { entry ->
                SmoothLiveMatchCard(
                    tournament = activeTournament,
                    entry = entry,
                    onClick = { onOpenMatch(activeTournament.id, entry.matchId) },
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SmoothLiveMatchCard(
    tournament: CustomTournament,
    entry: CustomMatchEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val rec = entry.record
    val s1 = rec.innings1?.let {
        CricketScorerEngine.computeInnings(it, rec.maxOvers, rules = tournament.rules)
    }
    val s2 = rec.innings2?.let {
        CricketScorerEngine.computeInnings(it, rec.maxOvers, s1?.totalRuns?.plus(1), rules = tournament.rules)
    }
    val isLive = rec.phase == MatchPhase.INNINGS_1 || rec.phase == MatchPhase.INNINGS_2
    val (badgeText, badgeBg, badgeFg) = when {
        isLive -> Triple("LIVE", ext.mintSoft, ext.mintDeep)
        rec.phase == MatchPhase.INNINGS_BREAK -> Triple("BREAK", Color(0xFFFFF4DE), Color(0xFFB45309))
        rec.phase == MatchPhase.COMPLETED -> Triple("FINAL", ext.indigoSoft, ext.indigo)
        else -> Triple("${rec.maxOvers} OV", ext.cardInner, ext.inkMuted)
    }

    Card(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = ext.indigo.copy(alpha = 0.08f),
                spotColor = ext.indigo.copy(alpha = 0.10f)
            )
            .clickable(onClick = onClick)
            .testTag("global_live_match_${entry.matchId}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, if (isLive) ext.mint.copy(alpha = 0.55f) else ext.borderPurple.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${tournament.name} · ${entry.label.ifBlank { "Match" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = badgeText,
                        color = badgeFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TeamScoreRowItem(
                    name = shortTeamName(rec.teamAOverride),
                    score = s1?.takeIf { it.battingTeam.equals(rec.teamAOverride, true) }
                        ?: s2?.takeIf { it.battingTeam.equals(rec.teamAOverride, true) },
                    accent = ext.indigo,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = ext.cardInner,
                    shape = CircleShape
                ) {
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.inkMuted,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                TeamScoreRowItem(
                    name = shortTeamName(rec.teamBOverride),
                    score = s1?.takeIf { it.battingTeam.equals(rec.teamBOverride, true) }
                        ?: s2?.takeIf { it.battingTeam.equals(rec.teamBOverride, true) },
                    accent = ext.mintDeep,
                    alignEnd = true,
                    modifier = Modifier.weight(1f)
                )
            }

            val bottomNote = rec.resultSummary.ifBlank {
                if (entry.timeLabel.isNotBlank()) "Scheduled · ${entry.timeLabel}"
                else "Tap to open live scorecard"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ext.cardInner)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bottomNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rec.resultSummary.isNotBlank()) ext.indigo else ext.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open match",
                    tint = ext.mint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun TeamScoreRowItem(
    name: String,
    score: InningsComputedSummary?,
    accent: Color,
    alignEnd: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            color = ext.inkNavy,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (score != null) {
            Text(
                text = "${score.totalRuns}/${score.wickets}",
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "(${score.oversDisplay} ov)",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = ext.inkMuted
            )
        } else {
            Text(
                text = "Yet to bat",
                style = MaterialTheme.typography.labelSmall,
                color = ext.inkLight
            )
        }
    }
}

@Composable
private fun LiveEmptyCard(
    title: String,
    subtitle: String,
    ctaText: String,
    onCtaClick: () -> Unit
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = ext.indigo.copy(alpha = 0.06f)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(ext.mintSoft, ext.indigoSoft))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.SportsCricket,
                    contentDescription = null,
                    tint = ext.indigo,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = ext.inkNavy,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ext.inkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onCtaClick,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ext.mint, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(ctaText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
