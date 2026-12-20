package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlayerLeaderboardEntry
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsUiState

@Composable
fun GlobalLeadersScreen(
    uiState: GlobalTournamentsUiState,
    contentPadding: PaddingValues,
    onSelectTournament: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val tournaments = uiState.allKnownTournaments
    val activeTournament = uiState.selectedTournament ?: tournaments.firstOrNull()
    var category by rememberSaveable { mutableIntStateOf(0) } // 0=MVP, 1=Runs, 2=Wickets, 3=Fielding

    LaunchedEffect(activeTournament?.id) {
        if (activeTournament != null && uiState.selectedTournamentId != activeTournament.id) {
            onSelectTournament(activeTournament.id)
        }
    }

    val sortedPlayers = remember(uiState.activeLeaderboard.allPlayers, category) {
        val list = uiState.activeLeaderboard.allPlayers
        when (category) {
            1 -> list.sortedWith(compareByDescending<PlayerLeaderboardEntry> { it.runs }.thenByDescending { it.sixes })
            2 -> list.sortedWith(compareByDescending<PlayerLeaderboardEntry> { it.wickets }.thenBy { it.runsConceded })
            3 -> list.sortedByDescending { it.catches + it.runOuts + it.stumpings + it.directHits }
            else -> list.sortedByDescending { it.mvpPoints }
        }
    }

    val topHero = sortedPlayers.firstOrNull()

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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Leaders",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ext.inkNavy
                    )
                    Text(
                        text = activeTournament?.name ?: "Tournament MVP, runs & wickets",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(ext.indigoSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ext.indigo, modifier = Modifier.size(22.dp))
                }
            }
        }

        if (tournaments.size > 1) {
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
                            label = { Text(t.name, maxLines = 1) },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (selected) ext.indigo else ext.borderPurple),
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

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("MVP", "Batting", "Bowling", "Fielding").forEachIndexed { idx, label ->
                    val selected = category == idx
                    FilterChip(
                        selected = selected,
                        onClick = { category = idx },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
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

        // Top Leader Gradient Banner (Fitness-diary rounded corner feel!)
        if (topHero != null && (topHero.mvpPoints > 0 || topHero.runs > 0 || topHero.wickets > 0)) {
            item {
                val (heroValue, heroUnit) = when (category) {
                    1 -> "${topHero.runs}" to "RUNS"
                    2 -> "${topHero.wickets}" to "WKTS"
                    3 -> "${topHero.catches + topHero.runOuts + topHero.stumpings}" to "DISM"
                    else -> "${topHero.mvpPoints}" to "MVP"
                }
                Box(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 42.dp, bottomStart = 20.dp, bottomEnd = 20.dp), ambientColor = ext.indigo.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 42.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                        .background(Brush.linearGradient(listOf(ext.indigo, ext.indigoEnd)))
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD166), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("#1 LEADER", color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = topHero.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${topHero.teamName.ifBlank { "Player" }} · ${topHero.runs}R · ${topHero.wickets}W · ${topHero.sixes} 6s",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = heroValue,
                                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = heroUnit,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        if (sortedPlayers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ext.mint, modifier = Modifier.size(38.dp))
                        Text("Rankings appear automatically", style = MaterialTheme.typography.titleMedium, color = ext.inkNavy)
                        Text(
                            text = "Start scoring matches in any league to unlock MVP, Batting, Bowling & Fielding leaders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(sortedPlayers, key = { _, e -> e.key }) { idx, p ->
                val badge = when (category) {
                    1 -> "${p.runs} R"
                    2 -> "${p.wickets} W"
                    3 -> "${p.catches + p.runOuts + p.stumpings} D"
                    else -> "${p.mvpPoints} MVP"
                }
                val isTop = idx == 0
                Card(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = ext.indigo.copy(alpha = 0.05f)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, if (isTop) ext.mint else ext.borderPurple.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (idx < 3) ext.indigoSoft else ext.cardInner),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = if (idx < 3) ext.indigo else ext.inkMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.inkNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${p.teamName.ifBlank { "Player" }} · ${p.runs}R (${p.ballsFaced}B) · ${p.wickets}W",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = ext.inkMuted
                            )
                        }
                        Surface(
                            color = if (isTop) ext.mintSoft else ext.indigoSoft,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = badge,
                                color = if (isTop) ext.mintDeep else ext.indigo,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
