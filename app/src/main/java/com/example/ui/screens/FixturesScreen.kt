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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.FixtureMatch
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.PointsRow
import com.example.data.model.sameTeam
import com.example.data.model.shortTeamName
import com.example.data.seed.SrplSeedData
import com.example.ui.components.SectionHeader
import com.example.ui.components.TeamLogoImage
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.CloudSyncState
import com.example.ui.viewmodel.TournamentUiState
import com.example.util.CricketScorerEngine
import com.example.util.SrplFormatters
import java.util.Locale

private data class IndexedFixture(
    val index: Int,
    val match: FixtureMatch
)

@Composable
fun FixturesScreen(
    uiState: TournamentUiState,
    onRefresh: () -> Unit,
    onOpenMatchCenter: (Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onOpenManageScorers: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    val ext = LocalSrplColors.current
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Fixtures, 1 = Points Table
    var filterMode by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=League, 2=Playoffs, 3=Live/Scored

    val indexedMatches = uiState.matches.mapIndexed { idx, m -> IndexedFixture(idx, m) }
    val filteredMatches = indexedMatches.filter { item ->
        val rec = uiState.scoredMatches[SrplSeedData.matchIdFor(item.match, item.index)]
        when (filterMode) {
            1 -> item.match.group == "L"
            2 -> item.match.group == "PO"
            3 -> rec != null && rec.phase != MatchPhase.NOT_STARTED
            4 -> item.match.group == "DEMO"
            else -> true
        }
    }
    val timeSlots = filteredMatches.groupBy { it.match.time }.entries.toList()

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
                        Text("Fixtures & Scoring", fontWeight = FontWeight.Bold)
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                                if (uiState.isPrimaryOwner && onOpenManageScorers != null) {
                                    IconButton(
                                        onClick = onOpenManageScorers,
                                        modifier = Modifier.testTag("manage_scorers_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PersonAdd,
                                            contentDescription = "Manage scorers",
                                            tint = ext.gold
                                        )
                                    }
                                }
                                if (onSignOut != null) {
                                    IconButton(
                                        onClick = onSignOut,
                                        modifier = Modifier.testTag("sign_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = "Sign out",
                                            tint = ext.lavender
                                        )
                                    }
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (uiState.isTournamentAdmin) {
                            "Admin Panel: Kisi bhi match par tap karke Live Scoring aur Scorecard update karein. Score public web link par on-the-spot sync hota hai."
                        } else {
                            "Live Viewer Mode: Scorecard aur fixture sirf Tournament Admin update kar sakte hain. Aap har ball ka score aur scorecard live dekh sakte hain."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.lavender
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val (syncLabel, syncColor) = when (val cs = uiState.cloudSyncState) {
                            CloudSyncState.Live -> "● CLOUD LIVE SYNC ON" to ext.okMint
                            CloudSyncState.Connecting -> "Connecting to Live Cloud..." to ext.gold
                            is CloudSyncState.Error -> "Sync Notice: ${cs.message}" to ext.badRed
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = syncColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, syncColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = syncLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = syncColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        val roleLabel = when {
                            uiState.isPrimaryOwner -> "★ OWNER ADMIN"
                            uiState.isTournamentAdmin -> "★ ADMIN SCORER"
                            else -> "VIEW ONLY"
                        }
                        val roleColor = if (uiState.isTournamentAdmin) ext.gold else ext.lavender
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = roleColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, roleColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = roleColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (uiState.lastSyncedMs > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Schedule Sheet synced · ${SrplFormatters.formatTime(uiState.lastSyncedMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.lavender
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filters = listOf("All (${indexedMatches.size})", "League", "Playoffs", "Live / Scored", "Demo")
                        filters.forEachIndexed { idx, label ->
                            FilterChip(
                                selected = filterMode == idx,
                                onClick = { filterMode = idx },
                                label = { Text(label) },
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

            if (timeSlots.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                        border = BorderStroke(1.dp, ext.borderPurple)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Scoreboard,
                                contentDescription = null,
                                tint = ext.gold,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Abhi koi match live/scored nahi hai",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "All tab me jakar kisi bhi fixture par tap karo aur live scoring shuru karo.",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.lavender,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(timeSlots, key = { "${filterMode}_${it.key}" }) { (time, slotMatches) ->
                    TimeSlotCard(
                        time = time,
                        matches = slotMatches,
                        scoredMatches = uiState.scoredMatches,
                        isAdmin = uiState.isTournamentAdmin,
                        onOpenMatchCenter = onOpenMatchCenter,
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                    )
                }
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
                        text = "Jeet = 2 points. Top 4 teams (gold bar) Playoffs me jayengi. Scorecard complete hote hi Points Table aur NRR khud update ho jata hai.",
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
    matches: List<IndexedFixture>,
    scoredMatches: Map<String, MatchScorecardRecord>,
    isAdmin: Boolean,
    onOpenMatchCenter: (Int) -> Unit,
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

            matches.forEachIndexed { idx, item ->
                val match = item.match
                val record = scoredMatches[SrplSeedData.matchIdFor(match, item.index)]
                val isDemo = match.group.equals("DEMO", ignoreCase = true)
                val displayTeamA = record?.teamAOverride?.takeIf { it.isNotBlank() } ?: match.teamA
                val displayTeamB = record?.teamBOverride?.takeIf { it.isNotBlank() } ?: match.teamB

                val s1 = record?.innings1?.let { CricketScorerEngine.computeInnings(it, record.maxOvers) }
                val s2 = record?.innings2?.let {
                    CricketScorerEngine.computeInnings(it, record.maxOvers, (s1?.totalRuns ?: 0) + 1)
                }

                val scoreA = when {
                    s1 != null && sameTeam(s1.battingTeam, displayTeamA) -> CricketScorerEngine.formatScoreShort(s1)
                    s2 != null && sameTeam(s2.battingTeam, displayTeamA) -> CricketScorerEngine.formatScoreShort(s2)
                    else -> ""
                }
                val scoreB = when {
                    s1 != null && sameTeam(s1.battingTeam, displayTeamB) -> CricketScorerEngine.formatScoreShort(s1)
                    s2 != null && sameTeam(s2.battingTeam, displayTeamB) -> CricketScorerEngine.formatScoreShort(s2)
                    else -> ""
                }

                val statusLabel: String
                val statusColor: Color
                when {
                    record?.phase == MatchPhase.COMPLETED -> {
                        statusLabel = "COMPLETED"
                        statusColor = ext.okMint
                    }
                    record != null && record.phase != MatchPhase.NOT_STARTED -> {
                        statusLabel = "● LIVE"
                        statusColor = ext.badRed
                    }
                    match.winner.isNotBlank() -> {
                        statusLabel = "RESULT"
                        statusColor = ext.okMint
                    }
                    else -> {
                        statusLabel = "UPCOMING"
                        statusColor = ext.lavender
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ext.cardInner.copy(alpha = 0.7f))
                        .clickable { onOpenMatchCenter(item.index) }
                        .padding(10.dp)
                        .testTag("fixture_card_${item.index}"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = match.label.ifBlank { "Match ${item.index + 1}" },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDemo) ext.gold else ext.lavender
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isDemo) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = ext.gold.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = "DEMO · 5 OV",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ext.gold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = statusColor.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = shortTeamName(displayTeamA),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.End
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                TeamLogoImage(teamName = displayTeamA, size = 26.dp)
                            }
                            if (scoreA.isNotBlank()) {
                                Text(
                                    text = scoreA,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.gold
                                )
                            }
                        }

                        Text(
                            text = " vs ",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender.copy(alpha = 0.75f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TeamLogoImage(teamName = displayTeamB, size = 26.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = shortTeamName(displayTeamB),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            if (scoreB.isNotBlank()) {
                                Text(
                                    text = scoreB,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.gold
                                )
                            }
                        }
                    }

                    val resultText = when {
                        record != null && record.resultSummary.isNotBlank() -> "🏆 ${record.resultSummary}"
                        match.winner.isNotBlank() -> {
                            val sc = if (match.score.isNotBlank()) " (${match.score})" else ""
                            "✅ ${shortTeamName(match.winner)} jeeti$sc"
                        }
                        else -> ""
                    }
                    if (resultText.isNotBlank()) {
                        Text(
                            text = resultText,
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.winGreen,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ext.gold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (record == null || record.phase == MatchPhase.NOT_STARTED) {
                                        Icons.Default.PlayArrow
                                    } else {
                                        Icons.Default.Scoreboard
                                    },
                                    contentDescription = null,
                                    tint = ext.gold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when {
                                        record == null || record.phase == MatchPhase.NOT_STARTED ->
                                            if (isAdmin) "Score Live" else "Match Preview"
                                        record.phase == MatchPhase.COMPLETED -> "View Scorecard"
                                        else -> if (isAdmin) "Resume Scoring" else "Watch Live"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.gold
                                )
                            }
                        }
                    }
                }

                if (idx < matches.lastIndex) {
                    HorizontalDivider(
                        color = ext.borderPurple.copy(alpha = 0.65f),
                        modifier = Modifier.padding(vertical = 8.dp)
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ext.borderPurple)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Team",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.gold,
                    modifier = Modifier.weight(1.7f)
                )
                TableHeaderCell("M", Modifier.weight(0.45f))
                TableHeaderCell("W", Modifier.weight(0.45f))
                TableHeaderCell("L", Modifier.weight(0.45f))
                TableHeaderCell("NRR", Modifier.weight(0.75f))
                TableHeaderCell("Pts", Modifier.weight(0.55f))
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
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1.7f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TeamLogoImage(teamName = row.teamName, size = 22.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = row.teamName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        TableValueCell(row.played.toString(), Modifier.weight(0.45f))
                        TableValueCell(row.won.toString(), Modifier.weight(0.45f))
                        TableValueCell(row.lost.toString(), Modifier.weight(0.45f))
                        val nrrText = String.format(Locale.US, "%+.2f", row.nrr)
                        Text(
                            text = nrrText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (row.nrr >= 0) ext.okMint else ext.lavender,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.75f)
                        )
                        Text(
                            text = row.points.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.gold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.55f)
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
