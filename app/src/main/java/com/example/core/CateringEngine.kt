package com.example.core

import com.example.domain.BusinessUnit
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringPackage
import com.example.domain.CateringPayment
import com.example.domain.CateringPaymentStatus
import com.example.domain.CateringPaymentSummary
import com.example.domain.CombinedBusinessReport
import com.example.domain.ExpenseCategory
import com.example.domain.ExpenseRecord
import com.example.domain.ExpenseScope
import com.example.domain.Ingredient
import com.example.domain.MaterialRequirementRow
import com.example.domain.MenuItem
import com.example.domain.MenuRecipeItem
import com.example.domain.OrderProfitSummary
import com.example.domain.ProductionBatch
import com.example.domain.PurchaseRecord
import com.example.domain.ReceivableStatus
import com.example.domain.Recipe
import com.example.domain.SaleRecord
import com.example.domain.AccountingType
import java.math.BigDecimal
import java.math.RoundingMode

data class CateringOrderTotals(
    val totalPortions: Int,
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal,
    val deliveryFee: BigDecimal,
    val additionalFee: BigDecimal,
    val grandTotal: BigDecimal,
)

object CateringEngine {

    private val HUNDRED = BigDecimal("100")

    fun calculateOrderTotals(
        items: List<CateringOrderItem>,
        discountAmount: BigDecimal = BigDecimal.ZERO,
        deliveryFee: BigDecimal = BigDecimal.ZERO,
        additionalFee: BigDecimal = BigDecimal.ZERO,
    ): CateringOrderTotals {
        var portions = 0
        var subtotal = BigDecimal.ZERO
        for (item in items) {
            portions += item.quantityPortions.coerceAtLeast(0)
            val line = item.unitPrice.max(BigDecimal.ZERO)
                .multiply(BigDecimal(item.quantityPortions.coerceAtLeast(0)))
                .setScale(2, RoundingMode.HALF_UP)
            subtotal += line
        }
        val safeDiscount = discountAmount.max(BigDecimal.ZERO).min(subtotal)
        val safeDelivery = deliveryFee.max(BigDecimal.ZERO)
        val safeAdditional = additionalFee.max(BigDecimal.ZERO)
        val grandTotal = (subtotal - safeDiscount + safeDelivery + safeAdditional)
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)
        return CateringOrderTotals(
            totalPortions = portions,
            subtotal = subtotal.setScale(2, RoundingMode.HALF_UP),
            discountAmount = safeDiscount.setScale(2, RoundingMode.HALF_UP),
            deliveryFee = safeDelivery.setScale(2, RoundingMode.HALF_UP),
            additionalFee = safeAdditional.setScale(2, RoundingMode.HALF_UP),
            grandTotal = grandTotal,
        )
    }

    fun calculatePaymentSummary(
        grandTotal: BigDecimal,
        payments: List<CateringPayment>,
        eventDate: String,
        todayDate: String = Formatters.todayJakartaDate(),
        orderStatus: CateringOrderStatus = CateringOrderStatus.CONFIRMED,
    ): CateringPaymentSummary {
        var paid = BigDecimal.ZERO
        var refunded = BigDecimal.ZERO
        var pending = BigDecimal.ZERO
        for (p in payments) {
            when (p.paymentStatus) {
                CateringPaymentStatus.PAID -> paid += p.amount
                CateringPaymentStatus.REFUNDED -> refunded += p.amount
                CateringPaymentStatus.PENDING -> pending += p.amount
                CateringPaymentStatus.FAILED, CateringPaymentStatus.REVERSED -> Unit
            }
        }
        val netPaid = (paid - refunded).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val remaining = (grandTotal - netPaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val status = when {
            grandTotal > BigDecimal.ZERO && remaining.compareTo(BigDecimal.ZERO) == 0 -> ReceivableStatus.PAID
            orderStatus == CateringOrderStatus.CANCELLED && netPaid.compareTo(BigDecimal.ZERO) == 0 -> ReceivableStatus.UNPAID
            remaining > BigDecimal.ZERO && eventDate.isNotBlank() && eventDate < todayDate -> ReceivableStatus.OVERDUE
            netPaid > BigDecimal.ZERO -> ReceivableStatus.PARTIAL
            else -> ReceivableStatus.UNPAID
        }
        return CateringPaymentSummary(
            grandTotal = grandTotal.setScale(2, RoundingMode.HALF_UP),
            paidTotal = paid.setScale(2, RoundingMode.HALF_UP),
            refundedTotal = refunded.setScale(2, RoundingMode.HALF_UP),
            pendingTotal = pending.setScale(2, RoundingMode.HALF_UP),
            netPaid = netPaid,
            remaining = remaining,
            status = status,
        )
    }

    fun validateCateringPayment(
        remaining: BigDecimal,
        amount: BigDecimal,
    ): ValidationResult {
        if (amount <= BigDecimal.ZERO) {
            return ValidationResult.Invalid("Nominal pembayaran harus lebih dari Rp0.")
        }
        if (remaining <= BigDecimal.ZERO) {
            return ValidationResult.Invalid("Tagihan order ini sudah lunas.")
        }
        if (amount > remaining) {
            return ValidationResult.Invalid(
                "Pembayaran (${Formatters.formatRupiah(amount)}) melebihi sisa tagihan (${Formatters.formatRupiah(remaining)})."
            )
        }
        return ValidationResult.Valid
    }

    /**
     * Menghitung kebutuhan bahan baku dari order -> paket -> menu -> resep aktif (atau menu_recipes fallback).
     * Rumus: (jumlah_porsi / output_resep) * jumlah_bahan_dalam_resep * (1 + waste%).
     * Mendukung pemisahan stok 3 lapis: fisik, teralokasi, tersedia, kekurangan.
     */
    fun calculateMaterialRequirements(
        order: CateringOrder,
        packages: List<CateringPackage>,
        menuRecipes: List<MenuRecipeItem>,
        recipes: List<Recipe>,
        ingredients: List<Ingredient>,
        allBatches: List<ProductionBatch>,
        allOrders: List<CateringOrder>,
    ): List<MaterialRequirementRow> {
        val pkgById = packages.associateBy { it.id }
        val ingById = ingredients.associateBy { it.id }
        val activeRecipeByMenu = recipes.filter { it.isActive }
            .groupBy { it.menuId }
            .mapValues { (_, list) -> list.maxByOrNull { it.version }!! }
        val simpleRecipeByMenu = menuRecipes.groupBy { it.menuId }

        // Expand order items -> menuId to total portion count
        val menuPortions = LinkedHashMap<String, BigDecimal>()
        for (item in order.items) {
            val qty = BigDecimal(item.quantityPortions.coerceAtLeast(0))
            if (qty <= BigDecimal.ZERO) continue
            val pkg = item.packageId?.let { pkgById[it] }
            if (pkg != null && pkg.items.isNotEmpty()) {
                for (pItem in pkg.items) {
                    val mQty = qty.multiply(pItem.quantityPerPortion)
                    menuPortions[pItem.menuId] = (menuPortions[pItem.menuId] ?: BigDecimal.ZERO) + mQty
                }
            } else if (!item.menuId.isNullOrBlank()) {
                menuPortions[item.menuId] = (menuPortions[item.menuId] ?: BigDecimal.ZERO) + qty
            }
        }

        val baseRequiredMap = LinkedHashMap<String, BigDecimal>()
        val totalRequiredMap = LinkedHashMap<String, BigDecimal>()
        val maxWasteMap = LinkedHashMap<String, BigDecimal>()

        for ((menuId, portionCount) in menuPortions) {
            val advRecipe = activeRecipeByMenu[menuId]
            if (advRecipe != null && advRecipe.items.isNotEmpty()) {
                val outputQty = if (advRecipe.outputQuantity > BigDecimal.ZERO) advRecipe.outputQuantity else BigDecimal.ONE
                val multiplier = portionCount.divide(outputQty, 6, RoundingMode.HALF_UP)
                for (ri in advRecipe.items) {
                    val baseNeeded = multiplier.multiply(ri.quantityRequired)
                    val wastePct = ri.wasteTolerancePercent.max(BigDecimal.ZERO)
                    val wasteFactor = BigDecimal.ONE + wastePct.divide(HUNDRED, 6, RoundingMode.HALF_UP)
                    val totalNeeded = baseNeeded.multiply(wasteFactor)
                    baseRequiredMap[ri.ingredientId] = (baseRequiredMap[ri.ingredientId] ?: BigDecimal.ZERO) + baseNeeded
                    totalRequiredMap[ri.ingredientId] = (totalRequiredMap[ri.ingredientId] ?: BigDecimal.ZERO) + totalNeeded
                    val prevWaste = maxWasteMap[ri.ingredientId] ?: BigDecimal.ZERO
                    if (wastePct > prevWaste) maxWasteMap[ri.ingredientId] = wastePct
                }
            } else {
                val fallbackItems = simpleRecipeByMenu[menuId].orEmpty()
                for (ri in fallbackItems) {
                    val baseNeeded = portionCount.multiply(ri.qtyRequired)
                    baseRequiredMap[ri.ingredientId] = (baseRequiredMap[ri.ingredientId] ?: BigDecimal.ZERO) + baseNeeded
                    totalRequiredMap[ri.ingredientId] = (totalRequiredMap[ri.ingredientId] ?: BigDecimal.ZERO) + baseNeeded
                    maxWasteMap.putIfAbsent(ri.ingredientId, BigDecimal.ZERO)
                }
            }
        }

        // Compute active allocations across orders (only un-issued reservation still held)
        val activeOrderIds = allOrders.filter { it.orderStatus.isActiveOrder }.map { it.id }.toSet()
        val allocatedThis = HashMap<String, BigDecimal>()
        val allocatedOther = HashMap<String, BigDecimal>()
        for (batch in allBatches) {
            if (batch.cateringOrderId !in activeOrderIds) continue
            if (batch.productionStatus.apiValue == "cancelled") continue
            for (mat in batch.materials) {
                val held = (mat.allocatedQuantity - mat.issuedQuantity).max(BigDecimal.ZERO)
                if (held <= BigDecimal.ZERO) continue
                if (batch.cateringOrderId == order.id) {
                    allocatedThis[mat.ingredientId] = (allocatedThis[mat.ingredientId] ?: BigDecimal.ZERO) + held
                } else {
                    allocatedOther[mat.ingredientId] = (allocatedOther[mat.ingredientId] ?: BigDecimal.ZERO) + held
                }
            }
        }

        return totalRequiredMap.entries.map { (ingId, totalReq) ->
            val ing = ingById[ingId]
            val baseReq = (baseRequiredMap[ingId] ?: BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP)
            val totalScaled = totalReq.setScale(4, RoundingMode.HALF_UP)
            val wastePct = maxWasteMap[ingId] ?: BigDecimal.ZERO
            val physical = ing?.currentStock ?: BigDecimal.ZERO
            val otherAlloc = allocatedOther[ingId] ?: BigDecimal.ZERO
            val thisAlloc = allocatedThis[ingId] ?: BigDecimal.ZERO
            val available = (physical - otherAlloc).max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP)
            val shortage = (totalScaled - available).max(BigDecimal.ZERO).setScale(4, RoundingMode.HALF_UP)
            val avgCost = ing?.averageCost ?: BigDecimal.ZERO
            val estCost = totalScaled.multiply(avgCost).setScale(2, RoundingMode.HALF_UP)
            MaterialRequirementRow(
                ingredientId = ingId,
                ingredientName = ing?.name ?: "Bahan",
                baseUnit = ing?.baseUnit ?: "unit",
                baseRequired = baseReq,
                wastePercent = wastePct,
                totalRequired = totalScaled,
                physicalStock = physical,
                allocatedOtherOrders = otherAlloc,
                allocatedThisOrder = thisAlloc,
                availableStock = available,
                shortage = shortage,
                averageCost = avgCost,
                estimatedCost = estCost,
            )
        }.sortedByDescending { it.shortage }
    }

    fun calculatePackageEstimatedHpp(
        pkg: CateringPackage,
        menus: List<MenuItem>,
        menuRecipes: List<MenuRecipeItem>,
        recipes: List<Recipe>,
        ingredients: List<Ingredient>,
    ): BigDecimal {
        val menuById = menus.associateBy { it.id }
        val ingById = ingredients.associateBy { it.id }
        val activeRecipeByMenu = recipes.filter { it.isActive }
            .groupBy { it.menuId }
            .mapValues { (_, list) -> list.maxByOrNull { it.version }!! }
        val simpleRecipeByMenu = menuRecipes.groupBy { it.menuId }

        var total = BigDecimal.ZERO
        for (item in pkg.items) {
            val qty = item.quantityPerPortion
            val adv = activeRecipeByMenu[item.menuId]
            val unitCost = when {
                adv != null && adv.items.isNotEmpty() -> {
                    val out = if (adv.outputQuantity > BigDecimal.ZERO) adv.outputQuantity else BigDecimal.ONE
                    var sum = BigDecimal.ZERO
                    for (ri in adv.items) {
                        val avg = ingById[ri.ingredientId]?.averageCost ?: BigDecimal.ZERO
                        val wf = BigDecimal.ONE + ri.wasteTolerancePercent.max(BigDecimal.ZERO).divide(HUNDRED, 6, RoundingMode.HALF_UP)
                        sum += ri.quantityRequired.divide(out, 6, RoundingMode.HALF_UP).multiply(wf).multiply(avg)
                    }
                    sum
                }
                !simpleRecipeByMenu[item.menuId].isNullOrEmpty() -> {
                    simpleRecipeByMenu[item.menuId]!!.fold(BigDecimal.ZERO) { acc, ri ->
                        acc + ri.qtyRequired.multiply(ingById[ri.ingredientId]?.averageCost ?: ri.ingredientAverageCost)
                    }
                }
                else -> menuById[item.menuId]?.costEstimate ?: BigDecimal.ZERO
            }
            total += unitCost.multiply(qty)
        }
        return total.setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * Menghitung profitabilitas per order catering.
     * HPP bahan aktual dihitung dari (actualQuantity / issued - returned + waste) * unitCostSnapshot.
     */
    fun calculateOrderProfit(
        order: CateringOrder,
        payments: List<CateringPayment>,
        batches: List<ProductionBatch>,
        expenses: List<ExpenseRecord>,
        packages: List<CateringPackage> = emptyList(),
        menus: List<MenuItem> = emptyList(),
        menuRecipes: List<MenuRecipeItem> = emptyList(),
        recipes: List<Recipe> = emptyList(),
        ingredients: List<Ingredient> = emptyList(),
    ): OrderProfitSummary {
        val paySummary = calculatePaymentSummary(order.grandTotal, payments, order.eventDate, orderStatus = order.orderStatus)
        val orderBatches = batches.filter { it.cateringOrderId == order.id && it.productionStatus.apiValue != "cancelled" }

        var actualMaterialCost = BigDecimal.ZERO
        var hasActualMaterials = false
        for (batch in orderBatches) {
            for (mat in batch.materials) {
                val netUsed = if (mat.actualQuantity > BigDecimal.ZERO) {
                    mat.actualQuantity
                } else {
                    (mat.issuedQuantity - mat.returnedQuantity).max(BigDecimal.ZERO)
                }
                val totalConsumed = netUsed + mat.wasteQuantity.max(BigDecimal.ZERO)
                if (totalConsumed > BigDecimal.ZERO) {
                    hasActualMaterials = true
                    actualMaterialCost += totalConsumed.multiply(mat.unitCostSnapshot)
                }
            }
        }
        actualMaterialCost = actualMaterialCost.setScale(2, RoundingMode.HALF_UP)

        var estimatedMaterialCost = BigDecimal.ZERO
        if (packages.isNotEmpty() || menuRecipes.isNotEmpty() || menus.isNotEmpty()) {
            val reqs = calculateMaterialRequirements(order, packages, menuRecipes, recipes, ingredients, batches, listOf(order))
            estimatedMaterialCost = reqs.fold(BigDecimal.ZERO) { acc, row -> acc + row.estimatedCost }
            if (estimatedMaterialCost <= BigDecimal.ZERO) {
                val menuById = menus.associateBy { it.id }
                val pkgById = packages.associateBy { it.id }
                for (item in order.items) {
                    val qty = BigDecimal(item.quantityPortions)
                    val unitEst = when {
                        item.packageId != null && pkgById[item.packageId] != null ->
                            calculatePackageEstimatedHpp(pkgById[item.packageId]!!, menus, menuRecipes, recipes, ingredients)
                        item.menuId != null && menuById[item.menuId] != null -> menuById[item.menuId]!!.costEstimate
                        else -> BigDecimal.ZERO
                    }
                    estimatedMaterialCost += unitEst.multiply(qty)
                }
            }
        }
        estimatedMaterialCost = estimatedMaterialCost.setScale(2, RoundingMode.HALF_UP)

        val directExpenses = expenses
            .filter { it.cateringOrderId == order.id && it.expenseScope == ExpenseScope.DIRECT }
            .fold(BigDecimal.ZERO) { acc, exp -> acc + exp.amount }
            .setScale(2, RoundingMode.HALF_UP)

        val materialUsedForProfit = if (hasActualMaterials) actualMaterialCost else estimatedMaterialCost
        val totalCost = (materialUsedForProfit + directExpenses).setScale(2, RoundingMode.HALF_UP)
        val margin = (order.grandTotal - totalCost).setScale(2, RoundingMode.HALF_UP)
        val marginPct = if (order.grandTotal > BigDecimal.ZERO) {
            margin.multiply(HUNDRED).divide(order.grandTotal, 1, RoundingMode.HALF_UP)
        } else BigDecimal.ZERO

        val basisLabel = when {
            hasActualMaterials && order.orderStatus == CateringOrderStatus.COMPLETED -> "Aktual"
            hasActualMaterials -> "Aktual (Berjalan)"
            estimatedMaterialCost > BigDecimal.ZERO || directExpenses > BigDecimal.ZERO -> "Estimasi"
            else -> "Belum Lengkap"
        }

        return OrderProfitSummary(
            orderId = order.id,
            orderNumber = order.orderNumber,
            eventName = order.eventName,
            eventDate = order.eventDate,
            orderStatus = order.orderStatus,
            orderValue = order.grandTotal,
            netPaid = paySummary.netPaid,
            receivable = paySummary.remaining,
            actualMaterialCost = actualMaterialCost,
            estimatedMaterialCost = estimatedMaterialCost,
            directExpenses = directExpenses,
            totalCost = totalCost,
            contributionMargin = margin,
            marginPercent = marginPct,
            costBasisLabel = basisLabel,
        )
    }

    /**
     * Laporan gabungan lintas unit usaha tanpa double-counting DP, pembelian bahan, modal, atau prive.
     */
    fun calculateCombinedBusinessReport(
        startDate: String,
        endDate: String,
        sales: List<SaleRecord>,
        cateringOrders: List<CateringOrder>,
        cateringPayments: List<CateringPayment>,
        productionBatches: List<ProductionBatch>,
        expenses: List<ExpenseRecord>,
        expenseCategories: List<ExpenseCategory>,
        purchases: List<PurchaseRecord>,
    ): CombinedBusinessReport {
        val catTypeMap = expenseCategories.associate { it.id to it.accountingType }

        var warungNetSales = BigDecimal.ZERO
        var warungCogs = BigDecimal.ZERO
        for (s in sales) {
            if (s.status != "completed") continue
            if (s.businessDate < startDate || s.businessDate > endDate) continue
            warungNetSales += s.total
            warungCogs += s.cogsTotal
        }

        var cateringRecognizedRevenue = BigDecimal.ZERO
        var cateringActiveCount = 0
        var cateringCompletedCount = 0
        var cateringCancelledCount = 0
        var cateringTotalReceivable = BigDecimal.ZERO
        val paymentsByOrder = cateringPayments.groupBy { it.cateringOrderId }

        for (o in cateringOrders) {
            if (o.eventDate in startDate..endDate) {
                when (o.orderStatus) {
                    CateringOrderStatus.COMPLETED -> {
                        cateringCompletedCount++
                        cateringRecognizedRevenue += o.grandTotal
                    }
                    CateringOrderStatus.CANCELLED -> cateringCancelledCount++
                    else -> cateringActiveCount++
                }
            }
            if (o.orderStatus != CateringOrderStatus.CANCELLED) {
                val sum = calculatePaymentSummary(o.grandTotal, paymentsByOrder[o.id].orEmpty(), o.eventDate, orderStatus = o.orderStatus)
                cateringTotalReceivable += sum.remaining
            }
        }

        var cateringDpReceived = BigDecimal.ZERO
        for (p in cateringPayments) {
            val d = p.paymentDate.take(10)
            if (d < startDate || d > endDate) continue
            if (p.paymentStatus == CateringPaymentStatus.PAID) cateringDpReceived += p.amount
            else if (p.paymentStatus == CateringPaymentStatus.REFUNDED) cateringDpReceived -= p.amount
        }

        var cateringActualHpp = BigDecimal.ZERO
        var hasActualBatchCost = false
        for (b in productionBatches) {
            if (b.productionStatus.apiValue == "cancelled") continue
            if (b.productionDate < startDate || b.productionDate > endDate) continue
            for (m in b.materials) {
                val netUsed = if (m.actualQuantity > BigDecimal.ZERO) m.actualQuantity else (m.issuedQuantity - m.returnedQuantity).max(BigDecimal.ZERO)
                val consumed = netUsed + m.wasteQuantity.max(BigDecimal.ZERO)
                if (consumed > BigDecimal.ZERO) {
                    hasActualBatchCost = true
                    cateringActualHpp += consumed.multiply(m.unitCostSnapshot)
                }
            }
        }

        var warungExpenses = BigDecimal.ZERO
        var cateringDirectExpenses = BigDecimal.ZERO
        var sharedExpenses = BigDecimal.ZERO
        for (exp in expenses) {
            if (exp.expenseDate < startDate || exp.expenseDate > endDate) continue
            val type = catTypeMap[exp.categoryId] ?: AccountingType.OPERATING_EXPENSE
            if (type != AccountingType.OPERATING_EXPENSE) continue
            when {
                exp.expenseScope == ExpenseScope.SHARED || exp.businessUnit == BusinessUnit.SHARED -> sharedExpenses += exp.amount
                exp.businessUnit == BusinessUnit.CATERING || !exp.cateringOrderId.isNullOrBlank() -> cateringDirectExpenses += exp.amount
                else -> warungExpenses += exp.amount
            }
        }

        val totalPurchases = purchases
            .filter { it.purchaseDate in startDate..endDate }
            .fold(BigDecimal.ZERO) { acc, po -> acc + po.totalAmount }

        val warungProfit = warungNetSales - warungCogs - warungExpenses
        val cateringProfit = cateringRecognizedRevenue - cateringActualHpp - cateringDirectExpenses
        val combinedRev = warungNetSales + cateringRecognizedRevenue
        val combinedExp = warungExpenses + cateringDirectExpenses + sharedExpenses
        val combinedProfit = combinedRev - warungCogs - cateringActualHpp - combinedExp
        val basis = when {
            cateringCompletedCount == 0 && warungNetSales <= BigDecimal.ZERO -> "Belum Lengkap"
            hasActualBatchCost && warungNetSales <= BigDecimal.ZERO -> "Aktual"
            else -> "Estimasi"
        }

        return CombinedBusinessReport(
            startDate = startDate,
            endDate = endDate,
            warungNetSales = warungNetSales.setScale(2, RoundingMode.HALF_UP),
            warungCogsEstimate = warungCogs.setScale(2, RoundingMode.HALF_UP),
            warungExpenses = warungExpenses.setScale(2, RoundingMode.HALF_UP),
            warungProfitEstimate = warungProfit.setScale(2, RoundingMode.HALF_UP),
            cateringRecognizedRevenue = cateringRecognizedRevenue.setScale(2, RoundingMode.HALF_UP),
            cateringDpReceived = cateringDpReceived.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
            cateringTotalReceivable = cateringTotalReceivable.setScale(2, RoundingMode.HALF_UP),
            cateringActiveOrders = cateringActiveCount,
            cateringCompletedOrders = cateringCompletedCount,
            cateringCancelledOrders = cateringCancelledCount,
            cateringActualHpp = cateringActualHpp.setScale(2, RoundingMode.HALF_UP),
            cateringDirectExpenses = cateringDirectExpenses.setScale(2, RoundingMode.HALF_UP),
            cateringProfit = cateringProfit.setScale(2, RoundingMode.HALF_UP),
            sharedExpenses = sharedExpenses.setScale(2, RoundingMode.HALF_UP),
            totalPurchases = totalPurchases.setScale(2, RoundingMode.HALF_UP),
            totalCashIn = (warungNetSales + cateringDpReceived.max(BigDecimal.ZERO)).setScale(2, RoundingMode.HALF_UP),
            totalCashOut = (combinedExp + totalPurchases).setScale(2, RoundingMode.HALF_UP),
            combinedRevenue = combinedRev.setScale(2, RoundingMode.HALF_UP),
            combinedTotalExpenses = combinedExp.setScale(2, RoundingMode.HALF_UP),
            combinedOperatingProfit = combinedProfit.setScale(2, RoundingMode.HALF_UP),
            profitBasisLabel = basis,
        )
    }

    fun allowedNextStatuses(current: CateringOrderStatus): List<CateringOrderStatus> = when (current) {
        CateringOrderStatus.DRAFT -> listOf(CateringOrderStatus.QUOTATION, CateringOrderStatus.CONFIRMED, CateringOrderStatus.CANCELLED)
        CateringOrderStatus.QUOTATION -> listOf(CateringOrderStatus.WAITING_CONFIRMATION, CateringOrderStatus.CONFIRMED, CateringOrderStatus.CANCELLED)
        CateringOrderStatus.WAITING_CONFIRMATION -> listOf(CateringOrderStatus.CONFIRMED, CateringOrderStatus.QUOTATION, CateringOrderStatus.CANCELLED)
        CateringOrderStatus.CONFIRMED -> listOf(CateringOrderStatus.SCHEDULED, CateringOrderStatus.IN_PRODUCTION, CateringOrderStatus.CANCELLED)
        CateringOrderStatus.SCHEDULED -> listOf(CateringOrderStatus.IN_PRODUCTION, CateringOrderStatus.CANCELLED)
        CateringOrderStatus.IN_PRODUCTION -> listOf(CateringOrderStatus.READY, CateringOrderStatus.CANCELLED)
        CateringOrderStatus.READY -> listOf(CateringOrderStatus.DELIVERING, CateringOrderStatus.COMPLETED, CateringOrderStatus.CANCELLED)
        CateringOrderStatus.DELIVERING -> listOf(CateringOrderStatus.COMPLETED, CateringOrderStatus.READY)
        CateringOrderStatus.COMPLETED -> emptyList()
        CateringOrderStatus.CANCELLED -> emptyList()
    }
}
