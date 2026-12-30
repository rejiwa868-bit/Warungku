package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object FinexyBrushes {
    val CoralHeroGradient = Brush.linearGradient(
        colors = listOf(
            FinexyCoralStart,
            FinexyCoralMid,
            FinexyCoralEnd,
        ),
    )

    val CharcoalWalletGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF2B2B31),
            FinexyCharcoal,
            Color(0xFF0E0E10),
        ),
    )

    val FrostedSurfaceGradient = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.94f),
            Color(0xFFFDFDFE).copy(alpha = 0.86f),
        ),
    )

    val FrostedSpecularBorder = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.92f),
            FinexyBorder.copy(alpha = 0.88f),
        ),
    )

    val ActiveCoralGradientBorder = Brush.linearGradient(
        colors = listOf(
            FinexyCoralStart,
            Color(0xFFF59E0B),
            FinexyCoralEnd,
        ),
    )

    val WhiteBentoGradient = Brush.verticalGradient(
        colors = listOf(
            FinexyWhite,
            Color(0xFFFCFCFD),
        ),
    )

    val PearlSubtleGradient = Brush.verticalGradient(
        colors = listOf(
            FinexyPearl,
            Color(0xFFF2F2F6),
        ),
    )
}

/**
 * Efek kaca buram berlapis dengan pantulan kilau tipis di tepi atas.
 */
fun Modifier.bentoFrostedGlass(
    shape: Shape,
    tintColor: Color = FinexyWhite.copy(alpha = 0.88f),
    borderWidth: Dp = 1.dp,
): Modifier = this
    .clip(shape)
    .background(tintColor, shape)
    .background(FinexyBrushes.FrostedSurfaceGradient, shape)
    .border(BorderStroke(borderWidth, FinexyBrushes.FrostedSpecularBorder), shape)

/**
 * Efek sorotan border gradien hidup untuk kartu yang sedang dipilih atau aktif.
 */
fun Modifier.bentoGradientBorder(
    active: Boolean,
    shape: Shape,
    inactiveColor: Color = FinexyBorder,
    activeWidth: Dp = 1.6.dp,
): Modifier = composed {
    val width by animateDpAsState(
        targetValue = if (active) activeWidth else 1.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bento_gradient_border_w",
    )
    if (active) {
        this.border(BorderStroke(width, FinexyBrushes.ActiveCoralGradientBorder), shape)
    } else {
        this.border(BorderStroke(width, inactiveColor), shape)
    }
}

/**
 * Kilau cahaya diagonal pada kartu hero Koral dan dompet Charcoal.
 */
fun Modifier.bentoSheenEffect(
    enabled: Boolean = true,
    sheenColor: Color = Color.White,
): Modifier = composed {
    if (!enabled) return@composed this
    val transition = rememberInfiniteTransition(label = "bento_sheen")
    val progress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, delayMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "bento_sheen_progress",
    )

    this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val startX = w * progress
        val sheenBrush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                sheenColor.copy(alpha = 0.20f),
                Color.Transparent,
            ),
            start = Offset(startX - w * 0.26f, 0f),
            end = Offset(startX + w * 0.26f, h),
        )
        drawRect(brush = sheenBrush)
    }
}

/**
 * Efek tekan dengan fisika pegas penuh (scale membal + sorotan border).
 */
fun Modifier.bentoInteractive(
    enabled: Boolean = true,
    pressedScale: Float = 0.974f,
    highlightColor: Color = FinexyCoralMid,
    shape: Shape? = null,
    onClick: (() -> Unit)? = null,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "bento_press_scale",
    )
    val glowWidth by animateDpAsState(
        targetValue = if (enabled && isPressed) 1.8.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bento_glow_width",
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (glowWidth > 0.dp && shape != null) {
                Modifier.border(BorderStroke(glowWidth, highlightColor.copy(alpha = 0.8f)), shape)
            } else {
                Modifier
            },
        )
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    enabled = enabled,
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        )
}

/**
 * Kemunculan bertahap dengan animasi pegas mulus untuk tiap blok Bento.
 */
fun Modifier.bentoStaggeredReveal(index: Int): Modifier = composed {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val delay = (index.coerceAtMost(6)) * 40
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 260, delayMillis = delay, easing = FastOutSlowInEasing),
        label = "bento_reveal_alpha",
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 22f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "bento_reveal_offset",
    )

    this.graphicsLayer {
        this.alpha = alpha
        this.translationY = offsetY
    }
}

@Composable
fun rememberFinexyShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "finexy_shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "finexy_shimmer_offset",
    )
    return Brush.linearGradient(
        colors = listOf(
            FinexyPearl,
            FinexyBorder.copy(alpha = 0.85f),
            FinexyPearl,
        ),
        start = Offset(translateAnim - 280f, 0f),
        end = Offset(translateAnim, 240f),
    )
}

fun Modifier.finexyShimmer(): Modifier = composed {
    background(brush = rememberFinexyShimmerBrush())
}
