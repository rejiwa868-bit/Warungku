package com.example.ui.swiftui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronsUpDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungStrokes

/*
 * Komponen kontrol form & interaksi bergaya SwiftUI / iOS penuh di atas Jetpack Compose.
 * Seluruh kontrol mengikuti warna semantik WarungKuTheme dan area sentuh minimal 48.dp.
 */

@Immutable
class SwiftHaptics(private val haptic: HapticFeedback) {
    fun selection() = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    fun tap() = selection()
    fun confirm() = haptic.performHapticFeedback(HapticFeedbackType.LongPress)
}

@Composable
fun rememberSwiftHaptics(): SwiftHaptics {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) { SwiftHaptics(haptic) }
}

@Composable
fun SwiftTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    errorText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    showClearButton: Boolean = true,
    compactInset: Boolean = false,
    inputTag: String? = null,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            !errorText.isNullOrBlank() -> colors.negative
            isFocused -> colors.accent
            else -> colors.border.copy(alpha = 0.75f)
        },
        label = "swift_field_border",
    )
    val bgColor = if (enabled) colors.subtleBg else colors.subtleBg.copy(alpha = 0.55f)
    val fieldStyle: TextStyle = MaterialTheme.typography.bodyLarge.copy(
        color = if (enabled) colors.ink else colors.muted,
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank() && !compactInset) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp, bottom = 5.dp),
            )
        }
        Row(
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .border(
                    width = if (isFocused || !errorText.isNullOrBlank()) strokes.focusedBorder else strokes.hairline,
                    color = borderColor,
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 12.dp, vertical = if (singleLine) 10.dp else 11.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (isFocused) colors.accent else colors.muted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.muted,
                        maxLines = if (singleLine) 1 else maxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    readOnly = readOnly,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    textStyle = fieldStyle,
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    visualTransformation = visualTransformation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .let { base -> if (inputTag != null) base.testTag(inputTag) else base },
                )
            }
            if (!trailingText.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.muted,
                    maxLines = 1,
                )
            }
            if (showClearButton && enabled && !readOnly && singleLine && value.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.borderStrong.copy(alpha = 0.7f))
                        .clickable { onValueChange("") },
                ) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = "Hapus teks",
                        tint = colors.surface,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.negative,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
    }
}

@Composable
fun SwiftFormRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    inputTag: String? = null,
) {
    val colors = MaterialTheme.warungColors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 18.sp),
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.9f),
        )
        Spacer(Modifier.width(12.dp))
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier.weight(1.2f),
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = if (enabled) colors.inkSecondary else colors.muted,
                    textAlign = TextAlign.End,
                ),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = keyboardOptions,
                modifier = Modifier
                    .fillMaxWidth()
                    .let { base -> if (inputTag != null) base.testTag(inputTag) else base },
            )
        }
    }
}

@Composable
fun SwiftToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.warungColors
    val haptics = rememberSwiftHaptics()
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.border
            checked -> colors.accent
            else -> colors.borderStrong.copy(alpha = 0.65f)
        },
        label = "swift_toggle_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "swift_toggle_thumb",
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(50.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(enabled = enabled) {
                haptics.selection()
                onCheckedChange(!checked)
            },
    ) {
        Surface(
            shape = CircleShape,
            color = colors.surface,
            shadowElevation = 2.dp,
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp),
        ) {}
    }
}

@Composable
fun SwiftStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Int = 0,
    maxValue: Int = Int.MAX_VALUE,
    step: Int = 1,
    showValue: Boolean = true,
    valueFormatter: ((Int) -> String)? = null,
    decrementTag: String? = null,
    incrementTag: String? = null,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val haptics = rememberSwiftHaptics()
    val canDecrement = value - step >= minValue
    val canIncrement = value + step <= maxValue

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.subtleBg)
            .border(strokes.hairline, colors.border.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clickable(enabled = canDecrement) {
                    haptics.selection()
                    onValueChange((value - step).coerceAtLeast(minValue))
                }
                .let { base -> if (decrementTag != null) base.testTag(decrementTag) else base },
        ) {
            Icon(
                imageVector = Lucide.Minus,
                contentDescription = "Kurangi jumlah",
                tint = if (canDecrement) colors.ink else colors.muted.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
        if (showValue) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(colors.border),
            )
            Text(
                text = valueFormatter?.invoke(value) ?: "$value",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 10.dp),
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(colors.border),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clickable(enabled = canIncrement) {
                    haptics.selection()
                    onValueChange((value + step).coerceAtMost(maxValue))
                }
                .let { base -> if (incrementTag != null) base.testTag(incrementTag) else base },
        ) {
            Icon(
                imageVector = Lucide.Plus,
                contentDescription = "Tambah jumlah",
                tint = if (canIncrement) colors.accent else colors.muted.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun SwiftChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val haptics = rememberSwiftHaptics()

    val bg by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.surface,
        label = "swift_chip_bg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            !enabled -> colors.muted
            selected -> colors.onAccent
            else -> colors.ink
        },
        label = "swift_chip_fg",
    )

    Surface(
        onClick = {
            haptics.selection()
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        color = bg,
        contentColor = fg,
        border = if (selected) {
            BorderStroke(strokes.focusedBorder, colors.accentDark)
        } else {
            BorderStroke(strokes.border, colors.borderStrong)
        },
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected || !enabled) fg else (iconTint ?: fg),
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 15.sp),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SwiftPickerRow(
    label: String,
    selectedValue: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    valueColor: Color? = null,
) {
    val colors = MaterialTheme.warungColors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = selectedValue,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor ?: colors.inkSecondary,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 170.dp),
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Lucide.ChevronsUpDown,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun <T> SwiftPickerSheet(
    title: String,
    options: List<T>,
    selectedOption: T?,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    subtitleOf: ((T) -> String?)? = null,
) {
    val colors = MaterialTheme.warungColors
    val haptics = rememberSwiftHaptics()

    SwiftSheet(
        title = title,
        onDismiss = onDismiss,
        leadingLabel = "Tutup",
    ) {
        SwiftSection {
            options.forEachIndexed { idx, option ->
                val isSelected = option == selectedOption
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptics.selection()
                            onSelect(option)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.accent else colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = subtitleOf?.invoke(option)
                        if (!sub.isNullOrBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (isSelected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = "Terpilih",
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (idx < options.lastIndex) SwiftDivider(leadingInset = 14.dp)
            }
        }
    }
}
