package com.example.ui.swiftui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.example.ui.icons.SoftIconBadge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout
import com.example.ui.theme.warungStrokes

/*
 * Pustaka primitif antarmuka deklaratif bergaya SwiftUI / iOS di atas runtime Compose Android.
 * Menyediakan VStack, HStack, ZStack, SwiftSection, SwiftListRow, SegmentedPicker,
 * SwiftSheet, SwiftAlert, SwiftToast, NavigationStack header, dan TabView adaptif.
 */

@Composable
fun VStack(
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = if (spacing > 0.dp) Arrangement.spacedBy(spacing) else Arrangement.Top,
        horizontalAlignment = horizontalAlignment,
        content = content,
    )
}

@Composable
fun HStack(
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    horizontalArrangement: Arrangement.Horizontal? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement
            ?: if (spacing > 0.dp) Arrangement.spacedBy(spacing) else Arrangement.Start,
        verticalAlignment = verticalAlignment,
        content = content,
    )
}

@Composable
fun ZStack(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier,
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun SwiftSpacer(size: Dp) {
    Spacer(modifier = Modifier.size(size))
}

@Composable
fun SwiftDivider(
    modifier: Modifier = Modifier,
    leadingInset: Dp = 0.dp,
    trailingInset: Dp = 0.dp,
    color: Color = MaterialTheme.warungColors.border,
) {
    HorizontalDivider(
        thickness = MaterialTheme.warungStrokes.hairline,
        color = color,
        modifier = modifier.padding(start = leadingInset, end = trailingInset),
    )
}

@Composable
fun SwiftSection(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    headerTrailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    containerColor: Color = MaterialTheme.warungColors.surface,
    cornerRadius: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val layout = MaterialTheme.warungLayout
    Column(modifier = modifier.fillMaxWidth()) {
        if (!header.isNullOrBlank() || headerTrailing != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = layout.headerHorizontalPadding, end = layout.headerHorizontalPadding, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!header.isNullOrBlank()) {
                    Text(
                        text = header.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.4.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (headerTrailing != null) {
                    Spacer(Modifier.width(8.dp))
                    headerTrailing()
                }
            }
        }
    val sectionBrush = remember(containerColor, colors.warmWash, colors.surface) {
        if (containerColor == colors.surface) {
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(colors.surface, colors.warmWash),
            )
        } else {
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(containerColor, containerColor),
            )
        }
    }
    Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = Color.Transparent,
            border = BorderStroke(strokes.hairline, colors.border.copy(alpha = 0.62f)),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sectionBrush)
                    .padding(contentPadding),
                content = content,
            )
        }
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
            )
        }
    }
}

@Composable
fun SwiftListRow(
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDisclosure: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val rowModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }
        .padding(contentPadding)

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
            content = content,
        )
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
        if (showDisclosure) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = null,
                tint = colors.accent.copy(alpha = 0.88f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun SwiftDisclosureRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.warungColors.accent,
    iconBg: Color = MaterialTheme.warungColors.accentSoft,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    SwiftListRow(
        modifier = modifier,
        onClick = onClick,
        showDisclosure = true,
        leading = if (icon != null) {
            {
                SoftIconBadge(
                    icon = icon,
                    tintOverride = iconTint,
                    containerOverride = iconBg,
                    size = 32.dp,
                    iconSize = 17.dp,
                    cornerRadius = 9.dp,
                )
            }
        } else null,
        trailing = if (!value.isNullOrBlank()) {
            {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else null,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwiftSegmentedPicker(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    optionTag: ((Int) -> String)? = null,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val haptics = rememberSwiftHaptics()
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))

    if (options.size >= 4) {
        val pillShape = remember { RoundedCornerShape(11.dp) }
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == safeIndex
                val tag = optionTag?.invoke(idx)
                Surface(
                    onClick = {
                        if (idx != safeIndex) haptics.selection()
                        onSelect(idx)
                    },
                    shape = pillShape,
                    color = if (isSelected) colors.accent else colors.surface,
                    contentColor = if (isSelected) colors.onAccent else colors.ink,
                    border = if (isSelected) {
                        BorderStroke(strokes.focusedBorder, colors.accentDark)
                    } else {
                        BorderStroke(strokes.border, colors.borderStrong)
                    },
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .let { base -> if (tag != null) base.testTag(tag) else base },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        return
    }

    val containerShape = remember { RoundedCornerShape(11.dp) }
    val segBgShape = remember { RoundedCornerShape(8.dp) }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(containerShape)
            .background(colors.subtleBg)
            .border(strokes.border, colors.borderStrong.copy(alpha = 0.65f), containerShape)
            .padding(3.dp),
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
            label = "swift_segmented_indicator",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Surface(
                shape = segBgShape,
                color = colors.surface,
                border = BorderStroke(strokes.focusedBorder, colors.accent.copy(alpha = 0.72f)),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .offset(x = indicatorOffset),
            ) {}

            Row(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { idx, label ->
                    val isSelected = idx == safeIndex
                    val tag = optionTag?.invoke(idx)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(segBgShape)
                            .clickable {
                                if (idx != safeIndex) haptics.selection()
                                onSelect(idx)
                            }
                            .let { base -> if (tag != null) base.testTag(tag) else base }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 15.sp),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) colors.accentDark else colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SwiftSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.subtleBg)
            .padding(horizontal = 10.dp),
    ) {
        Icon(
            imageVector = Lucide.Search,
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(
                onClick = { onValueChange("") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp),
            ) {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = "Hapus pencarian",
                    tint = colors.muted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

enum class SwiftButtonStyle { PRIMARY, SECONDARY, DESTRUCTIVE, TINTED }

@Composable
fun SwiftButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: SwiftButtonStyle = SwiftButtonStyle.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    fullWidth: Boolean = false,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val bg = when (style) {
        SwiftButtonStyle.PRIMARY -> colors.accent
        SwiftButtonStyle.SECONDARY -> colors.surface
        SwiftButtonStyle.TINTED -> colors.accentSoft
        SwiftButtonStyle.DESTRUCTIVE -> colors.negative
    }
    val fg = when (style) {
        SwiftButtonStyle.PRIMARY -> colors.onAccent
        SwiftButtonStyle.SECONDARY -> colors.ink
        SwiftButtonStyle.TINTED -> colors.accentDark
        SwiftButtonStyle.DESTRUCTIVE -> Color.White
    }
    val border = when {
        style == SwiftButtonStyle.SECONDARY -> BorderStroke(strokes.border, colors.borderStrong)
        style == SwiftButtonStyle.TINTED && enabled -> BorderStroke(strokes.border, colors.accentBorder)
        style == SwiftButtonStyle.TINTED -> BorderStroke(strokes.hairline, colors.border)
        else -> null
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) bg else colors.subtleBg,
        contentColor = if (enabled) fg else colors.muted,
        border = border,
        modifier = modifier
            .let { base -> if (fullWidth) base.fillMaxWidth() else base }
            .heightIn(min = 48.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwiftSheet(
    title: String,
    onDismiss: () -> Unit,
    leadingLabel: String = "Batal",
    trailingLabel: String? = null,
    trailingEnabled: Boolean = true,
    onTrailingClick: (() -> Unit)? = null,
    trailingTag: String? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.borderStrong),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = leadingLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1.6f),
                )
                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier.weight(1f),
                ) {
                    if (trailingLabel != null && onTrailingClick != null) {
                        Text(
                            text = trailingLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (trailingEnabled) colors.accent else colors.muted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = trailingEnabled, onClick = onTrailingClick)
                                .let { base -> if (trailingTag != null) base.testTag(trailingTag) else base }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            SwiftDivider(color = colors.border.copy(alpha = 0.7f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )

            if (footer != null) {
                SwiftDivider(color = colors.border.copy(alpha = 0.7f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    footer()
                }
            }
        }
    }
}

@Composable
fun SwiftAlert(
    title: String,
    message: String? = null,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    cancelLabel: String = "Batal",
    isDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    confirmTag: String? = null,
    bodyContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(strokes.hairline, colors.border.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .widthIn(max = 340.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.ink,
                        textAlign = TextAlign.Center,
                    )
                    if (!message.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (bodyContent != null) {
                        Spacer(Modifier.height(12.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            content = bodyContent,
                        )
                    }
                }
                SwiftDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = onDismiss),
                    ) {
                        Text(
                            text = cancelLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = colors.accent,
                        )
                    }
                    VerticalDivider(
                        thickness = strokes.hairline,
                        color = colors.border,
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(enabled = confirmEnabled, onClick = onConfirm)
                            .let { base -> if (confirmTag != null) base.testTag(confirmTag) else base },
                    ) {
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                !confirmEnabled -> colors.muted
                                isDestructive -> colors.negative
                                else -> colors.accent
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SwiftNavigationHeader(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val layout = MaterialTheme.warungLayout
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = layout.headerHorizontalPadding, end = (layout.headerHorizontalPadding - 8.dp).coerceAtLeast(4.dp), top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                val uppercaseSubtitle = remember(subtitle) { subtitle?.uppercase() }
                if (!uppercaseSubtitle.isNullOrBlank()) {
                    Text(
                        text = uppercaseSubtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = layout.headerSubtitleSize,
                            letterSpacing = 0.4.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = layout.headerTitleSize,
                        lineHeight = layout.headerLineHeight,
                        letterSpacing = (-0.5).sp,
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trailing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing,
                )
            }
        }
        SwiftDivider(color = colors.border.copy(alpha = 0.8f))
    }
}

data class SwiftTabItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0,
)

@Composable
fun SwiftTabView(
    tabs: List<SwiftTabItem>,
    selectedId: String,
    onSelect: (SwiftTabItem) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val haptics = rememberSwiftHaptics()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            val railItemShape = remember { RoundedCornerShape(12.dp) }
            // iPadOS / Foldable Sidebar Rail
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(88.dp)
                        .fillMaxHeight()
                        .background(colors.surface)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    tabs.forEach { tab ->
                        val selected = tab.id == selectedId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .heightIn(min = 58.dp)
                                .clip(railItemShape)
                                .background(if (selected) colors.accentSoft else Color.Transparent)
                                .let { base ->
                                    if (selected) base.border(strokes.border, colors.accentBorder, railItemShape)
                                    else base
                                }
                                .clickable {
                                    if (!selected) haptics.selection()
                                    onSelect(tab)
                                }
                                .testTag(tab.testTag)
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = if (selected) colors.accentDark else colors.inkSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                if (tab.badgeCount > 0) {
                                    SwiftBadgeDot(
                                        count = tab.badgeCount,
                                        modifier = Modifier.offset(x = 9.dp, y = (-5).dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.accentDark else colors.inkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                VerticalDivider(thickness = strokes.hairline, color = colors.border)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    content()
                }
            }
        } else {
            // iOS Compact Bottom Tab Bar (solid opaque surface avoids blend overdraw)
            val layout = MaterialTheme.warungLayout
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
                SwiftDivider(color = colors.border.copy(alpha = 0.85f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .heightIn(min = layout.tabBarMinHeight),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isCompact6 = tabs.size >= 6
                    tabs.forEach { tab ->
                        val selected = tab.id == selectedId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = layout.tabBarMinHeight)
                                .clickable {
                                    if (!selected) haptics.selection()
                                    onSelect(tab)
                                }
                                .testTag(tab.testTag)
                                .padding(horizontal = if (isCompact6) 2.dp else 4.dp, vertical = 6.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accentSoft else Color.Transparent)
                                    .let { base ->
                                        if (selected) base.border(strokes.hairline, colors.accentBorder, CircleShape)
                                        else base
                                    }
                                    .padding(
                                        horizontal = if (isCompact6) 10.dp else 14.dp,
                                        vertical = 4.dp,
                                    ),
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = if (selected) colors.accentDark else colors.inkSecondary,
                                        modifier = Modifier.size(if (isCompact6) 20.dp else 22.dp),
                                    )
                                    if (tab.badgeCount > 0) {
                                        SwiftBadgeDot(
                                            count = tab.badgeCount,
                                            modifier = Modifier.offset(x = 8.dp, y = (-5).dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(if (isCompact6) 2.dp else 3.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (isCompact6) 10.5.sp else 11.sp,
                                    lineHeight = 13.sp,
                                    letterSpacing = (-0.1).sp,
                                ),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) colors.accentDark else colors.inkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SwiftToastOverlay(
    message: String?,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = if (isError) colors.negative else colors.ink,
            border = BorderStroke(strokes.hairline, colors.surface.copy(alpha = 0.14f)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 360.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = if (isError) Lucide.CircleAlert else Lucide.CircleCheck,
                    contentDescription = null,
                    tint = if (isError) Color.White else colors.accent.takeIf { it != colors.ink } ?: colors.positive,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.surface.takeIf { !isError } ?: Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
