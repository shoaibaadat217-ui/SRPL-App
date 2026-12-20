package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomMatchEntry
import com.example.data.model.CustomTeam
import com.example.data.model.CustomTournament
import com.example.data.model.MatchPhase
import com.example.data.model.PlayerLeaderboardEntry
import com.example.data.model.PointsRow
import com.example.data.model.shortTeamName
import com.example.ui.components.AddEditTeamDialog
import com.example.ui.components.ScheduleMatchDialog
import com.example.ui.components.TournamentRulesDialog
import com.example.ui.components.TournamentScorersDialog
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsUiState
import com.example.ui.viewmodel.GlobalTournamentsViewModel
import com.example.util.CricketScorerEngine
import java.util.Locale

@Composable
fun CustomTournamentScreen(
    tournament: CustomTournament,
    uiState: GlobalTournamentsUiState,
    viewModel: GlobalTournamentsViewModel,
    onOpenMatch: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ext = LocalSrplColors.current
    val context = LocalContext.current
    val isOwner = uiState.canManageTournament(tournament)
    val canScore = uiState.canScoreTournament(tournament)

    var selectedTab by rememberSaveable(tournament.id) { mutableIntStateOf(0) } // 0=Matches, 1=Table, 2=Teams, 3=Leaders
    var showTeamDialog by remember { mutableStateOf(false) }
    var editingTeam by remember { mutableStateOf<CustomTeam?>(null) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showScorersDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        floatingActionButton = {
            if (selectedTab == 0 && canScore) {
                FloatingActionButton(
                    onClick = { showScheduleDialog = true },
                    containerColor = ext.gold,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("custom_add_match_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Schedule match")
                }
            } else if (selectedTab == 2 && isOwner) {
                FloatingActionButton(
                    onClick = {
                        editingTeam = null
                        showTeamDialog = true
                    },
                    containerColor = ext.gold,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("custom_add_team_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add team")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to hub", tint = ext.gold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(tournament.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val meta = listOf(tournament.format.label, "${tournament.defaultOvers} Ov", tournament.city).filter { it.isNotBlank() }.joinToString(" · ")
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = ext.lavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (isOwner) {
                    IconButton(onClick = { showRulesDialog = true }) {
                        Icon(Icons.Default.Tune, contentDescription = "Edit rules", tint = ext.gold)
                    }
                    IconButton(onClick = { showScorersDialog = true }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Manage scorers", tint = ext.gold)
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete tournament", tint = ext.badRed)
                    }
                }
                IconButton(
                    onClick = {
                        val txt = buildString {
                            appendLine("🏆 ${tournament.name}")
                            appendLine("${tournament.format.label} · ${tournament.defaultOvers} Overs")
                            if (tournament.venue.isNotBlank() || tournament.city.isNotBlank()) {
                                appendLine("📍 ${listOf(tournament.venue, tournament.city).filter { it.isNotBlank() }.joinToString(", ")}")
                            }
                            appendLine("Teams: ${tournament.teams.size} · Matches: ${uiState.activeMatches.size}")
                        }
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, txt)
                                },
                                "Share Tournament"
                            )
                        )
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share tournament", tint = ext.lavender)
                }
            }

            if (uiState.statusMessage != null) {
                val tone = if (uiState.statusIsError) ext.badRed else ext.okMint
                Surface(
                    color = tone.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tone.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(uiState.statusMessage, color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::clearStatus) { Text("OK", color = tone) }
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ext.bgDeep,
                contentColor = ext.gold,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = ext.gold
                    )
                }
            ) {
                listOf("Matches", "Table", "Teams", "Leaders").forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == idx) ext.gold else ext.lavender
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> CustomMatchesTab(
                    tournament = tournament,
                    matches = uiState.activeMatches,
                    canScore = canScore,
                    onOpenMatch = onOpenMatch,
                    onDeleteMatch = { viewModel.deleteMatch(tournament, it) }
                )
                1 -> CustomPointsTableTab(rows = uiState.activePointsTable)
                2 -> CustomTeamsTab(
                    tournament = tournament,
                    isOwner = isOwner,
                    onEditTeam = {
                        editingTeam = it
                        showTeamDialog = true
                    },
                    onDeleteTeam = { viewModel.removeTeam(tournament, it.id) }
                )
                3 -> CustomLeadersTab(entries = uiState.activeLeaderboard.allPlayers)
            }
        }
    }

    if (showTeamDialog) {
        AddEditTeamDialog(
            initialTeam = editingTeam,
            onDismiss = { showTeamDialog = false },
            onSave = { tm ->
                showTeamDialog = false
                viewModel.addOrUpdateTeam(tournament, tm)
            }
        )
    }

    if (showScheduleDialog) {
        ScheduleMatchDialog(
            tournament = tournament,
            matchCount = uiState.activeMatches.size,
            onDismiss = { showScheduleDialog = false },
            onSchedule = { a, b, lbl, grp, time, ov ->
                showScheduleDialog = false
                viewModel.scheduleMatch(tournament, a, b, lbl, grp, time, ov)
            }
        )
    }

    if (showScorersDialog) {
        TournamentScorersDialog(
            tournament = tournament,
            onAddScorer = { viewModel.addScorerEmail(tournament, it) },
            onRemoveScorer = { viewModel.removeScorerEmail(tournament, it) },
            onDismiss = { showScorersDialog = false }
        )
    }

    if (showRulesDialog) {
        TournamentRulesDialog(
            tournament = tournament,
            onSave = { ov, rules, isPub ->
                showRulesDialog = false
                viewModel.updateTournamentRules(tournament, ov, rules, isPub)
            },
            onDismiss = { showRulesDialog = false }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = ext.cardElevated,
            title = { Text("Delete ${tournament.name}?", color = ext.badRed, fontWeight = FontWeight.Bold) },
            text = { Text("Yeh tournament aur uske details delete ho jayenge.", color = Color.White) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteTournament(tournament, onDeleted = onBack)
                    }
                ) { Text("Delete", color = ext.badRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel", color = ext.lavender) }
            }
        )
    }
}

@Composable
private fun CustomMatchesTab(
    tournament: CustomTournament,
    matches: List<CustomMatchEntry>,
    canScore: Boolean,
    onOpenMatch: (String) -> Unit,
    onDeleteMatch: (String) -> Unit
) {
    val ext = LocalSrplColors.current
    if (matches.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ext.gold.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                Text("Abhi koi match scheduled nahi", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    text = if (canScore) {
                        if (tournament.teams.size < 2) "Pehle Teams tab se kam se kam 2 teams add karein, fir '+' se match schedule karein."
                        else "Neeche '+' button se match add karke live scoring shuru karein!"
                    } else "Organizer match add karenge to yahan live dikhega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.lavender,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(matches, key = { it.matchId }) { entry ->
            val rec = entry.record
            val s1 = rec.innings1?.let { CricketScorerEngine.computeInnings(it, rec.maxOvers, rules = tournament.rules) }
            val s2 = rec.innings2?.let { CricketScorerEngine.computeInnings(it, rec.maxOvers, s1?.totalRuns?.plus(1), rules = tournament.rules) }
            val statusColor = when (rec.phase) {
                MatchPhase.INNINGS_1, MatchPhase.INNINGS_2 -> ext.okMint
                MatchPhase.INNINGS_BREAK -> ext.amber
                MatchPhase.COMPLETED -> ext.gold
                MatchPhase.NOT_STARTED -> ext.lavender
            }
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().clickable { onOpenMatch(entry.matchId) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, if (rec.phase == MatchPhase.INNINGS_1 || rec.phase == MatchPhase.INNINGS_2) ext.okMint.copy(alpha = 0.7f) else ext.borderPurple)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.label.ifBlank { "Match" }, style = MaterialTheme.typography.labelMedium, color = ext.gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Surface(color = statusColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                            val badge = when (rec.phase) {
                                MatchPhase.INNINGS_1, MatchPhase.INNINGS_2 -> "LIVE"
                                MatchPhase.INNINGS_BREAK -> "BREAK"
                                MatchPhase.COMPLETED -> "FINAL"
                                MatchPhase.NOT_STARTED -> "${rec.maxOvers} OV"
                            }
                            Text(badge, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                        if (canScore) {
                            IconButton(onClick = { onDeleteMatch(entry.matchId) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete match", tint = ext.lavender.copy(alpha = 0.75f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(shortTeamName(rec.teamAOverride), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        Text("VS", style = MaterialTheme.typography.labelSmall, color = ext.gold, modifier = Modifier.padding(horizontal = 8.dp))
                        Text(shortTeamName(rec.teamBOverride), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    }

                    if (s1 != null) {
                        val line1 = "${shortTeamName(s1.battingTeam)}: ${s1.totalRuns}/${s1.wickets} (${s1.oversDisplay})"
                        val line2 = s2?.let { "  ·  ${shortTeamName(it.battingTeam)}: ${it.totalRuns}/${it.wickets} (${it.oversDisplay})" }.orEmpty()
                        Text(line1 + line2, style = MaterialTheme.typography.labelMedium, color = ext.okMint, fontWeight = FontWeight.SemiBold)
                    } else if (entry.timeLabel.isNotBlank()) {
                        Text("Time: ${entry.timeLabel}  ·  Tap to start toss & scoring", style = MaterialTheme.typography.labelSmall, color = ext.lavender)
                    }

                    if (rec.resultSummary.isNotBlank()) {
                        Text(rec.resultSummary, style = MaterialTheme.typography.labelMedium, color = ext.gold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomPointsTableTab(rows: List<PointsRow>) {
    val ext = LocalSrplColors.current
    if (rows.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Teams add karne par Points Table & NRR yahan automatic calculate hoga.", color = ext.lavender, textAlign = TextAlign.Center)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text("TEAM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = ext.gold, modifier = Modifier.weight(2.2f))
                        Text("P", style = MaterialTheme.typography.labelSmall, color = ext.gold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                        Text("W", style = MaterialTheme.typography.labelSmall, color = ext.gold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                        Text("L", style = MaterialTheme.typography.labelSmall, color = ext.gold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                        Text("NRR", style = MaterialTheme.typography.labelSmall, color = ext.gold, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
                        Text("PTS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = ext.gold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                    }
                    HorizontalDivider(color = ext.borderPurple)
                    rows.forEachIndexed { idx, row ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${idx + 1}. ${row.teamName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(2.2f))
                            Text("${row.played}", style = MaterialTheme.typography.bodySmall, color = ext.lavender, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                            Text("${row.won}", style = MaterialTheme.typography.bodySmall, color = ext.okMint, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                            Text("${row.lost}", style = MaterialTheme.typography.bodySmall, color = ext.badRed, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                            val nrrStr = String.format(Locale.US, "%+.2f", row.nrr)
                            Text(nrrStr, style = MaterialTheme.typography.bodySmall, color = if (row.nrr >= 0) ext.okMint else ext.badRed, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
                            Text("${row.points}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = ext.gold, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                        }
                        if (idx != rows.lastIndex) HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomTeamsTab(
    tournament: CustomTournament,
    isOwner: Boolean,
    onEditTeam: (CustomTeam) -> Unit,
    onDeleteTeam: (CustomTeam) -> Unit
) {
    val ext = LocalSrplColors.current
    if (tournament.teams.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Groups, contentDescription = null, tint = ext.gold.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                Text("Abhi koi Team add nahi hui", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isOwner) "Neeche '+' button se apni teams aur 11-player squads paste/type karein." else "Owner abhi teams add kar rahe hain.",
                    color = ext.lavender,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(tournament.teams, key = { it.id.ifBlank { it.name } }) { tm ->
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, Color(tm.colorHex).copy(alpha = 0.6f))
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(tm.colorHex).copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(tm.name.take(2).uppercase(), color = Color(tm.colorHex), fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(tm.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        val cap = if (tm.captain.isNotBlank()) "Capt: ${tm.captain} · " else ""
                        Text("${cap}${tm.players.size} players · Grp ${tm.group}", style = MaterialTheme.typography.labelSmall, color = ext.lavender)
                    }
                    if (isOwner) {
                        IconButton(onClick = { onEditTeam(tm) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit team", tint = ext.gold)
                        }
                        IconButton(onClick = { onDeleteTeam(tm) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete team", tint = ext.badRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomLeadersTab(entries: List<PlayerLeaderboardEntry>) {
    val ext = LocalSrplColors.current
    val active = entries.sortedByDescending { it.mvpPoints }
    if (active.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Matches score hote hi Runs, Wickets aur MVP Leaders yahan dikhenge.", color = ext.lavender, textAlign = TextAlign.Center)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(active, key = { _, e -> e.key }) { idx, p ->
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, if (idx == 0 && p.mvpPoints > 0) ext.gold.copy(alpha = 0.7f) else ext.borderPurple.copy(alpha = 0.6f))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("#${idx + 1}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = if (idx < 3) ext.gold else ext.lavender, modifier = Modifier.width(34.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${p.teamName.ifBlank { "Player" }} · ${p.runs}R (${p.ballsFaced}B) · ${p.wickets}W", style = MaterialTheme.typography.labelSmall, color = ext.lavender)
                    }
                    Surface(color = ext.gold.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                        Text("${p.mvpPoints} MVP", color = ext.gold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }
}
