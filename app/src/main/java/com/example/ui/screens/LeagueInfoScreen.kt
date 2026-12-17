package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.seed.SrplSeedData
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.LocalSrplColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeagueInfoScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Rules
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(title = "Rules")
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                    border = BorderStroke(1.dp, ext.borderPurple)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SrplSeedData.rules.forEach { rule ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = ext.gold,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // Awards
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(title = "Awards")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AwardsColumnCard(
                        items = SrplSeedData.awards.take(4),
                        modifier = Modifier.weight(1f)
                    )
                    AwardsColumnCard(
                        items = SrplSeedData.awards.drop(4),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "🍽️ Food  •  💧 Water  •  🎉 Lots of Entertainment",
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.gold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Contact + QRs
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(title = "Contact")
                Text(
                    text = "Kuch poochna ho to organizer se WhatsApp par baat karo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )

                SrplSeedData.contacts.forEach { contact ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                        border = BorderStroke(1.dp, ext.borderPurple)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = ext.gold
                            )
                            Text(
                                text = contact.phoneDisplay,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.lavender
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GoldPrimaryButton(
                                    text = "WhatsApp",
                                    onClick = {
                                        val digits = contact.phoneRaw.filter { it.isDigit() }
                                        openExternalUrl(context, "https://wa.me/$digits")
                                    },
                                    modifier = Modifier.testTag("whatsapp_${contact.name}")
                                )
                                GoldOutlinedButton(
                                    text = "Call",
                                    onClick = {
                                        openExternalUrl(context, "tel:${contact.phoneRaw}")
                                    },
                                    modifier = Modifier.testTag("call_${contact.name}")
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QrInfoCard(
                        assetPath = "file:///android_asset/qr/qr_map.png",
                        contentDesc = stringResource(R.string.cd_map_qr),
                        title = "📍 Turf Location",
                        subtitle = "PR Turf & Sports, Sakinaka\nScan karo, map khulega",
                        modifier = Modifier.weight(1f)
                    )
                    QrInfoCard(
                        assetPath = "file:///android_asset/qr/qr_insta.png",
                        contentDesc = stringResource(R.string.cd_insta_qr),
                        title = "📸 Instagram",
                        subtitle = "@srpl_season_4\nScan karo, follow karo",
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoldOutlinedButton(
                        text = "Ground ka Map",
                        onClick = { openExternalUrl(context, SrplSeedData.MAP_LINK) },
                        modifier = Modifier.testTag("ground_map_button")
                    )
                    GoldOutlinedButton(
                        text = "📸 Instagram @srpl_season_4",
                        onClick = { openExternalUrl(context, SrplSeedData.INSTA_LINK) },
                        modifier = Modifier.testTag("instagram_button")
                    )
                }
            }
        }

        // Organisers & Footer
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(title = "Organisers")
                Text(
                    text = "League organised by Star Boys",
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.gold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                SrplSeedData.organisers.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { member ->
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
                                border = BorderStroke(1.dp, ext.borderPurple)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = member.role,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.lavender,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ext.bgDeep)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "★ Organized by Star Boys and Team ★",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.gold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Website created and edited by Shoaib Sarvaiya",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.lavender,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Star Boys Premier League – Season 4 · 24 December 2026",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.lavender,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AwardsColumnCard(items: List<String>, modifier: Modifier = Modifier) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { award ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = ext.gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = award,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun QrInfoCard(
    assetPath: String,
    contentDesc: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = assetPath,
                contentDescription = contentDesc,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(6.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ext.gold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ext.lavender,
                textAlign = TextAlign.Center
            )
        }
    }
}
