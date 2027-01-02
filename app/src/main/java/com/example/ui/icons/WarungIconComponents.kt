package com.example.ui.icons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Lucide
import com.example.domain.AccountType
import com.example.domain.PaymentMethod
import com.example.ui.swiftui.rememberSwiftHaptics
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungStrokes

/**
 * Nada warna lembut bergaya iOS untuk [SoftIconBadge], mencakup nada semantik tema
 * maupun warna merek autentik (WhatsApp, QRIS, Tunai, Transfer).
 */
enum class SoftIconTone {
    NEUTRAL,
    ACCENT,
    POSITIVE,
    WARNING,
    NEGATIVE,
    INFO,
    WHATSAPP,
    QRIS,
    TUNAI,
    TRANSFER,
}

@Immutable
data class SoftIconVisual(
    val icon: ImageVector,
    val tint: Color,
    val background: Color,
)

@Composable
fun softIconColors(tone: SoftIconTone): Pair<Color, Color> {
    val colors = MaterialTheme.warungColors
    return when (tone) {
        SoftIconTone.NEUTRAL -> colors.inkSecondary to colors.subtleBg
        SoftIconTone.ACCENT -> colors.accentDark to colors.accentSoft
        SoftIconTone.POSITIVE -> colors.positiveDark to colors.positiveBg
        SoftIconTone.WARNING -> colors.warningDark to colors.warningBg
        SoftIconTone.NEGATIVE -> colors.negative to colors.negativeBg
        SoftIconTone.INFO -> colors.info to colors.infoBg
        SoftIconTone.WHATSAPP -> colors.brandWhatsApp to colors.brandWhatsAppBg
        SoftIconTone.QRIS -> colors.brandQris to colors.brandQrisBg
        SoftIconTone.TUNAI -> colors.brandTunai to colors.brandTunaiBg
        SoftIconTone.TRANSFER -> colors.brandTransfer to colors.brandTransferBg
    }
}

@Composable
fun paymentMethodVisual(method: PaymentMethod): SoftIconVisual {
    val colors = MaterialTheme.warungColors
    return when (method) {
        PaymentMethod.CASH -> SoftIconVisual(
            icon = WarungBrandIcons.Tunai,
            tint = colors.brandTunai,
            background = colors.brandTunaiBg,
        )
        PaymentMethod.QRIS -> SoftIconVisual(
            icon = WarungBrandIcons.Qris,
            tint = colors.brandQris,
            background = colors.brandQrisBg,
        )
        PaymentMethod.TRANSFER -> SoftIconVisual(
            icon = WarungBrandIcons.Transfer,
            tint = colors.brandTransfer,
            background = colors.brandTransferBg,
        )
    }
}

@Composable
fun accountTypeVisual(type: AccountType): SoftIconVisual {
    val colors = MaterialTheme.warungColors
    return when (type) {
        AccountType.CASH -> SoftIconVisual(
            icon = WarungBrandIcons.Tunai,
            tint = colors.brandTunai,
            background = colors.brandTunaiBg,
        )
        AccountType.BANK -> SoftIconVisual(
            icon = Lucide.Landmark,
            tint = colors.brandTransfer,
            background = colors.brandTransferBg,
        )
        AccountType.QRIS_CLEARING -> SoftIconVisual(
            icon = WarungBrandIcons.Qris,
            tint = colors.brandQris,
            background = colors.brandQrisBg,
        )
    }
}

/**
 * Lencana ikon lembut bergaya iOS (rounded-squircle container dengan tepi spekular tipis).
 */
@Composable
fun SoftIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: SoftIconTone = SoftIconTone.ACCENT,
    tintOverride: Color? = null,
    containerOverride: Color? = null,
    size: Dp = 32.dp,
    iconSize: Dp = 17.dp,
    cornerRadius: Dp = 10.dp,
    contentDescription: String? = null,
) {
    val (toneTint, toneBg) = softIconColors(tone)
    val resolvedTint = tintOverride ?: toneTint
    val resolvedBg = containerOverride ?: toneBg
    val strokes = MaterialTheme.warungStrokes

    Surface(
        color = resolvedBg,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(strokes.hairline, resolvedTint.copy(alpha = 0.18f)),
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Tombol aksi WhatsApp bergaya iOS dengan lencana ikon WA hijau merek resmi.
 * Menjaga area sentuh minimal 48.dp dan umpan balik haptik.
 */
@Composable
fun WhatsAppActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fullWidth: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val haptics = rememberSwiftHaptics()

    Surface(
        onClick = {
            haptics.tap()
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(13.dp),
        color = if (enabled) colors.brandWhatsAppBg else colors.subtleBg,
        contentColor = if (enabled) colors.brandWhatsApp else colors.muted,
        border = BorderStroke(
            strokes.border,
            if (enabled) colors.brandWhatsApp.copy(alpha = 0.45f) else colors.border,
        ),
        shadowElevation = if (enabled) 1.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .let { base -> if (fullWidth) base.fillMaxWidth() else base }
            .heightIn(min = 48.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            SoftIconBadge(
                icon = WarungBrandIcons.WhatsApp,
                tone = SoftIconTone.WHATSAPP,
                tintOverride = if (enabled) colors.brandWhatsApp else colors.muted,
                containerOverride = colors.surface.copy(alpha = 0.72f),
                size = 24.dp,
                iconSize = 15.dp,
                cornerRadius = 7.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(lineHeight = 16.sp),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tombol ikonik iOS disclosure chevron memakai Lucide ChevronRight.
 */
@Composable
fun LucideChevronIcon(
    tint: Color = MaterialTheme.warungColors.muted,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = Lucide.ChevronRight,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(16.dp),
    )
}
