package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchHeroCard
import com.example.data.model.MatchHeroRole
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.shortTeamName
import com.example.data.model.teamColorFor
import com.example.ui.components.PlayerPhotoBox
import com.example.ui.components.TeamLogoImage
import com.example.ui.components.resolvePhotoKey
import com.example.ui.theme.LocalSrplColors
import com.example.util.CricketScorerEngine

private fun ribbonColorFor(role: MatchHeroRole): Color = when (role) {
    MatchHeroRole.PLAYER_OF_THE_MATCH -> Color(0xFFB71C1C)
    MatchHeroRole.BEST_BATTER -> Color(0xFFC25E00)
    MatchHeroRole.BEST_BOWLER -> Color(0xFF6A1B9A)
    MatchHeroRole.BEST_FIELDER -> Color(0xFF0277BD)
    MatchHeroRole.FIGHTER_OF_THE_MATCH -> Color(0xFF00796B)
}

@Composable
fun MatchSummaryTabView(
    record: MatchScorecardRecord?,
    playerPhotosByKey: Map<String, String>,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    if (record == null || record.innings1 == null) {
        EmptyMatchInfoBox("Match shuru hote hi yahan 'Heroes of the match' summary, Player of the Match, Best Batter, Best Bowler aur Best Fielder bade photos ke saath dikhenge.")
        return
    }

    val heroes = remember(record) { CricketScorerEngine.computeMatchHeroes(record) }
    val cards = heroes.orderedCards()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (record.resultSummary.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ext.okMint.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ext.okMint.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = ext.gold,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (record.phase == MatchPhase.COMPLETED) "FINAL RESULT" else "LIVE MATCH STANDINGS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ext.okMint
                            )
                            Text(
                                text = record.resultSummary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ext.inkNavy
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Heroes of the match",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = ext.inkNavy
                )
                if (record.phase != MatchPhase.COMPLETED) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.gold.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "AUTO-UPDATING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.gold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        if (cards.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated)
                ) {
                    Text(
                        text = "Balls record hote hi top performers yahan dikhenge.",
                        color = ext.lavender,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(cards, key = { "${it.role.name}_${it.playerName}" }) { card ->
                MatchHeroPhotoCard(
                    card = card,
                    photoId = resolvePhotoKey(card.playerName, playerPhotosByKey),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun MatchHeroesEmbeddedSection(
    record: MatchScorecardRecord,
    playerPhotosByKey: Map<String, String>,
    modifier: Modifier = Modifier
) {
    val heroes = remember(record) { CricketScorerEngine.computeMatchHeroes(record) }
    val cards = heroes.orderedCards()
    if (cards.isEmpty()) return

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Heroes of the match",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = LocalSrplColors.current.inkNavy
        )
        cards.forEach { card ->
            MatchHeroPhotoCard(
                card = card,
                photoId = resolvePhotoKey(card.playerName, playerPhotosByKey),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MatchHeroPhotoCard(
    card: MatchHeroCard,
    photoId: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val context = LocalContext.current
    val ribbonColor = ribbonColorFor(card.role)
    val accent = if (card.role == MatchHeroRole.PLAYER_OF_THE_MATCH) ext.gold else ribbonColor
    val localModel = if (photoId.isNotBlank()) "file:///android_asset/photos/$photoId.jpg" else null
    val driveFallback = if (photoId.isNotBlank()) "https://drive.google.com/thumbnail?id=$photoId&sz=w1000" else null

    val shareText = buildString {
        append("🏏 SRPL Season 4 – ${card.role.label}!\n")
        append("⭐ ${card.playerName} (${shortTeamName(card.teamName)})\n")
        append("📊 ${card.statsLine}\n")
        append("🔥 MVP 2.0 Impact: ${CricketScorerEngine.formatMvp(card.mvpPoints)}")
        if (card.pressureIndex > 0.0) {
            append(" (PI ${CricketScorerEngine.formatPressure(card.pressureIndex)} · ${CricketScorerEngine.pressureLabel(card.pressureIndex)})")
        }
    }

    Card(
        modifier = modifier.testTag("hero_card_${card.role.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Big Photo Banner with top-left Ribbon & top-right Share Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(ext.inputBg)
            ) {
                if (photoId.isNotBlank()) {
                    PlayerPhotoBox(
                        name = card.playerName,
                        photoId = photoId,
                        assetModel = localModel,
                        driveFallbackUrl = driveFallback,
                        cornerRadius = 0.dp,
                        initialsSizeSp = 64f,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(18.dp)
                            .alpha(0.45f)
                    )
                }
                PlayerPhotoBox(
                    name = card.playerName,
                    photoId = photoId,
                    assetModel = localModel,
                    driveFallbackUrl = driveFallback,
                    cornerRadius = 0.dp,
                    initialsSizeSp = 64f,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxSize()
                )

                // Subtle bottom gradient for clean seam into stats section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ext.cardElevated.copy(alpha = 0.85f))
                            )
                        )
                )

                // Top-left colored ribbon badge
                Surface(
                    color = ribbonColor,
                    shape = RoundedCornerShape(bottomEnd = 16.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = card.role.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                // Top-right circular share button (48.dp touch target)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share ${card.role.label}"))
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share ${card.role.label}",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Info & MVP Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.playerName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.inkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (card.teamName.isNotBlank()) {
                                TeamLogoImage(
                                    teamName = card.teamName,
                                    size = 18.dp,
                                    isCircle = true,
                                    borderColor = teamColorFor(card.teamName)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = shortTeamName(card.teamName).ifBlank { "SRPL Season 4" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.lavender
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = card.statsLine,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ext.inkNavy
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "IMPACT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.lavender
                        )
                        Text(
                            text = CricketScorerEngine.formatMvp(card.mvpPoints),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF26C6DA)
                        )
                        if (card.pressureIndex > 0.0) {
                            val piTier = CricketScorerEngine.pressureLabel(card.pressureIndex)
                            val piColor = when (piTier) {
                                "CRITICAL" -> ext.badRed
                                "HIGH" -> ext.gold
                                "MEDIUM" -> Color(0xFF26C6DA)
                                else -> ext.okMint
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = piColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, piColor.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "PI ${CricketScorerEngine.formatPressure(card.pressureIndex)} · $piTier",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = piColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, card.role.ctaLabel))
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF26C6DA).copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ext.skySoft,
                        contentColor = ext.inkNavy
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = card.role.ctaLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
