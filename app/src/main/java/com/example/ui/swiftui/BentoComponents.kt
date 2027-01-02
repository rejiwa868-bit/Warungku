package com.example.ui.swiftui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.icons.SoftIconBadge
import com.example.ui.icons.SoftIconTone
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungStrokes

/**
 * Palet nada semantik untuk kartu dan ubin Bento Grid.
 * Seluruh warna diturunkan dari token [MaterialTheme.warungColors] sehingga
 * selalu serasi pada mode Terang maupun Gelap.
 */
enum class BentoTone {
    NEUTRAL,
    ACCENT,
    POSITIVE,
    WARNING,
    NEGATIVE,
    INFO,
    HERO,
}

@Composable
private fun bentoPalette(tone: BentoTone): Triple<Brush, Color, Color> {
    val colors = MaterialTheme.warungColors
    return when (tone) {
        BentoTone.NEUTRAL -> Triple(
            Brush.linearGradient(
                listOf(
                    colors.surface,
                    colors.warmWash,
                ),
            ),
            colors.border.copy(alpha = 0.65f),
            colors.accent,
        )
        BentoTone.ACCENT -> Triple(
            Brush.linearGradient(
                listOf(
                    colors.surface,
                    colors.accentSoft.copy(alpha = 0.85f),
                ),
            ),
            colors.accentBorder.copy(alpha = 0.85f),
            colors.accentDark,
        )
        BentoTone.POSITIVE -> Triple(
            Brush.linearGradient(
                listOf(
                    colors.surface,
                    colors.positiveBg.copy(alpha = 0.9f),
                ),
            ),
            colors.positiveBorder.copy(alpha = 0.8f),
            colors.positiveDark,
        )
        BentoTone.WARNING -> Triple(
            Brush.linearGradient(
                listOf(
                    colors.surface,
                    colors.warningBg.copy(alpha = 0.92f),
                ),
            ),
            colors.warning.copy(alpha = 0.28f),
            colors.warningDark,
        )
        BentoTone.NEGATIVE -> Triple(
            Brush.linearGradient(
                listOf(
                    colors.surface,
                    colors.negativeBg.copy(alpha = 0.9f),
                ),
            ),
            colors.negative.copy(alpha = 0.26f),
            colors.negative,
        )
        BentoTone.INFO -> Triple(
            Brush.linearGradient(
                listOf(
                    colors.surface,
                    colors.infoBg.copy(alpha = 0.92f),
                ),
            ),
            colors.info.copy(alpha = 0.25f),
            colors.info,
        )
        BentoTone.HERO -> Triple(
            Brush.linearGradient(
                colors = listOf(
                    colors.accentSoft.copy(alpha = 0.95f),
                    colors.surface,
                    colors.warmWash,
                ),
            ),
            colors.accentBorder.copy(alpha = 0.9f),
            colors.accentDark,
        )
    }
}

/**
 * Efek tekan spring halus bergaya iOS Bento untuk elemen interaktif.
 */
@Composable
fun Modifier.bentoPressEffect(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "bento_press_scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Kartu dasar Bento modern bergaya iOS: sudut squircle, gradien diagonal lembut,
 * garis tepi spekular tipis, serta animasi tekan spring + haptik opsional.
 */
@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    tone: BentoTone = BentoTone.NEUTRAL,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val (brush, borderColor, _) = bentoPalette(tone)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberSwiftHaptics()

    val baseModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .bentoPressEffect(interactionSource)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptics.tap()
                    onClick()
                },
            )
    } else {
        modifier
            .fillMaxWidth()
            .clip(shape)
    }

    val resolvedBorder = if (onClick != null) {
        val interactiveBorderColor = if (tone == BentoTone.NEUTRAL) colors.borderStrong else borderColor
        BorderStroke(strokes.border, interactiveBorderColor)
    } else {
        BorderStroke(strokes.hairline, borderColor)
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = resolvedBorder,
        shadowElevation = if (onClick != null) 1.dp else 0.dp,
        modifier = baseModifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Kartu Hero Bento dengan gradien lembut multi-stop serta aksen cahaya radial halus
 * di sudut kanan atas agar angka utama langsung menonjol.
 */
@Composable
fun BentoHeroCard(
    modifier: Modifier = Modifier,
    tone: BentoTone = BentoTone.HERO,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val (brush, borderColor, _) = bentoPalette(tone)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberSwiftHaptics()
    val glowColor = when (tone) {
        BentoTone.WARNING -> colors.warning.copy(alpha = 0.14f)
        BentoTone.NEGATIVE -> colors.negative.copy(alpha = 0.12f)
        BentoTone.INFO -> colors.info.copy(alpha = 0.14f)
        BentoTone.POSITIVE -> colors.positive.copy(alpha = 0.14f)
        else -> colors.accent.copy(alpha = 0.14f)
    }

    val baseModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .bentoPressEffect(interactionSource, pressedScale = 0.98f)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptics.tap()
                    onClick()
                },
            )
    } else {
        modifier
            .fillMaxWidth()
            .clip(shape)
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(if (onClick != null) strokes.strongBorder else strokes.border, borderColor),
        shadowElevation = if (onClick != null) 1.dp else 0.dp,
        modifier = baseModifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.12f),
                            radius = size.maxDimension * 0.62f,
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.12f),
                        radius = size.maxDimension * 0.62f,
                    )
                }
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Baris Bento Grid 2 kolom yang seimbang atau asimetris (mis. 1.35f : 1f).
 * Otomatis bertumpuk vertikal jika ruang sangat sempit (< 300dp).
 */
@Composable
fun BentoGridRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 10.dp,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    left: @Composable (Modifier) -> Unit,
    right: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth < 300.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                left(Modifier.fillMaxWidth())
                right(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                left(Modifier.weight(leftWeight).fillMaxHeight())
                right(Modifier.weight(rightWeight).fillMaxHeight())
            }
        }
    }
}

/**
 * Baris Bento Grid generik (mis. 3 atau 4 ubin seimbang dalam satu baris).
 */
@Composable
fun BentoEqualRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/**
 * Ubin metrik Bento ringkas dengan ikon berlatar lembut, label eyebrow, angka utama tebal,
 * serta keterangan status opsional.
 */
@Composable
fun BentoStatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: BentoTone = BentoTone.NEUTRAL,
    valueColor: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.warungColors
    val (_, _, accentInk) = bentoPalette(tone)
    val iconContainer = when (tone) {
        BentoTone.ACCENT, BentoTone.HERO -> colors.accentSoft
        BentoTone.POSITIVE -> colors.positiveBg
        BentoTone.WARNING -> colors.warningBg
        BentoTone.NEGATIVE -> colors.negativeBg
        BentoTone.INFO -> colors.infoBg
        BentoTone.NEUTRAL -> colors.subtleBg
    }

    BentoCard(
        modifier = modifier,
        tone = tone,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(13.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                color = colors.muted,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (icon != null) {
                Spacer(Modifier.width(6.dp))
                val badgeTone = when (tone) {
                    BentoTone.ACCENT, BentoTone.HERO -> SoftIconTone.ACCENT
                    BentoTone.POSITIVE -> SoftIconTone.POSITIVE
                    BentoTone.WARNING -> SoftIconTone.WARNING
                    BentoTone.NEGATIVE -> SoftIconTone.NEGATIVE
                    BentoTone.INFO -> SoftIconTone.INFO
                    BentoTone.NEUTRAL -> SoftIconTone.NEUTRAL
                }
                SoftIconBadge(
                    icon = icon,
                    tone = badgeTone,
                    tintOverride = accentInk,
                    containerOverride = iconContainer,
                    size = 30.dp,
                    iconSize = 16.dp,
                    cornerRadius = 10.dp,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor ?: colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank() || onClick != null) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                        color = colors.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (onClick != null) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = accentInk,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

/**
 * Ubin aksi cepat Bento dengan ikon orb lembut, label ringkas, panah penanda klik, dan efek tekan spring.
 */
@Composable
fun BentoActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tone: BentoTone = BentoTone.NEUTRAL,
) {
    val colors = MaterialTheme.warungColors
    val (_, _, accentInk) = bentoPalette(tone)
    val iconContainer = when (tone) {
        BentoTone.ACCENT, BentoTone.HERO -> colors.accentSoft
        BentoTone.POSITIVE -> colors.positiveBg
        BentoTone.WARNING -> colors.warningBg
        BentoTone.NEGATIVE -> colors.negativeBg
        BentoTone.INFO -> colors.infoBg
        BentoTone.NEUTRAL -> colors.subtleBg
    }

    BentoCard(
        modifier = modifier,
        tone = tone,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick,
    ) {
        val badgeTone = when (tone) {
            BentoTone.ACCENT, BentoTone.HERO -> SoftIconTone.ACCENT
            BentoTone.POSITIVE -> SoftIconTone.POSITIVE
            BentoTone.WARNING -> SoftIconTone.WARNING
            BentoTone.NEGATIVE -> SoftIconTone.NEGATIVE
            BentoTone.INFO -> SoftIconTone.INFO
            BentoTone.NEUTRAL -> SoftIconTone.NEUTRAL
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            SoftIconBadge(
                icon = icon,
                tone = badgeTone,
                tintOverride = accentInk,
                containerOverride = iconContainer,
                size = 36.dp,
                iconSize = 18.dp,
                cornerRadius = 11.dp,
                contentDescription = label,
            )
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = accentInk.copy(alpha = 0.85f),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp),
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                color = colors.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
