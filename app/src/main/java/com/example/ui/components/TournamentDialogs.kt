package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CUSTOM_TEAM_PALETTE
import com.example.data.model.CustomTeam
import com.example.data.model.CustomTournament
import com.example.data.model.ScoringRulesConfig
import com.example.data.model.TournamentFormat
import com.example.ui.theme.LocalSrplColors

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = LocalSrplColors.current.inkNavy,
    unfocusedTextColor = LocalSrplColors.current.inkNavy,
    focusedBorderColor = LocalSrplColors.current.indigo,
    unfocusedBorderColor = LocalSrplColors.current.borderPurple,
    focusedLabelColor = LocalSrplColors.current.indigo,
    unfocusedLabelColor = LocalSrplColors.current.inkMuted,
    cursorColor = LocalSrplColors.current.indigo,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = LocalSrplColors.current.inputBg
)

@Composable
private fun RuleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalSrplColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ext.inkNavy)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ext.inkMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ext.mint,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = ext.borderPurple
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateTournamentDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        city: String,
        venue: String,
        format: TournamentFormat,
        defaultOvers: Int,
        rules: ScoringRulesConfig,
        isPublic: Boolean
    ) -> Unit
) {
    val ext = LocalSrplColors.current
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var venue by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(TournamentFormat.BOX_TURF) }
    var overs by remember { mutableIntStateOf(5) }
    var battingPpOvers by remember { mutableIntStateOf(1) }
    var bowlingPpEnabled by remember { mutableStateOf(true) }
    var netOutEnabled by remember { mutableStateOf(true) }
    var noBallCountsBatterBall by remember { mutableStateOf(true) }
    var wideCountsBatterBall by remember { mutableStateOf(false) }
    var isPublic by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ext.cardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("New Tournament", style = MaterialTheme.typography.titleLarge, color = ext.gold, fontWeight = FontWeight.ExtraBold)
                        Text("Free Testing Mode · ₹0 · Apna data feed karein", style = MaterialTheme.typography.labelSmall, color = ext.okMint)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ext.lavender)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorMsg = null },
                        label = { Text("Tournament Name *") },
                        placeholder = { Text("e.g. Mumbai Night Box Cup") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("create_tournament_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            placeholder = { Text("Mumbai") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = venue,
                            onValueChange = { venue = it },
                            label = { Text("Turf / Ground") },
                            placeholder = { Text("Ansa Turf 2") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Format", style = MaterialTheme.typography.labelLarge, color = ext.gold, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TournamentFormat.entries.forEach { item ->
                            val selected = format == item
                            FilterChip(
                                selected = selected,
                                onClick = { format = item },
                                label = { Text(item.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.gold,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = ext.cardInner,
                                    labelColor = ext.lavender
                                )
                            )
                        }
                    }

                    Text("Default Overs per Innings", style = MaterialTheme.typography.labelLarge, color = ext.gold, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4, 5, 6, 8, 10, 12, 20).forEach { ov ->
                            FilterChip(
                                selected = overs == ov,
                                onClick = { overs = ov },
                                label = { Text("$ov Ov") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.gold,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = ext.cardInner,
                                    labelColor = ext.lavender
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = ext.borderPurple.copy(alpha = 0.5f))
                    Text("Custom Scoring Rules", style = MaterialTheme.typography.labelLarge, color = ext.gold, fontWeight = FontWeight.Bold)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Batting Powerplay Overs:", style = MaterialTheme.typography.bodySmall, color = ext.inkNavy, modifier = Modifier.weight(1f))
                        listOf(0, 1, 2).forEach { count ->
                            FilterChip(
                                selected = battingPpOvers == count,
                                onClick = { battingPpOvers = count },
                                label = { Text(if (count == 0) "Off" else "$count Ov") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ext.gold,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = ext.cardInner,
                                    labelColor = ext.lavender
                                )
                            )
                        }
                    }

                    RuleSwitchRow(
                        title = "Bowling Powerplay (1 Over)",
                        subtitle = "Scorer match ke beech kisi 1 over ko Bowling PP chun sakega",
                        checked = bowlingPpEnabled,
                        onCheckedChange = { bowlingPpEnabled = it }
                    )
                    RuleSwitchRow(
                        title = "Top Net = OUT (Bowling PP)",
                        subtitle = "Bowling PP me upar net lagne par wicket & bowler ko +20 pts",
                        checked = netOutEnabled,
                        onCheckedChange = { netOutEnabled = it }
                    )
                    RuleSwitchRow(
                        title = "No-Ball counts Batter Ball",
                        subtitle = "Dot NB bhi batter ball face karega; 6+1 me batter ko sirf 6",
                        checked = noBallCountsBatterBall,
                        onCheckedChange = { noBallCountsBatterBall = it }
                    )
                    RuleSwitchRow(
                        title = "Wide counts Batter Ball",
                        subtitle = "Default OFF rakhein standard cricket ke liye",
                        checked = wideCountsBatterBall,
                        onCheckedChange = { wideCountsBatterBall = it }
                    )
                    RuleSwitchRow(
                        title = "Public Live Scoreboard",
                        subtitle = "Viewers bina login live score dekhein (₹0 Auth cost!)",
                        checked = isPublic,
                        onCheckedChange = { isPublic = it }
                    )

                    errorMsg?.let {
                        Text(it, color = ext.badRed, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (name.trim().length < 2) {
                            errorMsg = "Kam se kam 2 letters ka Tournament naam daalein."
                            return@Button
                        }
                        onCreate(
                            name.trim(),
                            city.trim(),
                            venue.trim(),
                            format,
                            overs,
                            ScoringRulesConfig(
                                battingPpOvers = battingPpOvers,
                                bowlingPpCount = if (bowlingPpEnabled) 1 else 0,
                                netOutEnabled = netOutEnabled,
                                noBallCountsBatterBall = noBallCountsBatterBall,
                                wideCountsBatterBall = wideCountsBatterBall
                            ),
                            isPublic
                        )
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.gold,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_create_tournament_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("Create Tournament (Free)", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickMatchDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onStartQuickMatch: (teamA: String, teamB: String, overs: Int, topNetOut: Boolean) -> Unit
) {
    val ext = LocalSrplColors.current
    var teamA by remember { mutableStateOf("") }
    var teamB by remember { mutableStateOf("") }
    var overs by remember { mutableIntStateOf(5) }
    var topNetOut by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = ext.cardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ext.okMint.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Quick Friendly Match", style = MaterialTheme.typography.titleMedium, color = ext.okMint, fontWeight = FontWeight.ExtraBold)
                        Text("10 second me turf/gully match shuru karein", style = MaterialTheme.typography.labelSmall, color = ext.lavender)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ext.lavender)
                    }
                }

                OutlinedTextField(
                    value = teamA,
                    onValueChange = { teamA = it; err = null },
                    label = { Text("Team A Name *") },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("quick_match_team_a_input")
                )
                OutlinedTextField(
                    value = teamB,
                    onValueChange = { teamB = it; err = null },
                    label = { Text("Team B Name *") },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("quick_match_team_b_input")
                )

                Text("Overs", style = MaterialTheme.typography.labelMedium, color = ext.gold, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 5, 6, 8, 10).forEach { ov ->
                        FilterChip(
                            selected = overs == ov,
                            onClick = { overs = ov },
                            label = { Text("$ov Ov") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.okMint,
                                selectedLabelColor = ext.okDeep,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }

                RuleSwitchRow(
                    title = "Enable Bowling PP + Top Net Out",
                    subtitle = "5+ over matches me default recommended",
                    checked = topNetOut,
                    onCheckedChange = { topNetOut = it }
                )

                err?.let { Text(it, color = ext.badRed, style = MaterialTheme.typography.labelSmall) }

                Button(
                    onClick = {
                        if (teamA.trim().isBlank() || teamB.trim().isBlank() || teamA.trim().equals(teamB.trim(), ignoreCase = true)) {
                            err = "2 alag team names daalein."
                            return@Button
                        }
                        onStartQuickMatch(teamA.trim(), teamB.trim(), overs, topNetOut)
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.okMint, contentColor = ext.okDeep),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_quick_match_button")
                ) {
                    Text(if (isBusy) "Creating..." else "Start Toss & Score", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditTeamDialog(
    initialTeam: CustomTeam?,
    onDismiss: () -> Unit,
    onSave: (CustomTeam) -> Unit
) {
    val ext = LocalSrplColors.current
    var name by remember { mutableStateOf(initialTeam?.name.orEmpty()) }
    var captain by remember { mutableStateOf(initialTeam?.captain.orEmpty()) }
    var group by remember { mutableStateOf(initialTeam?.group.orEmpty().ifBlank { "A" }) }
    var colorHex by remember { mutableLongStateOf(initialTeam?.colorHex ?: CUSTOM_TEAM_PALETTE[0]) }
    var playersText by remember {
        mutableStateOf(initialTeam?.players?.joinToString("\n").orEmpty())
    }
    var err by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ext.cardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (initialTeam == null) "Add Team & Squad" else "Edit ${initialTeam.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.gold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ext.lavender)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("Team Name *") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("team_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = captain,
                            onValueChange = { captain = it },
                            label = { Text("Captain") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = group,
                            onValueChange = { group = it.take(4) },
                            label = { Text("Group") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(0.6f)
                        )
                    }

                    Text("Team Color", style = MaterialTheme.typography.labelMedium, color = ext.lavender)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CUSTOM_TEAM_PALETTE.forEach { hex ->
                            val selected = colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) ext.inkNavy else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { colorHex = hex }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = playersText,
                        onValueChange = { playersText = it },
                        label = { Text("Players (har line me 1 naam ya comma se)") },
                        placeholder = { Text("Sameer\nAsif\nDanish\nKhizar\nRizwan...") },
                        minLines = 5,
                        maxLines = 9,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("team_players_input")
                    )
                    val parsedCount = playersText.split(Regex("[,\\n]+"))
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .size
                    Text(
                        text = "$parsedCount players ready (+ captain agar alag hai)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.okMint
                    )
                    err?.let { Text(it, color = ext.badRed, style = MaterialTheme.typography.labelSmall) }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (name.trim().isBlank()) {
                            err = "Team naam zaroori hai."
                            return@Button
                        }
                        val parsedPlayers = playersText.split(Regex("[,\\n]+"))
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinct()
                        onSave(
                            CustomTeam(
                                id = initialTeam?.id.orEmpty(),
                                name = name.trim(),
                                shortName = name.trim().take(12),
                                captain = captain.trim(),
                                group = group.trim().ifBlank { "A" },
                                colorHex = colorHex,
                                players = parsedPlayers
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.gold, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_team_button")
                ) {
                    Text("Save Team", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleMatchDialog(
    tournament: CustomTournament,
    matchCount: Int,
    onDismiss: () -> Unit,
    onSchedule: (teamA: String, teamB: String, label: String, group: String, timeLabel: String, maxOvers: Int) -> Unit
) {
    val ext = LocalSrplColors.current
    val teamNames = tournament.teams.map { it.name }
    var teamA by remember { mutableStateOf(teamNames.firstOrNull().orEmpty()) }
    var teamB by remember { mutableStateOf(teamNames.getOrNull(1).orEmpty()) }
    var label by remember { mutableStateOf("Match ${matchCount + 1}") }
    var group by remember { mutableStateOf("L") }
    var timeLabel by remember { mutableStateOf("") }
    var overs by remember { mutableIntStateOf(tournament.defaultOvers) }
    var err by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = ext.cardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Schedule Match", style = MaterialTheme.typography.titleMedium, color = ext.gold, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ext.lavender)
                    }
                }

                if (teamNames.size < 2) {
                    Text(
                        text = "Pehle Teams tab se kam se kam 2 teams add karein, fir match schedule karein.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.lavender
                    )
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                        Text("OK", color = ext.gold)
                    }
                    return@Column
                }

                Text("Team A", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    teamNames.forEach { t ->
                        FilterChip(
                            selected = teamA == t,
                            onClick = { teamA = t; err = null },
                            label = { Text(t) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }

                Text("Team B", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    teamNames.forEach { t ->
                        FilterChip(
                            selected = teamB == t,
                            onClick = { teamB = t; err = null },
                            label = { Text(t) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.okMint,
                                selectedLabelColor = ext.okDeep,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label") },
                        placeholder = { Text("Semi Final 1") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeLabel,
                        onValueChange = { timeLabel = it },
                        label = { Text("Time") },
                        placeholder = { Text("10:00 PM") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("L" to "League", "PO" to "Playoff / Final", "FRIENDLY" to "Friendly").forEach { (code, txt) ->
                        FilterChip(
                            selected = group == code,
                            onClick = { group = code },
                            label = { Text(txt) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 5, 6, 8, 10, 20).forEach { ov ->
                        FilterChip(
                            selected = overs == ov,
                            onClick = { overs = ov },
                            label = { Text("$ov Ov") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }

                err?.let { Text(it, color = ext.badRed, style = MaterialTheme.typography.labelSmall) }

                Button(
                    onClick = {
                        if (teamA.equals(teamB, ignoreCase = true)) {
                            err = "Team A aur Team B alag honi chahiye."
                            return@Button
                        }
                        onSchedule(teamA, teamB, label, group, timeLabel, overs)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.gold, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_schedule_match_button")
                ) {
                    Text("Add Match", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun TournamentScorersDialog(
    tournament: CustomTournament,
    onAddScorer: (String) -> Unit,
    onRemoveScorer: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSrplColors.current
    var email by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = ext.cardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = ext.gold)
                    Spacer(Modifier.width(8.dp))
                    Text("Assign Scorers", style = MaterialTheme.typography.titleMedium, color = ext.gold, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ext.lavender)
                    }
                }
                Text(
                    text = "Kisi bhi dost ka Gmail add karein — wo apne mobile se is tournament ke matches live score kar sakega.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.lavender
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Scorer Gmail") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (email.isNotBlank()) {
                                onAddScorer(email.trim())
                                email = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.gold, contentColor = MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }

                if (tournament.scorerEmails.isEmpty()) {
                    Text("Abhi sirf aap (owner) score kar sakte hain.", style = MaterialTheme.typography.labelMedium, color = ext.lavender)
                } else {
                    tournament.scorerEmails.forEach { scEmail ->
                        Surface(
                            color = ext.cardInner,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(scEmail, style = MaterialTheme.typography.bodySmall, color = ext.inkNavy, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onRemoveScorer(scEmail) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove scorer", tint = ext.badRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TournamentRulesDialog(
    tournament: CustomTournament,
    onSave: (defaultOvers: Int, rules: ScoringRulesConfig, isPublic: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSrplColors.current
    var overs by remember { mutableIntStateOf(tournament.defaultOvers) }
    var batPp by remember { mutableIntStateOf(tournament.rules.battingPpOvers) }
    var bowlPp by remember { mutableStateOf(tournament.rules.bowlingPpCount > 0) }
    var netOut by remember { mutableStateOf(tournament.rules.netOutEnabled) }
    var nbCount by remember { mutableStateOf(tournament.rules.noBallCountsBatterBall) }
    var wdCount by remember { mutableStateOf(tournament.rules.wideCountsBatterBall) }
    var isPublic by remember { mutableStateOf(tournament.isPublic) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = ext.cardElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tournament Rules", style = MaterialTheme.typography.titleMedium, color = ext.gold, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ext.lavender)
                    }
                }
                Text("Default Overs", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 5, 6, 8, 10, 12, 20).forEach { ov ->
                        FilterChip(
                            selected = overs == ov,
                            onClick = { overs = ov },
                            label = { Text("$ov Ov") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Batting PP:", style = MaterialTheme.typography.bodySmall, color = ext.inkNavy, modifier = Modifier.weight(1f))
                    listOf(0, 1, 2).forEach { cnt ->
                        FilterChip(
                            selected = batPp == cnt,
                            onClick = { batPp = cnt },
                            label = { Text(if (cnt == 0) "Off" else "$cnt Ov") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = ext.lavender
                            )
                        )
                    }
                }
                RuleSwitchRow("Bowling Powerplay (1 Over)", "Innings ke beech select karein", bowlPp) { bowlPp = it }
                RuleSwitchRow("Top Net = OUT (Bowling PP)", "Bowler ko Catch ke barabar +20 pts", netOut) { netOut = it }
                RuleSwitchRow("No-Ball counts Batter Ball", "Dot par bhi count; 6+1 me batter ko 6", nbCount) { nbCount = it }
                RuleSwitchRow("Wide counts Batter Ball", "Standard cricket me OFF rakhein", wdCount) { wdCount = it }
                RuleSwitchRow("Public Live Scoreboard", "Spectators bina login dekh sakte hain", isPublic) { isPublic = it }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        onSave(
                            overs,
                            ScoringRulesConfig(
                                battingPpOvers = batPp,
                                bowlingPpCount = if (bowlPp) 1 else 0,
                                netOutEnabled = netOut,
                                noBallCountsBatterBall = nbCount,
                                wideCountsBatterBall = wdCount
                            ),
                            isPublic
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.gold, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Rules", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
