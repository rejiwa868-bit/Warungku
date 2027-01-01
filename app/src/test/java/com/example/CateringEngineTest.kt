package com.example

import com.example.core.CateringEngine
import com.example.core.ValidationResult
import com.example.domain.AccountingType
import com.example.domain.BusinessUnit
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringPackage
import com.example.domain.CateringPackageItem
import com.example.domain.CateringPayment
import com.example.domain.CateringPaymentStatus
import com.example.domain.ExpenseCategory
import com.example.domain.ExpenseRecord
import com.example.domain.ExpenseScope
import com.example.domain.Ingredient
import com.example.domain.PaymentMethod
import com.example.domain.ProductionBatch
import com.example.domain.ProductionMaterial
import com.example.domain.ProductionStatus
import com.example.domain.ReceivableStatus
import com.example.domain.Recipe
import com.example.domain.RecipeItemDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CateringEngineTest {

    @Test
    fun `test 1 - order 100 porsi nasi box calculated accurately`() {
        val items = listOf(
            CateringOrderItem(
                id = "i1",
                cateringOrderId = "o1",
                packageId = "pkg-1",
                itemNameSnapshot = "Nasi Box Reguler",
                quantityPortions = 100,
                unitPrice = BigDecimal("25000"),
            )
        )
        val totals = CateringEngine.calculateOrderTotals(
            items = items,
            discountAmount = BigDecimal("100000"),
            deliveryFee = BigDecimal("50000"),
            additionalFee = BigDecimal("0"),
        )
        assertEquals(100, totals.totalPortions)
        assertEquals(0, BigDecimal("2500000.00").compareTo(totals.subtotal))
        assertEquals(0, BigDecimal("2450000.00").compareTo(totals.grandTotal))
    }

    @Test
    fun `test 2 - DP 2jt plus pelunasan 3jt and overpay guard`() {
        val grandTotal = BigDecimal("5000000")
        val dp = CateringPayment(
            id = "p1", cateringOrderId = "o1", paymentNumber = "PAY-1",
            paymentDate = "2027-01-01", amount = BigDecimal("2000000"),
            paymentMethod = PaymentMethod.TRANSFER, paymentStatus = CateringPaymentStatus.PAID,
        )
        val afterDp = CateringEngine.calculatePaymentSummary(grandTotal, listOf(dp), "2027-01-10", "2027-01-01")
        assertEquals(0, BigDecimal("2000000.00").compareTo(afterDp.netPaid))
        assertEquals(0, BigDecimal("3000000.00").compareTo(afterDp.remaining))
        assertEquals(ReceivableStatus.PARTIAL, afterDp.status)

        val overpay = CateringEngine.validateCateringPayment(afterDp.remaining, BigDecimal("3500000"))
        assertTrue(overpay is ValidationResult.Invalid)

        val finalPay = CateringPayment(
            id = "p2", cateringOrderId = "o1", paymentNumber = "PAY-2",
            paymentDate = "2027-01-02", amount = BigDecimal("3000000"),
            paymentMethod = PaymentMethod.TRANSFER, paymentStatus = CateringPaymentStatus.PAID,
        )
        val afterFull = CateringEngine.calculatePaymentSummary(grandTotal, listOf(dp, finalPay), "2027-01-10", "2027-01-02")
        assertEquals(0, BigDecimal("5000000.00").compareTo(afterFull.netPaid))
        assertEquals(0, BigDecimal("0.00").compareTo(afterFull.remaining))
        assertEquals(ReceivableStatus.PAID, afterFull.status)
    }

    @Test
    fun `test 3 and 4 - BOM 100g x 100 = 10kg and 3-layer stock allocation`() {
        val rice = Ingredient("ing-beras", "icat-1", "Beras", "kg", BigDecimal("15.0000"), BigDecimal("5.0000"), BigDecimal("15000.00"), true)
        val pkg = CateringPackage(
            id = "pkg-1", packageCode = "PKT-1", packageName = "Nasi Box",
            sellingPricePerPortion = BigDecimal("25000"), minimumOrder = 10,
            items = listOf(CateringPackageItem("pi1", "pkg-1", "m-nasi", "Nasi", BigDecimal.ONE)),
        )
        val recipe = Recipe(
            id = "r1", menuId = "m-nasi", recipeName = "Nasi Putih",
            outputQuantity = BigDecimal.ONE, outputUnit = "porsi", version = 1, isActive = true,
            items = listOf(RecipeItemDetail("ri1", "r1", "ing-beras", "Beras", "kg", BigDecimal("0.1000"), BigDecimal.ZERO)),
        )
        val orderA = CateringOrder(
            id = "oA", orderNumber = "CAT-1", customerId = "c1", orderDate = "2027-01-01",
            eventDate = "2027-01-10", eventName = "Acara A", eventAddress = "Addr",
            contactPerson = "Budi", contactPhone = "0812", totalPortions = 100,
            subtotal = BigDecimal("2500000"), grandTotal = BigDecimal("2500000"),
            orderStatus = CateringOrderStatus.CONFIRMED,
            items = listOf(CateringOrderItem("i1", "oA", packageId = "pkg-1", itemNameSnapshot = "Nasi Box", quantityPortions = 100, unitPrice = BigDecimal("25000"))),
        )
        val orderB = orderA.copy(id = "oB", orderNumber = "CAT-2", eventName = "Acara B")
        val batchA = ProductionBatch(
            id = "bA", batchNumber = "PRD-1", cateringOrderId = "oA", productionDate = "2027-01-10",
            plannedPortions = 100, productionStatus = ProductionStatus.PREPARING,
            materials = listOf(
                ProductionMaterial(
                    id = "pm1", productionBatchId = "bA", ingredientId = "ing-beras",
                    plannedQuantity = BigDecimal("10.0000"), allocatedQuantity = BigDecimal("10.0000"),
                    issuedQuantity = BigDecimal.ZERO,
                )
            ),
        )

        val reqA = CateringEngine.calculateMaterialRequirements(orderA, listOf(pkg), emptyList(), listOf(recipe), listOf(rice), listOf(batchA), listOf(orderA, orderB))
        assertEquals(1, reqA.size)
        assertEquals(0, BigDecimal("10.0000").compareTo(reqA.first().totalRequired))
        assertEquals(0, BigDecimal("15.0000").compareTo(reqA.first().availableStock))
        assertEquals(0, BigDecimal("0.0000").compareTo(reqA.first().shortage))

        // For order B, 10 kg is allocated to order A -> only 5 kg available -> 5 kg shortage
        val reqB = CateringEngine.calculateMaterialRequirements(orderB, listOf(pkg), emptyList(), listOf(recipe), listOf(rice), listOf(batchA), listOf(orderA, orderB))
        assertEquals(0, BigDecimal("10.0000").compareTo(reqB.first().allocatedOtherOrders))
        assertEquals(0, BigDecimal("5.0000").compareTo(reqB.first().availableStock))
        assertEquals(0, BigDecimal("5.0000").compareTo(reqB.first().shortage))
    }

    @Test
    fun `test 5 - profit calculation 5jt revenue minus 2_8jt costs equals 2_2jt`() {
        val order = CateringOrder(
            id = "o1", orderNumber = "CAT-10", customerId = "c1", orderDate = "2027-01-01",
            eventDate = "2027-01-05", eventName = "Rapat", eventAddress = "Kantor",
            contactPerson = "Ani", contactPhone = "0813", totalPortions = 200,
            subtotal = BigDecimal("5000000"), grandTotal = BigDecimal("5000000"),
            orderStatus = CateringOrderStatus.COMPLETED,
        )
        val batch = ProductionBatch(
            id = "b1", batchNumber = "PRD-10", cateringOrderId = "o1", productionDate = "2027-01-05",
            plannedPortions = 200, actualPortions = 200, productionStatus = ProductionStatus.COMPLETED,
            materials = listOf(
                ProductionMaterial(
                    id = "pm1", productionBatchId = "b1", ingredientId = "ing-beras",
                    actualQuantity = BigDecimal("20.0000"), unitCostSnapshot = BigDecimal("110000.00"),
                ) // 2.200.000
            ),
        )
        val expenses = listOf(
            ExpenseRecord(
                id = "e1", categoryId = "expcat-kemasan", amount = BigDecimal("600000"),
                paymentMethod = "cash", paymentStatus = "paid", cashAccountId = "acc-cash",
                expenseDate = "2027-01-05", note = "Box & ongkir", receiptUrl = null, createdAt = "",
                businessUnit = BusinessUnit.CATERING, cateringOrderId = "o1", expenseScope = ExpenseScope.DIRECT,
            )
        )
        val profit = CateringEngine.calculateOrderProfit(order, emptyList(), listOf(batch), expenses)
        assertEquals(0, BigDecimal("2200000.00").compareTo(profit.actualMaterialCost))
        assertEquals(0, BigDecimal("600000.00").compareTo(profit.directExpenses))
        assertEquals(0, BigDecimal("2800000.00").compareTo(profit.totalCost))
        assertEquals(0, BigDecimal("2200000.00").compareTo(profit.contributionMargin))
        assertEquals("Aktual", profit.costBasisLabel)
    }

    @Test
    fun `test 6 - combined report avoids double counting DP and shared expenses`() {
        val order = CateringOrder(
            id = "o1", orderNumber = "CAT-9", customerId = "c1", orderDate = "2027-01-01",
            eventDate = "2027-01-10", eventName = "Acara Pending", eventAddress = "Addr",
            contactPerson = "Cici", contactPhone = "0811", totalPortions = 100,
            subtotal = BigDecimal("5000000"), grandTotal = BigDecimal("5000000"),
            orderStatus = CateringOrderStatus.CONFIRMED, // not yet completed!
        )
        val dp = CateringPayment(
            id = "p1", cateringOrderId = "o1", paymentNumber = "PAY-1",
            paymentDate = "2027-01-01", amount = BigDecimal("2000000"),
            paymentMethod = PaymentMethod.TRANSFER, paymentStatus = CateringPaymentStatus.PAID,
        )
        val expCats = listOf(ExpenseCategory("ec-1", "Listrik", AccountingType.OPERATING_EXPENSE, true))
        val sharedExp = ExpenseRecord(
            id = "e1", categoryId = "ec-1", amount = BigDecimal("300000"),
            paymentMethod = "cash", paymentStatus = "paid", cashAccountId = "acc-cash",
            expenseDate = "2027-01-01", note = "Listrik bersama", receiptUrl = null, createdAt = "",
            businessUnit = BusinessUnit.SHARED, expenseScope = ExpenseScope.SHARED,
        )
        val rep = CateringEngine.calculateCombinedBusinessReport(
            startDate = "2027-01-01", endDate = "2027-01-31",
            sales = emptyList(), cateringOrders = listOf(order), cateringPayments = listOf(dp),
            productionBatches = emptyList(), expenses = listOf(sharedExp), expenseCategories = expCats, purchases = emptyList(),
        )
        // Recognized revenue must be 0 until COMPLETED; DP is tracked separately
        assertEquals(0, BigDecimal("0.00").compareTo(rep.cateringRecognizedRevenue))
        assertEquals(0, BigDecimal("2000000.00").compareTo(rep.cateringDpReceived))
        assertEquals(0, BigDecimal("3000000.00").compareTo(rep.cateringTotalReceivable))
        assertEquals(0, BigDecimal("300000.00").compareTo(rep.sharedExpenses))
    }
}
