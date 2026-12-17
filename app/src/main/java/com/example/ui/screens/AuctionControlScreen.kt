package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.data.model.AuctionSettings
import com.example.data.model.shortTeamName
import com.example.data.repository.SrplRepository
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.PlayerPhotoBox
import com.example.ui.components.TeamLogoImage
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.AuctionUiState
import com.example.ui.viewmodel.AuctionViewModel
import com.example.util.SrplFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuctionControlScreen(
    uiState: AuctionUiState,
    viewModel: AuctionViewModel,
    repository: SrplRepository,
    onBackToHub: () -> Unit,
    onOpenScreen: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToHub)
    val ext = LocalSrplColors.current
    val context = LocalContext.current

    if (!uiState.isAuthenticated) {
        ControlLoginView(
            loginError = uiState.loginError,
            onLogin = { id, pw -> viewModel.loginControl(id, pw) },
            onBack = onBackToHub,
            contentPadding = contentPadding,
            modifier = modifier
        )
        return
    }

    var settingsExpanded by rememberSaveable { mutableStateOf(false) }
    var showManualPriceDialog by rememberSaveable { mutableStateOf(false) }
    var showLivePassDialog by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    val st = uiState.state.settings
    val cur = uiState.state.cur
    val curPlayer = uiState.currentPlayer
    val pending = uiState.pendingPlayers
    val nextBid = if (cur != null) {
        if (cur.team == null) st.base else cur.bid + SrplFormatters.stepAt(cur.bid, st.step)
    } else {
        0
    }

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
        // Header Bar
        item {
            Column(modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBackToHub) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to auction modes",
                                tint = ext.gold
                            )
                        }
                        Text(
                            text = "🏏 SRPL Auction Control",
                            style = MaterialTheme.typography.titleLarge,
                            color = ext.gold
                        )
                    }
                    IconButton(onClick = { viewModel.logoutControl() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout control panel",
                            tint = ext.lavender
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    GoldPrimaryButton(
                        text = "📺 Projector Screen",
                        onClick = onOpenScreen,
                        modifier = Modifier.testTag("open_projector_button")
                    )
                    GoldOutlinedButton(
                        text = "Player Screen",
                        onClick = { viewModel.setViewMode("player") }
                    )
                    GoldOutlinedButton(
                        text = "Teams Board",
                        onClick = { viewModel.setViewMode("rosters") }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Total ${uiState.players.size} · Baaki ${pending.size} · Sold ${uiState.soldCount} · Unsold ${uiState.unsoldCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.lavender
                )
                Text(
                    text = uiState.liveSyncStatus.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.gold
                )
            }
        }

        // Settings Accordion
        item {
            SettingsCard(
                settings = st,
                expanded = settingsExpanded,
                onToggle = { settingsExpanded = !settingsExpanded },
                onUpdateSettings = viewModel::updateSettings,
                onOpenLivePass = { showLivePassDialog = true },
                onPullLive = viewModel::pullLiveManual,
                onReopenUnsold = viewModel::reopenUnsold,
                onReloadSheet = { viewModel.reloadSheetData(showToast = true) },
                onResetClick = { showResetConfirm = true },
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth()
            )
        }

        // Slot Chips + Bidding Stage
        item {
            Card(
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Slot:",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.lavender
                        )
                        FilterChip(
                            selected = uiState.state.slot == null,
                            onClick = { viewModel.setSlot(null) },
                            label = { Text("Auto (${uiState.activeSlotLabel()})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                        uiState.slotList().forEach { slot ->
                            val count = uiState.pendingIn(slot).size
                            FilterChip(
                                selected = uiState.state.slot == slot,
                                onClick = { viewModel.setSlot(slot) },
                                label = { Text("${slot.ifEmpty { "Sab" }} · $count") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.gold,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    if (cur != null && curPlayer != null) {
                        val leadTeam = cur.team?.let { name -> uiState.teams.find { it.name == name } }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerPhotoBox(
                                name = curPlayer.name,
                                photoId = curPlayer.photo,
                                assetModel = repository.resolvePlayerPhotoModel(curPlayer.photo),
                                driveFallbackUrl = repository.resolvePlayerFallbackUrl(curPlayer.photo),
                                modifier = Modifier.size(width = 100.dp, height = 122.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = curPlayer.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                val meta = buildString {
                                    if (curPlayer.category.isNotBlank()) append(curPlayer.category)
                                    if (curPlayer.jerseyName.isNotBlank()) append(" · ${curPlayer.jerseyName}")
                                    if (curPlayer.jerseyNumber.isNotBlank()) append(" #${curPlayer.jerseyNumber}")
                                    if (curPlayer.previousTeam.isNotBlank()) append(" · pichhla: ${curPlayer.previousTeam}")
                                }
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.lavender
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = SrplFormatters.formatInr(if (cur.team != null) cur.bid else st.base),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = ext.gold
                                )
                                Text(
                                    text = if (leadTeam != null) "→ ${shortTeamName(leadTeam.name)}" else "(koi bid nahi)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = leadTeam?.color ?: ext.lavender
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val currentStep = SrplFormatters.stepAt(if (cur.team == null) st.base else cur.bid, st.step)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ext.cardInner
                            ) {
                                Text(
                                    text = "Raise: +${SrplFormatters.formatInr(currentStep)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.lavender,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                            GoldOutlinedButton(
                                text = "↩ Bid undo",
                                onClick = viewModel::undoBid,
                                enabled = cur.hist.isNotEmpty()
                            )
                            GoldOutlinedButton(
                                text = "✎ Price set",
                                onClick = { showManualPriceDialog = true }
                            )
                        }

                        // 6 Team Bid Buttons
                        uiState.teams.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEachIndexed { colIdx, team ->
                                    val idx = rowIdx * 2 + colIdx
                                    val stat = uiState.teamStat(team)
                                    val isLead = cur.team == team.name
                                    val disabled = stat.remainingSlots <= 0 || (!isLead && nextBid > stat.maxBid)
                                    Surface(
                                        onClick = { viewModel.bidTeam(idx) },
                                        enabled = !disabled,
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isLead) team.color else ext.cardInner.copy(alpha = if (disabled) 0.4f else 1f),
                                        border = BorderStroke(2.dp, team.color.copy(alpha = if (disabled) 0.35f else 1f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bid_team_${shortTeamName(team.name)}")
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                TeamLogoImage(teamName = team.name, size = 22.dp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${idx + 1}. ${shortTeamName(team.name)}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (isLead) ext.bgDeep else team.color,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Bacha ${SrplFormatters.formatInr(stat.balance)} · ${stat.count}/${st.perTeam}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isLead) ext.bgDeep else ext.lavender
                                            )
                                            Text(
                                                text = "Max bid ${SrplFormatters.formatInr(stat.maxBid)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isLead) ext.bgDeep else ext.lavender
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // SOLD / UNSOLD / SKIP
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = viewModel::sold,
                                enabled = cur.team != null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.okMint,
                                    contentColor = ext.okDeep
                                ),
                                modifier = Modifier.testTag("sold_button")
                            ) {
                                Text("🔨 SOLD", fontWeight = FontWeight.ExtraBold)
                            }
                            Button(
                                onClick = viewModel::unsold,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ext.badDeep,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("unsold_button")
                            ) {
                                Text("✖ UNSOLD", fontWeight = FontWeight.ExtraBold)
                            }
                            GoldOutlinedButton(
                                text = "🎡 Skip → naya spin",
                                onClick = viewModel::randomNext
                            )
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isSpinning = uiState.state.spin != null
                            GoldPrimaryButton(
                                text = if (isSpinning) {
                                    "🎡 ${uiState.spinDisplayName.ifBlank { "Spinning..." }}"
                                } else {
                                    "🎡 SPIN – Slot ${uiState.activeSlotLabel()}"
                                },
                                onClick = viewModel::randomNext,
                                enabled = pending.isNotEmpty() && !isSpinning,
                                modifier = Modifier.testTag("spin_button")
                            )
                            GoldOutlinedButton(
                                text = "↩ Last result undo",
                                onClick = viewModel::undoLastResult,
                                enabled = uiState.state.log.isNotEmpty()
                            )
                        }
                        Text(
                            text = "Ya neeche list me se kisi player par tap karke seedha usko auction par lao.",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.lavender
                        )
                    }
                }
            }
        }

        // Pending Players Pool
        item {
            Card(
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Baaki players (${pending.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.gold
                    )
                    if (pending.isEmpty()) {
                        Text(
                            text = "Sab ho gaye 🎉",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.lavender
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pending.forEach { player ->
                                Surface(
                                    onClick = { viewModel.pickPlayer(player.key) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = ext.cardInner,
                                    border = BorderStroke(1.dp, ext.borderPurple)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Text(
                                            text = player.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                        val sub = buildString {
                                            if (player.slot.isNotBlank()) append("Slot ${player.slot}")
                                            if (player.category.isNotBlank()) append(" · ${player.category}")
                                            if (player.jerseyNumber.isNotBlank()) append(" #${player.jerseyNumber}")
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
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
            }
        }

        // Teams Summary + Export
        item {
            Card(
                modifier = Modifier.widthIn(max = 860.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.borderPurple)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Teams",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.gold
                    )
                    uiState.teams.forEachIndexed { idx, team ->
                        val stat = uiState.teamStat(team)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${shortTeamName(team.name)} (${team.captain})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = team.color
                                )
                                Text(
                                    text = "${SrplFormatters.formatInr(stat.balance)} · ${stat.count}/${st.perTeam}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.gold
                                )
                            }
                            Text(
                                text = stat.soldPlayers.joinToString(", ") { (p, price) ->
                                    "${p.name} (${SrplFormatters.formatInr(price)})"
                                }.ifBlank { "—" },
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.lavender
                            )
                        }
                        if (idx < uiState.teams.lastIndex) {
                            HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.6f))
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoldOutlinedButton(
                            text = "📋 Result copy",
                            onClick = {
                                val text = viewModel.buildExportSummaryText()
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("SRPL Auction Result", text))
                                Toast.makeText(context, "Result copy ho gaya", Toast.LENGTH_SHORT).show()
                            }
                        )
                        GoldOutlinedButton(
                            text = "📤 Share WhatsApp",
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, viewModel.buildExportSummaryText())
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Auction Result"))
                            }
                        )
                        GoldOutlinedButton(
                            text = "⬇ Share CSV",
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "srpl-auction-result.csv")
                                    putExtra(Intent.EXTRA_TEXT, viewModel.buildExportCsv())
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Export CSV"))
                            }
                        )
                        GoldOutlinedButton(
                            text = "↩ Last result undo",
                            onClick = viewModel::undoLastResult,
                            enabled = uiState.state.log.isNotEmpty()
                        )
                    }
                }
            }
        }
    }

    if (showManualPriceDialog && cur != null) {
        var priceText by remember(cur.bid) {
            mutableStateOf((if (cur.bid > 0) cur.bid else st.base).toString())
        }
        AlertDialog(
            onDismissRequest = { showManualPriceDialog = false },
            title = { Text("Current bid (₹) kitna karna hai?") },
            text = {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    label = { Text("Amount (₹)") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = priceText.toIntOrNull()
                    if (parsed != null) viewModel.setBidManual(parsed)
                    showManualPriceDialog = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showManualPriceDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLivePassDialog) {
        var passText by remember(uiState.livePassword) { mutableStateOf(uiState.livePassword) }
        AlertDialog(
            onDismissRequest = { showLivePassDialog = false },
            title = { Text("Live share password") },
            text = {
                OutlinedTextField(
                    value = passText,
                    onValueChange = { passText = it },
                    singleLine = true,
                    label = { Text("Apps Script password") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setLivePassword(passText)
                    showLivePassDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showLivePassDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Poora auction reset?") },
            text = { Text("Saare sold/unsold result mit jayenge.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAllAuction()
                    showResetConfirm = false
                }) { Text("Reset", color = ext.badRed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ControlLoginView(
    loginError: String,
    onLogin: (String, String) -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    var idText by rememberSaveable { mutableStateOf("") }
    var pwText by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
            border = BorderStroke(2.dp, ext.gold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = "file:///android_asset/logo.png",
                    contentDescription = "Star Boys",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(96.dp)
                )
                Text(
                    text = "Star Boys Premier League",
                    style = MaterialTheme.typography.titleLarge,
                    color = ext.gold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Auction Control – Login",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.lavender
                )

                OutlinedTextField(
                    value = idText,
                    onValueChange = { idText = it },
                    label = { Text("ID") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ext.gold,
                        unfocusedBorderColor = ext.borderPurple,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("login_id_input")
                )
                OutlinedTextField(
                    value = pwText,
                    onValueChange = { pwText = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ext.gold,
                        unfocusedBorderColor = ext.borderPurple,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("login_pw_input")
                )

                GoldPrimaryButton(
                    text = "Login",
                    onClick = { onLogin(idText, pwText) },
                    modifier = Modifier.fillMaxWidth().testTag("login_submit_button")
                )

                if (loginError.isNotBlank()) {
                    Text(
                        text = loginError,
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.badRed
                    )
                }

                TextButton(onClick = onBack) {
                    Text("Back to Auction Hub", color = ext.lavender)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsCard(
    settings: AuctionSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdateSettings: (AuctionSettings) -> Unit,
    onOpenLivePass: () -> Unit,
    onPullLive: () -> Unit,
    onReopenUnsold: () -> Unit,
    onReloadSheet: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "⚙ Settings (purse, base price, step, live sync)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.gold
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle settings",
                    tint = ext.gold
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingNumberField(
                            label = "Purse (₹)",
                            value = settings.purse,
                            onChange = { onUpdateSettings(settings.copy(purse = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingNumberField(
                            label = "Base price (₹)",
                            value = settings.base,
                            onChange = { onUpdateSettings(settings.copy(base = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingNumberField(
                            label = "Bid step (₹)",
                            value = settings.step,
                            onChange = { onUpdateSettings(settings.copy(step = it)) },
                            modifier = Modifier.weight(1f)
                        )
                        SettingNumberField(
                            label = "Players / team",
                            value = settings.perTeam,
                            onChange = { onUpdateSettings(settings.copy(perTeam = it)) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GoldOutlinedButton(text = "🔑 Live password", onClick = onOpenLivePass)
                        GoldOutlinedButton(text = "⬇ Live se load", onClick = onPullLive)
                        GoldOutlinedButton(text = "Unsold wapas pool me", onClick = onReopenUnsold)
                        GoldOutlinedButton(text = "Sheet se refresh", onClick = onReloadSheet)
                        Button(
                            onClick = onResetClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.badDeep,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Reset auction", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Rule: team ko hamesha itna paisa bachana padega ki baaki slots ko base price par bhar sake. Isliye \"Max bid\" limit dikhti hai.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingNumberField(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }
            text = digits
            digits.toIntOrNull()?.let { onChange(it) }
        },
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ext.gold,
            unfocusedBorderColor = ext.borderPurple,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        ),
        modifier = modifier
    )
}
