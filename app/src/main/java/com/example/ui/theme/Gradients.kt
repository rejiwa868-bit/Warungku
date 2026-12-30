package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.ripple
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.bentoFrostedGlass(
    shape: Shape,
    tintColor: Color = FinexyWhite,
    borderWidth: Dp = 1.dp,
): Modifier = this
    .clip(shape)
    .background(tintColor, shape)
    .border(borderWidth, FinexyBorder, shape)

@Suppress("UNUSED_PARAMETER")
fun Modifier.bentoGradientBorder(
    active: Boolean,
    shape: Shape,
    inactiveColor: Color = FinexyBorder,
    activeWidth: Dp = 1.6.dp,
): Modifier = this.border(
    BorderStroke(if (active) activeWidth else 1.dp, if (active) FinexyCoralMid else inactiveColor),
    shape,
)

@Suppress("UNUSED_PARAMETER")
fun Modifier.bentoInteractive(
    enabled: Boolean = true,
    pressedScale: Float = 0.974f,
    highlightColor: Color = FinexyCoralMid,
    shape: Shape? = null,
    onClick: (() -> Unit)? = null,
): Modifier = if (onClick == null) {
    this
} else {
    this.clickable(enabled = enabled, indication = ripple(), onClick = onClick)
}

fun Modifier.finexyShimmer(): Modifier = background(FinexyPearl)
