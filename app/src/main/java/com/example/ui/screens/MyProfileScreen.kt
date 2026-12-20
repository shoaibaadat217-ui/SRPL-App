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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsUiState
import com.example.ui.viewmodel.TournamentUiState

@Composable
fun MyProfileScreen(
    srplState: TournamentUiState,
    globalState: GlobalTournamentsUiState,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val displayName = globalState.currentUserName.ifBlank {
        globalState.currentUserEmail.substringBefore("@").ifBlank { "Cricketer" }
    }
    val initial = displayName.take(1).uppercase()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 16.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.5f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(ext.heroTop.copy(alpha = 0.45f), ext.cardElevated)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(ext.gold),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initial, color = MaterialTheme.colorScheme.onPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(displayName, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(globalState.currentUserEmail, style = MaterialTheme.typography.bodySmall, color = ext.lavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Surface(color = ext.okMint.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = ext.okMint, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (srplState.isPrimaryOwner) "PLATFORM OWNER · SRPL ADMIN"
                                        else if (srplState.isTournamentAdmin) "ASSIGNED SCORER"
                                        else "PLAYER / ORGANIZER",
                                        color = ext.okMint,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Snapshot Stats Row
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatBox("My Leagues", "${globalState.myTournaments.size}", ext.gold, Modifier.weight(1f))
                ProfileStatBox("Scoring", "${globalState.assignedTournaments.size + if (srplState.isTournamentAdmin) 1 else 0}", ext.okMint, Modifier.weight(1f))
                ProfileStatBox("Public", "${globalState.publicTournaments.size + 1}", ext.lavender, Modifier.weight(1f))
            }
        }

        // SRPL Season 4 Live Totals Card
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ext.gold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("SRPL Season 4 Snapshot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MiniMetric("Matches Scored", "${srplState.leaderboard.scoredMatchesCount}")
                        MiniMetric("Total Runs", "${srplState.leaderboard.totalTournamentRuns}")
                        MiniMetric("Wickets", "${srplState.leaderboard.totalTournamentWickets}")
                        MiniMetric("Sixes", "${srplState.leaderboard.totalSixes}")
                    }
                }
            }
        }

        // Transparent Cost-to-Cost Roadmap Card
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.okMint.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = ext.okMint, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cost-to-Cost Plan (Rival Killer)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ext.okMint)
                    }
                    PlanRow("Testing Phase (Current)", "₹0 · Unlimited Free", true)
                    PlanRow("Players & Viewers", "₹0 Forever · Ad-Free", true)
                    PlanRow("Tournament Pass (Future)", "₹29–₹49 / Tournament", false)
                    PlanRow("Mega League Pass (50+ M)", "₹99 / Tournament", false)
                    HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.5f))
                    Text(
                        text = "Abhi APK se full free testing chalegi. Dec 24 SRPL live complete hone ke baad Play Store launch ke liye sab ready hai.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, ext.badRed.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.badRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().height(50.dp).testTag("profile_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProfileStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = ext.lavender)
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = LocalSrplColors.current.gold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = LocalSrplColors.current.lavender)
    }
}

@Composable
private fun PlanRow(title: String, price: String, active: Boolean) {
    val ext = LocalSrplColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (active) ext.okMint else ext.lavender.copy(alpha = 0.5f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.weight(1f))
        Text(price, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (active) ext.okMint else ext.gold)
    }
}
