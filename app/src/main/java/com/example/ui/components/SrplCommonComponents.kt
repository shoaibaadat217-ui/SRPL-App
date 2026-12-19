package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.shortTeamName
import com.example.data.model.teamColorFor
import com.example.data.seed.SrplSeedData
import com.example.ui.theme.LocalSrplColors
import com.example.util.CricketScorerEngine
import com.example.util.SrplFormatters

fun resolvePhotoKey(playerName: String, photoMap: Map<String, String>): String {
    val norm = CricketScorerEngine.normalizePlayerName(playerName)
    if (norm.isBlank()) return ""
    SrplSeedData.manualPhoto[norm]?.let { return it }
    photoMap[norm]?.takeIf { it.isNotBlank() }?.let { return it }
    for ((k, v) in photoMap) {
        if (k.length >= 4 && v.isNotBlank() && (norm.startsWith(k) || k.startsWith(norm))) return v
    }
    return ""
}

val LocalDisablePlayerPhotos = compositionLocalOf { false }

@Composable
fun PlayerAvatarCircle(
    name: String,
    photoId: String,
    size: Dp = 28.dp,
    borderColor: Color = LocalSrplColors.current.gold.copy(alpha = 0.7f),
    modifier: Modifier = Modifier
) {
    val ext = LocalSrplColors.current
    val disablePhotos = LocalDisablePlayerPhotos.current
    val cleanId = if (disablePhotos) "" else photoId.trim()
    val localModel = if (cleanId.isNotBlank()) "file:///android_asset/photos/$cleanId.jpg" else null
    val driveFallback = if (cleanId.isNotBlank()) "https://drive.google.com/thumbnail?id=$cleanId&sz=w400" else null

    var currentModel by remember(cleanId) { mutableStateOf<String?>(localModel) }
    var triedFallback by remember(cleanId) { mutableStateOf(false) }
    var showInitials by remember(cleanId) { mutableStateOf(localModel == null) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(ext.inputBg)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!showInitials && currentModel != null) {
            AsyncImage(
                model = currentModel,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.45f),
                onError = {
                    if (!triedFallback && driveFallback != null && currentModel != driveFallback) {
                        triedFallback = true
                        currentModel = driveFallback
                    } else {
                        showInitials = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = SrplFormatters.initials(CricketScorerEngine.displayPlayerName(name)),
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.36f).sp,
                color = ext.gold
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val ext = LocalSrplColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(6.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ext.gold)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.headlineLarge,
            color = ext.gold,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun TeamLogoImage(
    teamName: String,
    size: Dp,
    modifier: Modifier = Modifier,
    isCircle: Boolean = false,
    borderColor: Color = teamColorFor(teamName)
) {
    val short = shortTeamName(teamName).lowercase()
    val shape: Shape = if (isCircle) CircleShape else RoundedCornerShape(percent = 22)
    var loadFailed by remember(short) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(LocalSrplColors.current.inputBg)
            .border(
                width = if (isCircle) 2.5.dp else 1.dp,
                color = if (isCircle) borderColor else Color.White.copy(alpha = 0.22f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!loadFailed && short.isNotBlank()) {
            AsyncImage(
                model = "file:///android_asset/logos/$short.jpg",
                contentDescription = stringResource(R.string.cd_team_logo),
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = SrplFormatters.initials(shortTeamName(teamName)),
                color = borderColor,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp
            )
        }
    }
}

@Composable
fun PlayerPhotoBox(
    name: String,
    photoId: String,
    assetModel: Any?,
    driveFallbackUrl: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    initialsSizeSp: Float = 28f,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = BiasAlignment(0f, -0.45f)
) {
    val ext = LocalSrplColors.current
    val disablePhotos = LocalDisablePlayerPhotos.current
    val effectiveAsset = if (disablePhotos) null else assetModel
    var currentModel by remember(photoId, effectiveAsset) { mutableStateOf(effectiveAsset) }
    var triedFallback by remember(photoId, disablePhotos) { mutableStateOf(false) }
    var showInitials by remember(photoId, effectiveAsset) { mutableStateOf(effectiveAsset == null) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(ext.inputBg),
        contentAlignment = Alignment.Center
    ) {
        if (!showInitials && currentModel != null) {
            AsyncImage(
                model = currentModel,
                contentDescription = stringResource(R.string.cd_player_photo),
                contentScale = contentScale,
                alignment = alignment,
                onError = {
                    if (!triedFallback && driveFallbackUrl != null && currentModel != driveFallbackUrl) {
                        triedFallback = true
                        currentModel = driveFallbackUrl
                    } else {
                        showInitials = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = SrplFormatters.initials(name),
                style = MaterialTheme.typography.headlineLarge,
                fontSize = initialsSizeSp.sp,
                color = ext.gold
            )
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val ext = LocalSrplColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(30.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = ext.borderPurple.copy(alpha = 0.4f),
            disabledContentColor = ext.lavender.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = if (enabled) {
                        Brush.verticalGradient(listOf(ext.gold, ext.amber))
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                ext.borderPurple.copy(alpha = 0.4f),
                                ext.borderPurple.copy(alpha = 0.4f)
                            )
                        )
                    },
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun GoldOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val ext = LocalSrplColors.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(30.dp),
        border = BorderStroke(1.5.dp, if (enabled) ext.gold else ext.borderPurple),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.gold),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

fun openExternalUrl(context: Context, url: String, fallbackToast: String = "Unable to open link") {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
    } catch (_: Throwable) {
        Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
    }
}
