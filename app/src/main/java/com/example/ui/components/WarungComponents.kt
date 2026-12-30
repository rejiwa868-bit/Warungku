package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import com.example.ui.theme.MoneyLargeStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.TableHeaderStyle
import com.example.ui.theme.bentoInteractive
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
    val surfaceColor = if (frosted) FinexyWhite else containerColor
    val baseMod = modifier
        .clip(shape)
        .background(surfaceColor, shape)
        .border(
            BorderStroke(if (activeBorder) 1.5.dp else 1.dp, if (activeBorder) FinexyCoralMid else borderColor),
            shape,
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
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(FinexyCoralMid, shape)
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
    statusText: String,
    isCoralTheme: Boolean,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium

    Box(
        modifier = modifier
            .clip(shape)
            .background(FinexyWhite, shape)
            .border(
                BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) FinexyCoralMid else FinexyBorder),
                shape,
            )
            .then(
                if (onClick != null) {
                    Modifier.bentoInteractive(shape = shape, highlightColor = FinexyWhite, onClick = onClick)
                } else Modifier,
            ),
    ) {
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(if (isCoralTheme) FinexyCoralSoft else FinexyPearl),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Contactless,
                            contentDescription = null,
                            tint = if (isCoralTheme) FinexyCoralMid else FinexyCharcoal,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = if (statusText == "Belum Cair") FinexyAmberBg else FinexyGreenBg,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (statusText == "Belum Cair") FinexyAmberText else FinexyGreenText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = FinexyInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                AnimatedRupiahText(
                    amount = balance,
                    color = FinexyCharcoal,
                    large = true,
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
    val containerColor = when {
        darkStyle -> FinexyCharcoal
        coralHero -> FinexyCoralSoft
        else -> FinexyWhite
    }
    val contentColor = if (darkStyle) FinexyWhite else FinexyCharcoal

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor, shape)
            .border(BorderStroke(1.dp, if (darkStyle) FinexyCharcoal else FinexyBorder), shape)
            .then(
                if (onClick != null) {
                    Modifier.bentoInteractive(shape = shape, highlightColor = FinexyCoralMid, onClick = onClick)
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
                    color = if (darkStyle) FinexySubtle else FinexyInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (icon != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(if (coralHero) FinexyWhite else FinexyPearl),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (darkStyle) FinexyWhite else if (coralHero) FinexyCoralMid else FinexyCharcoal,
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
                        color = contentColor,
                        large = true,
                    )
                } else {
                    Text(
                        text = value,
                        style = MoneyLargeStyle,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            darkStyle -> FinexySubtle
                            isPositiveDelta -> FinexyGreenText
                            accentColor == FinexyRedText -> FinexyRedText
                            else -> FinexyAmberText
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
