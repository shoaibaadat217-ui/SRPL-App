package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.data.model.shortTeamName
import com.example.data.repository.SrplRepository
import com.example.data.seed.SrplSeedData
import com.example.ui.components.PlayerPhotoBox
import com.example.ui.components.TeamLogoImage
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.AuctionUiState
import com.example.util.SrplFormatters

@Composable
fun AuctionLiveScreen(
    uiState: AuctionUiState,
    repository: SrplRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ext = LocalSrplColors.current
    val st = uiState.state.settings
    val cur = uiState.state.cur
    val curPlayer = uiState.currentPlayer
    val spin = uiState.state.spin
    val stamp = uiState.state.stamp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ext.heroTop.copy(alpha = 0.6f),
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Exit projector screen",
                    tint = ext.gold
                )
            }
            AsyncImage(
                model = "file:///android_asset/logo.png",
                contentDescription = "SRPL logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(38.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "STAR BOYS PREMIER LEAGUE · SEASON 4 · AUCTION",
                style = MaterialTheme.typography.titleMedium,
                color = ext.gold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Main Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                spin != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Surface(
                            color = ext.gold,
                            shape = RoundedCornerShape(30.dp)
                        ) {
                            Text(
                                text = "SLOT ${spin.slot.ifBlank { "Sab" }} · SPIN",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
                            )
                        }

                        val scale by animateFloatAsState(
                            targetValue = if (uiState.spinWon) 1.05f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "reel_scale"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(scale)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.Black.copy(alpha = 0.48f))
                                .border(
                                    width = 4.dp,
                                    color = if (uiState.spinWon) ext.okMint else ext.gold,
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .padding(vertical = 36.dp, horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = uiState.spinDisplayName.ifBlank { spin.seq.firstOrNull().orEmpty() },
                                style = MaterialTheme.typography.displayLarge,
                                color = if (uiState.spinWon) ext.okMint else Color.White,
                                textAlign = TextAlign.Center
                            )
                        }

                        Text(
                            text = "Kiska number aayega...",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.lavender
                        )
                    }
                }

                uiState.state.view == "rosters" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(uiState.teams.size) { idx ->
                            val team = uiState.teams[idx]
                            val stat = uiState.teamStat(team)
                            val mentor = SrplSeedData.mentors[shortTeamName(team.name).lowercase()]
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.cardInner,
                                border = BorderStroke(2.dp, team.color)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TeamLogoImage(teamName = team.name, size = 34.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = shortTeamName(team.name),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = team.color
                                            )
                                            Text(
                                                text = "Captain: ${team.captain}" + (mentor?.let { " · Mentor: $it" } ?: ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.lavender
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = SrplFormatters.formatInr(stat.balance),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ext.gold
                                            )
                                            Text(
                                                text = "${stat.count}/${st.perTeam}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.lavender
                                            )
                                        }
                                    }
                                    if (stat.soldPlayers.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                        stat.soldPlayers.forEach { (player, price) ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 3.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = player.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = SrplFormatters.formatInr(price),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ext.gold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                cur != null && curPlayer != null -> {
                    val leadTeam = cur.team?.let { name -> uiState.teams.find { it.name == name } }
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWide = maxWidth > 620.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerPhotoBox(
                                    name = curPlayer.name,
                                    photoId = curPlayer.photo,
                                    assetModel = repository.resolvePlayerPhotoModel(curPlayer.photo),
                                    driveFallbackUrl = repository.resolvePlayerFallbackUrl(curPlayer.photo),
                                    cornerRadius = 20.dp,
                                    initialsSizeSp = 64f,
                                    modifier = Modifier
                                        .size(width = 260.dp, height = 320.dp)
                                        .border(3.dp, ext.gold, RoundedCornerShape(20.dp))
                                )
                                LivePlayerInfoColumn(
                                    player = curPlayer,
                                    currentBid = if (cur.team != null) cur.bid else st.base,
                                    hasBid = cur.team != null,
                                    leadTeamName = leadTeam?.name,
                                    leadTeamColor = leadTeam?.color,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                PlayerPhotoBox(
                                    name = curPlayer.name,
                                    photoId = curPlayer.photo,
                                    assetModel = repository.resolvePlayerPhotoModel(curPlayer.photo),
                                    driveFallbackUrl = repository.resolvePlayerFallbackUrl(curPlayer.photo),
                                    cornerRadius = 18.dp,
                                    initialsSizeSp = 54f,
                                    modifier = Modifier
                                        .size(210.dp)
                                        .border(3.dp, ext.gold, RoundedCornerShape(18.dp))
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                LivePlayerInfoColumn(
                                    player = curPlayer,
                                    currentBid = if (cur.team != null) cur.bid else st.base,
                                    hasBid = cur.team != null,
                                    leadTeamName = leadTeam?.name,
                                    leadTeamColor = leadTeam?.color,
                                    centerAlign = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                stamp != null -> {
                    val isSold = stamp.type == "sold"
                    val stampColor = if (isSold) ext.okMint else ext.badRed
                    val teamObj = stamp.team?.let { n -> uiState.teams.find { it.name == n } }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerPhotoBox(
                            name = stamp.name,
                            photoId = stamp.photo,
                            assetModel = repository.resolvePlayerPhotoModel(stamp.photo),
                            driveFallbackUrl = repository.resolvePlayerFallbackUrl(stamp.photo),
                            cornerRadius = 18.dp,
                            initialsSizeSp = 48f,
                            modifier = Modifier
                                .size(190.dp)
                                .border(3.dp, stampColor, RoundedCornerShape(18.dp))
                        )
                        Box(
                            modifier = Modifier
                                .rotate(-6f)
                                .border(5.dp, stampColor, RoundedCornerShape(16.dp))
                                .padding(horizontal = 24.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isSold) "SOLD!" else "UNSOLD",
                                style = MaterialTheme.typography.displayLarge,
                                fontSize = 48.sp,
                                color = stampColor
                            )
                        }
                        Text(
                            text = stamp.name,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        if (isSold && !stamp.team.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "→ ",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = teamObj?.color ?: Color.White
                                )
                                TeamLogoImage(teamName = stamp.team, size = 38.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = shortTeamName(stamp.team),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = teamObj?.color ?: Color.White
                                )
                            }
                            Text(
                                text = SrplFormatters.formatInr(stamp.price),
                                style = MaterialTheme.typography.displayLarge,
                                color = ext.gold
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = "file:///android_asset/logo.png",
                            contentDescription = "SRPL logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(160.dp)
                        )
                        Text(
                            text = "SRPL SEASON 4",
                            style = MaterialTheme.typography.displayLarge,
                            color = ext.gold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Player Auction · agla player aa raha hai...",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.lavender,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom 6-Team Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            uiState.teams.chunked(3).forEach { rowTeams ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowTeams.forEach { team ->
                        val stat = uiState.teamStat(team)
                        val isLead = cur != null && cur.team == team.name
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isLead) team.color else ext.cardInner)
                                .border(
                                    width = 1.dp,
                                    color = team.color.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TeamLogoImage(teamName = team.name, size = 18.dp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = shortTeamName(team.name),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLead) ext.bgDeep else team.color,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = SrplFormatters.formatInr(stat.balance),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isLead) ext.bgDeep else Color.White
                            )
                            Text(
                                text = "${stat.count}/${st.perTeam} players",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLead) ext.bgDeep else ext.lavender
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LivePlayerInfoColumn(
    player: com.example.data.model.AuctionPlayer,
    currentBid: Int,
    hasBid: Boolean,
    leadTeamName: String?,
    leadTeamColor: Color?,
    modifier: Modifier = Modifier,
    centerAlign: Boolean = false
) {
    val ext = LocalSrplColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = if (centerAlign) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, if (centerAlign) Alignment.CenterHorizontally else Alignment.Start)
        ) {
            if (player.category.isNotBlank()) {
                Surface(color = ext.gold, shape = RoundedCornerShape(30.dp)) {
                    Text(
                        text = player.category.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
            if (player.slot.isNotBlank()) {
                Surface(color = Color.White, shape = RoundedCornerShape(30.dp)) {
                    Text(
                        text = "SLOT ${player.slot}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Text(
            text = player.name,
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
            textAlign = if (centerAlign) TextAlign.Center else TextAlign.Start
        )

        val meta = buildString {
            if (player.jerseyName.isNotBlank()) append("Jersey: ${player.jerseyName}")
            if (player.jerseyNumber.isNotBlank()) append(" #${player.jerseyNumber}")
            if (player.previousTeam.isNotBlank()) append(" · Pichhla: ${player.previousTeam}")
        }
        if (meta.isNotBlank()) {
            Text(
                text = meta,
                style = MaterialTheme.typography.bodyMedium,
                color = ext.lavender,
                textAlign = if (centerAlign) TextAlign.Center else TextAlign.Start
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Black.copy(alpha = 0.4f),
            border = BorderStroke(2.dp, ext.gold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = if (centerAlign) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Text(
                    text = if (hasBid) "CURRENT BID" else "BASE PRICE",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.lavender,
                    letterSpacing = 1.5.sp
                )
                AnimatedContent(targetState = currentBid, label = "bid_anim") { amount ->
                    Text(
                        text = SrplFormatters.formatInr(amount),
                        style = MaterialTheme.typography.displayLarge,
                        fontSize = 48.sp,
                        color = ext.gold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (leadTeamName != null) {
                        TeamLogoImage(teamName = leadTeamName, size = 34.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = shortTeamName(leadTeamName),
                            style = MaterialTheme.typography.headlineMedium,
                            color = leadTeamColor ?: Color.White
                        )
                    } else {
                        Text(
                            text = "Koi bid nahi...",
                            style = MaterialTheme.typography.titleLarge,
                            color = ext.lavender
                        )
                    }
                }
            }
        }
    }
}
