package com.example

import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.domain.CartItem
import com.example.domain.CashClosing
import com.example.domain.ExpenseRecord
import com.example.domain.FinancialReport
import com.example.domain.Ingredient
import com.example.domain.MenuItem
import com.example.domain.MenuRecipeItem
import com.example.domain.PaymentMethod
import com.example.domain.PaymentSplit
import com.example.domain.PurchaseItemDraft
import com.example.domain.StockMovementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FinancialEngineTest {

    private fun sampleMenu(id: String = "m1", price: Long = 20_000L): MenuItem =
        MenuItem(
            id = id,
            categoryId = "cat1",
            name = "Nasi Ayam Goreng",
            price = BigDecimal(price),
            costEstimate = BigDecimal(10_000L),
            imageUrl = null,
            isActive = true,
        )

    @Test
    fun `cash sale total and validation passes for exact amount`() {
        val items = listOf(CartItem(menu = sampleMenu(price = 20_000L), qty = 1))
        val totals = FinancialEngine.calculateCartTotals(items, BigDecimal.ZERO)
        assertEquals(BigDecimal(20_000), totals.netTotal)

        val validation = FinancialEngine.validateSplitPayments(
            totals.netTotal,
            listOf(PaymentSplit(PaymentMethod.CASH, BigDecimal(20_000))),
        )
        assertTrue(validation is ValidationResult.Valid)
    }

    @Test
    fun `split payment cash plus qris equals total`() {
        val items = listOf(CartItem(menu = sampleMenu(price = 25_000L), qty = 2))
        val totals = FinancialEngine.calculateCartTotals(items, BigDecimal.ZERO)
        assertEquals(BigDecimal(50_000), totals.netTotal)

        val valid = FinancialEngine.validateSplitPayments(
            totals.netTotal,
            listOf(
                PaymentSplit(PaymentMethod.CASH, BigDecimal(20_000)),
                PaymentSplit(PaymentMethod.QRIS, BigDecimal(30_000)),
            ),
        )
        assertTrue(valid is ValidationResult.Valid)

        val invalid = FinancialEngine.validateSplitPayments(
            totals.netTotal,
            listOf(PaymentSplit(PaymentMethod.CASH, BigDecimal(40_000))),
        )
        assertTrue(invalid is ValidationResult.Invalid)
    }

    @Test
    fun `discounts are not double counted and cannot make total negative`() {
        val items = listOf(CartItem(menu = sampleMenu(price = 15_000L), qty = 2, itemDiscount = BigDecimal(2_000)))
        val totals = FinancialEngine.calculateCartTotals(items, orderDiscount = BigDecimal(3_000))
        assertEquals(BigDecimal(30_000), totals.grossSales)
        assertEquals(BigDecimal(5_000), totals.totalDiscount)
        assertEquals(BigDecimal(25_000), totals.netTotal)
    }

    @Test
    fun `stock negative adjustment is rejected`() {
        val result = FinancialEngine.validateStockAdjustment(
            currentStock = BigDecimal("1.0"),
            movementType = StockMovementType.ADJUSTMENT_OUT,
            quantity = BigDecimal("2.0"),
            note = "Koreksi opname",
        )
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `waste movement without note is rejected and valid waste passes`() {
        val missingNote = FinancialEngine.validateStockAdjustment(
            currentStock = BigDecimal("10.0"),
            movementType = StockMovementType.WASTE,
            quantity = BigDecimal("0.5"),
            note = " ",
        )
        assertTrue(missingNote is ValidationResult.Invalid)

        val validWaste = FinancialEngine.validateStockAdjustment(
            currentStock = BigDecimal("10.0"),
            movementType = StockMovementType.WASTE,
            quantity = BigDecimal("0.5"),
            note = "Basi / rusak",
        )
        assertTrue(validWaste is ValidationResult.Valid)
    }

    @Test
    fun `weighted average cost updates accurately after purchase`() {
        val newAvg = FinancialEngine.calculateWeightedAverageCost(
            currentStock = BigDecimal("10"),
            currentAverageCost = BigDecimal("14000.00"),
            addedBaseQty = BigDecimal("5"),
            addedSubtotal = BigDecimal("85000.00"),
        )
        // (140,000 + 85,000) / 15 = 15,000.00
        assertEquals(BigDecimal("15000.00"), newAvg)
    }

    @Test
    fun `recipe BOM calculates automatic HPP per portion`() {
        val recipe = listOf(
            MenuRecipeItem("r1", "m1", "i1", "Beras", "kg", BigDecimal("15000"), BigDecimal("0.15")),
            MenuRecipeItem("r2", "m1", "i2", "Ayam", "potong", BigDecimal("7200"), BigDecimal("1.0")),
        )
        val hpp = FinancialEngine.calculateRecipeCostPerPortion(recipe)
        assertEquals(BigDecimal("9450.00"), hpp)
    }

    @Test
    fun `cash closing difference requires note when non-zero`() {
        val (diff, invalid) = FinancialEngine.calculateCashClosingDifference(
            expectedCash = BigDecimal(500_000),
            actualCash = BigDecimal(480_000),
            note = "",
        )
        assertEquals(BigDecimal(-20_000), diff)
        assertTrue(invalid is ValidationResult.Invalid)

        val (diff2, valid) = FinancialEngine.calculateCashClosingDifference(
            expectedCash = BigDecimal(500_000),
            actualCash = BigDecimal(480_000),
            note = "Selisih kembalian",
        )
        assertEquals(BigDecimal(-20_000), diff2)
        assertTrue(valid is ValidationResult.Valid)
    }

    @Test
    fun `rupiah formatter and CSV export format cleanly`() {
        assertEquals("Rp20.000", Formatters.formatRupiah(BigDecimal(20_000)))
        assertEquals("-Rp20.000", Formatters.formatRupiah(BigDecimal(-20_000)))

        val csv = FinancialEngine.buildFinanceSummaryCsv(
            report = FinancialReport(
                startDate = "2026-12-01",
                endDate = "2026-12-30",
                grossSales = BigDecimal(500_000),
                discounts = BigDecimal.ZERO,
                netSales = BigDecimal(500_000),
                txCount = 20,
                voidCount = 0,
                cogsTotal = BigDecimal(250_000),
                cogsIsEstimated = true,
                cogsSourceLabel = "Estimasi HPP Menu",
                grossProfit = BigDecimal(250_000),
                operatingExpenses = BigDecimal(50_000),
                operatingProfit = BigDecimal(200_000),
                cashIn = BigDecimal(500_000),
                cashOut = BigDecimal(50_000),
                netCashFlow = BigDecimal(450_000),
                ownerEquityIn = BigDecimal(1_000_000),
                ownerDrawOut = BigDecimal(200_000),
                topMenus = emptyList(),
            ),
            expenses = listOf(
                ExpenseRecord("e1", "c1", BigDecimal(50_000), "cash", "paid", "acc1", "2026-12-30", "Gas LPG", null, "2026-12-30T10:00:00Z")
            ),
            closings = listOf(
                CashClosing("cl1", "2026-12-30", BigDecimal(500_000), BigDecimal(500_000), BigDecimal(480_000), BigDecimal(-20_000), "Selisih", "2026-12-30T21:00:00Z")
            ),
        )
        assertTrue(csv.contains("ESTIMASI"))
        assertTrue(csv.contains("Tambah Modal Owner"))
        assertTrue(csv.contains("Prive Owner"))
    }
}
