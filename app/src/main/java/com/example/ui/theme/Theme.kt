package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GkhLightColorScheme = lightColorScheme(
    primary = GkhIndigo,
    onPrimary = Color.White,
    primaryContainer = GkhIndigoSoft,
    onPrimaryContainer = GkhInkNavy,
    secondary = GkhMint,
    onSecondary = Color.White,
    secondaryContainer = GkhMintSoft,
    onSecondaryContainer = GkhMintDeep,
    tertiary = GkhSky,
    onTertiary = Color.White,
    tertiaryContainer = GkhSkySoft,
    onTertiaryContainer = GkhInkNavy,
    background = GkhCanvas,
    onBackground = GkhInkNavy,
    surface = GkhWhite,
    onSurface = GkhInkNavy,
    surfaceVariant = GkhSoftSurface,
    onSurfaceVariant = GkhInkMuted,
    outline = GkhBorder,
    outlineVariant = Color(0xFFEDF1F7),
    error = GkhBadRed,
    onError = Color.White
)

private val GkhShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SrplTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSrplColors provides SrplExtendedColors()) {
        MaterialTheme(
            colorScheme = GkhLightColorScheme,
            typography = SrplTypography,
            shapes = GkhShapes,
            content = content
        )
    }
}
