package com.example.ui.screens.catering

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.Formatters
import com.example.domain.BusinessSettings
import com.example.domain.CateringOrder
import com.example.domain.CateringPayment
import com.example.domain.CateringPaymentStatus
import com.example.domain.CateringPaymentSummary
import com.example.domain.ReceivableStatus
import java.math.BigDecimal

/**
 * Normalizes Indonesian phone numbers (e.g. `0812-3456-789` or `+62 812...`) into `62812...`
 * for `https://wa.me/<number>` deep links. Returns `null` when digits are insufficient.
 */
fun normalizeWhatsAppPhone(raw: String): String? {
    val digits = raw.filter { it.isDigit() }
    if (digits.length < 8) return null
    val normalized = when {
        digits.startsWith("62") -> "62" + digits.removePrefix("62").trimStart('0')
        digits.startsWith("0") -> "62" + digits.drop(1).trimStart('0')
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
    return normalized.takeIf { it.length >= 9 }
}

fun buildWhatsAppDirectUri(rawPhone: String, message: String): Uri? {
    val normalized = normalizeWhatsAppPhone(rawPhone) ?: return null
    return Uri.parse("https://wa.me/$normalized?text=${Uri.encode(message)}")
}

fun buildCateringNotaText(
    settings: BusinessSettings?,
    order: CateringOrder,
    paySummary: CateringPaymentSummary,
    payments: List<CateringPayment>,
): String {
    val brandName = settings?.businessName?.ifBlank { "Warung Tiga Siti" } ?: "Warung Tiga Siti"
    val paidPayments = payments.filter { it.paymentStatus == CateringPaymentStatus.PAID }
    val displayCustomer = order.contactPerson.ifBlank { order.customerNameSnapshot }

    return buildString {
        appendLine("*NOTA PESANAN CATERING*")
        appendLine("*$brandName*")
        appendLine("----------------------------")
        appendLine("No. Order: ${order.orderNumber}")
        appendLine("Status Order: ${order.orderStatus.label}")
        appendLine("Status Bayar: ${paySummary.status.label}")
        appendLine()
        appendLine("Pemesan: $displayCustomer")
        if (order.contactPhone.isNotBlank()) {
            appendLine("No. WA: ${order.contactPhone}")
        }
        appendLine("Acara: ${order.eventName}")
        appendLine("Jadwal: ${Formatters.formatDisplayDate(order.eventDate)} • ${order.eventTime}")
        if (order.eventAddress.isNotBlank()) {
            appendLine("Alamat: ${order.eventAddress}")
        }
        appendLine()
        appendLine("*Rincian Pesanan:*")
        order.items.forEach { item ->
            appendLine("• ${item.itemNameSnapshot} (${item.quantityPortions} × ${Formatters.formatRupiah(item.unitPrice)}) = ${Formatters.formatRupiah(item.subtotal)}")
        }
        appendLine("----------------------------")
        appendLine("Subtotal (${order.totalPortions} porsi): ${Formatters.formatRupiah(order.subtotal)}")
        if (order.discountAmount > BigDecimal.ZERO) {
            appendLine("Diskon: -${Formatters.formatRupiah(order.discountAmount)}")
        }
        if (order.deliveryFee > BigDecimal.ZERO) {
            appendLine("Ongkir: ${Formatters.formatRupiah(order.deliveryFee)}")
        }
        if (order.additionalFee > BigDecimal.ZERO) {
            appendLine("Biaya Tambahan: ${Formatters.formatRupiah(order.additionalFee)}")
        }
        appendLine("*Grand Total: ${Formatters.formatRupiah(order.grandTotal)}*")
        appendLine()
        appendLine("Sudah Dibayar: ${Formatters.formatRupiah(paySummary.netPaid)}")
        if (paidPayments.isNotEmpty()) {
            val methodDetails = paidPayments.joinToString(", ") { p ->
                "${p.paymentMethod.label} ${Formatters.formatRupiah(p.amount)}"
            }
            appendLine("Metode Bayar: $methodDetails")
        }
        if (paySummary.remaining > BigDecimal.ZERO) {
            appendLine("*Sisa Tagihan: ${Formatters.formatRupiah(paySummary.remaining)}*")
            if (order.downPaymentRequired > BigDecimal.ZERO && paySummary.netPaid.compareTo(BigDecimal.ZERO) == 0) {
                appendLine("Target DP: ${Formatters.formatRupiah(order.downPaymentRequired)}")
            }
        } else if (paySummary.status == ReceivableStatus.PAID) {
            appendLine("Status Pembayaran: *LUNAS*")
        }
        if (order.notes.isNotBlank()) {
            appendLine()
            appendLine("Catatan: ${order.notes}")
        }
        appendLine()
        append("Terima kasih telah memesan di $brandName!")
    }
}

fun shareNotaText(
    context: Context,
    message: String,
    chooserTitle: String = "Bagikan Nota Catering",
) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}

/**
 * Opens direct WhatsApp chat (`https://wa.me/<phone>?text=...`) for [rawPhone].
 * Falls back cleanly to Android's share chooser if the phone is invalid or no activity handles the link.
 */
fun openWhatsAppChatOrFallback(
    context: Context,
    rawPhone: String,
    message: String,
    onFallbackUsed: (() -> Unit)? = null,
): Boolean {
    val uri = buildWhatsAppDirectUri(rawPhone, message)
    if (uri != null) {
        val viewIntent = Intent(Intent.ACTION_VIEW, uri)
        val launched = runCatching { context.startActivity(viewIntent) }.isSuccess
        if (launched) return true
    }
    shareNotaText(context, message, "Kirim Nota Catering ke WhatsApp")
    onFallbackUsed?.invoke()
    return false
}
