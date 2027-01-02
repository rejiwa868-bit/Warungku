package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Lucide
import com.example.domain.PaymentMethod
import com.example.domain.PaymentSplit
import com.example.ui.icons.WarungBrandIcons
import com.example.ui.icons.paymentMethodVisual
import com.example.ui.swiftui.rememberSwiftHaptics
import com.example.ui.theme.CodeMonoSmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungStrokes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

private data class ConfettiParticle(
    val angleRad: Float,
    val distanceFactor: Float,
    val driftY: Float,
    val widthDp: Float,
    val heightDp: Float,
    val initialRotationDeg: Float,
    val spinDeg: Float,
    val colorSlot: Int,
    val isCircle: Boolean,
)

/**
 * Header konfirmasi pembayaran kasir dengan check mark berdenyut + confetti lembut
 * yang menyesuaikan warna merek pembayaran (QRIS, Cash/Tunai, atau Transfer).
 */
@Composable
fun PaymentSuccessConfirmationHero(
    invoiceNumber: String,
    totalAmount: String,
    payments: List<PaymentSplit>,
    isDuplicateWarning: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val haptics = rememberSwiftHaptics()

    val primaryMethod = payments.maxByOrNull { it.amount }?.method
    val accentTint = when {
        isDuplicateWarning -> colors.warningDark
        primaryMethod == PaymentMethod.QRIS -> colors.brandQris
        primaryMethod == PaymentMethod.CASH -> colors.brandTunai
        primaryMethod == PaymentMethod.TRANSFER -> colors.brandTransfer
        else -> colors.positive
    }
    val accentBg = when {
        isDuplicateWarning -> colors.warningBg
        primaryMethod == PaymentMethod.QRIS -> colors.brandQrisBg
        primaryMethod == PaymentMethod.CASH -> colors.brandTunaiBg
        primaryMethod == PaymentMethod.TRANSFER -> colors.brandTransferBg
        else -> colors.positiveBg
    }
    val badgeColor = if (isDuplicateWarning) colors.warningDark else colors.positive

    val badgeScale = remember(invoiceNumber) { Animatable(0.45f) }
    val checkProgress = remember(invoiceNumber) { Animatable(0f) }
    val confettiProgress = remember(invoiceNumber) { Animatable(0f) }

    LaunchedEffect(invoiceNumber, isDuplicateWarning) {
        if (!isDuplicateWarning) {
            haptics.confirm()
        }
        launch {
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, delayMillis = 90, easing = FastOutSlowInEasing),
            )
        }
        if (!isDuplicateWarning) {
            launch {
                confettiProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "pos_success_pulse")
    val pulseFraction by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pos_pulse_ring",
    )
    val badgeBreath by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pos_badge_breath",
    )
    val sparklePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pos_sparkle_phase",
    )

    val particles = remember(invoiceNumber) {
        val rng = Random(invoiceNumber.hashCode())
        List(22) { idx ->
            val angleDeg = -170f + (idx * (160f / 21f)) + rng.nextFloat() * 14f - 7f
            ConfettiParticle(
                angleRad = (angleDeg * PI / 180.0).toFloat(),
                distanceFactor = 0.55f + rng.nextFloat() * 0.45f,
                driftY = 26f + rng.nextFloat() * 44f,
                widthDp = if (idx % 3 == 0) 6f else 8f,
                heightDp = if (idx % 3 == 0) 6f else 4f,
                initialRotationDeg = rng.nextFloat() * 360f,
                spinDeg = (rng.nextFloat() - 0.5f) * 260f,
                colorSlot = idx % 5,
                isCircle = idx % 3 == 0,
            )
        }
    }

    val confettiPalette = remember(colors, accentTint) {
        listOf(
            colors.positive,
            accentTint,
            colors.accent,
            colors.warning,
            colors.info,
        )
    }

    val methodSummaryText = remember(payments, isDuplicateWarning) {
        fun shortLabel(m: PaymentMethod): String = when (m) {
            PaymentMethod.CASH -> "Cash"
            PaymentMethod.QRIS -> "QRIS"
            PaymentMethod.TRANSFER -> "Transfer"
        }
        when {
            isDuplicateWarning -> "Transaksi Sudah Tercatat"
            payments.size > 1 -> "Lunas • " + payments.joinToString(" + ") { shortLabel(it.method) }
            payments.size == 1 -> "Pembayaran ${shortLabel(payments.first().method)} Berhasil"
            else -> "Pembayaran Berhasil"
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accentBg.copy(alpha = 0.72f),
                        colors.surface,
                    ),
                ),
            )
            .testTag("pos_success_animation"),
        contentAlignment = Alignment.Center,
    ) {
        if (!isDuplicateWarning) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .testTag("pos_success_confetti"),
            ) {
                val t = confettiProgress.value
                if (t > 0f && t < 1f) {
                    val alpha = when {
                        t < 0.15f -> t / 0.15f
                        t > 0.65f -> (1f - t) / 0.35f
                        else -> 1f
                    }.coerceIn(0f, 1f) * 0.88f

                    val origin = Offset(size.width / 2f, 52.dp.toPx())
                    val maxRadius = size.minDimension * 0.62f

                    particles.forEach { p ->
                        val easeOut = 1f - (1f - t) * (1f - t)
                        val radius = maxRadius * p.distanceFactor * easeOut
                        val gravityOffset = p.driftY.dp.toPx() * t * t
                        val cx = origin.x + cos(p.angleRad) * radius
                        val cy = origin.y + sin(p.angleRad) * radius + gravityOffset
                        val color = confettiPalette[p.colorSlot].copy(alpha = alpha)

                        if (p.isCircle) {
                            drawCircle(
                                color = color,
                                radius = (p.widthDp / 2f).dp.toPx(),
                                center = Offset(cx, cy),
                            )
                        } else {
                            val w = p.widthDp.dp.toPx()
                            val h = p.heightDp.dp.toPx()
                            rotate(
                                degrees = p.initialRotationDeg + p.spinDeg * t,
                                pivot = Offset(cx, cy),
                            ) {
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(cx - w / 2f, cy - h / 2f),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(84.dp),
            ) {
                if (!isDuplicateWarning) {
                    val primaryRingAlpha = (1f - pulseFraction) * 0.36f
                    val secondaryPhase = (pulseFraction + 0.5f) % 1f
                    val secondaryRingAlpha = (1f - secondaryPhase) * 0.24f

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val baseR = 26.dp.toPx()
                        val maxExpand = 15.dp.toPx()
                        drawCircle(
                            color = badgeColor.copy(alpha = primaryRingAlpha),
                            radius = baseR + maxExpand * pulseFraction,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                        drawCircle(
                            color = accentTint.copy(alpha = secondaryRingAlpha),
                            radius = baseR + maxExpand * secondaryPhase,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    border = BorderStroke(strokes.border, Color.White.copy(alpha = 0.45f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val combinedScale = badgeScale.value * if (isDuplicateWarning) 1f else badgeBreath
                            scaleX = combinedScale
                            scaleY = combinedScale
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isDuplicateWarning) {
                            Icon(
                                imageVector = Lucide.CircleAlert,
                                contentDescription = "Peringatan transaksi tercatat",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        } else {
                            Canvas(modifier = Modifier.size(28.dp)) {
                                val fullPath = Path().apply {
                                    moveTo(size.width * 0.20f, size.height * 0.52f)
                                    lineTo(size.width * 0.42f, size.height * 0.74f)
                                    lineTo(size.width * 0.82f, size.height * 0.28f)
                                }
                                val animatedPath = Path()
                                val measure = PathMeasure()
                                measure.setPath(fullPath, false)
                                measure.getSegment(
                                    0f,
                                    measure.length * checkProgress.value.coerceIn(0f, 1f),
                                    animatedPath,
                                    true,
                                )
                                drawPath(
                                    path = animatedPath,
                                    color = Color.White,
                                    style = Stroke(
                                        width = 3.2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    ),
                                )
                            }
                        }
                    }
                }

                if (!isDuplicateWarning) {
                    val sparkleAlpha = (0.45f + 0.45f * sin(sparklePhase)).coerceIn(0.15f, 0.9f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = accentTint.copy(alpha = sparkleAlpha),
                            radius = 2.6.dp.toPx(),
                            center = Offset(size.width * 0.84f, size.height * 0.20f),
                        )
                        drawCircle(
                            color = colors.positive.copy(alpha = 1f - sparkleAlpha * 0.5f),
                            radius = 2.2.dp.toPx(),
                            center = Offset(size.width * 0.16f, size.height * 0.24f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            val methodIcon = when {
                isDuplicateWarning -> Lucide.CircleAlert
                primaryMethod != null -> paymentMethodVisual(primaryMethod).icon
                else -> WarungBrandIcons.Tunai
            }
            Surface(
                shape = CircleShape,
                color = accentBg,
                border = BorderStroke(strokes.hairline, accentTint.copy(alpha = 0.35f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = methodIcon,
                        contentDescription = null,
                        tint = accentTint,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = methodSummaryText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accentTint,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = invoiceNumber,
                style = CodeMonoSmallStyle,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = totalAmount,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.accent,
                textAlign = TextAlign.Center,
            )
        }
    }
}
