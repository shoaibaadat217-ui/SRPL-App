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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomTournament
import com.example.data.model.ScoringRulesConfig
import com.example.data.model.TournamentFormat
import com.example.ui.components.CreateTournamentDialog
import com.example.ui.components.QuickMatchDialog
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsUiState

@Composable
fun TournamentsHubScreen(
    uiState: GlobalTournamentsUiState,
    contentPadding: PaddingValues,
    onOpenSrplLeague: () -> Unit,
    onOpenTournament: (String) -> Unit,
    onCreateTournament: (
        name: String,
        city: String,
        venue: String,
        format: TournamentFormat,
        defaultOvers: Int,
        rules: ScoringRulesConfig,
        isPublic: Boolean
    ) -> Unit,
    onStartQuickMatch: (teamA: String, teamB: String, overs: Int, topNetOut: Boolean) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    var filterTab by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=My Leagues, 2=Scorer, 3=Public
    var search by rememberSaveable { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showQuickDialog by remember { mutableStateOf(false) }

    val baseList = remember(uiState.myTournaments, uiState.assignedTournaments, uiState.publicTournaments, filterTab) {
        when (filterTab) {
            1 -> uiState.myTournaments
            2 -> uiState.assignedTournaments
            3 -> uiState.publicTournaments
            else -> uiState.allKnownTournaments
        }
    }

    val filtered = remember(baseList, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) baseList else baseList.filter {
            it.name.lowercase().contains(q) ||
                it.city.lowercase().contains(q) ||
                it.venue.lowercase().contains(q) ||
                it.format.label.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Card
        item {
            Card(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    ext.heroTop.copy(alpha = 0.55f),
                                    ext.cardElevated,
                                    ext.bgDeep
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = ext.okMint.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, ext.okMint.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = ext.okMint, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("AD-FREE · FREE TESTING", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = ext.okMint)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Text("₹0 NOW", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = ext.gold)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Global Cricket Hub",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Apna tournament, teams, custom rules aur live scoring seconds me banayein — bina Google Sheet ke.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.lavender
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.gold, contentColor = MaterialTheme.colorScheme.onPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("hub_new_tournament_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("New League", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showQuickDialog = true },
                                border = BorderStroke(1.5.dp, ext.okMint),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.okMint),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("hub_quick_match_button")
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quick Match", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Status Feedback Banner
        if (uiState.statusMessage != null) {
            item {
                val tone = if (uiState.statusIsError) ext.badRed else ext.okMint
                Surface(
                    color = tone.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tone.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(uiState.statusMessage, color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearStatus) {
                            Text("OK", color = tone, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Pinned Official Tournament Card: SRPL Season 4 (Dec 24)
        item {
            Card(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSrplLeague)
                    .testTag("hub_srpl_pinned_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(ext.gold.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ext.gold, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(color = ext.gold, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "OFFICIAL · 24 DEC",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text("LIVE READY", color = ext.okMint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("SRPL Season 4", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("6 Teams · 19 Matches · 4 Ov · PR Turf, Sakinaka + TTCL Demo", style = MaterialTheme.typography.labelSmall, color = ext.lavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open SRPL Season 4", tint = ext.gold)
                }
            }
        }

        // Search + Filter Chips
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search leagues, city, turf...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ext.lavender) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ext.gold,
                        unfocusedBorderColor = ext.borderPurple,
                        focusedContainerColor = ext.inputBg,
                        unfocusedContainerColor = ext.inputBg,
                        cursorColor = ext.gold
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hub_search_input")
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "All (${uiState.allKnownTournaments.size})",
                        "My Leagues (${uiState.myTournaments.size})",
                        "Scorer (${uiState.assignedTournaments.size})",
                        "Public (${uiState.publicTournaments.size})"
                    ).forEachIndexed { idx, label ->
                        FilterChip(
                            selected = filterTab == idx,
                            onClick = { filterTab = idx },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }
            }
        }

        // Custom Tournaments List
        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardInner),
                    border = BorderStroke(1.dp, ext.borderPurple.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.SportsCricket, contentDescription = null, tint = ext.gold.copy(alpha = 0.7f), modifier = Modifier.size(40.dp))
                        Text(
                            text = if (search.isNotBlank()) "Koi tournament match nahi mila" else "Apna pehla Tournament banayein!",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Upar '+ New League' par tap karke apni teams, players, rules aur fixtures khud feed karein — bilkul Free!",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.lavender
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { tournament ->
                CustomTournamentCard(
                    tournament = tournament,
                    isOwner = uiState.canManageTournament(tournament),
                    isScorer = uiState.canScoreTournament(tournament),
                    onClick = { onOpenTournament(tournament.id) },
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateTournamentDialog(
            isBusy = uiState.isBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, city, venue, fmt, overs, rules, isPub ->
                showCreateDialog = false
                onCreateTournament(name, city, venue, fmt, overs, rules, isPub)
            }
        )
    }

    if (showQuickDialog) {
        QuickMatchDialog(
            isBusy = uiState.isBusy,
            onDismiss = { showQuickDialog = false },
            onStartQuickMatch = { a, b, overs, topNet ->
                showQuickDialog = false
                onStartQuickMatch(a, b, overs, topNet)
            }
        )
    }
}

@Composable
private fun CustomTournamentCard(
    tournament: CustomTournament,
    isOwner: Boolean,
    isScorer: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier.clickable(onClick = onClick).testTag("tournament_card_${tournament.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, if (isOwner) ext.gold.copy(alpha = 0.45f) else ext.borderPurple)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = ext.heroTop.copy(alpha = 0.35f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = tournament.format.shortTag,
                        color = ext.gold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(color = ext.okMint.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "${tournament.defaultOvers} OV",
                        color = ext.okMint,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                if (isOwner) {
                    Surface(color = ext.gold.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                        Text("OWNER", color = ext.gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                } else if (isScorer) {
                    Surface(color = ext.amber.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                        Text("SCORER", color = ext.amber, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                if (tournament.isPublic) {
                    Icon(Icons.Default.Public, contentDescription = "Public", tint = ext.lavender, modifier = Modifier.size(16.dp))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = tournament.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val loc = listOf(tournament.venue, tournament.city).filter { it.isNotBlank() }.joinToString(", ")
                    if (loc.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = ext.lavender, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(loc, style = MaterialTheme.typography.labelSmall, color = ext.lavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open tournament", tint = ext.gold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = ext.gold, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${tournament.teams.size} Teams", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
                val ruleChips = buildList {
                    if (tournament.rules.battingPpOvers > 0) add("Bat PP")
                    if (tournament.rules.bowlingPpCount > 0) add("Bowl PP")
                    if (tournament.rules.netOutEnabled) add("Net Out")
                }
                if (ruleChips.isNotEmpty()) {
                    Text(
                        text = ruleChips.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(tournament.planTier.priceTag, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ext.okMint)
            }
        }
    }
}
