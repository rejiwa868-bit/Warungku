package com.example.ui.screens.catering

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import com.example.core.CateringEngine
import com.example.core.Formatters
import com.example.domain.BusinessSettings
import com.example.domain.CateringOrder
import com.example.domain.CateringPayment
import com.example.domain.CateringPaymentStatus
import com.example.domain.ReceivableStatus
import com.example.ui.icons.WhatsAppActionButton
import com.example.ui.icons.paymentMethodVisual
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.swiftui.rememberSwiftHaptics
import com.example.ui.theme.CodeMonoSmallStyle
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungStrokes
import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

private data class NotaConfettiParticle(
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

@Composable
fun CateringOrderNotaReceiptSheet(
    order: CateringOrder,
    payments: List<CateringPayment>,
    settings: BusinessSettings?,
    onNotify: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.warungColors

    val orderPayments = remember(payments, order.id) {
        payments.filter { it.cateringOrderId == order.id }
    }
    val paySummary = remember(order, orderPayments) {
        CateringEngine.calculatePaymentSummary(
            grandTotal = order.grandTotal,
            payments = orderPayments,
            eventDate = order.eventDate,
            orderStatus = order.orderStatus,
        )
    }
    val notaText = remember(settings, order, paySummary, orderPayments) {
        buildCateringNotaText(settings, order, paySummary, orderPayments)
    }
    val normalizedWa = remember(order.contactPhone) {
        normalizeWhatsAppPhone(order.contactPhone)
    }
    val latestPaidPayment = remember(orderPayments) {
        orderPayments.firstOrNull { it.paymentStatus == CateringPaymentStatus.PAID }
    }

    SwiftSheet(
        title = "Nota Pesanan Catering",
        leadingLabel = "Tutup",
        onDismiss = onDismiss,
        footer = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                WhatsAppActionButton(
                    label = if (normalizedWa != null) {
                        "Kirim Nota ke WA (${order.contactPhone})"
                    } else {
                        "Kirim Nota ke WhatsApp"
                    },
                    fullWidth = true,
                    onClick = {
                        val openedDirect = openWhatsAppChatOrFallback(
                            context = context,
                            rawPhone = order.contactPhone,
                            message = notaText,
                        )
                        if (!openedDirect && normalizedWa == null) {
                            onNotify("Nomor WA belum lengkap, memilih aplikasi berbagi...", false)
                        }
                    },
                    modifier = Modifier.testTag("catering_receipt_wa_direct_btn"),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SwiftButton(
                        label = "Bagikan",
                        icon = Lucide.Share2,
                        style = SwiftButtonStyle.SECONDARY,
                        onClick = {
                            shareNotaText(context, notaText, "Bagikan Nota ${order.orderNumber}")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("catering_receipt_share_btn"),
                    )
                    SwiftButton(
                        label = "Selesai",
                        style = SwiftButtonStyle.PRIMARY,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("catering_receipt_close_btn"),
                    )
                }
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("catering_receipt_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CateringOrderConfirmationHero(
                orderNumber = order.orderNumber,
                grandTotalFormatted = Formatters.formatRupiah(order.grandTotal),
                paidFormatted = Formatters.formatRupiah(paySummary.netPaid),
                remainingFormatted = Formatters.formatRupiah(paySummary.remaining),
                receivableStatus = paySummary.status,
                latestPayment = latestPaidPayment,
            )

            SwiftSection(header = "Ringkasan Nota Struk", contentPadding = PaddingValues(14.dp)) {
                NotaRow("Pemesan", order.contactPerson.ifBlank { order.customerNameSnapshot })
                NotaRow("Nomor WhatsApp", order.contactPhone.ifBlank { "-" })
                NotaRow("Acara", order.eventName)
                NotaRow("Jadwal", "${Formatters.formatDisplayDate(order.eventDate)} • ${order.eventTime}")
                if (order.eventAddress.isNotBlank()) {
                    NotaRow("Alamat", order.eventAddress)
                }
                Spacer(Modifier.height(6.dp))
                SwiftDivider()
                Spacer(Modifier.height(6.dp))

                order.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.itemNameSnapshot,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.ink,
                            )
                            Text(
                                text = "${item.quantityPortions} porsi × ${Formatters.formatRupiah(item.unitPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted,
                            )
                        }
                        Text(
                            text = Formatters.formatRupiah(item.subtotal),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                SwiftDivider()
                Spacer(Modifier.height(6.dp))

                NotaRow("Subtotal (${order.totalPortions} porsi)", Formatters.formatRupiah(order.subtotal))
                if (order.discountAmount > BigDecimal.ZERO) {
                    NotaRow("Diskon", "-${Formatters.formatRupiah(order.discountAmount)}")
                }
                if (order.deliveryFee > BigDecimal.ZERO) {
                    NotaRow("Ongkos Kirim", Formatters.formatRupiah(order.deliveryFee))
                }
                if (order.additionalFee > BigDecimal.ZERO) {
                    NotaRow("Biaya Tambahan", Formatters.formatRupiah(order.additionalFee))
                }
                NotaRow("Grand Total", Formatters.formatRupiah(order.grandTotal), emphasize = true)
                NotaRow(
                    label = if (latestPaidPayment != null) "Sudah Dibayar (${latestPaidPayment.paymentMethod.label})" else "Sudah Dibayar",
                    value = Formatters.formatRupiah(paySummary.netPaid),
                    valueColor = if (paySummary.netPaid > BigDecimal.ZERO) colors.positiveDark else colors.muted,
                )
                NotaRow(
                    label = "Sisa Tagihan",
                    value = if (paySummary.remaining > BigDecimal.ZERO) Formatters.formatRupiah(paySummary.remaining) else "Lunas",
                    emphasize = true,
                    valueColor = if (paySummary.remaining > BigDecimal.ZERO) colors.warningDark else colors.positiveDark,
                )
                if (order.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    NotaRow("Catatan", order.notes)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CateringOrderConfirmationHero(
    orderNumber: String,
    grandTotalFormatted: String,
    paidFormatted: String,
    remainingFormatted: String,
    receivableStatus: ReceivableStatus,
    latestPayment: CateringPayment?,
) {
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes
    val haptics = rememberSwiftHaptics()

    val isPaidOrDp = receivableStatus == ReceivableStatus.PAID || receivableStatus == ReceivableStatus.PARTIAL
    val methodVisual = latestPayment?.let { paymentMethodVisual(it.paymentMethod) }

    val badgeColor = when (receivableStatus) {
        ReceivableStatus.PAID -> colors.positive
        ReceivableStatus.PARTIAL -> methodVisual?.tint ?: colors.accent
        ReceivableStatus.UNPAID, ReceivableStatus.OVERDUE -> colors.warningDark
    }
    val accentBg = when (receivableStatus) {
        ReceivableStatus.PAID -> colors.positiveBg
        ReceivableStatus.PARTIAL -> methodVisual?.background ?: colors.accentSoft
        ReceivableStatus.UNPAID, ReceivableStatus.OVERDUE -> colors.warningBg
    }
    val statusHeadline = when (receivableStatus) {
        ReceivableStatus.PAID -> "Order Lunas • ${latestPayment?.paymentMethod?.label ?: "Tercatat"}"
        ReceivableStatus.PARTIAL -> "DP Tercatat • ${latestPayment?.paymentMethod?.label ?: "Cash"}"
        ReceivableStatus.UNPAID, ReceivableStatus.OVERDUE -> "Order Tercatat • Belum Bayar"
    }

    val badgeScale = remember(orderNumber) { Animatable(0.45f) }
    val checkProgress = remember(orderNumber) { Animatable(0f) }
    val confettiProgress = remember(orderNumber) { Animatable(0f) }

    LaunchedEffect(orderNumber) {
        haptics.confirm()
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
        if (isPaidOrDp) {
            launch {
                confettiProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "catering_receipt_pulse")
    val pulseFraction by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "catering_pulse_ring",
    )
    val badgeBreath by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "catering_badge_breath",
    )

    val particles = remember(orderNumber) {
        val rng = Random(orderNumber.hashCode())
        List(18) { idx ->
            val angleDeg = -170f + (idx * (160f / 17f)) + rng.nextFloat() * 12f - 6f
            NotaConfettiParticle(
                angleRad = (angleDeg * PI / 180.0).toFloat(),
                distanceFactor = 0.55f + rng.nextFloat() * 0.45f,
                driftY = 24f + rng.nextFloat() * 38f,
                widthDp = if (idx % 3 == 0) 6f else 8f,
                heightDp = if (idx % 3 == 0) 6f else 4f,
                initialRotationDeg = rng.nextFloat() * 360f,
                spinDeg = (rng.nextFloat() - 0.5f) * 240f,
                colorSlot = idx % 4,
                isCircle = idx % 3 == 0,
            )
        }
    }
    val confettiPalette = remember(colors, badgeColor) {
        listOf(colors.positive, badgeColor, colors.accent, colors.info)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(accentBg.copy(alpha = 0.72f), colors.surface),
                ),
            )
            .testTag("catering_receipt_hero"),
        contentAlignment = Alignment.Center,
    ) {
        if (isPaidOrDp) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val t = confettiProgress.value
                if (t > 0f && t < 1f) {
                    val alpha = when {
                        t < 0.15f -> t / 0.15f
                        t > 0.65f -> (1f - t) / 0.35f
                        else -> 1f
                    }.coerceIn(0f, 1f) * 0.85f
                    val origin = Offset(size.width / 2f, 50.dp.toPx())
                    val maxRadius = size.minDimension * 0.6f
                    particles.forEach { p ->
                        val easeOut = 1f - (1f - t) * (1f - t)
                        val radius = maxRadius * p.distanceFactor * easeOut
                        val cx = origin.x + cos(p.angleRad) * radius
                        val cy = origin.y + sin(p.angleRad) * radius + p.driftY.dp.toPx() * t * t
                        val color = confettiPalette[p.colorSlot].copy(alpha = alpha)
                        if (p.isCircle) {
                            drawCircle(color = color, radius = (p.widthDp / 2f).dp.toPx(), center = Offset(cx, cy))
                        } else {
                            val w = p.widthDp.dp.toPx()
                            val h = p.heightDp.dp.toPx()
                            rotate(degrees = p.initialRotationDeg + p.spinDeg * t, pivot = Offset(cx, cy)) {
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
                modifier = Modifier.size(80.dp),
            ) {
                val ringAlpha = (1f - pulseFraction) * 0.34f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseR = 25.dp.toPx()
                    val maxExpand = 14.dp.toPx()
                    drawCircle(
                        color = badgeColor.copy(alpha = ringAlpha),
                        radius = baseR + maxExpand * pulseFraction,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    border = BorderStroke(strokes.border, Color.White.copy(alpha = 0.45f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer {
                            val s = badgeScale.value * badgeBreath
                            scaleX = s
                            scaleY = s
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(26.dp)) {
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
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Surface(
                shape = CircleShape,
                color = accentBg,
                border = BorderStroke(strokes.hairline, badgeColor.copy(alpha = 0.35f)),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = methodVisual?.icon ?: Lucide.Clock,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = orderNumber,
                style = CodeMonoSmallStyle,
                fontWeight = FontWeight.Bold,
                color = colors.muted,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = grandTotalFormatted,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (receivableStatus == ReceivableStatus.PAID) {
                    "Dibayar penuh $paidFormatted"
                } else {
                    "Masuk $paidFormatted • Sisa $remainingFormatted"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (receivableStatus == ReceivableStatus.PAID) colors.positiveDark else badgeColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NotaRow(
    label: String,
    value: String,
    emphasize: Boolean = false,
    valueColor: Color = MaterialTheme.warungColors.ink,
) {
    val colors = MaterialTheme.warungColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            color = colors.muted,
            modifier = Modifier
                .weight(0.9f)
                .padding(end = 8.dp),
        )
        Text(
            text = value,
            style = if (emphasize) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasize) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f),
        )
    }
}
