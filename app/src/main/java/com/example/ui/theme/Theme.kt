package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = FinexyCharcoal,
    onPrimary = FinexyWhite,
    primaryContainer = FinexyCoralSoft,
    onPrimaryContainer = FinexyCoralEnd,
    secondary = FinexyCoralMid,
    onSecondary = FinexyWhite,
    secondaryContainer = FinexyPearl,
    onSecondaryContainer = FinexyCharcoal,
    tertiary = FinexyCoralStart,
    onTertiary = FinexyWhite,
    tertiaryContainer = FinexyCoralSoft,
    onTertiaryContainer = FinexyCoralEnd,
    background = FinexyCanvas,
    onBackground = FinexyCharcoal,
    surface = FinexyWhite,
    onSurface = FinexyCharcoal,
    surfaceVariant = FinexyPearl,
    onSurfaceVariant = FinexyMuted,
    outline = FinexyBorder,
    outlineVariant = FinexyBorderStrong,
    error = FinexyRedText,
    onError = FinexyWhite,
    errorContainer = FinexyRedBg,
    onErrorContainer = FinexyRedText,
)

private val DarkColorScheme = darkColorScheme(
    primary = FinexyCoralStart,
    onPrimary = FinexyCharcoal,
    primaryContainer = FinexyCharcoalMid,
    onPrimaryContainer = FinexyWhite,
    secondary = FinexyCoralMid,
    onSecondary = FinexyWhite,
    background = FinexyCharcoal,
    onBackground = FinexyWhite,
    surface = FinexyCharcoalMid,
    onSurface = FinexyWhite,
    surfaceVariant = FinexyCharcoalSoft,
    onSurfaceVariant = FinexySubtle,
    outline = FinexyCharcoalSoft,
    error = FinexyRedBg,
    onError = FinexyRedText,
)

val WarungShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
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
