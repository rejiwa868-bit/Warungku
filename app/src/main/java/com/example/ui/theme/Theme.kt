package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PosInk,
    onPrimary = PosSurface,
    primaryContainer = PosSubtleBg,
    onPrimaryContainer = PosInk,
    secondary = PosAccent,
    onSecondary = PosSurface,
    secondaryContainer = PosAccentSoft,
    onSecondaryContainer = PosAccent,
    tertiary = PosPositive,
    onTertiary = PosSurface,
    tertiaryContainer = PosPositiveBg,
    onTertiaryContainer = PosPositive,
    background = PosCanvas,
    onBackground = PosInk,
    surface = PosSurface,
    onSurface = PosInk,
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
    primary = PosSurface,
    onPrimary = PosInk,
    primaryContainer = PosInkSecondary,
    onPrimaryContainer = PosSurface,
    secondary = PosAccent,
    onSecondary = PosSurface,
    background = PosInk,
    onBackground = PosSurface,
    surface = PosInk,
    onSurface = PosSurface,
    surfaceVariant = PosInkSecondary,
    onSurfaceVariant = PosBorder,
    outline = PosInkSecondary,
    error = PosNegativeBg,
    onError = PosNegative,
)

val WarungShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun WarungKuTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = WarungTypography,
        shapes = WarungShapes,
        content = content,
    )
}
