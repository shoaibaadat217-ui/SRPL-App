package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand & surface tokens preserving the Royal Floodlit Night Cricket palette
val SrplBg = Color(0xFF14052E)
val SrplBgDeep = Color(0xFF0D031F)
val SrplBgHeroTop = Color(0xFF6A2CF0)
val SrplPurple = Color(0xFF2A0A5E)
val SrplPurpleAccent = Color(0xFF4A1A9E)
val SrplCard = Color(0xFF220A4D)
val SrplCardDark = Color(0xFF1A0840)
val SrplInputBg = Color(0xFF10042A)

val SrplGold = Color(0xFFFFC61A)
val SrplAmber = Color(0xFFFF9D00)
val SrplGoldShadow = Color(0xFF7A4A00)

val SrplWhite = Color(0xFFFFFFFF)
val SrplLavender = Color(0xFFCDB8FF)

val SrplWinGreen = Color(0xFF7DFFA0)
val SrplOkMint = Color(0xFF2EE59D)
val SrplOkDeep = Color(0xFF04281B)
val SrplBadRed = Color(0xFFFF5470)
val SrplBadDeep = Color(0xFFE0344F)

// Team signature colors
val TeamNawab = Color(0xFF22C55E)
val TeamRoyal = Color(0xFF3B82F6)
val TeamKings = Color(0xFFF5B301)
val TeamMaharaja = Color(0xFFEF4444)
val TeamPrince = Color(0xFFA855F7)
val TeamSultan = Color(0xFF06B6D4)

@Immutable
data class SrplExtendedColors(
    val bgDeep: Color = SrplBgDeep,
    val heroTop: Color = SrplBgHeroTop,
    val cardElevated: Color = SrplCard,
    val cardInner: Color = SrplCardDark,
    val inputBg: Color = SrplInputBg,
    val gold: Color = SrplGold,
    val amber: Color = SrplAmber,
    val lavender: Color = SrplLavender,
    val winGreen: Color = SrplWinGreen,
    val okMint: Color = SrplOkMint,
    val okDeep: Color = SrplOkDeep,
    val badRed: Color = SrplBadRed,
    val badDeep: Color = SrplBadDeep,
    val borderPurple: Color = SrplPurpleAccent,
    // Compatibility aliases so shared scoring components stay crisp on dark theme
    val canvas: Color = SrplBg,
    val inkNavy: Color = SrplWhite,
    val inkMuted: Color = SrplLavender,
    val inkLight: Color = SrplLavender.copy(alpha = 0.7f),
    val mint: Color = SrplOkMint,
    val mintSoft: Color = SrplOkMint.copy(alpha = 0.16f),
    val mintDeep: Color = SrplOkMint,
    val indigo: Color = SrplGold,
    val indigoEnd: Color = SrplAmber,
    val indigoSoft: Color = SrplPurpleAccent.copy(alpha = 0.4f),
    val skySoft: Color = Color(0xFF26C6DA).copy(alpha = 0.14f)
)

val LocalSrplColors = staticCompositionLocalOf { SrplExtendedColors() }
