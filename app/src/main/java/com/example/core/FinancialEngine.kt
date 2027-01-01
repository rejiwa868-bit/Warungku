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
            return ValidationResult.Invalid("Total bayar tidak boleh minus.")
        }
        if (payments.isEmpty()) {
            return ValidationResult.Invalid("Pilih minimal satu cara bayar.")
        }
        if (payments.any { it.amount <= BigDecimal.ZERO }) {
            return ValidationResult.Invalid("Jumlah setiap cara bayar harus lebih dari Rp0.")
        }
        val totalPaid = payments.fold(BigDecimal.ZERO) { acc, p -> acc + p.amount }
        if (totalPaid.compareTo(saleTotal) != 0) {
            return ValidationResult.Invalid(
                "Total bayar (${Formatters.formatRupiah(totalPaid)}) harus pas dengan tagihan (${Formatters.formatRupiah(saleTotal)})."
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
            return ValidationResult.Invalid("Jumlah bahan harus lebih dari 0.")
        }
        if (note.isBlank()) {
            return ValidationResult.Invalid("Isi keterangan kenapa bahan ditambah atau dikurangi.")
        }
        val resulting = if (movementType.isIncoming) {
            currentStock + quantity
        } else {
            currentStock - quantity
        }
        if (resulting < BigDecimal.ZERO) {
            return ValidationResult.Invalid("Sisa bahan tidak boleh minus (sisa sekarang: $currentStock).")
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
            return BigDecimal.ZERO to ValidationResult.Invalid("Uang di laci tidak boleh minus.")
        }
        val diff = actualCash - expectedCash
        if (diff.compareTo(BigDecimal.ZERO) != 0 && note.isBlank()) {
            return diff to ValidationResult.Invalid("Isi alasan kenapa uang di laci beda dari catatan.")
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
            val status = if (ing.isLowStock) "HAMPIR HABIS" else "CUKUP"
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
        sb.appendLine("Untung Rugi,Tanggal,${Formatters.escapeCsv("${report.startDate} s/d ${report.endDate}")},")
        sb.appendLine("Untung Rugi,Semua Jualan,${report.grossSales.toPlainString()},")
        sb.appendLine("Untung Rugi,Potongan Harga,${report.discounts.toPlainString()},")
        sb.appendLine("Untung Rugi,Jualan Bersih,${report.netSales.toPlainString()},${report.txCount} nota")
        sb.appendLine("Untung Rugi,Modal Masak (${report.cogsSourceLabel}),${report.cogsTotal.toPlainString()},${if (report.cogsIsEstimated) "PERKIRAAN" else "HITUNGAN PASTI"}")
        sb.appendLine("Untung Rugi,Untung Awal,${report.grossProfit.toPlainString()},")
        sb.appendLine("Untung Rugi,Pengeluaran Warung,${report.operatingExpenses.toPlainString()},")
        sb.appendLine("Untung Rugi,Untung Bersih,${report.operatingProfit.toPlainString()},")
        sb.appendLine("Uang Masuk Keluar,Uang Masuk,${report.cashIn.toPlainString()},")
        sb.appendLine("Uang Masuk Keluar,Uang Keluar,${report.cashOut.toPlainString()},")
        sb.appendLine("Uang Masuk Keluar,Sisa Uang,${report.netCashFlow.toPlainString()},")
        sb.appendLine("Uang Masuk Keluar,Tambah Modal,${report.ownerEquityIn.toPlainString()},Bukan jualan")
        sb.appendLine("Uang Masuk Keluar,Ambil Uang,${report.ownerDrawOut.toPlainString()},Bukan belanja")
        for (exp in expenses) {
            sb.appendLine("Pengeluaran,${exp.expenseDate},${exp.amount.toPlainString()},${Formatters.escapeCsv("${exp.paymentMethod} (${exp.paymentStatus}) - ${exp.note}")}")
        }
        for (cl in closings) {
            sb.appendLine("Hitung Laci,${cl.businessDate},${cl.actualCash.toPlainString()},${Formatters.escapeCsv("Catatan:${cl.expectedCash.toPlainString()} Beda:${cl.difference.toPlainString()} ${cl.note}")}")
        }
        return sb.toString()
    }
}
