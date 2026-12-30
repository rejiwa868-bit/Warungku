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
        return clean
    }

    fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}
