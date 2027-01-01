package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.domain.BusinessSettings
import com.example.domain.CateringOrder
import com.example.domain.CateringPayment
import com.example.domain.CateringQuotation
import java.io.File
import java.io.FileOutputStream

object CateringPdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun generateQuotationPdf(
        context: Context,
        settings: BusinessSettings?,
        order: CateringOrder,
        quotation: CateringQuotation,
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1C1917")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#1C1917")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#44403C")
            textSize = 10.5f
            isAntiAlias = true
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#0A7B64")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D6D3D1")
            strokeWidth = 1f
        }

        var y = 48f
        c.drawText(settings?.businessName?.ifBlank { "Warung Tiga Siti" } ?: "Warung Tiga Siti", MARGIN, y, titlePaint)
        y += 16f
        if (!settings?.businessAddress.isNullOrBlank()) {
            c.drawText(settings!!.businessAddress, MARGIN, y, bodyPaint)
            y += 14f
        }
        c.drawText("PENAWARAN HARGA CATERING", MARGIN, y + 6f, accentPaint)
        y += 22f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 20f

        c.drawText("No. Penawaran: ${quotation.quotationNumber} (Revisi ${quotation.revisionNumber})", MARGIN, y, boldPaint)
        c.drawText("Tanggal: ${Formatters.formatDisplayDate(quotation.quotationDate)}", 360f, y, bodyPaint)
        y += 16f
        c.drawText("No. Pesanan: ${order.orderNumber}", MARGIN, y, bodyPaint)
        c.drawText("Berlaku s/d: ${Formatters.formatDisplayDate(quotation.validUntil)}", 360f, y, bodyPaint)
        y += 20f

        c.drawText("Kepada: ${order.customerNameSnapshot.ifBlank { order.contactPerson }}", MARGIN, y, boldPaint)
        y += 15f
        c.drawText("Acara: ${order.eventName} • ${Formatters.formatDisplayDate(order.eventDate)} ${order.eventTime}", MARGIN, y, bodyPaint)
        y += 15f
        c.drawText("Lokasi: ${order.eventAddress}", MARGIN, y, bodyPaint)
        y += 15f
        c.drawText("Kontak: ${order.contactPerson} (${order.contactPhone})", MARGIN, y, bodyPaint)
        y += 22f

        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f
        c.drawText("Item Paket / Menu", MARGIN, y, boldPaint)
        c.drawText("Qty", 310f, y, boldPaint)
        c.drawText("Harga", 370f, y, boldPaint)
        c.drawText("Subtotal", 470f, y, boldPaint)
        y += 8f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 16f

        for (item in quotation.items) {
            if (y > PAGE_HEIGHT - 180f) break
            c.drawText(item.itemNameSnapshot.take(42), MARGIN, y, bodyPaint)
            c.drawText("${item.quantityPortions} porsi", 300f, y, bodyPaint)
            c.drawText(Formatters.formatRupiah(item.unitPrice), 365f, y, bodyPaint)
            c.drawText(Formatters.formatRupiah(item.subtotal), 465f, y, bodyPaint)
            y += 18f
        }

        y += 8f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 18f
        c.drawText("Subtotal", 340f, y, bodyPaint)
        c.drawText(Formatters.formatRupiah(quotation.subtotal), 465f, y, bodyPaint)
        y += 16f
        if (quotation.discount.signum() > 0) {
            c.drawText("Diskon", 340f, y, bodyPaint)
            c.drawText("-${Formatters.formatRupiah(quotation.discount)}", 465f, y, bodyPaint)
            y += 16f
        }
        if (quotation.deliveryFee.signum() > 0) {
            c.drawText("Ongkos Kirim", 340f, y, bodyPaint)
            c.drawText(Formatters.formatRupiah(quotation.deliveryFee), 465f, y, bodyPaint)
            y += 16f
        }
        if (quotation.additionalFee.signum() > 0) {
            c.drawText("Biaya Tambahan", 340f, y, bodyPaint)
            c.drawText(Formatters.formatRupiah(quotation.additionalFee), 465f, y, bodyPaint)
            y += 16f
        }
        y += 4f
        c.drawText("GRAND TOTAL", 340f, y, accentPaint)
        c.drawText(Formatters.formatRupiah(quotation.total), 465f, y, accentPaint)
        y += 28f

        c.drawText("Syarat & Ketentuan:", MARGIN, y, boldPaint)
        y += 16f
        val words = quotation.termsConditions.ifBlank {
            "DP minimal 30% saat konfirmasi pesanan. Pelunasan paling lambat H-1 sebelum acara."
        }.chunked(82)
        for (line in words.take(6)) {
            c.drawText(line, MARGIN, y, bodyPaint)
            y += 14f
        }

        y = PAGE_HEIGHT - 64f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        c.drawText("Dicetak dari Warung Tiga Siti • Dokumen sah tanpa tanda tangan basah.", MARGIN, y + 18f, bodyPaint)

        doc.finishPage(page)
        return writePdfToCache(context, doc, "penawaran_${quotation.quotationNumber}.pdf")
    }

    fun generatePaymentReceiptPdf(
        context: Context,
        settings: BusinessSettings?,
        order: CateringOrder,
        payment: CateringPayment,
        totalPaid: String,
        remaining: String,
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, 480, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1C1917")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#1C1917")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#44403C")
            textSize = 11f
            isAntiAlias = true
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#0A7B64")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D6D3D1")
            strokeWidth = 1f
        }

        var y = 48f
        c.drawText(settings?.businessName?.ifBlank { "Warung Tiga Siti" } ?: "Warung Tiga Siti", MARGIN, y, titlePaint)
        y += 18f
        c.drawText("KWITANSI PEMBAYARAN CATERING", MARGIN, y, accentPaint)
        y += 18f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 24f

        c.drawText("No. Kwitansi: ${payment.paymentNumber}", MARGIN, y, boldPaint)
        c.drawText("Tanggal: ${Formatters.formatDisplayDate(payment.paymentDate.take(10))}", 360f, y, bodyPaint)
        y += 20f
        c.drawText("No. Pesanan: ${order.orderNumber}", MARGIN, y, bodyPaint)
        y += 18f
        c.drawText("Pelanggan: ${order.customerNameSnapshot.ifBlank { order.contactPerson }}", MARGIN, y, bodyPaint)
        y += 18f
        c.drawText("Acara: ${order.eventName} (${Formatters.formatDisplayDate(order.eventDate)})", MARGIN, y, bodyPaint)
        y += 24f

        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 22f
        c.drawText("Nominal Diterima", MARGIN, y, boldPaint)
        c.drawText(Formatters.formatRupiah(payment.amount), 380f, y, accentPaint)
        y += 20f
        c.drawText("Metode Bayar: ${payment.paymentMethod.label}", MARGIN, y, bodyPaint)
        if (payment.referenceNumber.isNotBlank()) {
            c.drawText("Ref: ${payment.referenceNumber}", 300f, y, bodyPaint)
        }
        y += 18f
        c.drawText("Status: ${payment.paymentStatus.label}", MARGIN, y, bodyPaint)
        y += 22f

        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 20f
        c.drawText("Total Nilai Pesanan: ${Formatters.formatRupiah(order.grandTotal)}", MARGIN, y, bodyPaint)
        y += 18f
        c.drawText("Total Sudah Dibayar: $totalPaid", MARGIN, y, boldPaint)
        y += 18f
        c.drawText("Sisa Tagihan: $remaining", MARGIN, y, boldPaint)
        if (payment.notes.isNotBlank()) {
            y += 22f
            c.drawText("Catatan: ${payment.notes}", MARGIN, y, bodyPaint)
        }

        y += 40f
        c.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        c.drawText("Terima kasih atas kepercayaan Anda pada ${settings?.businessName?.ifBlank { "Warung Tiga Siti" } ?: "Warung Tiga Siti"}.", MARGIN, y + 20f, bodyPaint)

        doc.finishPage(page)
        return writePdfToCache(context, doc, "kwitansi_${payment.paymentNumber}.pdf")
    }

    private fun writePdfToCache(context: Context, doc: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "catering_pdfs").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, safeName)
        try {
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }

    fun sharePdf(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
