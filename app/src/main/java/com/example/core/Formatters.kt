package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object Formatters {
    private val indonesiaLocale = Locale.forLanguageTag("id-ID")
    val jakartaTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

    private val rupiahNumberFormat = object : ThreadLocal<NumberFormat>() {
        override fun initialValue(): NumberFormat = NumberFormat.getNumberInstance(indonesiaLocale)
    }
    private val isoDateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = jakartaTimeZone }
    }
    private val isoTimestampOutputFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = jakartaTimeZone }
    }
    private val isoTimestampParser = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = jakartaTimeZone }
    }
    private val displayDateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy", indonesiaLocale).apply { timeZone = jakartaTimeZone }
    }
    private val displayTimestampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy, HH.mm", indonesiaLocale).apply { timeZone = jakartaTimeZone }
    }
    private val shortTimeFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("HH.mm", indonesiaLocale).apply { timeZone = jakartaTimeZone }
    }

    private fun jakartaCalendar(): Calendar = Calendar.getInstance(jakartaTimeZone)

    fun formatRupiah(amount: BigDecimal): String {
        val rounded = amount.setScale(0, RoundingMode.HALF_UP)
        val nf = rupiahNumberFormat.get() ?: NumberFormat.getNumberInstance(indonesiaLocale)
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

    fun nowJakartaIso(): String =
        (isoTimestampOutputFormat.get() ?: SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = jakartaTimeZone
        }).format(Date())

    fun todayJakartaDate(): String =
        (isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = jakartaTimeZone
        }).format(jakartaCalendar().time)

    fun startOfMonthJakartaDate(): String {
        val cal = jakartaCalendar().apply { set(Calendar.DAY_OF_MONTH, 1) }
        return (isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = jakartaTimeZone
        }).format(cal.time)
    }

    fun startOfLastMonthJakartaDate(): String {
        val cal = jakartaCalendar().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        return (isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = jakartaTimeZone
        }).format(cal.time)
    }

    fun endOfLastMonthJakartaDate(): String {
        val cal = jakartaCalendar().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.DAY_OF_MONTH, -1)
        }
        return (isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = jakartaTimeZone
        }).format(cal.time)
    }

    fun daysAgoJakartaDate(daysAgo: Int): String {
        val cal = jakartaCalendar().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        return (isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = jakartaTimeZone
        }).format(cal.time)
    }

    /**
     * Mengembalikan tanggal pada bulan lalu dengan nomor hari aman (di-clamp ke jumlah hari bulan lalu).
     */
    fun lastMonthDayJakartaDate(dayOfMonth: Int): String {
        val cal = jakartaCalendar().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
        }
        return (isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = jakartaTimeZone
        }).format(cal.time)
    }

    /**
     * Mengembalikan tanggal hari ini dikurangi [daysAgo], jika masih di bulan berjalan;
     * bila melewati awal bulan, kembalikan null agar tidak bocor ke bulan lalu.
     */
    fun sameMonthDaysAgoJakartaDateOrNull(daysAgo: Int): String? {
        val todayCal = jakartaCalendar()
        val targetCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
        return if (targetCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH)
        ) {
            (isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = jakartaTimeZone
            }).format(targetCal.time)
        } else {
            null
        }
    }

    fun formatDisplayDate(isoDate: String): String {
        if (isoDate.length < 10) return isoDate
        return try {
            val parser = isoDateFormat.get() ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = jakartaTimeZone }
            val formatter = displayDateFormat.get() ?: SimpleDateFormat("dd MMM yyyy", indonesiaLocale).apply { timeZone = jakartaTimeZone }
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
            val parser = isoTimestampParser.get() ?: SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = jakartaTimeZone }
            val formatter = displayTimestampFormat.get() ?: SimpleDateFormat("dd MMM yyyy, HH.mm", indonesiaLocale).apply { timeZone = jakartaTimeZone }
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
            val parser = isoTimestampParser.get() ?: SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = jakartaTimeZone }
            val formatter = shortTimeFormat.get() ?: SimpleDateFormat("HH.mm", indonesiaLocale).apply { timeZone = jakartaTimeZone }
            val parsed = parser.parse(clean)
            if (parsed != null) "${formatter.format(parsed)} WIB" else clean.substringAfter(" ").take(5)
        } catch (_: Exception) {
            clean.substringAfter(" ").take(5)
        }
    }

    fun formatTransactionType(rawType: String): String = when (rawType.lowercase(Locale.ROOT)) {
        "sale" -> "Jualan Kasir"
        "sale_void_reversal" -> "Uang Kembali (Batal)"
        "purchase" -> "Belanja Bahan"
        "purchase_payable_settlement" -> "Bayar Bon"
        "expense", "operating_expense" -> "Pengeluaran Warung"
        "owner_equity" -> "Tambah Modal"
        "owner_draw" -> "Ambil Uang"
        "transfer_out" -> "Catatan Uang Keluar"
        "transfer_in" -> "Catatan Uang Masuk"
        "qris_settlement_out" -> "Catatan Qris Keluar"
        "qris_settlement_in" -> "Catatan Qris Masuk"
        else -> rawType.replace('_', ' ').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString()
        }
    }

    fun formatPaymentMethodLabel(rawMethod: String): String = when (rawMethod.lowercase(Locale.ROOT)) {
        "cash" -> "Uang Cash"
        "qris" -> "Qris"
        "transfer" -> "Transfer"
        "payable" -> "Bon"
        else -> rawMethod.replace('_', ' ').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString()
        }
    }

    fun formatAuditAction(rawAction: String): String = when (rawAction.uppercase(Locale.ROOT)) {
        "VOID_SALE" -> "Batalkan Jualan"
        "EDIT_SALE" -> "Ubah Pesanan"
        "CLOSE_CASH_DAY" -> "Hitung Laci Kas"
        "UPDATE_SETTINGS" -> "Ubah Info Warung"
        "ADJUST_STOCK" -> "Ubah Catatan Bahan"
        "POST_EXPENSE" -> "Catat Pengeluaran"
        "SETTLE_QRIS" -> "Catatan Qris"
        "TRANSFER_CASH" -> "Catatan Uang"
        "DELETE_MENU" -> "Hapus Menu"
        "SAVE_MENU" -> "Simpan Menu"
        else -> rawAction.lowercase(Locale.ROOT).replace('_', ' ').replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(indonesiaLocale) else it.toString()
        }
    }

    fun formatEntityType(rawEntity: String): String = when (rawEntity.lowercase(Locale.ROOT)) {
        "sale", "sales" -> "Jualan"
        "menu", "menus" -> "Menu"
        "cash_closing", "cash_closings" -> "Hitung Laci"
        "business_settings", "settings" -> "Info Warung"
        "ingredient", "ingredients", "stock_movements" -> "Catatan Bahan"
        "expense", "expenses" -> "Uang Keluar"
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
