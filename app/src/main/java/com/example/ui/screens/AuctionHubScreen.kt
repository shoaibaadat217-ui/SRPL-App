package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AuctionMode
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.AuctionUiState

@Composable
fun AuctionHubScreen(
    uiState: AuctionUiState,
    onSelectMode: (AuctionMode) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(title = "SRPL Player Auction")
                Text(
                    text = "Total ${uiState.players.size} players • Baaki ${uiState.pendingPlayers.size} • Sold ${uiState.soldCount} • Unsold ${uiState.unsoldCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.lavender
                )
            }
        }

        item {
            Column(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuctionModeCard(
                    title = "Captain Live View",
                    subtitle = "Apni team select karo — purse, max bid, apni squad aur baaki slots live dekho. Login ki zaroorat nahi.",
                    badge = "CAPTAINS · LIVE",
                    icon = Icons.Default.Groups,
                    accentColor = ext.okMint,
                    onClick = { onSelectMode(AuctionMode.CAPTAIN) },
                    testTag = "mode_captain_card"
                )
                AuctionModeCard(
                    title = "Live Projector Screen",
                    subtitle = "Full-screen auction display — active player photo, spin reel, SOLD/UNSOLD stamp aur 6-team purse strip.",
                    badge = "PUBLIC · SCREEN",
                    icon = Icons.Default.LiveTv,
                    accentColor = ext.gold,
                    onClick = { onSelectMode(AuctionMode.SCREEN) },
                    testTag = "mode_screen_card"
                )
                AuctionModeCard(
                    title = "Auction Control Panel",
                    subtitle = "Auctioneer dashboard — slot spin, team bids, SOLD/UNSOLD, undo, settings, aur WhatsApp/CSV export (Login required).",
                    badge = if (uiState.isAuthenticated) "UNLOCKED" else "ADMIN LOGIN",
                    icon = Icons.Default.AdminPanelSettings,
                    accentColor = ext.amber,
                    onClick = { onSelectMode(AuctionMode.CONTROL) },
                    testTag = "mode_control_card"
                )
            }
        }
    }
}

@Composable
private fun AuctionModeCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val ext = LocalSrplColors.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.16f),
                modifier = Modifier.size(52.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = accentColor.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.lavender
                )
            }
        }
    }
}
