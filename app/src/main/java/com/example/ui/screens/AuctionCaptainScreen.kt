package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.model.shortTeamName
import com.example.data.repository.SrplRepository
import com.example.data.seed.SrplSeedData
import com.example.ui.components.PlayerPhotoBox
import com.example.ui.components.TeamLogoImage
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.AuctionUiState
import com.example.util.SrplFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuctionCaptainScreen(
    uiState: AuctionUiState,
    repository: SrplRepository,
    onSelectTeam: (String) -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ext = LocalSrplColors.current
    val st = uiState.state.settings
    val me = uiState.teams.find {
        shortTeamName(it.name).equals(uiState.selectedCaptainTeam, ignoreCase = true)
    }

    if (me == null) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = ext.gold
                            )
                        }
                        Text(
                            text = "🏏 SRPL Auction",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ext.gold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                        border = BorderStroke(1.dp, ext.borderPurple)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Apni team chuno:",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            uiState.teams.forEach { team ->
                                val short = shortTeamName(team.name)
                                Surface(
                                    onClick = { onSelectTeam(short) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = ext.cardInner,
                                    border = BorderStroke(2.dp, team.color),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("select_captain_$short")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        TeamLogoImage(teamName = team.name, size = 30.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "$short (${team.captain})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = team.color
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val myStat = uiState.teamStat(me)
    val cur = uiState.state.cur
    val curPlayer = uiState.currentPlayer
    val spin = uiState.state.spin
    val stamp = uiState.state.stamp
    val isLive = (System.currentTimeMillis() - uiState.captainLastOkMs) < 15_000L
    val mentor = SrplSeedData.mentors[shortTeamName(me.name).lowercase()]
    var expandedTeams by rememberSaveable { mutableStateOf(setOf<String>()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Captain Header
        item {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = ext.gold
                        )
                    }
                    TextButton(onClick = { onSelectTeam("") }) {
                        Text("Change Team", color = ext.gold)
                    }
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.borderPurple)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(84.dp)
                                .background(me.color)
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                TeamLogoImage(teamName = me.name, size = 40.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = shortTeamName(me.name),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = me.color
                                    )
                                    Text(
                                        text = "C: ${me.captain}" + (mentor?.let { " · M: $it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isLive) "🟢 Live" else "🟠 Syncing...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isLive) ext.okMint else ext.amber
                                )
                                if (uiState.captainRemoteTs > 0L) {
                                    Text(
                                        text = SrplFormatters.formatTime(uiState.captainRemoteTs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3 Stat Cards
        item {
            Row(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CaptainStatCard("Bacha purse", SrplFormatters.formatInr(myStat.balance), Modifier.weight(1f))
                CaptainStatCard("Players", "${myStat.count}/${st.perTeam}", Modifier.weight(1f))
                CaptainStatCard("Max bid", SrplFormatters.formatInr(myStat.maxBid), Modifier.weight(1f))
            }
        }

        // Abhi auction me
        item {
            Card(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ABHI AUCTION ME",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.gold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    when {
                        spin != null -> {
                            Text(
                                text = "🎡 Slot ${spin.slot.ifBlank { "Sab" }} ka spin chal raha hai...",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        cur != null && curPlayer != null -> {
                            val leadTeam = cur.team?.let { n -> uiState.teams.find { it.name == n } }
                            val isMine = cur.team == me.name
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PlayerPhotoBox(
                                    name = curPlayer.name,
                                    photoId = curPlayer.photo,
                                    assetModel = repository.resolvePlayerPhotoModel(curPlayer.photo),
                                    driveFallbackUrl = repository.resolvePlayerFallbackUrl(curPlayer.photo),
                                    modifier = Modifier.size(width = 90.dp, height = 112.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = curPlayer.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    val sub = buildString {
                                        if (curPlayer.category.isNotBlank()) append(curPlayer.category)
                                        if (curPlayer.slot.isNotBlank()) append(" · Slot ${curPlayer.slot}")
                                        if (curPlayer.jerseyNumber.isNotBlank()) append(" · #${curPlayer.jerseyNumber}")
                                    }
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.lavender
                                        )
                                    }
                                    Text(
                                        text = SrplFormatters.formatInr(if (cur.team != null) cur.bid else st.base),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = ext.gold
                                    )
                                    Text(
                                        text = when {
                                            isMine -> "✅ Aapki team sabse upar!"
                                            leadTeam != null -> "→ ${shortTeamName(leadTeam.name)}"
                                            else -> "Abhi koi bid nahi (base price)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = leadTeam?.color ?: ext.lavender
                                    )
                                }
                            }
                        }
                        stamp != null -> {
                            val isSold = stamp.type == "sold"
                            Text(
                                text = if (isSold && !stamp.team.isNullOrBlank()) {
                                    "🔨 SOLD: ${stamp.name} → ${shortTeamName(stamp.team)} · ${SrplFormatters.formatInr(stamp.price)}"
                                } else {
                                    "✖ UNSOLD: ${stamp.name}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSold) ext.okMint else ext.badRed
                            )
                        }
                        else -> {
                            Text(
                                text = "Agla player aa raha hai...",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.lavender
                            )
                        }
                    }
                }
            }
        }

        // Meri team ke players
        item {
            Card(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "MERI TEAM KE PLAYERS",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.gold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (myStat.soldPlayers.isEmpty()) {
                        Text(
                            text = "Abhi koi player nahi liya.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.lavender
                        )
                    } else {
                        myStat.soldPlayers.forEachIndexed { idx, (player, price) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlayerPhotoBox(
                                    name = player.name,
                                    photoId = player.photo,
                                    assetModel = repository.resolvePlayerPhotoModel(player.photo),
                                    driveFallbackUrl = repository.resolvePlayerFallbackUrl(player.photo),
                                    cornerRadius = 8.dp,
                                    initialsSizeSp = 13f,
                                    modifier = Modifier.size(width = 38.dp, height = 46.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = player.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    if (player.category.isNotBlank()) {
                                        Text(
                                            text = player.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.lavender
                                        )
                                    }
                                }
                                Text(
                                    text = SrplFormatters.formatInr(price),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ext.gold
                                )
                            }
                            if (idx < myStat.soldPlayers.lastIndex) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            }
                        }
                    }
                }
            }
        }

        // Saari teams
        item {
            Card(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SAARI TEAMS (TAP KARKE PLAYERS DEKHO)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.gold
                    )
                    uiState.teams.forEach { team ->
                        val stat = uiState.teamStat(team)
                        val isMe = team.name == me.name
                        val isOpen = expandedTeams.contains(team.name)
                        val m = SrplSeedData.mentors[shortTeamName(team.name).lowercase()]
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ext.cardInner)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedTeams = if (isOpen) {
                                            expandedTeams - team.name
                                        } else {
                                            expandedTeams + team.name
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(36.dp)
                                        .background(team.color, RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TeamLogoImage(teamName = team.name, size = 26.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shortTeamName(team.name) + if (isMe) " (aap)" else "",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = team.color
                                    )
                                    Text(
                                        text = "C: ${team.captain}" + (m?.let { " · M: $it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = SrplFormatters.formatInr(stat.balance),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.gold
                                    )
                                    Text(
                                        text = "${stat.count}/${st.perTeam} players",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                                Icon(
                                    imageVector = if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle team squad",
                                    tint = ext.gold
                                )
                            }
                            AnimatedVisibility(visible = isOpen) {
                                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) {
                                    if (stat.soldPlayers.isEmpty()) {
                                        Text("—", style = MaterialTheme.typography.labelMedium, color = ext.lavender)
                                    } else {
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
                                                    style = MaterialTheme.typography.labelLarge,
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
            }
        }

        // Baaki players by Slot
        item {
            Card(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "BAAKI PLAYERS (${uiState.pendingPlayers.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.gold
                    )
                    if (uiState.pendingPlayers.isEmpty()) {
                        Text(
                            text = "Sab ho gaye 🎉",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.lavender
                        )
                    } else {
                        uiState.slotList().forEach { slot ->
                            val list = uiState.pendingIn(slot)
                            if (list.isNotEmpty()) {
                                Text(
                                    text = "Slot ${slot.ifBlank { "Sab" }} (${list.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.gold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    list.forEach { p ->
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = ext.cardInner,
                                            border = BorderStroke(1.dp, ext.borderPurple)
                                        ) {
                                            Text(
                                                text = p.name + if (p.category.isNotBlank()) " · ${p.category}" else "",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Ye screen khud update hoti hai. Bid sirf auctioneer lagata hai.",
                style = MaterialTheme.typography.labelSmall,
                color = ext.lavender,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CaptainStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ext.lavender,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = ext.gold,
                textAlign = TextAlign.Center
            )
        }
    }
}
