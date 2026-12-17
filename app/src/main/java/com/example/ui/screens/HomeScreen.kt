package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.seed.SrplSeedData
import com.example.ui.components.GoldOutlinedButton
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.CountdownState
import com.example.ui.viewmodel.TournamentUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: TournamentUiState,
    onNavigateToFixtures: () -> Unit,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HeroBanner(
                countdown = uiState.countdown,
                onRegisterClick = {
                    openExternalUrl(context, SrplSeedData.FORM_LINK, "Browser not found")
                },
                onFixturesClick = onNavigateToFixtures
            )
        }

        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SectionHeader(title = "Registration")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeeCard(
                        title = "Captain Fees",
                        amount = "₹1,500",
                        subtitle = "6 captains, 6 teams",
                        modifier = Modifier.weight(1f)
                    )
                    FeeCard(
                        title = "Player Fees",
                        amount = "₹400",
                        subtitle = "Har player ke liye",
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Form bharo, phir fees UPI se bhejo aur payment ka screenshot organizer ko WhatsApp karo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoldPrimaryButton(
                        text = "Registration Form Bharo",
                        onClick = {
                            openExternalUrl(context, SrplSeedData.FORM_LINK, "Unable to open form")
                        },
                        modifier = Modifier.testTag("register_form_button")
                    )
                    GoldOutlinedButton(
                        text = "UPI se Pay Karo",
                        onClick = {
                            val upiUri = "upi://pay?pa=${Uri.encode(SrplSeedData.UPI_ID)}" +
                                "&pn=${Uri.encode(SrplSeedData.UPI_NAME)}&cu=INR"
                            openExternalUrl(context, upiUri, "Koi UPI app nahi mila. QR scan karein.")
                        },
                        modifier = Modifier.testTag("upi_pay_button")
                    )
                }

                UpiQrCard(
                    onCopyUpi = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("UPI ID", SrplSeedData.UPI_ID))
                        Toast.makeText(context, "UPI ID copied: ${SrplSeedData.UPI_ID}", Toast.LENGTH_SHORT).show()
                    }
                )

                PublicLivePortalCard(
                    onOpenLink = {
                        openExternalUrl(context, SrplSeedData.PUBLIC_LIVE_WEB_URL, "Browser not found")
                    },
                    onCopyLink = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("SRPL Live Link", SrplSeedData.PUBLIC_LIVE_WEB_URL))
                        Toast.makeText(context, "Public Live Link copied!", Toast.LENGTH_SHORT).show()
                    },
                    onShareLink = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "🏏 SRPL Season 4 Live Score, Scorecard, Points Table & Leaderboard online dekhein:\n${SrplSeedData.PUBLIC_LIVE_WEB_URL}"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share SRPL Live Link"))
                    }
                )

                AccountStatusCard(
                    userName = uiState.currentUserName,
                    userEmail = uiState.currentUserEmail,
                    isAdmin = uiState.isTournamentAdmin,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroBanner(
    countdown: CountdownState,
    onRegisterClick: () -> Unit,
    onFixturesClick: () -> Unit
) {
    val ext = LocalSrplColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "logo_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_y"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ext.heroTop.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 680.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = "file:///android_asset/logo.png",
                contentDescription = stringResource(R.string.cd_league_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(124.dp)
                    .offset(y = floatOffset.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "STAR BOYS",
                style = MaterialTheme.typography.headlineLarge,
                fontSize = 24.sp,
                color = Color.White,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "PREMIER LEAGUE",
                style = MaterialTheme.typography.displayLarge,
                color = ext.gold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.season_label),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = ext.gold,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CountdownUnit(value = countdown.days, label = "Din")
                CountdownUnit(value = countdown.hours, label = "Ghante")
                CountdownUnit(value = countdown.minutes, label = "Minute")
                CountdownUnit(value = countdown.seconds, label = "Second")
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Event,
                    contentDescription = null,
                    tint = ext.gold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "24 December 2026",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.lavender
                )
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = ext.gold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Raat 10pm se 4am",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.lavender
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoldPrimaryButton(
                    text = stringResource(R.string.register_cta),
                    onClick = onRegisterClick,
                    modifier = Modifier.testTag("hero_register_button")
                )
                GoldOutlinedButton(
                    text = stringResource(R.string.fixtures_cta),
                    onClick = onFixturesClick,
                    modifier = Modifier.testTag("hero_fixtures_button")
                )
            }
        }
    }
}

@Composable
private fun CountdownUnit(value: Long, label: String) {
    val ext = LocalSrplColors.current
    Column(
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ext.cardElevated)
            .border(2.dp, ext.gold, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.displayMedium,
            fontSize = 28.sp,
            color = ext.gold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ext.lavender
        )
    }
}

@Composable
private fun FeeCard(
    title: String,
    amount: String,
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
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.displayMedium,
                color = ext.gold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = ext.lavender,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun UpiQrCard(onCopyUpi: () -> Unit) {
    val ext = LocalSrplColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = "file:///android_asset/upi-qr.jpg",
                contentDescription = stringResource(R.string.cd_upi_qr),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = SrplSeedData.UPI_NAME,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "UPI ID: ${SrplSeedData.UPI_ID}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.gold
                )
                IconButton(
                    onClick = onCopyUpi,
                    modifier = Modifier.testTag("copy_upi_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy UPI ID",
                        tint = ext.gold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = "Kisi bhi UPI app se scan karo. Payment ke baad screenshot WhatsApp karna na bhoolo.",
                style = MaterialTheme.typography.labelMedium,
                color = ext.lavender,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PublicLivePortalCard(
    onOpenLink: () -> Unit,
    onCopyLink: () -> Unit,
    onShareLink: () -> Unit
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = ext.gold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "PUBLIC LIVE LINK (BROWSER VIEW)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = ext.gold
                )
            }
            Text(
                text = "Bina app install kiye sab log is link se Cricbuzz-style Live Score, Scorecard, Points Table aur Player Leaderboard browser me dekh sakte hain:",
                style = MaterialTheme.typography.labelMedium,
                color = ext.lavender
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ext.cardInner,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = SrplSeedData.PUBLIC_LIVE_WEB_URL,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.okMint,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onCopyLink, modifier = Modifier.testTag("copy_public_link_button")) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy public link",
                            tint = ext.gold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoldOutlinedButton(
                    text = "Open in Browser",
                    onClick = onOpenLink,
                    modifier = Modifier.weight(1f).testTag("open_public_link_button")
                )
                GoldPrimaryButton(
                    text = "Share Link",
                    onClick = onShareLink,
                    modifier = Modifier.weight(1f).testTag("share_public_link_button")
                )
            }
        }
    }
}

@Composable
private fun AccountStatusCard(
    userName: String,
    userEmail: String,
    isAdmin: Boolean,
    onSignOut: () -> Unit
) {
    val ext = LocalSrplColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ext.cardElevated),
        border = BorderStroke(1.dp, ext.borderPurple)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = ext.okMint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = userName.ifBlank { userEmail.ifBlank { "Signed In" } },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = if (isAdmin) "Tournament Admin Panel · Full Control" else "Live Viewer Mode · Read Only",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAdmin) ext.gold else ext.lavender
                    )
                }
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign out",
                    tint = ext.gold
                )
            }
        }
    }
}
