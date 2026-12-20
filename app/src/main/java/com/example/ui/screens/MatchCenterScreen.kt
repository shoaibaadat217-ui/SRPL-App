package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FixtureMatch
import com.example.data.model.MatchPhase
import com.example.data.model.TeamInfo
import com.example.data.model.shortTeamName
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.seed.SrplSeedData
import com.example.ui.components.LocalDisablePlayerPhotos
import com.example.ui.components.PlayerAvatarCircle
import com.example.ui.components.TeamLogoImage
import com.example.ui.components.resolvePhotoKey
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.TournamentUiState
import com.example.ui.viewmodel.TournamentViewModel
import com.example.util.CricketScorerEngine

@Composable
fun MatchCenterScreen(
    matchIndex: Int,
    uiState: TournamentUiState,
    viewModel: TournamentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val context = LocalContext.current
    val fixture = uiState.matches.getOrNull(matchIndex)
    val matchId = viewModel.matchIdFor(matchIndex)
    val isDemoMatch = SrplSeedData.isDemoMatchId(matchId) || fixture?.group.equals("DEMO", ignoreCase = true)
    val matchTeams = if (isDemoMatch) SrplSeedData.demoTeams else uiState.teams
    val defaultMaxOvers = if (isDemoMatch) 5 else 4
    val effectivePhotos = if (isDemoMatch) emptyMap() else uiState.playerPhotosByKey
    val record = uiState.scoredMatches[matchId]
    val canEdit = viewModel.canEditMatch(record)

    var selectedTab by rememberSaveable(matchId) { mutableIntStateOf(0) } // 0=Live, 1=Summary, 2=Scorecard, 3=Overs
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    CompositionLocalProvider(LocalDisablePlayerPhotos provides isDemoMatch) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to fixtures",
                    tint = ext.gold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                val teamA = record?.teamAOverride?.takeIf { it.isNotBlank() } ?: fixture?.teamA.orEmpty()
                val teamB = record?.teamBOverride?.takeIf { it.isNotBlank() } ?: fixture?.teamB.orEmpty()
                Text(
                    text = "${shortTeamName(teamA)} vs ${shortTeamName(teamB)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = fixture?.label?.ifBlank { "SRPL Season 4" } ?: "SRPL Season 4",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.lavender
                )
            }
            if (record != null && record.innings1 != null) {
                IconButton(
                    onClick = {
                        val text = CricketScorerEngine.buildShareableScorecard(record)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Scorecard"))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share scorecard",
                        tint = ext.gold
                    )
                }
                if (canEdit) {
                    IconButton(onClick = { showResetDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset match scorecard",
                            tint = ext.lavender
                        )
                    }
                }
            }
        }

        if (uiState.actionError != null) {
            Surface(
                color = ext.badDeep.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, ext.badRed),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.actionError,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::clearActionError) {
                        Text("Dismiss", color = ext.gold)
                    }
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = ext.bgDeep,
            contentColor = ext.gold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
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
                if (record == null || record.phase == MatchPhase.NOT_STARTED) {
                    if (uiState.isTournamentAdmin) {
                        MatchSetupView(
                            defaultTeamA = fixture?.teamA.orEmpty(),
                            defaultTeamB = fixture?.teamB.orEmpty(),
                            allTeams = matchTeams,
                            maxOvers = defaultMaxOvers,
                            onStartMatch = { tA, tB, tossW, tossD, s, ns, b ->
                                viewModel.startMatch(
                                    matchId = matchId,
                                    teamA = tA,
                                    teamB = tB,
                                    tossWinner = tossW,
                                    tossDecision = tossD,
                                    openingStriker = s,
                                    openingNonStriker = ns,
                                    openingBowler = b,
                                    maxOvers = defaultMaxOvers
                                )
                            }
                        )
                    } else {
                        MatchUpcomingViewerCard(
                            fixture = fixture,
                            allTeams = matchTeams,
                            playerPhotosByKey = effectivePhotos
                        )
                    }
                } else {
                    LiveScorerView(
                        record = record,
                        allTeams = matchTeams,
                        playerPhotosByKey = effectivePhotos,
                        canEdit = canEdit,
                        isAdmin = uiState.isTournamentAdmin,
                        onTakeOverScoring = { viewModel.takeOverMatchScoring(matchId) },
                        onRecordBall = { r, exT, exR, isW, dType, outB, fldr, nxt, fldr2, dirHit ->
                            viewModel.recordBall(matchId, r, exT, exR, isW, dType, outB, fldr, nxt, fldr2, dirHit)
                        },
                        onUndoBall = { viewModel.undoLastBall(matchId) },
                        onSwapStrike = { viewModel.swapStrike(matchId) },
                        onSelectNewBowler = { viewModel.selectNewBowler(matchId, it) },
                        onStartSecondInnings = { s, ns, b ->
                            viewModel.startSecondInnings(matchId, s, ns, b)
                        },
                        onEndInningsEarly = { viewModel.endInningsEarly(matchId) },
                        onSetManOfTheMatch = { viewModel.setManOfTheMatch(matchId, it) },
                        onSetBowlingPowerplayOver = { overNum ->
                            viewModel.setBowlingPowerplayOver(matchId, overNum)
                        }
                    )
                }
            }
            1 -> MatchSummaryTabView(record = record, playerPhotosByKey = effectivePhotos)
            2 -> ScorecardTabView(record = record, allTeams = matchTeams, playerPhotosByKey = effectivePhotos)
            3 -> OversTabView(record = record, playerPhotosByKey = effectivePhotos)
        }
    }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Match Scorecard?") },
            text = { Text("Is match ka saara live score aur scorecard data reset ho jayega.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetMatchScorecard(matchId)
                    showResetDialog = false
                }) { Text("Reset", color = ext.badRed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun MatchUpcomingViewerCard(
    fixture: FixtureMatch?,
    allTeams: List<TeamInfo>,
    playerPhotosByKey: Map<String, String>
) {
    val ext = LocalSrplColors.current
    val teamA = fixture?.teamA.orEmpty()
    val teamB = fixture?.teamB.orEmpty()
    val squadA = CricketScorerEngine.getSquadForTeam(teamA, allTeams)
    val squadB = CricketScorerEngine.getSquadForTeam(teamB, allTeams)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
            border = BorderStroke(1.dp, ext.borderPurple)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TeamLogoImage(teamName = teamA, size = 50.dp, isCircle = true)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(shortTeamName(teamA), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Text("VS", style = MaterialTheme.typography.headlineMedium, color = ext.gold)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TeamLogoImage(teamName = teamB, size = 50.dp, isCircle = true)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(shortTeamName(teamB), style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.cardInner,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = ext.gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Match abhi shuru nahi hua hai. Sirf Tournament Admin toss aur live scoring shuru kar sakte hain.",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
            border = BorderStroke(1.dp, ext.borderPurple)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("PROBABLE SQUADS", style = MaterialTheme.typography.labelLarge, color = ext.gold)
                HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(shortTeamName(teamA), style = MaterialTheme.typography.titleSmall, color = ext.gold)
                        squadA.forEach { p ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayerAvatarCircle(
                                    name = p,
                                    photoId = resolvePhotoKey(p, playerPhotosByKey),
                                    size = 22.dp,
                                    borderColor = ext.gold.copy(alpha = 0.6f)
                                )
                                Text(p, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(shortTeamName(teamB), style = MaterialTheme.typography.titleSmall, color = ext.gold)
                        squadB.forEach { p ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayerAvatarCircle(
                                    name = p,
                                    photoId = resolvePhotoKey(p, playerPhotosByKey),
                                    size = 22.dp,
                                    borderColor = ext.gold.copy(alpha = 0.6f)
                                )
                                Text(p, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
