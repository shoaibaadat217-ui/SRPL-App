package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.TeamInfo
import com.example.data.model.TossDecision
import com.example.data.model.sameTeam
import com.example.data.model.shortTeamName
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.TeamLogoImage
import com.example.ui.theme.LocalSrplColors
import com.example.util.CricketScorerEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchSetupView(
    defaultTeamA: String,
    defaultTeamB: String,
    allTeams: List<TeamInfo>,
    onStartMatch: (
        teamA: String,
        teamB: String,
        tossWinner: String,
        tossDecision: TossDecision,
        striker: String,
        nonStriker: String,
        bowler: String
    ) -> Unit,
    modifier: Modifier = Modifier,
    maxOvers: Int = 4
) {
    val ext = LocalSrplColors.current
    val teamNames = allTeams.map { it.name }

    val initialA = teamNames.find { sameTeam(it, defaultTeamA) } ?: teamNames.firstOrNull().orEmpty()
    val initialB = teamNames.find { sameTeam(it, defaultTeamB) }
        ?: teamNames.firstOrNull { !sameTeam(it, initialA) }.orEmpty()

    var selectedTeamA by remember(defaultTeamA) { mutableStateOf(initialA) }
    var selectedTeamB by remember(defaultTeamB) { mutableStateOf(initialB) }
    var tossWinner by remember(initialA) { mutableStateOf(initialA) }
    var tossDecision by remember { mutableStateOf(TossDecision.BAT) }

    val battingFirst = if (tossDecision == TossDecision.BAT) tossWinner else {
        if (sameTeam(tossWinner, selectedTeamA)) selectedTeamB else selectedTeamA
    }
    val bowlingFirst = if (sameTeam(battingFirst, selectedTeamA)) selectedTeamB else selectedTeamA

    val batSquad = remember(battingFirst, allTeams) {
        CricketScorerEngine.getSquadForTeam(battingFirst, allTeams)
    }
    val bowlSquad = remember(bowlingFirst, allTeams) {
        CricketScorerEngine.getSquadForTeam(bowlingFirst, allTeams)
    }

    var striker by remember(battingFirst) { mutableStateOf(batSquad.getOrElse(0) { "Batter 1" }) }
    var nonStriker by remember(battingFirst) { mutableStateOf(batSquad.getOrElse(1) { "Batter 2" }) }
    var bowler by remember(bowlingFirst) { mutableStateOf(bowlSquad.getOrElse(0) { "Bowler 1" }) }

    val canStart = !sameTeam(selectedTeamA, selectedTeamB) && striker != nonStriker

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
            border = BorderStroke(1.dp, ext.borderPurple)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MATCH SETUP · $maxOvers OVERS",
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.gold
                )
                if (maxOvers >= 5) {
                    Surface(
                        color = ext.gold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚡ Powerplay Rules: Over 1 = Batting PP · Over 2–$maxOvers me koi 1 over Bowling PP (upar net par laga to OUT!)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.gold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                val isPlaceholder = teamNames.none { sameTeam(it, defaultTeamA) } ||
                    teamNames.none { sameTeam(it, defaultTeamB) }
                if (isPlaceholder) {
                    Text(
                        text = "Playoff slot (${shortTeamName(defaultTeamA)} vs ${shortTeamName(defaultTeamB)}) ke liye playing teams chuno:",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.lavender
                    )
                    TeamDropdown(
                        label = "Team A",
                        selected = selectedTeamA,
                        options = teamNames,
                        onSelect = {
                            selectedTeamA = it
                            if (!sameTeam(tossWinner, it) && !sameTeam(tossWinner, selectedTeamB)) {
                                tossWinner = it
                            }
                        }
                    )
                    TeamDropdown(
                        label = "Team B",
                        selected = selectedTeamB,
                        options = teamNames,
                        onSelect = {
                            selectedTeamB = it
                            if (!sameTeam(tossWinner, selectedTeamA) && !sameTeam(tossWinner, it)) {
                                tossWinner = it
                            }
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TeamLogoImage(teamName = selectedTeamA, size = 48.dp, isCircle = true)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = shortTeamName(selectedTeamA),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Text("VS", style = MaterialTheme.typography.headlineMedium, color = ext.gold)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TeamLogoImage(teamName = selectedTeamB, size = 48.dp, isCircle = true)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = shortTeamName(selectedTeamB),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = "Toss kisne jeeta?",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.gold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(selectedTeamA, selectedTeamB).forEach { team ->
                        val selected = sameTeam(tossWinner, team)
                        FilterChip(
                            selected = selected,
                            onClick = { tossWinner = team },
                            label = { Text(shortTeamName(team)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "Opted to?",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.gold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TossDecision.entries.forEach { dec ->
                        FilterChip(
                            selected = tossDecision == dec,
                            onClick = { tossDecision = dec },
                            label = { Text(dec.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.gold,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = ext.cardInner,
                                labelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    color = ext.cardInner,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${shortTeamName(battingFirst)} pehle batting karegi • ${shortTeamName(bowlingFirst)} bowling karegi",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.okMint,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Text(
                    text = "Opening Batters (${shortTeamName(battingFirst)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.gold
                )
                PlayerDropdown(
                    label = "Striker *",
                    selected = striker,
                    options = batSquad.filter { it != nonStriker },
                    onSelect = { striker = it }
                )
                PlayerDropdown(
                    label = "Non-Striker",
                    selected = nonStriker,
                    options = batSquad.filter { it != striker },
                    onSelect = { nonStriker = it }
                )

                Text(
                    text = "Opening Bowler (${shortTeamName(bowlingFirst)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.gold
                )
                PlayerDropdown(
                    label = "Bowler (Max 1 Over)",
                    selected = bowler,
                    options = bowlSquad,
                    onSelect = { bowler = it }
                )

                if (!canStart) {
                    Text(
                        text = "Alag teams aur alag openers select karo.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.badRed
                    )
                }

                GoldPrimaryButton(
                    text = "Start Live Match",
                    enabled = canStart,
                    onClick = {
                        onStartMatch(
                            selectedTeamA,
                            selectedTeamB,
                            tossWinner,
                            tossDecision,
                            striker,
                            nonStriker,
                            bowler
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("start_live_match_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ext.gold,
                unfocusedBorderColor = ext.borderPurple,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(ext.cardElevated)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, color = Color.White) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamDropdown(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    val ext = LocalSrplColors.current
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = shortTeamName(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ext.gold,
                unfocusedBorderColor = ext.borderPurple,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(ext.cardElevated)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(shortTeamName(option), color = Color.White) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
