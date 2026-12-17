package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val SrplDarkColorScheme = darkColorScheme(
    primary = SrplGold,
    onPrimary = SrplPurple,
    primaryContainer = SrplPurpleAccent,
    onPrimaryContainer = SrplWhite,
    secondary = SrplAmber,
    onSecondary = SrplPurple,
    secondaryContainer = SrplCard,
    onSecondaryContainer = SrplLavender,
    tertiary = SrplOkMint,
    onTertiary = SrplOkDeep,
    background = SrplBg,
    onBackground = SrplWhite,
    surface = SrplCard,
    onSurface = SrplWhite,
    surfaceVariant = SrplCardDark,
    onSurfaceVariant = SrplLavender,
    outline = SrplPurpleAccent,
    error = SrplBadRed,
    onError = SrplWhite
)

private val SrplShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SrplTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSrplColors provides SrplExtendedColors()) {
        MaterialTheme(
            colorScheme = SrplDarkColorScheme,
            typography = SrplTypography,
            shapes = SrplShapes,
            content = content
        )
    }
}
