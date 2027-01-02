package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.Inbox
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.ui.swiftui.bentoPressEffect
import com.example.ui.swiftui.rememberSwiftHaptics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.Formatters
import com.example.ui.state.ReportPeriod
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSegmentedPicker
import com.example.ui.theme.HeroMoneyStyle
import com.example.ui.theme.MoneyLargeStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import com.example.ui.theme.posSkeleton
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
fun WarungLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.ic_warung_tiga_siti_logo),
        contentDescription = "Logo Warung Tiga Siti",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}

@Composable
fun WarungCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.warungColors.surface,
    borderColor: Color = MaterialTheme.warungColors.border,
    cornerRadius: Dp = 18.dp,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(MaterialTheme.warungLayout.cardPadding),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberSwiftHaptics()
    val cardBrush = remember(containerColor, colors.surface, colors.warmWash) {
        if (containerColor == colors.surface) {
            Brush.linearGradient(listOf(colors.surface, colors.warmWash))
        } else {
            Brush.linearGradient(listOf(containerColor, containerColor.copy(alpha = 0.9f)))
        }
    }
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
    val strokes = MaterialTheme.warungStrokes
    val stroke = when {
        elevation > 0.dp -> null
        onClick != null -> BorderStroke(
            strokes.border,
            if (borderColor == colors.border) colors.borderStrong else borderColor.copy(alpha = 0.88f),
        )
        else -> BorderStroke(
            strokes.hairline,
            borderColor.copy(alpha = 0.65f),
        )
    }
    val resolvedElevation = if (elevation > 0.dp) elevation else if (onClick != null) 1.dp else 0.dp

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = stroke,
        shadowElevation = resolvedElevation,
        modifier = baseModifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun WarungSubtleCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.warungColors.subtleBg.copy(alpha = 0.78f),
    borderColor: Color? = null,
    cornerRadius: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = borderColor?.let { BorderStroke(MaterialTheme.warungStrokes.border, it) },
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun HeroBannerCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(MaterialTheme.warungLayout.cardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val shape = remember { RoundedCornerShape(22.dp) }
    val heroBrush = remember(colors.accentSoft, colors.surface, colors.warmWash) {
        Brush.linearGradient(
            listOf(
                colors.accentSoft.copy(alpha = 0.92f),
                colors.surface,
                colors.warmWash,
            ),
        )
    }
    val glowColor = colors.accent.copy(alpha = 0.13f)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(MaterialTheme.warungStrokes.border, colors.accentBorder.copy(alpha = 0.85f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBrush)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.14f),
                            radius = size.maxDimension * 0.62f,
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.14f),
                        radius = size.maxDimension * 0.62f,
                    )
                }
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.warungColors.accent,
    containerColor: Color = MaterialTheme.warungColors.accentSoft,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier,
) {
    val strokes = MaterialTheme.warungStrokes
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(strokes.hairline, tint.copy(alpha = 0.18f)),
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun KpiTileCard(
    label: String,
    amount: BigDecimal,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.warungColors.accent,
    iconBg: Color = MaterialTheme.warungColors.accentSoft,
    amountColor: Color = MaterialTheme.warungColors.ink,
    onClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.warungColors
    val shape = remember { RoundedCornerShape(18.dp) }
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberSwiftHaptics()
    val tileBrush = remember(colors.surface, iconBg) {
        Brush.linearGradient(
            listOf(colors.surface, iconBg.copy(alpha = 0.45f)),
        )
    }
    val clickMod = if (onClick != null) {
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
    val strokes = MaterialTheme.warungStrokes
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            if (onClick != null) strokes.border else strokes.hairline,
            iconTint.copy(alpha = if (onClick != null) 0.36f else 0.22f),
        ),
        shadowElevation = if (onClick != null) 1.dp else 0.dp,
        modifier = clickMod,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tileBrush)
                .padding(MaterialTheme.warungLayout.cardPaddingCompact),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(lineHeight = 15.sp),
                    color = colors.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(iconBg.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            RupiahAmountText(
                amount = amount,
                color = amountColor,
                style = MoneyMediumStyle,
            )
            if (!subtitle.isNullOrBlank() || onClick != null) {
                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                            color = colors.muted,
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
                            tint = iconTint,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PosSection(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(MaterialTheme.warungLayout.cardPadding),
    containerColor: Color = MaterialTheme.warungColors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val layout = MaterialTheme.warungLayout
    WarungCard(
        modifier = modifier.padding(horizontal = layout.screenHorizontalPadding),
        containerColor = containerColor,
        borderColor = MaterialTheme.warungColors.border,
        cornerRadius = 14.dp,
        elevation = 0.dp,
        contentPadding = contentPadding,
        content = content,
    )
}

@Composable
fun PosSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.warungColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun PosHairlineDivider(
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    SwiftDivider(
        leadingInset = startIndent,
        trailingInset = endIndent,
        modifier = modifier,
    )
}

@Composable
fun PosUnderlineTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tabTag: ((Int) -> String)? = null,
) {
    val colors = MaterialTheme.warungColors
    val layout = MaterialTheme.warungLayout
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = layout.screenHorizontalPadding, vertical = 8.dp),
    ) {
        SwiftSegmentedPicker(
            options = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            optionTag = tabTag,
        )
    }
}

@Composable
fun AnimatedRupiahText(
    amount: BigDecimal,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.warungColors.ink,
    large: Boolean = false,
    hero: Boolean = false,
    style: TextStyle? = null,
) {
    val target = amount.toFloat()
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "pos_animated_rupiah",
    )
    val displayAmount = if (abs(animated - target) < 1f) {
        amount
    } else {
        BigDecimal.valueOf(animated.roundToLong())
    }
    val resolvedStyle = style ?: when {
        hero -> HeroMoneyStyle
        large -> MoneyLargeStyle
        else -> MoneyMediumStyle
    }
    Text(
        text = Formatters.formatRupiah(displayAmount),
        style = resolvedStyle,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun RupiahAmountText(
    amount: BigDecimal,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.warungColors.ink,
    large: Boolean = false,
    style: TextStyle? = null,
) {
    Text(
        text = Formatters.formatRupiah(amount),
        style = style ?: if (large) MoneyLargeStyle else MoneyMediumStyle,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

enum class BadgeTone { SUCCESS, WARNING, ERROR, NEUTRAL, EXECUTIVE }

@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val (textColor, bgColor) = when (tone) {
        BadgeTone.SUCCESS -> colors.positiveDark to colors.positiveBg
        BadgeTone.WARNING -> colors.warningDark to colors.warningBg
        BadgeTone.ERROR -> colors.negative to colors.negativeBg
        BadgeTone.EXECUTIVE -> colors.accentDark to colors.accentSoft
        BadgeTone.NEUTRAL -> colors.inkSecondary to colors.subtleBg
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun LoadingStateView(
    message: String = "Menyiapkan data...",
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val layout = MaterialTheme.warungLayout
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(top = layout.itemSpacing),
        verticalArrangement = Arrangement.spacedBy(layout.itemSpacing),
    ) {
        WarungCard(modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding)) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .posSkeleton(),
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .posSkeleton(),
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .posSkeleton(),
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(layout.itemSpacing)) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .posSkeleton(),
                    )
                }
            }
        }

        WarungCard(modifier = Modifier.padding(horizontal = layout.screenHorizontalPadding)) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted,
            )
            Spacer(Modifier.height(10.dp))
            repeat(4) { idx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.48f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .posSkeleton(),
                    )
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .posSkeleton(),
                    )
                }
                if (idx < 3) PosHairlineDivider()
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    description: String,
    icon: ImageVector = Lucide.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val layout = MaterialTheme.warungLayout
    WarungCard(
        modifier = modifier.padding(horizontal = layout.screenHorizontalPadding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(
                icon = icon,
                tint = colors.accent,
                containerColor = colors.accentSoft,
                size = 44.dp,
                iconSize = 22.dp,
                cornerRadius = 12.dp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_state_action"),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val layout = MaterialTheme.warungLayout
    WarungCard(
        containerColor = colors.negativeBg,
        borderColor = colors.negative.copy(alpha = 0.25f),
        contentPadding = PaddingValues(20.dp),
        modifier = modifier.padding(horizontal = layout.screenHorizontalPadding, vertical = layout.itemSpacing),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(
                icon = Lucide.CloudOff,
                tint = colors.negative,
                containerColor = colors.surface,
                size = 44.dp,
                iconSize = 22.dp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Terjadi Kendala Koneksi",
                style = MaterialTheme.typography.titleMedium,
                color = colors.negative,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("retry_button"),
            ) {
                Icon(Lucide.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Coba Lagi")
            }
        }
    }
}

@Composable
fun PermissionDeniedView(
    title: String = "Akses Terbatas",
    description: String = "Halaman ini membutuhkan akses pengelola Warung Tiga Siti.",
    onSwitchRole: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentAlignment = Alignment.Center,
    ) {
        WarungCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconBadge(
                    icon = Lucide.Lock,
                    tint = colors.inkSecondary,
                    containerColor = colors.subtleBg,
                    size = 44.dp,
                    iconSize = 22.dp,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onSwitchRole,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("permission_switch_role_button"),
                ) {
                    Text("Kembali")
                }
            }
        }
    }
}

@Composable
fun PeriodFilterRow(
    selected: ReportPeriod,
    onSelect: (ReportPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = remember { ReportPeriod.entries }
    val labels = remember { entries.map { it.label } }
    PosUnderlineTabs(
        tabs = labels,
        selectedIndex = entries.indexOf(selected).coerceAtLeast(0),
        onSelect = { idx -> onSelect(entries[idx]) },
        tabTag = { idx -> "period_chip_${entries[idx].name.lowercase()}" },
        modifier = modifier,
    )
}

@Composable
fun toneForProfit(amount: BigDecimal): Color {
    val colors = MaterialTheme.warungColors
    return if (amount >= BigDecimal.ZERO) colors.positive else colors.negative
}
