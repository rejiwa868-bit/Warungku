package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Authentic Warung Tiga Siti palette sampled from the official logo:
// olive green ring (#626B2C), warm stone cream canvas (#F4F3EC), warm white center (#FEFFFA).
val PosCanvas = Color(0xFFF4F3EC)        // Warm cream canvas harmonized with #DDDBCE logo backdrop
val PosSurface = Color(0xFFFEFFFA)       // Warm white matching the logo center plate
val PosWarmWash = Color(0xFFF8F7F0)      // Subtle lifted warm cream surface / Bento gradient tail
val PosSubtleBg = Color(0xFFECEAD9)      // Soft cream-olive track / segmented control bg
val PosBorder = Color(0xFFD5D3C4)        // Warm stone separator
val PosBorderStrong = Color(0xFFC3C0AE)  // Opaque warm stone border

// High-contrast warm charcoal inks (>= 4.5:1 on both #F4F3EC and #FEFFFA)
val PosInk = Color(0xFF1A1B14)
val PosInkSecondary = Color(0xFF454639)
val PosMuted = Color(0xFF606152)

// Signature Warung Tiga Siti olive green accent (#626B2C sampled verbatim from logo ring)
val PosAccent = Color(0xFF626B2C)
val PosAccentDark = Color(0xFF454C1D)
val PosAccentSoft = Color(0xFFEAEED8)
val PosAccentBorder = Color(0xFFC6CCA6)

// Accessible semantic colors balanced with the warm olive-cream palette
val PosPositive = Color(0xFF2E7D32)
val PosPositiveDark = Color(0xFF1F5B23)
val PosPositiveBg = Color(0xFFE8F3E8)
val PosPositiveBorder = Color(0xFFBDD9BE)

val PosWarning = Color(0xFFB36200)
val PosWarningDark = Color(0xFF844600)
val PosWarningBg = Color(0xFFFDF2DF)

val PosNegative = Color(0xFFC62828)
val PosNegativeBg = Color(0xFFFAEAEA)

val PosInfo = Color(0xFF1C6294)
val PosInfoBg = Color(0xFFE8F2F9)

// Authentic brand & payment badge tokens (Light)
val BrandWhatsApp = Color(0xFF128C4A)
val BrandWhatsAppBg = Color(0xFFE8F8EE)
val BrandQris = Color(0xFF1C6294)
val BrandQrisBg = Color(0xFFE8F2F9)
val BrandTunai = Color(0xFF2E7D32)
val BrandTunaiBg = Color(0xFFE8F3E8)
val BrandTransfer = Color(0xFF626B2C)
val BrandTransferBg = Color(0xFFEAEED8)

// Warm Dark Olive palette matching the logo in dark mode
val PosDarkCanvas = Color(0xFF0F100C)        // Deep warm charcoal-olive background
val PosDarkSurface = Color(0xFF1C1E17)       // Lifted dark olive-slate card surface
val PosDarkWarmWash = Color(0xFF23261C)      // Subtle Bento gradient tail (dark)
val PosDarkSubtleBg = Color(0xFF2A2E22)      // Segmented track / soft fill (dark)
val PosDarkBorder = Color(0xFF36392C)        // Warm dark hairline separator
val PosDarkBorderStrong = Color(0xFF474C3A)  // Opaque dark separator

val PosDarkInk = Color(0xFFF5F5EE)
val PosDarkInkSecondary = Color(0xFFD5D5C8)
val PosDarkMuted = Color(0xFF9EA090)

val PosDarkAccent = Color(0xFFB4C368)        // Luminous olive for crisp dark-mode contrast
val PosDarkAccentDark = Color(0xFFCFE085)
val PosDarkAccentSoft = Color(0xFF262B14)
val PosDarkAccentBorder = Color(0xFF434B24)
val PosDarkOnAccent = Color(0xFF181C08)

val PosDarkPositive = Color(0xFF66BB6A)
val PosDarkPositiveDark = Color(0xFF93D196)
val PosDarkPositiveBg = Color(0xFF182A19)
val PosDarkPositiveBorder = Color(0xFF2E4D30)

val PosDarkWarning = Color(0xFFFFB03A)
val PosDarkWarningDark = Color(0xFFFFC975)
val PosDarkWarningBg = Color(0xFF33230A)

val PosDarkNegative = Color(0xFFEF6A62)
val PosDarkNegativeBg = Color(0xFF391816)

val PosDarkInfo = Color(0xFF64B5F6)
val PosDarkInfoBg = Color(0xFF102536)

// Authentic brand & payment badge tokens (Dark)
val BrandDarkWhatsApp = Color(0xFF4BE283)
val BrandDarkWhatsAppBg = Color(0xFF122D1D)
val BrandDarkQris = Color(0xFF64B5F6)
val BrandDarkQrisBg = Color(0xFF102536)
val BrandDarkTunai = Color(0xFF66BB6A)
val BrandDarkTunaiBg = Color(0xFF182A19)
val BrandDarkTransfer = Color(0xFFB4C368)
val BrandDarkTransferBg = Color(0xFF262B14)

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
    val brandWhatsApp: Color,
    val brandWhatsAppBg: Color,
    val brandQris: Color,
    val brandQrisBg: Color,
    val brandTunai: Color,
    val brandTunaiBg: Color,
    val brandTransfer: Color,
    val brandTransferBg: Color,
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
    brandWhatsApp = BrandWhatsApp,
    brandWhatsAppBg = BrandWhatsAppBg,
    brandQris = BrandQris,
    brandQrisBg = BrandQrisBg,
    brandTunai = BrandTunai,
    brandTunaiBg = BrandTunaiBg,
    brandTransfer = BrandTransfer,
    brandTransferBg = BrandTransferBg,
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
    brandWhatsApp = BrandDarkWhatsApp,
    brandWhatsAppBg = BrandDarkWhatsAppBg,
    brandQris = BrandDarkQris,
    brandQrisBg = BrandDarkQrisBg,
    brandTunai = BrandDarkTunai,
    brandTunaiBg = BrandDarkTunaiBg,
    brandTransfer = BrandDarkTransfer,
    brandTransferBg = BrandDarkTransferBg,
)
