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
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import com.example.core.CateringEngine
import com.example.core.Formatters
import com.example.domain.BusinessSettings
import com.example.domain.CateringOrder
import com.example.domain.CateringPayment
import com.example.domain.CateringPaymentStatus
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

@Composable
fun CateringPaymentReceiptSheet(
    order: CateringOrder,
    payment: CateringPayment,
    payments: List<CateringPayment>,
    settings: BusinessSettings?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.warungColors
    val strokes = MaterialTheme.warungStrokes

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
    val paymentNotaText = remember(settings, order, paySummary, orderPayments, payment) {
        buildString {
            appendLine("*KWITANSI & NOTA PELUNASAN*")
            appendLine("*${settings?.businessName?.ifBlank { "Warung Tiga Siti" } ?: "Warung Tiga Siti"}*")
            appendLine("----------------------------")
            appendLine("No. Order: ${order.orderNumber}")
            appendLine("No. Bayar: ${payment.paymentNumber}")
            appendLine("Metode: ${payment.paymentMethod.label}")
            appendLine("Tanggal: ${Formatters.formatDisplayDate(payment.paymentDate)}")
            appendLine()
            appendLine("Pemesan: ${order.contactPerson.ifBlank { order.customerNameSnapshot }}")
            appendLine("Acara: ${order.eventName} (${Formatters.formatDisplayDate(order.eventDate)})")
            appendLine("----------------------------")
            appendLine("Grand Total Tagihan: ${Formatters.formatRupiah(order.grandTotal)}")
            appendLine("Nominal Dibayar: ${Formatters.formatRupiah(payment.amount)}")
            appendLine("Total Masuk Bersih: ${Formatters.formatRupiah(paySummary.netPaid)}")
            appendLine("*Sisa Tagihan: LUNAS (Rp0)*")
            appendLine()
            append("Terima kasih telah melunasi pesanan catering!")
        }
    }
    val methodVisual = paymentMethodVisual(payment.paymentMethod)

    SwiftSheet(
        title = "Nota Pelunasan",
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
                    label = "Kirim Nota Pelunasan ke WA (${order.contactPhone})",
                    fullWidth = true,
                    onClick = {
                        openWhatsAppChatOrFallback(context, order.contactPhone, paymentNotaText)
                    },
                    modifier = Modifier.testTag("catering_settle_wa_btn"),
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
                            shareNotaText(context, paymentNotaText, "Nota Pelunasan ${order.orderNumber}")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("catering_settle_share_btn"),
                    )
                    SwiftButton(
                        label = "Selesai",
                        style = SwiftButtonStyle.PRIMARY,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("catering_settle_close_btn"),
                    )
                }
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("catering_settlement_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(colors.positiveBg.copy(alpha = 0.75f), colors.surface),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.positive,
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Lucide.CircleCheck,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = colors.positiveBg,
                        border = BorderStroke(strokes.hairline, colors.positive.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = methodVisual.icon,
                                contentDescription = null,
                                tint = colors.positiveDark,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Pelunasan ${payment.paymentMethod.label} Berhasil",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.positiveDark,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = payment.paymentNumber,
                        style = CodeMonoSmallStyle,
                        fontWeight = FontWeight.Bold,
                        color = colors.muted,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatRupiah(payment.amount),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.positiveDark,
                    )
                }
            }

            SwiftSection(header = "Rincian Pelunasan", contentPadding = PaddingValues(14.dp)) {
                NotaRow("Nomor Order", order.orderNumber)
                NotaRow("Pemesan", order.contactPerson.ifBlank { order.customerNameSnapshot })
                NotaRow("Acara", order.eventName)
                NotaRow("Grand Total", Formatters.formatRupiah(order.grandTotal))
                NotaRow("Jumlah Dibayar", Formatters.formatRupiah(payment.amount), valueColor = colors.positiveDark)
                NotaRow("Sisa Tagihan", "LUNAS (Rp0)", emphasize = true, valueColor = colors.positiveDark)
            }
            Spacer(Modifier.height(8.dp))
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
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            color = colors.muted,
        )
        Text(
            text = value,
            style = if (emphasize) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (emphasize) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor,
        )
    }
}
