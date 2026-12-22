package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.shortTeamName
import com.example.data.model.teamColorFor
import com.example.ui.components.PlayerAvatarCircle
import com.example.ui.components.SectionHeader
import com.example.ui.components.TeamLogoImage
import com.example.ui.components.resolvePhotoKey
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.TournamentUiState
import com.example.util.CricketScorerEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeaderboardScreen(
    uiState: TournamentUiState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val board = uiState.leaderboard

    var selectedCategory by rememberSaveable { mutableIntStateOf(0) } // 0=Batsmen, 1=Bowlers, 2=Fielders, 3=Complete Data
    var selectedTeamFilter by rememberSaveable { mutableStateOf("ALL") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAllRoster by rememberSaveable { mutableStateOf(false) }
    var selectedPlayer by remember { mutableStateOf<PlayerLeaderboardEntry?>(null) }

    val baseList = remember(board, selectedCategory, showAllRoster) {
        when (selectedCategory) {
            0 -> if (showAllRoster) board.allPlayers.sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.runs }
                    .thenByDescending { it.strikeRate }
                    .thenBy { it.name }
            ) else board.topBatsmen
            1 -> if (showAllRoster) board.allPlayers.sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.wickets }
                    .thenBy { if (it.bowlInnings > 0) it.economy else 999.0 }
                    .thenBy { it.name }
            ) else board.topBowlers
            2 -> if (showAllRoster) board.allPlayers.sortedWith(
                compareByDescending<PlayerLeaderboardEntry> { it.totalFieldingDismissals }
                    .thenByDescending { it.catches }
                    .thenByDescending { it.directHits }
                    .thenBy { it.name }
            ) else board.topFielders
            else -> if (showAllRoster || board.topMvp.isEmpty()) board.allPlayers else board.topMvp
        }
    }

    val filteredPlayers = remember(baseList, selectedTeamFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        baseList.filter { p ->
            val teamOk = selectedTeamFilter == "ALL" ||
                p.teamName.equals(selectedTeamFilter, ignoreCase = true)
            val searchOk = q.isBlank() ||
                p.name.lowercase().contains(q) ||
                p.teamName.lowercase().contains(q) ||
                p.role.lowercase().contains(q)
            teamOk && searchOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = "Player Leaderboard")
                Text(
                    text = "Har match ke live score ke saath Best Batsman, Best Bowler aur MVP stats automatically update hote hain. Kisi bhi player par tap karke poora career data dekhein.",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.lavender
                )

                // Tournament Totals Summary Strip
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.borderPurple)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SummaryStatChip("Matches", board.scoredMatchesCount.toString(), ext.okMint)
                        SummaryStatChip("Total Runs", board.totalTournamentRuns.toString(), ext.gold)
                        SummaryStatChip("Wickets", board.totalTournamentWickets.toString(), ext.badRed)
                        SummaryStatChip("4s / 6s", "${board.totalFours}/${board.totalSixes}", Color.White)
                    }
                }
            }
        }

        // Top Award Leaders (Best Batsman, Best Bowler, MVP)
        item {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LeaderSpotlightCard(
                        badge = "BEST BATSMAN",
                        accent = ext.gold,
                        player = board.bestBatsman,
                        primaryStat = board.bestBatsman?.let { "${it.runs} Runs" } ?: "—",
                        secondaryStat = board.bestBatsman?.let {
                            "${it.batInnings} Inn · SR ${CricketScorerEngine.formatDecimal(it.strikeRate)} · ${it.sixes}×6"
                        } ?: "No batting stats yet",
                        onClick = { board.bestBatsman?.let { selectedPlayer = it } },
                        modifier = Modifier.weight(1f).testTag("spotlight_best_batsman")
                    )
                    LeaderSpotlightCard(
                        badge = "BEST BOWLER",
                        accent = ext.okMint,
                        player = board.bestBowler,
                        primaryStat = board.bestBowler?.let { "${it.wickets} Wkts" } ?: "—",
                        secondaryStat = board.bestBowler?.let {
                            "${it.oversDisplay} Ov · Eco ${CricketScorerEngine.formatDecimal(it.economy)} · Best ${it.bestBowlingDisplay}"
                        } ?: "No bowling stats yet",
                        onClick = { board.bestBowler?.let { selectedPlayer = it } },
                        modifier = Modifier.weight(1f).testTag("spotlight_best_bowler")
                    )
                }

                LeaderSpotlightCard(
                    badge = "BEST FIELDER (SAFE HANDS)",
                    accent = Color(0xFF4FC3F7),
                    player = board.bestFielder,
                    primaryStat = board.bestFielder?.let { "${it.totalFieldingDismissals} Dismissals" } ?: "—",
                    secondaryStat = board.bestFielder?.let {
                        "${it.catches} Catch · ${it.runOuts} Run Out (${it.directHits} Direct Hit) · ${it.stumpings} St"
                    } ?: "Catches, Run Outs & Stumpings sync live",
                    onClick = { board.bestFielder?.let { selectedPlayer = it } },
                    modifier = Modifier.fillMaxWidth().testTag("spotlight_best_fielder")
                )

                board.mvpLeader?.let { mvp ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                        border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPlayer = mvp }
                            .testTag("spotlight_mvp")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(ext.borderPurple.copy(alpha = 0.5f), ext.cardElevated)
                                    )
                                )
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerAvatarCircle(
                                    name = mvp.name,
                                    photoId = mvp.photoKey.ifBlank { resolvePhotoKey(mvp.name, uiState.playerPhotosByKey) },
                                    size = 42.dp,
                                    borderColor = ext.gold
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "MVP 2.0 IMPACT LEADER",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ext.gold
                                    )
                                    Text(
                                        text = mvp.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${mvp.teamName} · ${mvp.runs}R · ${mvp.wickets}W · PI ${CricketScorerEngine.formatPressure(mvp.pressureIndex)} (${CricketScorerEngine.pressureLabel(mvp.pressureIndex)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.gold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, ext.gold)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = CricketScorerEngine.formatMvp(mvp.mvpPoints),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ext.gold
                                    )
                                    Text(
                                        text = "IMPACT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Tabs + Search + Team Filters
        item {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Batsmen", "Bowlers", "Fielders", "All Data").forEachIndexed { idx, title ->
                        SegmentedButton(
                            selected = selectedCategory == idx,
                            onClick = { selectedCategory = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 4),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = ext.gold,
                                activeContentColor = MaterialTheme.colorScheme.onPrimary,
                                inactiveContainerColor = ext.cardElevated,
                                inactiveContentColor = ext.lavender
                            ),
                            modifier = Modifier.testTag("leaderboard_tab_$idx")
                        ) {
                            Text(
                                text = title,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search player, team ya role...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = ext.gold
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = ext.lavender
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ext.gold,
                        unfocusedBorderColor = ext.borderPurple,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedContainerColor = ext.cardElevated,
                        unfocusedContainerColor = ext.cardElevated
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("leaderboard_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showAllRoster,
                        onClick = { showAllRoster = !showAllRoster },
                        label = { Text(if (showAllRoster) "All 66 Squad" else "Active Only") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.okMint,
                            selectedLabelColor = Color.Black,
                            containerColor = ext.cardElevated,
                            labelColor = ext.lavender
                        )
                    )
                    FilterChip(
                        selected = selectedTeamFilter == "ALL",
                        onClick = { selectedTeamFilter = "ALL" },
                        label = { Text("All Teams") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.gold,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = ext.cardElevated,
                            labelColor = ext.lavender
                        )
                    )
                    uiState.teams.forEach { team ->
                        val short = shortTeamName(team.name)
                        FilterChip(
                            selected = selectedTeamFilter.equals(short, ignoreCase = true),
                            onClick = { selectedTeamFilter = short },
                            label = { Text(short) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardElevated,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }
            }
        }

        // Table Header
        if (filteredPlayers.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.borderPurple)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderText("#", Modifier.width(26.dp), TextAlign.Start)
                        HeaderText("Player", Modifier.weight(1.9f), TextAlign.Start)
                        when (selectedCategory) {
                            0 -> {
                                HeaderText("I", Modifier.weight(0.45f))
                                HeaderText("R", Modifier.weight(0.6f))
                                HeaderText("B", Modifier.weight(0.55f))
                                HeaderText("4/6", Modifier.weight(0.75f))
                                HeaderText("SR", Modifier.weight(0.8f))
                                HeaderText("HS", Modifier.weight(0.6f))
                            }
                            1 -> {
                                HeaderText("Ov", Modifier.weight(0.65f))
                                HeaderText("M", Modifier.weight(0.45f))
                                HeaderText("R", Modifier.weight(0.6f))
                                HeaderText("W", Modifier.weight(0.55f))
                                HeaderText("Eco", Modifier.weight(0.75f))
                                HeaderText("Best", Modifier.weight(0.7f))
                            }
                            2 -> {
                                HeaderText("M", Modifier.weight(0.45f))
                                HeaderText("C", Modifier.weight(0.55f))
                                HeaderText("RO", Modifier.weight(0.55f))
                                HeaderText("St", Modifier.weight(0.5f))
                                HeaderText("DH", Modifier.weight(0.5f))
                                HeaderText("Tot", Modifier.weight(0.65f))
                            }
                            else -> {
                                HeaderText("R", Modifier.weight(0.5f))
                                HeaderText("W", Modifier.weight(0.45f))
                                HeaderText("PI", Modifier.weight(0.55f))
                                HeaderText("IMP", Modifier.weight(0.75f))
                            }
                        }
                    }
                }
            }

            itemsIndexed(
                items = filteredPlayers,
                key = { _, item -> "${selectedCategory}_${item.key}" }
            ) { index, player ->
                PlayerLeaderboardRowCard(
                    rank = index + 1,
                    player = player,
                    photoId = player.photoKey.ifBlank { resolvePhotoKey(player.name, uiState.playerPhotosByKey) },
                    category = selectedCategory,
                    onClick = { selectedPlayer = player },
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
                )
            }
        } else {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.borderPurple)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Leaderboard,
                            contentDescription = null,
                            tint = ext.gold,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (board.scoredMatchesCount == 0) {
                                "Matches shuru hote hi Leaderboard yahan live aayega"
                            } else {
                                "Is filter me koi player stats nahi mila"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Full 66-player squad dekhne ke liye upar 'All 66 Squad' chip tap karein.",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    selectedPlayer?.let { player ->
        PlayerCareerDialog(
            player = player,
            photoId = player.photoKey.ifBlank { resolvePhotoKey(player.name, uiState.playerPhotosByKey) },
            onDismiss = { selectedPlayer = null }
        )
    }
}

@Composable
private fun SummaryStatChip(label: String, value: String, valueColor: Color) {
    val ext = LocalSrplColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.lavender
        )
    }
}

@Composable
private fun LeaderSpotlightCard(
    badge: String,
    accent: Color,
    player: PlayerLeaderboardEntry?,
    primaryStat: String,
    secondaryStat: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier.clickable(enabled = player != null, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accent.copy(alpha = 0.18f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            if (player != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerAvatarCircle(
                        name = player.name,
                        photoId = player.photoKey,
                        size = 34.dp,
                        borderColor = accent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = player.teamName.ifBlank { "SRPL" },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.lavender
                        )
                    }
                }
            } else {
                Text(
                    text = "Awaiting Matches",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
            Text(
                text = primaryStat,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = secondaryStat,
                style = MaterialTheme.typography.labelSmall,
                color = ext.lavender,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeaderText(
    text: String,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = LocalSrplColors.current.gold,
        textAlign = align,
        modifier = modifier
    )
}

@Composable
private fun PlayerLeaderboardRowCard(
    rank: Int,
    player: PlayerLeaderboardEntry,
    photoId: String,
    category: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val teamColor = if (player.teamName.isNotBlank()) teamColorFor(player.teamName) else ext.gold

    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(
            width = 1.dp,
            color = if (rank == 1) ext.gold.copy(alpha = 0.6f) else ext.borderPurple.copy(alpha = 0.65f)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = when (rank) {
                    1 -> ext.gold
                    2 -> Color(0xFFE0E0E0)
                    3 -> Color(0xFFFFB74D)
                    else -> ext.lavender
                },
                modifier = Modifier.width(26.dp)
            )

            Row(
                modifier = Modifier.weight(1.9f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(teamColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                PlayerAvatarCircle(
                    name = player.name,
                    photoId = photoId,
                    size = 28.dp,
                    borderColor = teamColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (player.isCaptain) "${player.name} (C)" else player.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${player.teamName.ifBlank { "SRPL" }} · ${player.role}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when (category) {
                0 -> {
                    StatCell("${player.batInnings}", Modifier.weight(0.45f))
                    StatCell("${player.runs}", Modifier.weight(0.6f), highlight = ext.gold, bold = true)
                    StatCell("${player.ballsFaced}", Modifier.weight(0.55f))
                    StatCell("${player.fours}/${player.sixes}", Modifier.weight(0.75f))
                    StatCell(CricketScorerEngine.formatDecimal(player.strikeRate), Modifier.weight(0.8f))
                    StatCell(player.highScoreDisplay, Modifier.weight(0.6f), highlight = ext.okMint)
                }
                1 -> {
                    StatCell(player.oversDisplay, Modifier.weight(0.65f))
                    StatCell("${player.maidens}", Modifier.weight(0.45f))
                    StatCell("${player.runsConceded}", Modifier.weight(0.6f))
                    StatCell("${player.wickets}", Modifier.weight(0.55f), highlight = ext.okMint, bold = true)
                    StatCell(CricketScorerEngine.formatDecimal(player.economy), Modifier.weight(0.75f))
                    StatCell(player.bestBowlingDisplay, Modifier.weight(0.7f), highlight = ext.gold)
                }
                2 -> {
                    StatCell("${player.matchesPlayed}", Modifier.weight(0.45f))
                    StatCell("${player.catches}", Modifier.weight(0.55f), highlight = Color(0xFF4FC3F7), bold = true)
                    StatCell("${player.runOuts}", Modifier.weight(0.55f))
                    StatCell("${player.stumpings}", Modifier.weight(0.5f))
                    StatCell("${player.directHits}", Modifier.weight(0.5f), highlight = ext.gold)
                    StatCell("${player.totalFieldingDismissals}", Modifier.weight(0.65f), highlight = ext.okMint, bold = true)
                }
                else -> {
                    val piColor = when (CricketScorerEngine.pressureLabel(player.pressureIndex)) {
                        "CRITICAL" -> ext.badRed
                        "HIGH" -> ext.gold
                        "MEDIUM" -> Color(0xFF26C6DA)
                        else -> ext.okMint
                    }
                    StatCell("${player.runs}", Modifier.weight(0.5f), highlight = ext.gold)
                    StatCell("${player.wickets}", Modifier.weight(0.45f), highlight = ext.okMint)
                    StatCell(
                        text = if (player.pressureIndex > 0.0) CricketScorerEngine.formatPressure(player.pressureIndex) else "—",
                        modifier = Modifier.weight(0.55f),
                        highlight = if (player.pressureIndex > 0.0) piColor else ext.lavender
                    )
                    StatCell(CricketScorerEngine.formatMvp(player.mvpPoints), Modifier.weight(0.75f), highlight = ext.gold, bold = true)
                }
            }
        }
    }
}

@Composable
private fun StatCell(
    text: String,
    modifier: Modifier = Modifier,
    highlight: Color = Color.White,
    bold: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Medium,
        color = highlight,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun PlayerCareerDialog(
    player: PlayerLeaderboardEntry,
    photoId: String,
    onDismiss: () -> Unit
) {
    val ext = LocalSrplColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ext.cardElevated,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerAvatarCircle(
                    name = player.name,
                    photoId = photoId,
                    size = 52.dp,
                    borderColor = ext.gold
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (player.isCaptain) "${player.name} (C)" else player.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${player.teamName.ifBlank { "SRPL" }} · ${player.role} · ${player.matchesPlayed} Matches",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Batting Block
                CareerSectionCard(title = "BATTING CAREER") {
                    CareerStatRow("Innings / Not Out", "${player.batInnings} / ${player.notOuts}")
                    CareerStatRow("Runs (Balls)", "${player.runs} (${player.ballsFaced})")
                    CareerStatRow("High Score", player.highScoreDisplay)
                    CareerStatRow("Average / Strike Rate", "${CricketScorerEngine.formatDecimal(player.battingAverage)} / ${CricketScorerEngine.formatDecimal(player.strikeRate)}")
                    CareerStatRow("Fours / Sixes", "${player.fours} × 4  |  ${player.sixes} × 6")
                    CareerStatRow("30s / 50s / Ducks", "${player.thirties} / ${player.fifties} / ${player.ducks}")
                }

                // Bowling Block
                CareerSectionCard(title = "BOWLING CAREER") {
                    CareerStatRow("Innings / Overs", "${player.bowlInnings} / ${player.oversDisplay}")
                    CareerStatRow("Wickets / Best", "${player.wickets} (${player.bestBowlingDisplay})")
                    CareerStatRow("Runs / Maidens / Dots", "${player.runsConceded} / ${player.maidens} / ${player.dotBalls}")
                    CareerStatRow("Economy Rate", CricketScorerEngine.formatDecimal(player.economy))
                    if (player.wickets > 0) {
                        CareerStatRow(
                            "Bowling Avg / SR",
                            "${CricketScorerEngine.formatDecimal(player.bowlingAverage)} / ${CricketScorerEngine.formatDecimal(player.bowlingStrikeRate)}"
                        )
                    }
                }

                // Fielding & Awards Block (CricHeroes MVP 2.0: Pressure Index & Impact Score)
                CareerSectionCard(title = "FIELDING & MVP 2.0 (IMPACT & PRESSURE)") {
                    val piTier = CricketScorerEngine.pressureLabel(player.pressureIndex)
                    val piColor = when (piTier) {
                        "CRITICAL" -> ext.badRed
                        "HIGH" -> ext.gold
                        "MEDIUM" -> Color(0xFF26C6DA)
                        else -> ext.okMint
                    }
                    CareerStatRow("Catches / Run Outs / St", "${player.catches} / ${player.runOuts} / ${player.stumpings}")
                    CareerStatRow("Direct Hits", "${player.directHits}")
                    CareerStatRow("Man of the Match", "${player.motmCount} ⭐")
                    HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.35f))
                    CareerStatRow(
                        "Avg Pressure Index",
                        if (player.pressureIndex > 0.0) "${CricketScorerEngine.formatPressure(player.pressureIndex)} / 10 · $piTier" else "—",
                        highlight = if (player.pressureIndex > 0.0) piColor else ext.lavender
                    )
                    if (player.pressureIndex > 0.0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(ext.borderPurple.copy(alpha = 0.45f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((player.pressureIndex / 10.0).toFloat().coerceIn(0.06f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(piColor)
                            )
                        }
                    }
                    CareerStatRow(
                        "Peak Clutch Pressure",
                        if (player.peakPressure > 0.0) "${CricketScorerEngine.formatPressure(player.peakPressure)} / 10" else "—"
                    )
                    CareerStatRow("Batting Impact (runs+4/6+SR × PI)", CricketScorerEngine.formatMvp(player.battingMvp))
                    CareerStatRow("Bowling Impact (wkt/dot/eco × PI)", CricketScorerEngine.formatMvp(player.bowlingMvp))
                    CareerStatRow("Fielding Impact (+20% / RO × PI)", CricketScorerEngine.formatMvp(player.fieldingMvp))
                    CareerStatRow("Total Impact Score", "${CricketScorerEngine.formatMvp(player.mvpPoints)} pts", highlight = ext.gold)
                }

                // Match-by-Match Log
                if (player.matchHistory.isNotEmpty()) {
                    Text(
                        text = "MATCH-BY-MATCH DATA",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.gold
                    )
                    player.matchHistory.forEach { m ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ext.cardInner,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${m.matchLabel}${if (m.opponentTeam.isNotBlank()) " vs ${m.opponentTeam}" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.gold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (m.isMotm) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = "Man of the Match",
                                            tint = ext.gold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (m.didBat) {
                                    val status = if (m.wasOut) m.dismissalText else "not out"
                                    Text(
                                        text = "Bat: ${m.batRuns} (${m.batBalls}b, ${m.batFours}×4, ${m.batSixes}×6) · $status",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                                if (m.didBowl) {
                                    val ov = "${m.bowlLegalBalls / 6}.${m.bowlLegalBalls % 6}"
                                    Text(
                                        text = "Bowl: $ov-${m.bowlMaidens}-${m.bowlRuns}-${m.bowlWickets}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.okMint
                                    )
                                }
                                val fld = m.catches + m.runOuts + m.stumpings
                                if (fld > 0) {
                                    Text(
                                        text = "Fielding: ${m.catches} catch, ${m.runOuts} run out, ${m.stumpings} st",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                                Text(
                                    text = "Impact: ${CricketScorerEngine.formatMvp(m.mvpPoints)}  ·  PI: ${CricketScorerEngine.formatPressure(m.pressureIndex)} (${CricketScorerEngine.pressureLabel(m.pressureIndex)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF26C6DA)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = ext.gold)
            }
        }
    )
}

@Composable
private fun CareerSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val ext = LocalSrplColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ext.cardInner,
        border = BorderStroke(1.dp, ext.borderPurple.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = ext.gold
            )
            HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.45f))
            content()
        }
    }
}

@Composable
private fun CareerStatRow(
    label: String,
    value: String,
    highlight: Color = Color.White
) {
    val ext = LocalSrplColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.lavender
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = highlight
        )
    }
}
