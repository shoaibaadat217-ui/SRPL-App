package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.PastChampion
import com.example.data.model.StoryLanguage
import com.example.data.model.TeamInfo
import com.example.data.model.TeamStory
import com.example.data.model.shortTeamName
import com.example.data.seed.SrplSeedData
import com.example.data.seed.SrplStoriesSeed
import com.example.ui.components.SectionHeader
import com.example.ui.components.TeamLogoImage
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.TournamentUiState
import com.example.util.SrplFormatters

@Composable
fun TeamsScreen(
    uiState: TournamentUiState,
    onSelectStoryLanguage: (StoryLanguage) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Teams, 1 = Stories
    var expandedStoryKeys by rememberSaveable { mutableStateOf(setOf("nawab")) }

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
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ext.gold,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = ext.cardElevated,
                            inactiveContentColor = ext.lavender
                        ),
                        modifier = Modifier.testTag("tab_teams_squads")
                    ) {
                        Text("Teams (6)", fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ext.gold,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary,
                            inactiveContainerColor = ext.cardElevated,
                            inactiveContentColor = ext.lavender
                        ),
                        modifier = Modifier.testTag("tab_team_stories")
                    ) {
                        Text("Team Stories", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (selectedSubTab == 0) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    SectionHeader(title = "Teams (${uiState.teams.size})")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Captains aur players auction/draft ke baad yahan update honge.",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.lavender
                    )
                }
            }
            items(uiState.teams, key = { it.name }) { team ->
                TeamSquadCard(
                    team = team,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        } else {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(title = "Team Stories (Purane Records)")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SrplSeedData.pastChampions.forEach { champ ->
                            PastChampionCard(champ = champ, modifier = Modifier.weight(1f))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        StoryLanguage.entries.forEach { lang ->
                            val selected = uiState.storyLanguage == lang
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) ext.gold else Color.Transparent,
                                border = BorderStroke(1.5.dp, ext.gold),
                                onClick = { onSelectStoryLanguage(lang) },
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .testTag("lang_${lang.code}")
                            ) {
                                Text(
                                    text = lang.label,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else ext.gold,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(SrplStoriesSeed.stories, key = { it.key }) { story ->
                val isOpen = expandedStoryKeys.contains(story.key)
                TeamStoryAccordion(
                    story = story,
                    language = uiState.storyLanguage,
                    isOpen = isOpen,
                    onToggle = {
                        expandedStoryKeys = if (isOpen) {
                            expandedStoryKeys - story.key
                        } else {
                            expandedStoryKeys + story.key
                        }
                    },
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TeamSquadCard(
    team: TeamInfo,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val short = shortTeamName(team.name)
    val key = short.lowercase()
    val mentor = SrplSeedData.mentors[key]
    val cprice = SrplSeedData.captainPrices[key]
    val roster = SrplSeedData.rosters[key].orEmpty()
    val totalSpent = roster.sumOf { it.price }
    var rosterExpanded by rememberSaveable(key) { mutableStateOf(true) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        team.color.copy(alpha = 0.28f),
                        ext.cardInner
                    )
                )
            )
            .border(1.dp, team.color.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeamLogoImage(
                    teamName = team.name,
                    size = 72.dp,
                    isCircle = true,
                    borderColor = team.color
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = team.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = Color.Black.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "👑 Captain: ${team.captain}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (!mentor.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            color = Color.Black.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = "🎓 Mentor: $mentor",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.lavender,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (cprice != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Captain Price: ${SrplFormatters.formatInr(cprice)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.lavender
                        )
                    }
                }
            }

            if (roster.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.32f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { rosterExpanded = !rosterExpanded }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Squad (${roster.size}) · Total ${SrplFormatters.formatInr(totalSpent)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ext.gold
                        )
                        Icon(
                            imageVector = if (rosterExpanded) Icons.Default.Remove else Icons.Default.Add,
                            contentDescription = if (rosterExpanded) "Collapse squad" else "Expand squad",
                            tint = ext.gold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AnimatedVisibility(visible = rosterExpanded) {
                        Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) {
                            roster.forEachIndexed { idx, player ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${player.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${player.role} · ${SrplFormatters.formatInr(player.price)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender
                                    )
                                }
                                if (idx < roster.lastIndex) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PastChampionCard(champ: PastChampion, modifier: Modifier = Modifier) {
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
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = champ.season,
                style = MaterialTheme.typography.labelSmall,
                color = ext.lavender,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "🏆 ${champ.winner}",
                style = MaterialTheme.typography.titleMedium,
                color = ext.gold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Runner-up: ${champ.runnerUp}",
                style = MaterialTheme.typography.labelSmall,
                color = ext.lavender,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TeamStoryAccordion(
    story: TeamStory,
    language: StoryLanguage,
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val localized = if (language == StoryLanguage.ROMAN_URDU) story.romanUrdu else story.english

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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeamLogoImage(teamName = story.teamName, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.teamName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = localized.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.lavender
                    )
                }
                Icon(
                    imageVector = if (isOpen) Icons.Default.Remove else Icons.Default.Add,
                    contentDescription = if (isOpen) "Collapse story" else "Expand story",
                    tint = ext.gold
                )
            }

            AnimatedVisibility(visible = isOpen) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    localized.seasons.forEach { chapter ->
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.gold
                        )
                        chapter.body.split("\n").filter { it.isNotBlank() }.forEach { para ->
                            Text(
                                text = para,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.94f)
                            )
                        }
                    }

                    if (localized.quote.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.gold.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .border(
                                    width = 1.dp,
                                    color = ext.gold.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "\"${localized.quote}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
