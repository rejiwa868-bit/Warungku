package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object Formatters {
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")
    val jakartaTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

    fun formatRupiah(amount: BigDecimal): String {
        val rounded = amount.setScale(0, RoundingMode.HALF_UP)
        val nf = NumberFormat.getNumberInstance(indonesiaLocale)
        val absFormatted = nf.format(abs(rounded.toLong()))
        return if (rounded < BigDecimal.ZERO) "-Rp$absFormatted" else "Rp$absFormatted"
    }

    fun formatRupiah(amount: Double): String = formatRupiah(BigDecimal.valueOf(amount))

    fun formatRupiah(amount: Long): String = formatRupiah(BigDecimal.valueOf(amount))

    fun formatStock(quantity: BigDecimal, unit: String): String {
        val stripped = quantity.stripTrailingZeros()
        val text = if (stripped.scale() <= 0) stripped.toPlainString()
        else quantity.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        return "$text $unit"
    }

    fun todayJakartaDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = jakartaTimeZone
        return sdf.format(Date())
    }

    fun startOfMonthJakartaDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-01", Locale.US)
        sdf.timeZone = jakartaTimeZone
        return sdf.format(Date())
    }

    fun daysAgoJakartaDate(daysAgo: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = jakartaTimeZone
        val ms = System.currentTimeMillis() - (daysAgo.toLong() * 86_400_000L)
        return sdf.format(Date(ms))
    }

    fun formatDisplayDate(isoDate: String): String {
        if (isoDate.length < 10) return isoDate
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = jakartaTimeZone }
            val formatter = SimpleDateFormat("dd MMM yyyy", indonesiaLocale).apply { timeZone = jakartaTimeZone }
            val parsed = parser.parse(isoDate.take(10))
            if (parsed != null) formatter.format(parsed) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatDisplayTimestamp(isoTimestamp: String?): String {
        if (isoTimestamp.isNullOrBlank()) return "-"
        val clean = isoTimestamp.take(19).replace("T", " ")
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = jakartaTimeZone }
            val formatter = SimpleDateFormat("dd MMM yyyy, HH.mm", indonesiaLocale).apply { timeZone = jakartaTimeZone }
            val parsed = parser.parse(clean)
            if (parsed != null) formatter.format(parsed) else clean.take(16)
        } catch (_: Exception) {
            clean.take(16)
        }
    }

    fun formatShortTime(isoTimestamp: String?): String {
        if (isoTimestamp.isNullOrBlank()) return "-"
        val clean = isoTimestamp.take(19).replace("T", " ")
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = jakartaTimeZone }
            val formatter = SimpleDateFormat("HH.mm", indonesiaLocale).apply { timeZone = jakartaTimeZone }
            val parsed = parser.parse(clean)
            if (parsed != null) "${formatter.format(parsed)} WIB" else clean.substringAfter(" ").take(5)
        } catch (_: Exception) {
            clean.substringAfter(" ").take(5)
        }
    }

    fun formatTransactionType(rawType: String): String = when (rawType.lowercase(Locale.ROOT)) {
        "sale" -> "Penjualan Kasir"
        "sale_void_reversal" -> "Pengembalian Batal"
        "purchase" -> "Belanja Bahan"
        "purchase_payable_settlement" -> "Pelunasan Tempo"
        "expense", "operating_expense" -> "Biaya Operasional"
        "owner_equity" -> "Setoran Modal"
        "owner_draw" -> "Tarik Dana Pemilik"
        "transfer_out" -> "Transfer Keluar"
        "transfer_in" -> "Transfer Masuk"
        "qris_settlement_out" -> "Pencairan QRIS (Keluar)"
        "qris_settlement_in" -> "Pencairan QRIS (Masuk)"
        else -> rawType.replace('_', ' ').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString()
        }
    }

    fun formatPaymentMethodLabel(rawMethod: String): String = when (rawMethod.lowercase(Locale.ROOT)) {
        "cash" -> "Tunai"
        "qris" -> "QRIS"
        "transfer" -> "Transfer Bank"
        "payable" -> "Tempo"
        else -> rawMethod.replace('_', ' ').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString()
        }
    }

    fun formatAuditAction(rawAction: String): String = when (rawAction.uppercase(Locale.ROOT)) {
        "VOID_SALE" -> "Pembatalan Transaksi"
        "CLOSE_CASH_DAY" -> "Tutup Kas Harian"
        "UPDATE_SETTINGS" -> "Perbarui Profil Usaha"
        "ADJUST_STOCK" -> "Penyesuaian Stok"
        "POST_EXPENSE" -> "Pencatatan Biaya"
        "SETTLE_QRIS" -> "Pencairan QRIS"
        "TRANSFER_CASH" -> "Pindah Saldo Kas"
        else -> rawAction.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString()
        }
    }

    fun formatEntityType(rawEntity: String): String = when (rawEntity.lowercase(Locale.ROOT)) {
        "sale", "sales" -> "Transaksi"
        "cash_closing", "cash_closings" -> "Kas Harian"
        "business_settings", "settings" -> "Pengaturan"
        "ingredient", "ingredients", "stock_movements" -> "Stok Bahan"
        "expense", "expenses" -> "Keuangan"
        "purchase", "purchases" -> "Belanja"
        else -> rawEntity.replace('_', ' ').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString()
        }
    }

    fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}
