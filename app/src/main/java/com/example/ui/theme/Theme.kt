package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ketebalan garis adaptif berbasis kerapatan layar agar tetap setajam cetak di layar xxxhdpi (4x)
 * tanpa terasa terlalu tebal atau terlalu tipis di layar kepadatan rendah.
 */
@Immutable
data class WarungStrokeTokens(
    val hairline: Dp = 1.dp,
    val border: Dp = 1.dp,
    val strongBorder: Dp = 1.dp,
    val focusedBorder: Dp = 1.5.dp,
) {
    companion object {
        fun forDensity(density: Float): WarungStrokeTokens = when {
            density >= 3f -> WarungStrokeTokens(
                hairline = 0.5.dp,
                border = 0.5.dp,
                strongBorder = 0.75.dp,
                focusedBorder = 1.25.dp,
            )
            density >= 2f -> WarungStrokeTokens(
                hairline = 0.75.dp,
                border = 0.75.dp,
                strongBorder = 1.dp,
                focusedBorder = 1.5.dp,
            )
            else -> WarungStrokeTokens(
                hairline = 1.dp,
                border = 1.dp,
                strongBorder = 1.dp,
                focusedBorder = 1.5.dp,
            )
        }
    }
}

enum class PhoneWidthTier { COMPACT, STANDARD, LARGE }

/**
 * Metrik DPI dan jarak adaptif otomatis untuk layar HP Android 360dp hingga 430dp+
 * (tetap proporsional di perangkat lipat dan tablet).
 */
@Immutable
data class WarungLayoutMetrics(
    val widthTier: PhoneWidthTier = PhoneWidthTier.STANDARD,
    val screenHorizontalPadding: Dp = 12.dp,
    val cardPadding: Dp = 14.dp,
    val cardPaddingCompact: Dp = 12.dp,
    val itemSpacing: Dp = 10.dp,
    val sectionSpacing: Dp = 14.dp,
    val thumbnailSize: Dp = 54.dp,
    val headerTitleSize: TextUnit = 26.sp,
    val headerLineHeight: TextUnit = 32.sp,
    val headerSubtitleSize: TextUnit = 12.sp,
    val headerHorizontalPadding: Dp = 16.dp,
    val tabBarMinHeight: Dp = 60.dp,
) {
    companion object {
        const val MIN_SAFE_FONT_SCALE = 0.90f
        const val MAX_SAFE_FONT_SCALE = 1.20f

        fun clampFontScale(systemFontScale: Float): Float =
            systemFontScale.coerceIn(MIN_SAFE_FONT_SCALE, MAX_SAFE_FONT_SCALE)

        fun forWidth(widthDp: Dp): WarungLayoutMetrics = forWidthValue(widthDp.value)

        fun forWidthValue(widthDp: Float): WarungLayoutMetrics = when {
            widthDp < 380f -> WarungLayoutMetrics(
                widthTier = PhoneWidthTier.COMPACT,
                screenHorizontalPadding = 10.dp,
                cardPadding = 12.dp,
                cardPaddingCompact = 10.dp,
                itemSpacing = 8.dp,
                sectionSpacing = 12.dp,
                thumbnailSize = 48.dp,
                headerTitleSize = 24.sp,
                headerLineHeight = 30.sp,
                headerSubtitleSize = 11.5.sp,
                headerHorizontalPadding = 12.dp,
                tabBarMinHeight = 58.dp,
            )
            widthDp < 420f -> WarungLayoutMetrics(
                widthTier = PhoneWidthTier.STANDARD,
                screenHorizontalPadding = 12.dp,
                cardPadding = 14.dp,
                cardPaddingCompact = 12.dp,
                itemSpacing = 10.dp,
                sectionSpacing = 14.dp,
                thumbnailSize = 54.dp,
                headerTitleSize = 26.sp,
                headerLineHeight = 32.sp,
                headerSubtitleSize = 12.sp,
                headerHorizontalPadding = 16.dp,
                tabBarMinHeight = 60.dp,
            )
            else -> WarungLayoutMetrics(
                widthTier = PhoneWidthTier.LARGE,
                screenHorizontalPadding = 16.dp,
                cardPadding = 16.dp,
                cardPaddingCompact = 14.dp,
                itemSpacing = 12.dp,
                sectionSpacing = 16.dp,
                thumbnailSize = 58.dp,
                headerTitleSize = 28.sp,
                headerLineHeight = 34.sp,
                headerSubtitleSize = 12.5.sp,
                headerHorizontalPadding = 18.dp,
                tabBarMinHeight = 62.dp,
            )
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = PosInk,
    onPrimary = PosSurface,
    primaryContainer = PosSubtleBg,
    onPrimaryContainer = PosInk,
    secondary = PosAccent,
    onSecondary = PosSurface,
    secondaryContainer = PosAccentSoft,
    onSecondaryContainer = PosAccentDark,
    tertiary = PosPositive,
    onTertiary = PosSurface,
    tertiaryContainer = PosPositiveBg,
    onTertiaryContainer = PosPositiveDark,
    background = PosCanvas,
    onBackground = PosInk,
    surface = PosSurface,
    onSurface = PosInk,
    surfaceContainerLowest = PosSurface,
    surfaceContainerLow = PosCanvas,
    surfaceContainer = PosWarmWash,
    surfaceContainerHigh = PosSubtleBg,
    surfaceContainerHighest = PosBorder,
    surfaceVariant = PosSubtleBg,
    onSurfaceVariant = PosInkSecondary,
    outline = PosBorder,
    outlineVariant = PosBorderStrong,
    error = PosNegative,
    onError = PosSurface,
    errorContainer = PosNegativeBg,
    onErrorContainer = PosNegative,
)

private val DarkColorScheme = darkColorScheme(
    primary = PosDarkInk,
    onPrimary = PosDarkCanvas,
    primaryContainer = PosDarkSubtleBg,
    onPrimaryContainer = PosDarkInk,
    secondary = PosDarkAccent,
    onSecondary = PosDarkOnAccent,
    secondaryContainer = PosDarkAccentSoft,
    onSecondaryContainer = PosDarkAccentDark,
    tertiary = PosDarkPositive,
    onTertiary = PosDarkCanvas,
    tertiaryContainer = PosDarkPositiveBg,
    onTertiaryContainer = PosDarkPositiveDark,
    background = PosDarkCanvas,
    onBackground = PosDarkInk,
    surface = PosDarkSurface,
    onSurface = PosDarkInk,
    surfaceContainerLowest = PosDarkCanvas,
    surfaceContainerLow = PosDarkSurface,
    surfaceContainer = PosDarkWarmWash,
    surfaceContainerHigh = PosDarkSubtleBg,
    surfaceContainerHighest = PosDarkBorder,
    surfaceVariant = PosDarkSubtleBg,
    onSurfaceVariant = PosDarkInkSecondary,
    outline = PosDarkBorder,
    outlineVariant = PosDarkBorderStrong,
    error = PosDarkNegative,
    onError = PosDarkCanvas,
    errorContainer = PosDarkNegativeBg,
    onErrorContainer = PosDarkNegative,
)

val WarungShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

val LocalWarungColors = staticCompositionLocalOf { LightWarungSemanticColors }
val LocalWarungStrokes = staticCompositionLocalOf { WarungStrokeTokens() }
val LocalWarungLayout = staticCompositionLocalOf { WarungLayoutMetrics() }

val MaterialTheme.warungColors: WarungSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalWarungColors.current

val MaterialTheme.warungStrokes: WarungStrokeTokens
    @Composable
    @ReadOnlyComposable
    get() = LocalWarungStrokes.current

val MaterialTheme.warungLayout: WarungLayoutMetrics
    @Composable
    @ReadOnlyComposable
    get() = LocalWarungLayout.current

@Composable
fun WarungKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkWarungSemanticColors else LightWarungSemanticColors
    val systemDensity = LocalDensity.current
    val safeFontScale = remember(systemDensity.fontScale) {
        WarungLayoutMetrics.clampFontScale(systemDensity.fontScale)
    }
    val safeDensity = remember(systemDensity.density, safeFontScale) {
        Density(density = systemDensity.density, fontScale = safeFontScale)
    }
    val strokeTokens = remember(systemDensity.density) {
        WarungStrokeTokens.forDensity(systemDensity.density)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val layoutMetrics = remember(maxWidth) {
            WarungLayoutMetrics.forWidth(maxWidth)
        }
        CompositionLocalProvider(
            LocalDensity provides safeDensity,
            LocalWarungColors provides semanticColors,
            LocalWarungStrokes provides strokeTokens,
            LocalWarungLayout provides layoutMetrics,
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = WarungTypography,
                shapes = WarungShapes,
                content = content,
            )
        }
    }
}
