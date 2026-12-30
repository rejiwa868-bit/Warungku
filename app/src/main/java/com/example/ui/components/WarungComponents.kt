package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Contactless
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.ui.state.ReportPeriod
import com.example.ui.theme.FinexyAmberBg
import com.example.ui.theme.FinexyAmberDot
import com.example.ui.theme.FinexyAmberText
import com.example.ui.theme.FinexyBorder
import com.example.ui.theme.FinexyBrushes
import com.example.ui.theme.FinexyCharcoal
import com.example.ui.theme.FinexyCoralBorder
import com.example.ui.theme.FinexyCoralMid
import com.example.ui.theme.FinexyCoralSoft
import com.example.ui.theme.FinexyGreenBg
import com.example.ui.theme.FinexyGreenDot
import com.example.ui.theme.FinexyGreenText
import com.example.ui.theme.FinexyInkSecondary
import com.example.ui.theme.FinexyMuted
import com.example.ui.theme.FinexyPearl
import com.example.ui.theme.FinexyRedBg
import com.example.ui.theme.FinexyRedDot
import com.example.ui.theme.FinexyRedText
import com.example.ui.theme.FinexySubtle
import com.example.ui.theme.FinexyTableHeader
import com.example.ui.theme.FinexyWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MoneyLargeStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TableHeaderStyle
import com.example.ui.theme.bentoFrostedGlass
import com.example.ui.theme.bentoGradientBorder
import com.example.ui.theme.bentoInteractive
import com.example.ui.theme.bentoSheenEffect
import com.example.ui.theme.finexyShimmer
import java.math.BigDecimal
import kotlin.math.roundToLong

@Composable
fun FinexyBentoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = FinexyWhite,
    borderColor: Color = FinexyBorder,
    shape: Shape = MaterialTheme.shapes.large,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    frosted: Boolean = false,
    activeBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val baseMod = modifier
        .shadow(
            elevation = if (activeBorder) 4.dp else 1.5.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.05f),
            spotColor = Color.Black.copy(alpha = 0.04f),
        )
        .then(
            if (frosted) {
                Modifier.bentoFrostedGlass(shape = shape, tintColor = containerColor.copy(alpha = 0.90f))
            } else {
                Modifier
                    .clip(shape)
                    .background(containerColor, shape)
                    .bentoGradientBorder(active = activeBorder, shape = shape, inactiveColor = borderColor)
            },
        )
        .then(
            if (onClick != null) {
                Modifier.bentoInteractive(shape = shape, highlightColor = FinexyCoralMid, onClick = onClick)
            } else Modifier,
        )

    Box(modifier = baseMod) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun FinexyCoralHeroCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    enableSheen: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(elevation = 5.dp, shape = shape, ambientColor = FinexyCoralMid.copy(alpha = 0.28f), spotColor = FinexyCoralMid.copy(alpha = 0.24f))
            .clip(shape)
            .background(brush = FinexyBrushes.CoralHeroGradient, shape = shape)
            .bentoSheenEffect(enabled = enableSheen)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)), shape)
            .then(
                if (onClick != null) {
                    Modifier.bentoInteractive(shape = shape, highlightColor = FinexyWhite, onClick = onClick)
                } else Modifier,
            ),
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
fun FinexyWalletCard(
    title: String,
    balance: BigDecimal,
    codeLabel: String,
    statusText: String,
    isCoralTheme: Boolean,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val brush = if (isCoralTheme) FinexyBrushes.CoralHeroGradient else FinexyBrushes.CharcoalWalletGradient

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isSelected) 7.dp else 2.dp,
                shape = shape,
                ambientColor = (if (isCoralTheme) FinexyCoralMid else FinexyCharcoal).copy(alpha = 0.28f),
            )
            .clip(shape)
            .background(brush = brush, shape = shape)
            .bentoSheenEffect(enabled = true)
            .bentoGradientBorder(
                active = isSelected,
                shape = shape,
                inactiveColor = Color.White.copy(alpha = 0.18f),
                activeWidth = 2.dp,
            )
            .then(
                if (onClick != null) {
                    Modifier.bentoInteractive(shape = shape, highlightColor = FinexyWhite, onClick = onClick)
                } else Modifier,
            ),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cell = 24.dp.toPx()
            drawRect(
                color = Color.White.copy(alpha = 0.06f),
                topLeft = Offset(size.width * 0.56f, size.height * 0.18f),
                size = androidx.compose.ui.geometry.Size(cell, cell),
            )
            drawRect(
                color = Color.White.copy(alpha = 0.045f),
                topLeft = Offset(size.width * 0.56f + cell + 4.dp.toPx(), size.height * 0.18f),
                size = androidx.compose.ui.geometry.Size(cell, cell),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.height * 0.45f,
                center = Offset(size.width * 0.92f, size.height * 0.85f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Contactless,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = FinexyWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(FinexyCoralMid.copy(alpha = 0.92f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFBBF24).copy(alpha = 0.88f)),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                AnimatedRupiahText(
                    amount = balance,
                    color = FinexyWhite,
                    large = true,
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = codeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMono,
                    color = Color.White.copy(alpha = 0.75f),
                )
                Text(
                    text = "WARUNGKU",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
fun FinexySectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = FinexyCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = FinexyMuted,
                    maxLines = 1,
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
fun FinexyTableHeaderBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FinexyTableHeader)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun FinexyTableHeaderText(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    Text(
        text = text,
        style = TableHeaderStyle,
        color = FinexyMuted,
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun AnimatedRupiahText(
    amount: BigDecimal,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    large: Boolean = false,
) {
    val target = amount.toFloat()
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "finexy_animated_rupiah",
    )
    val displayAmount = if (kotlin.math.abs(animated - target) < 1f) {
        amount
    } else {
        BigDecimal.valueOf(animated.roundToLong())
    }
    Text(
        text = Formatters.formatRupiah(displayAmount),
        style = if (large) MoneyLargeStyle else MoneyMediumStyle,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun AnimatedIntCounter(
    count: Int,
    suffix: String = "",
    style: androidx.compose.ui.text.TextStyle = MoneyLargeStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    val animated by animateFloatAsState(
        targetValue = count.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "finexy_animated_int",
    )
    Text(
        text = "${animated.roundToLong()}$suffix",
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = FinexyGreenText,
    darkStyle: Boolean = false,
    coralHero: Boolean = false,
    numericAmount: BigDecimal? = null,
    isPositiveDelta: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    val isCoral = coralHero || darkStyle
    val bgBrush: Brush = if (isCoral) {
        FinexyBrushes.CoralHeroGradient
    } else {
        FinexyBrushes.PearlSubtleGradient
    }
    val borderColor = if (isCoral) Color.White.copy(alpha = 0.25f) else FinexyBorder

    Box(
        modifier = modifier
            .then(
                if (isCoral) {
                    Modifier.shadow(4.dp, shape, ambientColor = FinexyCoralMid.copy(alpha = 0.24f))
                } else Modifier,
            )
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .then(if (isCoral) Modifier.bentoSheenEffect(enabled = true) else Modifier)
            .border(BorderStroke(1.dp, borderColor), shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.bentoInteractive(shape = shape, highlightColor = if (isCoral) FinexyWhite else FinexyCoralMid, onClick = onClick)
                } else Modifier,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(13.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCoral) Color.White.copy(alpha = 0.92f) else FinexyInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (icon != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCoral) Color.White.copy(alpha = 0.24f)
                                else FinexyWhite.copy(alpha = 0.9f),
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (isCoral) Color.White.copy(alpha = 0.32f) else FinexyBorder,
                                ),
                                CircleShape,
                            ),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isCoral) FinexyWhite else FinexyCharcoal,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Column {
                if (numericAmount != null) {
                    AnimatedRupiahText(
                        amount = numericAmount,
                        color = if (isCoral) FinexyWhite else FinexyCharcoal,
                        large = true,
                    )
                } else {
                    Text(
                        text = value,
                        style = MoneyLargeStyle,
                        color = if (isCoral) FinexyWhite else FinexyCharcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = when {
                            isCoral -> Color.White.copy(alpha = 0.22f)
                            isPositiveDelta -> FinexyGreenBg
                            accentColor == FinexyRedText -> FinexyRedBg
                            else -> FinexyAmberBg
                        },
                        border = if (isCoral) BorderStroke(0.6.dp, Color.White.copy(alpha = 0.25f)) else null,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isCoral -> FinexyWhite
                                isPositiveDelta -> FinexyGreenText
                                accentColor == FinexyRedText -> FinexyRedText
                                else -> FinexyAmberText
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RupiahAmountText(
    amount: BigDecimal,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    large: Boolean = false,
) {
    Text(
        text = Formatters.formatRupiah(amount),
        style = if (large) MoneyLargeStyle else MoneyMediumStyle,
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
    val (dotColor, textColor, bgColor) = when (tone) {
        BadgeTone.SUCCESS -> Triple(FinexyGreenDot, FinexyGreenText, FinexyGreenBg)
        BadgeTone.WARNING -> Triple(FinexyAmberDot, FinexyAmberText, FinexyAmberBg)
        BadgeTone.ERROR -> Triple(FinexyRedDot, FinexyRedText, FinexyRedBg)
        BadgeTone.EXECUTIVE -> Triple(FinexyCoralMid, FinexyCoralMid, FinexyCoralSoft)
        BadgeTone.NEUTRAL -> Triple(FinexySubtle, FinexyInkSecondary, FinexyPearl)
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LoadingStateView(message: String = "Menyiapkan data usaha...", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FinexyBentoCard(contentPadding = PaddingValues(16.dp), frosted = true) {
            Box(
                modifier = Modifier
                    .width(130.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .finexyShimmer(),
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .finexyShimmer(),
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .finexyShimmer(),
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) {
                FinexyBentoCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .finexyShimmer(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .finexyShimmer(),
                    )
                }
            }
        }

        FinexyBentoCard(contentPadding = PaddingValues(14.dp)) {
            FinexyTableHeaderBar {
                FinexyTableHeaderText(message, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            repeat(4) { idx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .finexyShimmer(),
                    )
                    Box(
                        modifier = Modifier
                            .width(78.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .finexyShimmer(),
                    )
                }
                if (idx < 3) HorizontalDivider(color = FinexyBorder)
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    description: String,
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    FinexyBentoCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(FinexyCoralSoft)
                    .border(BorderStroke(1.dp, FinexyCoralBorder), CircleShape),
            ) {
                Icon(icon, contentDescription = null, tint = FinexyCoralMid, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = FinexyMuted,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                    modifier = Modifier.testTag("empty_state_action"),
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
    FinexyBentoCard(
        containerColor = FinexyRedBg,
        borderColor = FinexyRedText.copy(alpha = 0.25f),
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentPadding = PaddingValues(22.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = FinexyRedText, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(10.dp))
            Text("Terjadi Kendala Koneksi", style = MaterialTheme.typography.titleMedium, color = FinexyRedText)
            Spacer(Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = FinexyMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                modifier = Modifier.testTag("retry_button"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Coba Lagi")
            }
        }
    }
}

@Composable
fun PermissionDeniedView(
    title: String = "Akses Terbatas",
    description: String = "Halaman ini khusus Pemilik. Gunakan menu Ganti Peran untuk beralih ke akun Pemilik.",
    onSwitchRole: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        FinexyBentoCard(
            borderColor = FinexyCoralBorder,
            frosted = true,
            contentPadding = PaddingValues(22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = FinexyCoralSoft,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = FinexyCoralMid, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = FinexyMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onSwitchRole,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = FinexyCharcoal, contentColor = FinexyWhite),
                    modifier = Modifier.testTag("permission_switch_role_button"),
                ) {
                    Text("Ganti Peran")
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ReportPeriod.entries.forEach { period ->
            FilterChip(
                selected = selected == period,
                onClick = { onSelect(period) },
                label = { Text(period.label) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FinexyCharcoal,
                    selectedLabelColor = FinexyWhite,
                    containerColor = FinexyWhite,
                    labelColor = FinexyMuted,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected == period,
                    borderColor = FinexyBorder,
                    selectedBorderColor = FinexyCharcoal,
                ),
                modifier = Modifier.testTag("period_chip_${period.name.lowercase()}"),
            )
        }
    }
}

fun toneForProfit(amount: BigDecimal): Color =
    if (amount >= BigDecimal.ZERO) FinexyGreenText else FinexyRedText
