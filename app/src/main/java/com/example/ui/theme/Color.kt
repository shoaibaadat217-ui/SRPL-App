package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// GullyKeHeroes Soft-Modern Light Sports Palette
// Inspired by crisp airy card UI: Hotel Explore mint, Fitness Diary indigo & coral, Design Course sky blue
val GkhCanvas = Color(0xFFF2F4F8)
val GkhWhite = Color(0xFFFFFFFF)
val GkhSoftSurface = Color(0xFFEEF2F7)
val GkhBorder = Color(0xFFE1E8F0)

val GkhInkNavy = Color(0xFF17262A)
val GkhInkMuted = Color(0xFF5A6B7C)
val GkhInkLight = Color(0xFF8A99A8)

val GkhMint = Color(0xFF54D3C2)
val GkhMintDeep = Color(0xFF0E6B60)
val GkhMintSoft = Color(0xFFE6F8F5)

val GkhIndigo = Color(0xFF5E72E4)
val GkhIndigoEnd = Color(0xFF5C5EDD)
val GkhIndigoSoft = Color(0xFFECEFFD)

val GkhCoralStart = Color(0xFFFA7D82)
val GkhCoralEnd = Color(0xFFFFB295)

val GkhRoseStart = Color(0xFFFE95B6)
val GkhRoseEnd = Color(0xFFFF5287)

val GkhSky = Color(0xFF00B6F0)
val GkhSkySoft = Color(0xFFE5F7FD)

val GkhGold = Color(0xFF2633C5) // High-contrast primary accent on light surfaces (indigo-royal)
val GkhTrophyGold = Color(0xFFF59E0B)
val GkhAmber = Color(0xFFFF9F1C)
val GkhWinGreen = Color(0xFF10B981)
val GkhBadRed = Color(0xFFEF476F)
val GkhBadDeep = Color(0xFFD62D56)

// Legacy symbol aliases remapped cleanly to the airy light palette
val SrplBg = GkhCanvas
val SrplBgDeep = GkhWhite
val SrplBgHeroTop = GkhIndigo
val SrplPurple = GkhInkNavy
val SrplPurpleAccent = GkhBorder
val SrplCard = GkhWhite
val SrplCardDark = GkhSoftSurface
val SrplInputBg = GkhSoftSurface

val SrplGold = GkhGold
val SrplAmber = GkhAmber
val SrplGoldShadow = Color(0xFF1A2288)

val SrplWhite = GkhInkNavy
val SrplLavender = GkhInkMuted

val SrplWinGreen = GkhWinGreen
val SrplOkMint = GkhMint
val SrplOkDeep = GkhMintDeep
val SrplBadRed = GkhBadRed
val SrplBadDeep = GkhBadDeep

// Team signature colors (vivid, balanced on light cards)
val TeamNawab = Color(0xFF10B981)
val TeamRoyal = Color(0xFF3B82F6)
val TeamKings = Color(0xFFF59E0B)
val TeamMaharaja = Color(0xFFEF4444)
val TeamPrince = Color(0xFF8B5CF6)
val TeamSultan = Color(0xFF06B6D4)

@Immutable
data class SrplExtendedColors(
    val bgDeep: Color = GkhWhite,
    val heroTop: Color = GkhIndigo,
    val cardElevated: Color = GkhWhite,
    val cardInner: Color = GkhSoftSurface,
    val inputBg: Color = GkhSoftSurface,
    val gold: Color = GkhIndigo,
    val amber: Color = GkhAmber,
    val lavender: Color = GkhInkMuted,
    val winGreen: Color = GkhWinGreen,
    val okMint: Color = GkhMint,
    val okDeep: Color = GkhMintDeep,
    val badRed: Color = GkhBadRed,
    val badDeep: Color = GkhBadDeep,
    val borderPurple: Color = GkhBorder,
    // Fresh GullyKeHeroes semantic tokens
    val canvas: Color = GkhCanvas,
    val inkNavy: Color = GkhInkNavy,
    val inkMuted: Color = GkhInkMuted,
    val inkLight: Color = GkhInkLight,
    val mint: Color = GkhMint,
    val mintSoft: Color = GkhMintSoft,
    val mintDeep: Color = GkhMintDeep,
    val indigo: Color = GkhIndigo,
    val indigoEnd: Color = GkhIndigoEnd,
    val indigoSoft: Color = GkhIndigoSoft,
    val coralStart: Color = GkhCoralStart,
    val coralEnd: Color = GkhCoralEnd,
    val roseStart: Color = GkhRoseStart,
    val roseEnd: Color = GkhRoseEnd,
    val sky: Color = GkhSky,
    val skySoft: Color = GkhSkySoft,
    val trophyGold: Color = GkhTrophyGold
)

val LocalSrplColors = staticCompositionLocalOf { SrplExtendedColors() }
