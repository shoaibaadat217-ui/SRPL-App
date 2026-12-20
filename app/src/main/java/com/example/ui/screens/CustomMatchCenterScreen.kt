package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomMatchEntry
import com.example.data.model.CustomTournament
import com.example.data.model.MatchPhase
import com.example.data.model.shortTeamName
import com.example.ui.components.LocalDisablePlayerPhotos
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsUiState
import com.example.ui.viewmodel.GlobalTournamentsViewModel
import com.example.util.CricketScorerEngine

@Composable
fun CustomMatchCenterScreen(
    tournament: CustomTournament,
    matchEntry: CustomMatchEntry,
    uiState: GlobalTournamentsUiState,
    viewModel: GlobalTournamentsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ext = LocalSrplColors.current
    val context = LocalContext.current
    val record = matchEntry.record
    val allTeams = tournament.teamInfos()
    val canEdit = uiState.canScoreTournament(tournament)

    var selectedTab by rememberSaveable(matchEntry.matchId) { mutableIntStateOf(0) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    CompositionLocalProvider(LocalDisablePlayerPhotos provides true) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ext.inkNavy)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${shortTeamName(record.teamAOverride)} vs ${shortTeamName(record.teamBOverride)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.inkNavy,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tournament.name} · ${matchEntry.label.ifBlank { "${record.maxOvers} Overs" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (record.innings1 != null) {
                    IconButton(
                        onClick = {
                            val txt = CricketScorerEngine.buildShareableScorecard(record)
                            context.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, txt)
                                    },
                                    "Share Scorecard"
                                )
                            )
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share scorecard", tint = ext.gold)
                    }
                    if (canEdit) {
                        IconButton(onClick = { showResetDialog = true }) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset match", tint = ext.lavender)
                        }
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
                listOf("Live", "Summary", "Scorecard", "Overs").forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == idx) ext.gold else ext.lavender,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (record.phase == MatchPhase.NOT_STARTED || record.innings1 == null) {
                        if (canEdit) {
                            MatchSetupView(
                                defaultTeamA = record.teamAOverride,
                                defaultTeamB = record.teamBOverride,
                                allTeams = allTeams,
                                maxOvers = record.maxOvers,
                                onStartMatch = { tA, tB, tossW, tossD, s, ns, b ->
                                    viewModel.startMatch(tournament, matchEntry, tA, tB, tossW, tossD, s, ns, b)
                                }
                            )
                        } else {
                            MatchUpcomingViewerCard(
                                fixture = matchEntry.toFixtureMatch(),
                                allTeams = allTeams,
                                playerPhotosByKey = emptyMap()
                            )
                        }
                    } else {
                        LiveScorerView(
                            record = record,
                            allTeams = allTeams,
                            playerPhotosByKey = emptyMap(),
                            canEdit = canEdit,
                            isAdmin = canEdit,
                            onTakeOverScoring = {},
                            onRecordBall = { r, exT, exR, isW, dType, outB, fldr, nxt, fldr2, dirHit ->
                                viewModel.recordBall(tournament, matchEntry, r, exT, exR, isW, dType, outB, fldr, nxt, fldr2, dirHit)
                            },
                            onUndoBall = { viewModel.undoLastBall(tournament, matchEntry) },
                            onSwapStrike = { viewModel.swapStrike(tournament, matchEntry) },
                            onSelectNewBowler = { viewModel.selectNewBowler(tournament, matchEntry, it) },
                            onStartSecondInnings = { s, ns, b ->
                                viewModel.startSecondInnings(tournament, matchEntry, s, ns, b)
                            },
                            onEndInningsEarly = { viewModel.endInningsEarly(tournament, matchEntry) },
                            onSetManOfTheMatch = { viewModel.setManOfTheMatch(tournament, matchEntry, it) },
                            onSetBowlingPowerplayOver = { ov ->
                                viewModel.setBowlingPowerplayOver(tournament, matchEntry, ov)
                            },
                            rules = tournament.rules
                        )
                    }
                }
                1 -> MatchSummaryTabView(
                    record = record,
                    playerPhotosByKey = emptyMap()
                )
                2 -> ScorecardTabView(
                    record = record,
                    allTeams = allTeams,
                    playerPhotosByKey = emptyMap(),
                    rules = tournament.rules
                )
                3 -> OversTabView(
                    record = record,
                    playerPhotosByKey = emptyMap(),
                    rules = tournament.rules
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = Color.White,
            title = { Text("Reset Match Scorecard?", color = ext.inkNavy, fontWeight = FontWeight.Bold) },
            text = { Text("All balls and scores will be cleared so you can restart from the toss.", color = ext.inkMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetMatchScorecard(tournament, matchEntry)
                    }
                ) { Text("Reset", color = ext.badRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel", color = ext.lavender) }
            }
        )
    }
}
