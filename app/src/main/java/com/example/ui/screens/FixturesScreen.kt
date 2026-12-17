package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.FixtureMatch
import com.example.data.model.PointsRow
import com.example.data.model.shortTeamName
import com.example.ui.components.SectionHeader
import com.example.ui.components.TeamLogoImage
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.TournamentUiState
import com.example.util.SrplFormatters

@Composable
fun FixturesScreen(
    uiState: TournamentUiState,
    onRefresh: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Fixtures, 1 = Points Table

    val timeSlots = uiState.matches.groupBy { it.time }.entries.toList()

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
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ext.gold,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = ext.cardElevated,
                            inactiveContentColor = ext.lavender
                        ),
                        modifier = Modifier.testTag("tab_fixtures")
                    ) {
                        Text("Fixtures", fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ext.gold,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = ext.cardElevated,
                            inactiveContentColor = ext.lavender
                        ),
                        modifier = Modifier.testTag("tab_points_table")
                    ) {
                        Text("Points Table", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (subTab == 0) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    SectionHeader(
                        title = "Fixtures (4 Over Ki League)",
                        trailing = {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("refresh_fixtures_button")
                            ) {
                                if (uiState.isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = ext.gold,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh fixtures",
                                        tint = ext.gold
                                    )
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Format: League me 6 teams, sab ek-ek baar khelengi (15 match, 2 turf par saath me, har match 30 minute). Top 4 teams Playoffs (4 match, sirf Turf A) me jayengi: Qualifier 1, Eliminator, Qualifier 2 aur Grand Final. Total 19 match.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.lavender
                    )
                    if (uiState.lastSyncedMs > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Live Sheet synced · ${SrplFormatters.formatTime(uiState.lastSyncedMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.okMint
                        )
                    }
                }
            }

            items(timeSlots, key = { it.key }) { (time, slotMatches) ->
                TimeSlotCard(
                    time = time,
                    matches = slotMatches,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        } else {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Points Table",
                        trailing = {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("refresh_points_button")
                            ) {
                                if (uiState.isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = ext.gold,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh points table",
                                        tint = ext.gold
                                    )
                                }
                            }
                        }
                    )

                    PointsTableCard(rows = uiState.pointsTable)

                    Text(
                        text = "Jeet = 2 points. Top 4 teams (gold bar) Playoffs me jayengi. Table league match ke result se khud ban jata hai.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.lavender
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSlotCard(
    time: String,
    matches: List<FixtureMatch>,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = time,
                style = MaterialTheme.typography.titleMedium,
                color = ext.gold,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            matches.forEachIndexed { idx, match ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (match.label.isNotBlank()) {
                        Text(
                            text = match.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = shortTeamName(match.teamA),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.End
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TeamLogoImage(teamName = match.teamA, size = 26.dp)
                        }

                        Text(
                            text = " vs ",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender.copy(alpha = 0.75f),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            TeamLogoImage(teamName = match.teamB, size = 26.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = shortTeamName(match.teamB),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    if (match.winner.isNotBlank()) {
                        val scorePart = if (match.score.isNotBlank()) " (${match.score})" else ""
                        Text(
                            text = "✅ ${shortTeamName(match.winner)} jeeti$scorePart",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.winGreen,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (idx < matches.lastIndex) {
                    HorizontalDivider(
                        color = ext.borderPurple.copy(alpha = 0.65f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PointsTableCard(rows: List<PointsRow>) {
    val ext = LocalSrplColors.current
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.borderPurple)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Team",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.gold,
                    modifier = Modifier.weight(1.8f)
                )
                TableHeaderCell("M", Modifier.weight(0.5f))
                TableHeaderCell("W", Modifier.weight(0.5f))
                TableHeaderCell("L", Modifier.weight(0.5f))
                TableHeaderCell("Pts", Modifier.weight(0.6f))
            }

            rows.forEachIndexed { index, row ->
                val qualifies = index < 4
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (qualifies) ext.gold else Color.Transparent)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1.8f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TeamLogoImage(teamName = row.teamName, size = 24.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = row.teamName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        TableValueCell(row.played.toString(), Modifier.weight(0.5f))
                        TableValueCell(row.won.toString(), Modifier.weight(0.5f))
                        TableValueCell(row.lost.toString(), Modifier.weight(0.5f))
                        Text(
                            text = row.points.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.gold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
                if (index < rows.lastIndex) {
                    HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.55f))
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalSrplColors.current.gold,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun TableValueCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}
