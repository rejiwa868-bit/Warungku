package com.example.core

import com.example.domain.CartItem
import com.example.domain.CashClosing
import com.example.domain.ExpenseRecord
import com.example.domain.FinancialReport
import com.example.domain.Ingredient
import com.example.domain.MenuRecipeItem
import com.example.domain.PaymentSplit
import com.example.domain.PurchaseItemDraft
import com.example.domain.SaleRecord
import com.example.domain.StockMovementType
import java.math.BigDecimal
import java.math.RoundingMode

data class CartTotals(
    val grossSales: BigDecimal,
    val itemDiscounts: BigDecimal,
    val orderDiscount: BigDecimal,
    val totalDiscount: BigDecimal,
    val netTotal: BigDecimal,
)

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val reason: String) : ValidationResult
}

object FinancialEngine {

    fun calculateCartTotals(
        items: List<CartItem>,
        orderDiscount: BigDecimal,
    ): CartTotals {
        val gross = items.fold(BigDecimal.ZERO) { acc, item -> acc + item.lineGross }
        val itemDisc = items.fold(BigDecimal.ZERO) { acc, item -> acc + item.itemDiscount.max(BigDecimal.ZERO) }
        val safeOrderDisc = orderDiscount.max(BigDecimal.ZERO)
        val totalDiscount = (itemDisc + safeOrderDisc).min(gross)
        val net = (gross - totalDiscount).max(BigDecimal.ZERO)
        return CartTotals(
            grossSales = gross,
            itemDiscounts = itemDisc,
            orderDiscount = safeOrderDisc,
            totalDiscount = totalDiscount,
            netTotal = net,
        )
    }

    fun validateSplitPayments(
        saleTotal: BigDecimal,
        payments: List<PaymentSplit>,
    ): ValidationResult {
        if (saleTotal < BigDecimal.ZERO) {
            return ValidationResult.Invalid("Total transaksi tidak valid.")
        }
        if (payments.isEmpty()) {
            return ValidationResult.Invalid("Pilih minimal satu metode pembayaran.")
        }
        if (payments.any { it.amount <= BigDecimal.ZERO }) {
            return ValidationResult.Invalid("Nominal setiap metode bayar harus lebih dari Rp0.")
        }
        val totalPaid = payments.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }
        if (totalPaid.compareTo(saleTotal) != 0) {
            return ValidationResult.Invalid(
                "Total bayar (${Formatters.formatRupiah(totalPaid)}) harus sama dengan tagihan (${Formatters.formatRupiah(saleTotal)})."
            )
        }
        return ValidationResult.Valid
    }

    fun validateStockAdjustment(
        currentStock: BigDecimal,
        movementType: StockMovementType,
        quantity: BigDecimal,
        note: String,
    ): ValidationResult {
        if (quantity <= BigDecimal.ZERO) {
            return ValidationResult.Invalid("Jumlah pergerakan stok harus lebih dari 0.")
        }
        if (note.isBlank()) {
            return ValidationResult.Invalid("Catatan alasan pergerakan stok wajib diisi.")
        }
        val resulting = if (movementType.isIncoming) {
            currentStock + quantity
        } else {
            currentStock - quantity
        }
        if (resulting < BigDecimal.ZERO) {
            return ValidationResult.Invalid("Stok akhir tidak boleh negatif (sisa saat ini: $currentStock).")
        }
        return ValidationResult.Valid
    }

    fun calculateWeightedAverageCost(
        currentStock: BigDecimal,
        currentAverageCost: BigDecimal,
        addedBaseQty: BigDecimal,
        addedSubtotal: BigDecimal,
    ): BigDecimal {
        val totalStock = currentStock + addedBaseQty
        if (totalStock <= BigDecimal.ZERO) return BigDecimal.ZERO
        val totalValue = currentStock.multiply(currentAverageCost) + addedSubtotal
        return totalValue.divide(totalStock, 2, RoundingMode.HALF_UP)
    }

    fun calculatePurchaseTotal(items: List<PurchaseItemDraft>): BigDecimal =
        items.fold(BigDecimal.ZERO) { acc, item -> acc + item.subtotal }

    fun calculateRecipeCostPerPortion(recipeItems: List<MenuRecipeItem>): BigDecimal =
        recipeItems.fold(BigDecimal.ZERO) { acc, item -> acc + item.lineCost }
            .setScale(2, RoundingMode.HALF_UP)

    fun calculateCashClosingDifference(
        expectedCash: BigDecimal,
        actualCash: BigDecimal,
        note: String,
    ): Pair<BigDecimal, ValidationResult> {
        if (actualCash < BigDecimal.ZERO) {
            return BigDecimal.ZERO to ValidationResult.Invalid("Kas aktual tidak boleh negatif.")
        }
        val diff = actualCash - expectedCash
        if (diff.compareTo(BigDecimal.ZERO) != 0 && note.isBlank()) {
            return diff to ValidationResult.Invalid("Alasan selisih kas wajib diisi.")
        }
        return diff to ValidationResult.Valid
    }

    fun buildSalesCsv(sales: List<SaleRecord>): String {
        val sb = StringBuilder()
        sb.appendLine("invoice_number,business_date,status,subtotal,discount,total,cogs_total,cogs_source,payment_methods,note")
        for (sale in sales) {
            val methods = sale.payments.joinToString(" + ") { "${it.paymentMethod.label}:${it.amount.toPlainString()}" }
            sb.appendLine(
                listOf(
                    sale.invoiceNumber,
                    sale.businessDate,
                    sale.status,
                    sale.subtotal.toPlainString(),
                    sale.discount.toPlainString(),
                    sale.total.toPlainString(),
                    sale.cogsTotal.toPlainString(),
                    sale.cogsSource,
                    methods,
                    sale.note,
                ).joinToString(",") { Formatters.escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun buildInventoryCsv(ingredients: List<Ingredient>): String {
        val sb = StringBuilder()
        sb.appendLine("name,base_unit,current_stock,minimum_stock,average_cost,inventory_value,status")
        for (ing in ingredients) {
            val value = ing.currentStock.multiply(ing.averageCost).setScale(2, RoundingMode.HALF_UP)
            val status = if (ing.isLowStock) "MENIPIS" else "AMAN"
            sb.appendLine(
                listOf(
                    ing.name,
                    ing.baseUnit,
                    ing.currentStock.toPlainString(),
                    ing.minimumStock.toPlainString(),
                    ing.averageCost.toPlainString(),
                    value.toPlainString(),
                    status,
                ).joinToString(",") { Formatters.escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun buildFinanceSummaryCsv(
        report: FinancialReport,
        expenses: List<ExpenseRecord>,
        closings: List<CashClosing>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("section,metric,value,note")
        sb.appendLine("Laba Rugi,Periode,${Formatters.escapeCsv("${report.startDate} s/d ${report.endDate}")},")
        sb.appendLine("Laba Rugi,Omzet Kotor,${report.grossSales.toPlainString()},")
        sb.appendLine("Laba Rugi,Total Diskon,${report.discounts.toPlainString()},")
        sb.appendLine("Laba Rugi,Omzet Bersih,${report.netSales.toPlainString()},${report.txCount} transaksi")
        sb.appendLine("Laba Rugi,HPP (${report.cogsSourceLabel}),${report.cogsTotal.toPlainString()},${if (report.cogsIsEstimated) "ESTIMASI" else "TERUKUR"}")
        sb.appendLine("Laba Rugi,Laba Kotor,${report.grossProfit.toPlainString()},")
        sb.appendLine("Laba Rugi,Biaya Operasional,${report.operatingExpenses.toPlainString()},")
        sb.appendLine("Laba Rugi,Estimasi Laba Operasional,${report.operatingProfit.toPlainString()},")
        sb.appendLine("Arus Kas,Kas Masuk,${report.cashIn.toPlainString()},")
        sb.appendLine("Arus Kas,Kas Keluar,${report.cashOut.toPlainString()},")
        sb.appendLine("Arus Kas,Arus Kas Bersih,${report.netCashFlow.toPlainString()},")
        sb.appendLine("Arus Kas,Tambah Modal Usaha,${report.ownerEquityIn.toPlainString()},Non-omzet")
        sb.appendLine("Arus Kas,Tarik Dana Usaha,${report.ownerDrawOut.toPlainString()},Non-biaya")
        for (exp in expenses) {
            sb.appendLine("Pengeluaran,${exp.expenseDate},${exp.amount.toPlainString()},${Formatters.escapeCsv("${exp.paymentMethod} (${exp.paymentStatus}) - ${exp.note}")}")
        }
        for (cl in closings) {
            sb.appendLine("Tutup Kas,${cl.businessDate},${cl.actualCash.toPlainString()},${Formatters.escapeCsv("Ekspektasi:${cl.expectedCash.toPlainString()} Selisih:${cl.difference.toPlainString()} ${cl.note}")}")
        }
        return sb.toString()
    }
}
