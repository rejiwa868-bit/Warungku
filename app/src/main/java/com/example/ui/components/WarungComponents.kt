package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.ui.state.ReportPeriod
import com.example.ui.theme.HeroMoneyStyle
import com.example.ui.theme.MoneyLargeStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.PosAccent
import com.example.ui.theme.PosAccentSoft
import com.example.ui.theme.PosBorder
import com.example.ui.theme.PosCanvas
import com.example.ui.theme.PosInk
import com.example.ui.theme.PosInkSecondary
import com.example.ui.theme.PosMuted
import com.example.ui.theme.PosNegative
import com.example.ui.theme.PosNegativeBg
import com.example.ui.theme.PosPositive
import com.example.ui.theme.PosPositiveBg
import com.example.ui.theme.PosSubtleBg
import com.example.ui.theme.PosSurface
import com.example.ui.theme.PosWarning
import com.example.ui.theme.PosWarningBg
import com.example.ui.theme.posSkeleton
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
fun PosSection(
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = false,
    showBottomDivider: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    containerColor: Color = PosSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor),
    ) {
        if (showTopDivider) {
            HorizontalDivider(thickness = 1.dp, color = PosBorder)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
        if (showBottomDivider) {
            HorizontalDivider(thickness = 1.dp, color = PosBorder)
        }
    }
}

@Composable
fun PosSectionHeader(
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
                color = PosInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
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
fun PosHairlineDivider(
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    HorizontalDivider(
        thickness = 1.dp,
        color = PosBorder,
        modifier = modifier.padding(start = startIndent, end = endIndent),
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PosSurface),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            tabs.forEachIndexed { index, label ->
                val isSelected = selectedIndex == index
                val clickMod = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(index) }
                    .let { base ->
                        val tag = tabTag?.invoke(index)
                        if (tag != null) base.testTag(tag) else base
                    }

                Box(
                    modifier = clickMod,
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) PosInk else PosMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(PosInk),
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = PosBorder)
    }
}

@Composable
fun AnimatedRupiahText(
    amount: BigDecimal,
    modifier: Modifier = Modifier,
    color: Color = PosInk,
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
    color: Color = PosInk,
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
    val (textColor, bgColor) = when (tone) {
        BadgeTone.SUCCESS -> PosPositive to PosPositiveBg
        BadgeTone.WARNING -> PosWarning to PosWarningBg
        BadgeTone.ERROR -> PosNegative to PosNegativeBg
        BadgeTone.EXECUTIVE -> PosAccent to PosAccentSoft
        BadgeTone.NEUTRAL -> PosInkSecondary to PosSubtleBg
    }
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun LoadingStateView(
    message: String = "Menyiapkan data...",
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PosCanvas),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PosSection(contentPadding = PaddingValues(16.dp)) {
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
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .posSkeleton(),
                    )
                }
            }
        }

        PosSection(showTopDivider = true, contentPadding = PaddingValues(16.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = PosMuted,
            )
            Spacer(Modifier.height(12.dp))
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
    icon: ImageVector = Icons.Outlined.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PosSurface)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PosMuted,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PosInk,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = PosMuted,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("empty_state_action"),
            ) {
                Text(actionLabel)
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
    PosSection(
        showTopDivider = true,
        containerColor = PosNegativeBg,
        contentPadding = PaddingValues(24.dp),
        modifier = modifier.padding(top = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = PosNegative,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Terjadi Kendala Koneksi",
                style = MaterialTheme.typography.titleMedium,
                color = PosNegative,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = PosInkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("retry_button"),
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
            .background(PosCanvas),
        contentAlignment = Alignment.Center,
    ) {
        PosSection(
            showTopDivider = true,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = PosInkSecondary,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PosInk,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PosMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onSwitchRole,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PosInk, contentColor = PosSurface),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("permission_switch_role_button"),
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
    val entries = ReportPeriod.entries
    PosUnderlineTabs(
        tabs = entries.map { it.label },
        selectedIndex = entries.indexOf(selected).coerceAtLeast(0),
        onSelect = { idx -> onSelect(entries[idx]) },
        tabTag = { idx -> "period_chip_${entries[idx].name.lowercase()}" },
        modifier = modifier,
    )
}

fun toneForProfit(amount: BigDecimal): Color =
    if (amount >= BigDecimal.ZERO) PosPositive else PosNegative
