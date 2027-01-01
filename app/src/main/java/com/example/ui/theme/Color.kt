package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Clean iOS / SwiftUI Grouped Light palette with emerald culinary accent aligned with Warung Tiga Siti logo.
val PosCanvas = Color(0xFFF2F2F7)        // iOS systemGroupedBackground
val PosSurface = Color(0xFFFFFFFF)       // iOS secondarySystemGroupedBackground
val PosWarmWash = Color(0xFFF9F9FB)      // Subtle lifted surface / header wash
val PosSubtleBg = Color(0xFFEFEFF4)      // iOS tertiarySystemFill / segmented track
val PosBorder = Color(0xFFD1D1D6)        // iOS separator
val PosBorderStrong = Color(0xFFC6C6C8)  // iOS opaqueSeparator

// High-contrast iOS label inks (>= 4.5:1 on both #F2F2F7 and #FFFFFF)
val PosInk = Color(0xFF1C1C1E)
val PosInkSecondary = Color(0xFF48484A)
val PosMuted = Color(0xFF636366)

// Signature Warung Tiga Siti emerald accent (harmonized with #0E4E2C app icon)
val PosAccent = Color(0xFF0E6F42)
val PosAccentDark = Color(0xFF0A5230)
val PosAccentSoft = Color(0xFFE6F3EC)
val PosAccentBorder = Color(0xFFB8DEC9)

// iOS accessible semantic colors
val PosPositive = Color(0xFF248A3D)
val PosPositiveDark = Color(0xFF1A682D)
val PosPositiveBg = Color(0xFFE9F7EC)
val PosPositiveBorder = Color(0xFFB9E3C2)

val PosWarning = Color(0xFFB85D00)
val PosWarningDark = Color(0xFF8A4500)
val PosWarningBg = Color(0xFFFFF3E3)

val PosNegative = Color(0xFFD70015)
val PosNegativeBg = Color(0xFFFDECEE)

val PosInfo = Color(0xFF0066CC)
val PosInfoBg = Color(0xFFEBF4FF)

// Clean iOS / SwiftUI Grouped Dark palette
val PosDarkCanvas = Color(0xFF000000)        // iOS systemGroupedBackground (dark)
val PosDarkSurface = Color(0xFF1C1C1E)       // iOS secondarySystemGroupedBackground (dark)
val PosDarkWarmWash = Color(0xFF242426)
val PosDarkSubtleBg = Color(0xFF2C2C2E)      // iOS tertiarySystemGroupedBackground (dark)
val PosDarkBorder = Color(0xFF38383A)        // iOS separator (dark)
val PosDarkBorderStrong = Color(0xFF48484A)  // iOS opaqueSeparator (dark)

val PosDarkInk = Color(0xFFFFFFFF)
val PosDarkInkSecondary = Color(0xFFD1D1D6)
val PosDarkMuted = Color(0xFF98989D)

val PosDarkAccent = Color(0xFF32D77B)
val PosDarkAccentDark = Color(0xFF6CE6A0)
val PosDarkAccentSoft = Color(0xFF143222)
val PosDarkAccentBorder = Color(0xFF235A3C)
val PosDarkOnAccent = Color(0xFF062112)

val PosDarkPositive = Color(0xFF30D158)
val PosDarkPositiveDark = Color(0xFF6EE58A)
val PosDarkPositiveBg = Color(0xFF14321D)
val PosDarkPositiveBorder = Color(0xFF235933)

val PosDarkWarning = Color(0xFFFF9F0A)
val PosDarkWarningDark = Color(0xFFFFB94D)
val PosDarkWarningBg = Color(0xFF382406)

val PosDarkNegative = Color(0xFFFF453A)
val PosDarkNegativeBg = Color(0xFF3F1412)

val PosDarkInfo = Color(0xFF0A84FF)
val PosDarkInfoBg = Color(0xFF0E2744)

@Immutable
data class WarungSemanticColors(
    val canvas: Color,
    val surface: Color,
    val warmWash: Color,
    val subtleBg: Color,
    val border: Color,
    val borderStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val muted: Color,
    val accent: Color,
    val accentDark: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val onAccent: Color,
    val positive: Color,
    val positiveDark: Color,
    val positiveBg: Color,
    val positiveBorder: Color,
    val warning: Color,
    val warningDark: Color,
    val warningBg: Color,
    val negative: Color,
    val negativeBg: Color,
    val info: Color,
    val infoBg: Color,
)

val LightWarungSemanticColors = WarungSemanticColors(
    canvas = PosCanvas,
    surface = PosSurface,
    warmWash = PosWarmWash,
    subtleBg = PosSubtleBg,
    border = PosBorder,
    borderStrong = PosBorderStrong,
    ink = PosInk,
    inkSecondary = PosInkSecondary,
    muted = PosMuted,
    accent = PosAccent,
    accentDark = PosAccentDark,
    accentSoft = PosAccentSoft,
    accentBorder = PosAccentBorder,
    onAccent = PosSurface,
    positive = PosPositive,
    positiveDark = PosPositiveDark,
    positiveBg = PosPositiveBg,
    positiveBorder = PosPositiveBorder,
    warning = PosWarning,
    warningDark = PosWarningDark,
    warningBg = PosWarningBg,
    negative = PosNegative,
    negativeBg = PosNegativeBg,
    info = PosInfo,
    infoBg = PosInfoBg,
)

val DarkWarungSemanticColors = WarungSemanticColors(
    canvas = PosDarkCanvas,
    surface = PosDarkSurface,
    warmWash = PosDarkWarmWash,
    subtleBg = PosDarkSubtleBg,
    border = PosDarkBorder,
    borderStrong = PosDarkBorderStrong,
    ink = PosDarkInk,
    inkSecondary = PosDarkInkSecondary,
    muted = PosDarkMuted,
    accent = PosDarkAccent,
    accentDark = PosDarkAccentDark,
    accentSoft = PosDarkAccentSoft,
    accentBorder = PosDarkAccentBorder,
    onAccent = PosDarkOnAccent,
    positive = PosDarkPositive,
    positiveDark = PosDarkPositiveDark,
    positiveBg = PosDarkPositiveBg,
    positiveBorder = PosDarkPositiveBorder,
    warning = PosDarkWarning,
    warningDark = PosDarkWarningDark,
    warningBg = PosDarkWarningBg,
    negative = PosDarkNegative,
    negativeBg = PosDarkNegativeBg,
    info = PosDarkInfo,
    infoBg = PosDarkInfoBg,
)
