package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CustomTournament
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsUiState

@Composable
fun TournamentsHubScreen(
    uiState: GlobalTournamentsUiState,
    contentPadding: PaddingValues,
    onOpenTournament: (String) -> Unit,
    onOpenLive: () -> Unit,
    onOpenCreateLeague: () -> Unit,
    onOpenQuickMatch: () -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    var filterTab by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=My Leagues, 2=Scorer, 3=Public
    var search by rememberSaveable { mutableStateOf("") }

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

    val userInitial = uiState.currentUserName
        .ifBlank { uiState.currentUserEmail.substringBefore("@").ifBlank { "G" } }
        .take(1)
        .uppercase()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ext.canvas),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 98.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Clean Top Greeting Header (Explore / GullyKeHeroes + User Avatar)
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Explore",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.inkMuted,
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "GullyKeHeroes",
                            style = MaterialTheme.typography.headlineLarge,
                            color = ext.inkNavy
                        )
                        Surface(color = ext.mintSoft, shape = RoundedCornerShape(999.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = ext.mintDeep, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("₹0", color = ext.mintDeep, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(8.dp, CircleShape, ambientColor = ext.indigo.copy(alpha = 0.16f))
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ext.coralStart, ext.coralEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(userInitial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
        }

        // Rounded White Search Pill + Circular Mint Search Button (Image 1 Hotel Explore style!)
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(999.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (search.isEmpty()) {
                                Text(
                                    text = "Search leagues, city, turf...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.inkLight
                                )
                            }
                            BasicTextField(
                                value = search,
                                onValueChange = { search = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = ext.inkNavy),
                                cursorBrush = SolidColor(ext.mint),
                                modifier = Modifier.fillMaxWidth().testTag("hub_search_input")
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .shadow(10.dp, CircleShape, ambientColor = ext.mint.copy(alpha = 0.4f), spotColor = ext.mint.copy(alpha = 0.5f))
                        .clip(CircleShape)
                        .background(ext.mint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Status Feedback Banner
        if (uiState.statusMessage != null) {
            item {
                val bg = if (uiState.statusIsError) Color(0xFFFFF1F4) else ext.mintSoft
                val tone = if (uiState.statusIsError) ext.badDeep else ext.mintDeep
                Surface(
                    color = bg,
                    border = BorderStroke(1.dp, tone.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(uiState.statusMessage, color = ext.inkNavy, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearStatus) {
                            Text("OK", color = tone, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Signature Fitness-Diary Overview Card with Animated Circular Ring!
        item {
            DiaryOverviewCard(
                myCount = uiState.myTournaments.size,
                scorerCount = uiState.assignedTournaments.size,
                publicCount = uiState.publicTournaments.size,
                totalTeams = uiState.allKnownTournaments.sumOf { it.teams.size },
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            )
        }

        // Horizontal Gradient Quick-Action Cards (Exact rounded-top-right style from Image 3!)
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Start",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.inkNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Ad-Free · ₹0",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.indigo,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GradientFeatureCard(
                        title = "New\nLeague",
                        subtitle = "Bulk squads\n& custom rules",
                        footer = "FREE",
                        icon = Icons.Default.EmojiEvents,
                        colors = listOf(ext.coralStart, ext.coralEnd),
                        onClick = onOpenCreateLeague,
                        testTag = "hub_new_tournament_button"
                    )
                    GradientFeatureCard(
                        title = "Quick\nMatch",
                        subtitle = "Instant toss\n& live pad",
                        footer = "10 SEC",
                        icon = Icons.Default.Bolt,
                        colors = listOf(ext.indigo, ext.indigoEnd),
                        onClick = onOpenQuickMatch,
                        testTag = "hub_quick_match_button"
                    )
                    GradientFeatureCard(
                        title = "Live\nScores",
                        subtitle = "Match center\n& scorecard",
                        footer = "WATCH",
                        icon = Icons.Default.RadioButtonChecked,
                        colors = listOf(ext.roseStart, ext.roseEnd),
                        onClick = onOpenLive,
                        testTag = "hub_live_center_button"
                    )
                }
            }
        }

        // Category / Filter Pill Chips (Image 4 Design Course style!)
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tournaments",
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.inkNavy,
                    fontWeight = FontWeight.Bold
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
                        val selected = filterTab == idx
                        FilterChip(
                            selected = selected,
                            onClick = { filterTab = idx },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (selected) ext.sky else ext.borderPurple),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ext.sky,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = ext.inkMuted
                            )
                        )
                    }
                }
            }
        }

        // Tournament Cards (Image 1 Hotel Explore Card Feel!)
        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = ext.indigo.copy(alpha = 0.06f)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_gkh_stadium_card),
                            contentDescription = "Rooftop box cricket arena",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        )
                        Text(
                            text = if (search.isNotBlank()) "No leagues matched" else "Host your first tournament!",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.inkNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap '+ New League' or the center '+' button to add teams, paste squads & start scoring free.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.inkMuted,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, t -> t.id }) { idx, tournament ->
                ExploreTournamentCard(
                    tournament = tournament,
                    isFeatured = idx == 0,
                    isOwner = uiState.canManageTournament(tournament),
                    isScorer = uiState.canScoreTournament(tournament),
                    onClick = { onOpenTournament(tournament.id) },
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DiaryOverviewCard(
    myCount: Int,
    scorerCount: Int,
    publicCount: Int,
    totalTeams: Int,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val totalLeagues = (myCount + scorerCount + publicCount).coerceAtLeast(1)
    val rawProgress = ((myCount + scorerCount).toFloat() / totalLeagues.toFloat()).coerceIn(0.22f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 800),
        label = "ring_progress"
    )
    val cardShape = RoundedCornerShape(topStart = 20.dp, topEnd = 52.dp, bottomStart = 20.dp, bottomEnd = 20.dp)

    Card(
        modifier = modifier.shadow(
            elevation = 14.dp,
            shape = cardShape,
            ambientColor = ext.indigo.copy(alpha = 0.12f),
            spotColor = ext.indigo.copy(alpha = 0.14f)
        ),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(ext.indigo.copy(alpha = 0.4f))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("My Leagues", style = MaterialTheme.typography.labelSmall, color = ext.inkLight)
                            Text(
                                text = "$myCount active",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = ext.inkNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(ext.coralStart.copy(alpha = 0.6f))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Scoring Duty", style = MaterialTheme.typography.labelSmall, color = ext.inkLight)
                            Text(
                                text = "$scorerCount leagues",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                color = ext.inkNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Animated Smooth Circular Progress Ring (Image 3 signature widget!)
                Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 10.dp.toPx()
                        val inset = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = Color(0xFFEDF0F7),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(ext.indigo, ext.sky, ext.mint, ext.indigo)),
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$totalTeams",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = ext.indigo,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Teams",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.inkLight
                        )
                    }
                }
            }

            // Clean 3-column mini progress row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiniBarMetric("Public", "$publicCount", ext.mint, 0.72f, Modifier.weight(1f))
                MiniBarMetric("Plan", "Free", ext.indigo, 1.0f, Modifier.weight(1f))
                MiniBarMetric("Ads", "Zero", ext.coralStart, 0.15f, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniBarMetric(
    label: String,
    value: String,
    color: Color,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ext.inkNavy, fontWeight = FontWeight.SemiBold)
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(99.dp))
        )
        Text(value, style = MaterialTheme.typography.labelSmall, color = ext.inkLight)
    }
}

@Composable
private fun GradientFeatureCard(
    title: String,
    subtitle: String,
    footer: String,
    icon: ImageVector,
    colors: List<Color>,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(topStart = 12.dp, topEnd = 40.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    Box(
        modifier = Modifier
            .width(126.dp)
            .height(166.dp)
            .shadow(12.dp, shape, ambientColor = colors.first().copy(alpha = 0.35f), spotColor = colors.first().copy(alpha = 0.4f))
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(14.dp)
    ) {
        // Soft floating top-left translucent circle badge
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f))
                .align(Alignment.TopStart),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
        }

        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.88f),
                lineHeight = 13.sp
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = footer,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun ExploreTournamentCard(
    tournament: CustomTournament,
    isFeatured: Boolean,
    isOwner: Boolean,
    isScorer: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = ext.indigo.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .testTag("tournament_card_${tournament.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column {
            if (isFeatured) {
                Box(modifier = Modifier.fillMaxWidth().height(118.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gkh_stadium_card),
                        contentDescription = tournament.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = Color.White.copy(alpha = 0.92f), shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = tournament.format.shortTag,
                                color = ext.indigo,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (tournament.isPublic) {
                            Surface(color = Color.White.copy(alpha = 0.92f), shape = CircleShape) {
                                Icon(
                                    Icons.Default.Public,
                                    contentDescription = "Public",
                                    tint = ext.mintDeep,
                                    modifier = Modifier.padding(6.dp).size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isFeatured) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(color = ext.indigoSoft, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = tournament.format.shortTag,
                                color = ext.indigo,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(color = ext.mintSoft, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "${tournament.defaultOvers} OV",
                                color = ext.mintDeep,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (isOwner) {
                            Surface(color = Color(0xFFFFF4DE), shape = RoundedCornerShape(999.dp)) {
                                Text("OWNER", color = Color(0xFFB45309), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        } else if (isScorer) {
                            Surface(color = ext.skySoft, shape = RoundedCornerShape(999.dp)) {
                                Text("SCORER", color = ext.indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (tournament.isPublic) {
                            Icon(Icons.Default.Public, contentDescription = "Public", tint = ext.mint, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = tournament.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ext.inkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val loc = listOf(tournament.venue, tournament.city).filter { it.isNotBlank() }.joinToString(", ")
                        if (loc.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = ext.mint, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(loc, style = MaterialTheme.typography.labelSmall, color = ext.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = tournament.planTier.priceTag,
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = ext.mintDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${tournament.defaultOvers} ov",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.inkLight
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = ext.indigo, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${tournament.teams.size} Teams", style = MaterialTheme.typography.labelSmall, color = ext.inkNavy, fontWeight = FontWeight.Medium)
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
                            color = ext.inkMuted
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open tournament", tint = ext.mint, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}
