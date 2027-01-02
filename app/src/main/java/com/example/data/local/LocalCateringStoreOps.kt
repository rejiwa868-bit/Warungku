package com.example.data.local

import com.example.core.CateringEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.domain.BusinessUnit
import com.example.domain.CateringInitialPaymentMode
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringPackage
import com.example.domain.CateringPackageItem
import com.example.domain.CateringPackageType
import com.example.domain.CateringPayment
import com.example.domain.CateringPaymentStatus
import com.example.domain.CateringQuotation
import com.example.domain.CateringQuotationItem
import com.example.domain.Customer
import com.example.domain.CustomerType
import com.example.domain.Delivery
import com.example.domain.DeliveryItem
import com.example.domain.DeliveryStatus
import com.example.domain.Ingredient
import com.example.domain.MenuRecipeItem
import com.example.domain.PaymentMethod
import com.example.domain.ProductionBatch
import com.example.domain.ProductionMaterial
import com.example.domain.ProductionStatus
import com.example.domain.QuotationStatus
import com.example.domain.Recipe
import com.example.domain.RecipeItemDetail
import com.example.domain.StockMovementType
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

/**
 * Atomic local DataStore operations for the Catering module.
 * Delegates locking and persistence to [LocalInteractiveWarungStore] so every
 * balance/stock/audit mutation commits in a single snapshot write.
 */
internal class LocalCateringStoreOps(
    private val getSnapshotLocked: suspend () -> LocalStoreSnapshot,
    private val persistLocked: suspend (LocalStoreSnapshot) -> Unit,
    private val withLock: suspend (suspend () -> Unit) -> Result<Unit>,
    private val resolveAccountId: (LocalStoreSnapshot, PaymentMethod) -> String,
) {

    // ─── Mapping Helpers ──────────────────────────────────────────────────────

    fun mapCustomers(snap: LocalStoreSnapshot): List<Customer> = snap.customers.map {
        Customer(
            id = it.id,
            customerCode = it.customerCode,
            name = it.name,
            phone = it.phone,
            email = it.email,
            address = it.address,
            customerType = CustomerType.fromApi(it.customerType),
            notes = it.notes,
            isActive = it.isActive,
            createdAt = it.createdAt,
            updatedAt = it.updatedAt,
        )
    }

    fun mapPackages(snap: LocalStoreSnapshot): List<CateringPackage> = snap.cateringPackages.map { p ->
        CateringPackage(
            id = p.id,
            packageCode = p.packageCode,
            packageName = p.packageName,
            description = p.description,
            packageType = CateringPackageType.fromApi(p.packageType),
            sellingPricePerPortion = p.sellingPricePerPortion.bd(),
            minimumOrder = p.minimumOrder,
            imageUrl = p.imageUrl,
            isActive = p.isActive,
            items = p.items.map {
                CateringPackageItem(
                    id = it.id,
                    packageId = it.packageId,
                    menuId = it.menuId,
                    menuNameSnapshot = it.menuNameSnapshot,
                    quantityPerPortion = it.quantityPerPortion.bd(),
                    notes = it.notes,
                )
            },
            createdAt = p.createdAt,
            updatedAt = p.updatedAt,
        )
    }

    fun mapRecipes(snap: LocalStoreSnapshot, ingMap: Map<String, Ingredient>): List<Recipe> = snap.recipes.map { r ->
        Recipe(
            id = r.id,
            menuId = r.menuId,
            recipeName = r.recipeName,
            outputQuantity = r.outputQuantity.bd(),
            outputUnit = r.outputUnit,
            version = r.version,
            isActive = r.isActive,
            items = r.items.map { ri ->
                val ing = ingMap[ri.ingredientId]
                RecipeItemDetail(
                    id = ri.id,
                    recipeId = ri.recipeId,
                    ingredientId = ri.ingredientId,
                    ingredientName = ing?.name ?: "Bahan",
                    baseUnit = ing?.baseUnit ?: "",
                    quantityRequired = ri.quantityRequired.bd(),
                    wasteTolerancePercent = ri.wasteTolerancePercent.bd(),
                    notes = ri.notes,
                )
            },
            createdAt = r.createdAt,
        )
    }

    fun mapOrders(snap: LocalStoreSnapshot): List<CateringOrder> = snap.cateringOrders.map { o ->
        CateringOrder(
            id = o.id,
            orderNumber = o.orderNumber,
            customerId = o.customerId,
            customerNameSnapshot = o.customerNameSnapshot,
            orderDate = o.orderDate,
            eventDate = o.eventDate,
            eventTime = o.eventTime,
            eventName = o.eventName,
            eventAddress = o.eventAddress,
            contactPerson = o.contactPerson,
            contactPhone = o.contactPhone,
            totalPortions = o.totalPortions,
            subtotal = o.subtotal.bd(),
            discountAmount = o.discountAmount.bd(),
            deliveryFee = o.deliveryFee.bd(),
            additionalFee = o.additionalFee.bd(),
            grandTotal = o.grandTotal.bd(),
            downPaymentRequired = o.downPaymentRequired.bd(),
            notes = o.notes,
            orderStatus = CateringOrderStatus.fromApi(o.orderStatus),
            cancelReason = o.cancelReason,
            createdBy = o.createdBy,
            createdAt = o.createdAt,
            updatedAt = o.updatedAt,
            items = o.items.map {
                CateringOrderItem(
                    id = it.id,
                    cateringOrderId = it.cateringOrderId,
                    packageId = it.packageId,
                    menuId = it.menuId,
                    itemNameSnapshot = it.itemNameSnapshot,
                    quantityPortions = it.quantityPortions,
                    unitPrice = it.unitPrice.bd(),
                    subtotal = it.subtotal.bd(),
                    notes = it.notes,
                )
            },
        )
    }

    fun mapQuotations(snap: LocalStoreSnapshot): List<CateringQuotation> = snap.cateringQuotations.map { q ->
        CateringQuotation(
            id = q.id,
            quotationNumber = q.quotationNumber,
            cateringOrderId = q.cateringOrderId,
            revisionNumber = q.revisionNumber,
            quotationDate = q.quotationDate,
            validUntil = q.validUntil,
            subtotal = q.subtotal.bd(),
            discount = q.discount.bd(),
            deliveryFee = q.deliveryFee.bd(),
            additionalFee = q.additionalFee.bd(),
            total = q.total.bd(),
            quotationStatus = QuotationStatus.fromApi(q.quotationStatus),
            termsConditions = q.termsConditions,
            createdBy = q.createdBy,
            createdAt = q.createdAt,
            items = q.items.map {
                CateringQuotationItem(
                    id = it.id,
                    quotationId = it.quotationId,
                    itemNameSnapshot = it.itemNameSnapshot,
                    quantityPortions = it.quantityPortions,
                    unitPrice = it.unitPrice.bd(),
                    subtotal = it.subtotal.bd(),
                    notes = it.notes,
                )
            },
        )
    }

    fun mapPayments(snap: LocalStoreSnapshot): List<CateringPayment> = snap.cateringPayments.map { p ->
        CateringPayment(
            id = p.id,
            cateringOrderId = p.cateringOrderId,
            paymentNumber = p.paymentNumber,
            idempotencyKey = p.idempotencyKey,
            paymentDate = p.paymentDate,
            amount = p.amount.bd(),
            paymentMethod = PaymentMethod.fromApi(p.paymentMethod),
            cashAccountId = p.cashAccountId,
            referenceNumber = p.referenceNumber,
            paymentStatus = CateringPaymentStatus.fromApi(p.paymentStatus),
            reversalReason = p.reversalReason,
            notes = p.notes,
            createdBy = p.createdBy,
            createdAt = p.createdAt,
        )
    }

    fun mapProductionBatches(snap: LocalStoreSnapshot): List<ProductionBatch> = snap.productionBatches.map { b ->
        ProductionBatch(
            id = b.id,
            batchNumber = b.batchNumber,
            cateringOrderId = b.cateringOrderId,
            productionDate = b.productionDate,
            plannedPortions = b.plannedPortions,
            actualPortions = b.actualPortions,
            productionStatus = ProductionStatus.fromApi(b.productionStatus),
            supervisorId = b.supervisorId,
            startedAt = b.startedAt,
            completedAt = b.completedAt,
            notes = b.notes,
            materials = b.materials.map { m ->
                ProductionMaterial(
                    id = m.id,
                    productionBatchId = m.productionBatchId,
                    ingredientId = m.ingredientId,
                    ingredientNameSnapshot = m.ingredientNameSnapshot,
                    baseUnit = m.baseUnit,
                    plannedQuantity = m.plannedQuantity.bd(),
                    allocatedQuantity = m.allocatedQuantity.bd(),
                    issuedQuantity = m.issuedQuantity.bd(),
                    actualQuantity = m.actualQuantity.bd(),
                    returnedQuantity = m.returnedQuantity.bd(),
                    wasteQuantity = m.wasteQuantity.bd(),
                    unitCostSnapshot = m.unitCostSnapshot.bd(),
                    totalCost = m.totalCost.bd(),
                )
            },
        )
    }

    fun mapDeliveries(snap: LocalStoreSnapshot): List<Delivery> = snap.deliveries.map { d ->
        Delivery(
            id = d.id,
            cateringOrderId = d.cateringOrderId,
            deliveryNumber = d.deliveryNumber,
            deliveryDate = d.deliveryDate,
            deliveryTime = d.deliveryTime,
            recipientName = d.recipientName,
            recipientPhone = d.recipientPhone,
            deliveryAddress = d.deliveryAddress,
            driverName = d.driverName,
            vehicleDescription = d.vehicleDescription,
            deliveryStatus = DeliveryStatus.fromApi(d.deliveryStatus),
            deliveryFeeActual = d.deliveryFeeActual.bd(),
            proofUrl = d.proofUrl,
            receivedAt = d.receivedAt,
            notes = d.notes,
            items = d.items.map {
                DeliveryItem(
                    id = it.id,
                    deliveryId = it.deliveryId,
                    cateringOrderItemId = it.cateringOrderItemId,
                    itemNameSnapshot = it.itemNameSnapshot,
                    plannedQuantity = it.plannedQuantity,
                    deliveredQuantity = it.deliveredQuantity,
                    returnedQuantity = it.returnedQuantity,
                    notes = it.notes,
                )
            },
        )
    }

    // ─── Customers ────────────────────────────────────────────────────────────

    suspend fun saveCustomer(
        existingId: String?,
        name: String,
        phone: String,
        email: String,
        address: String,
        customerType: CustomerType,
        notes: String,
    ): Result<Unit> = withLock {
        val cleanName = name.trim()
        require(cleanName.length >= 2) { "Nama pelanggan wajib diisi minimal 2 huruf." }
        val cleanPhone = phone.trim()
        require(cleanPhone.length >= 6) { "Nomor telepon pelanggan tidak valid." }

        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val updated = if (existingId.isNullOrBlank()) {
            val code = "PLG-${(snap.customers.size + 1).toString().padStart(4, '0')}"
            val entry = StoredCustomer(
                id = "cust-${UUID.randomUUID().toString().take(8)}",
                customerCode = code,
                name = cleanName,
                phone = cleanPhone,
                email = email.trim(),
                address = address.trim(),
                customerType = customerType.apiValue,
                notes = notes.trim(),
                isActive = true,
                createdAt = nowTs,
                updatedAt = nowTs,
            )
            listOf(entry) + snap.customers
        } else {
            snap.customers.map {
                if (it.id == existingId) {
                    it.copy(
                        name = cleanName,
                        phone = cleanPhone,
                        email = email.trim(),
                        address = address.trim(),
                        customerType = customerType.apiValue,
                        notes = notes.trim(),
                        updatedAt = nowTs,
                    )
                } else it
            }
        }
        persistLocked(snap.copy(customers = updated))
    }

    suspend fun softDeleteCustomer(customerId: String): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val target = snap.customers.firstOrNull { it.id == customerId }
            ?: throw IllegalArgumentException("Pelanggan tidak ditemukan.")
        val updated = snap.customers.map {
            if (it.id == customerId) it.copy(isActive = false, updatedAt = nowTs) else it
        }
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "ARCHIVE_CUSTOMER",
            entityType = "customers",
            createdAt = nowTs,
            newValueSummary = "Arsip pelanggan ${target.name} (${target.customerCode})",
        )
        persistLocked(snap.copy(customers = updated, auditLogs = listOf(audit) + snap.auditLogs))
    }

    // ─── Packages ─────────────────────────────────────────────────────────────

    suspend fun saveCateringPackage(
        existingId: String?,
        packageName: String,
        description: String,
        packageType: CateringPackageType,
        sellingPricePerPortion: BigDecimal,
        minimumOrder: Int,
        items: List<CateringPackageItem>,
    ): Result<Unit> = withLock {
        val cleanName = packageName.trim()
        require(cleanName.length >= 2) { "Nama paket catering wajib diisi." }
        require(sellingPricePerPortion >= BigDecimal.ZERO) { "Harga jual paket tidak boleh negatif." }
        require(minimumOrder >= 1) { "Minimum order minimal 1 porsi." }

        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val menuNameById = snap.menus.associate { it.id to it.name }
        val pkgId = existingId?.takeIf { it.isNotBlank() } ?: "pkg-${UUID.randomUUID().toString().take(8)}"
        val storedItems = items.map { item ->
            StoredCateringPackageItem(
                id = item.id.ifBlank { "pitem-${UUID.randomUUID().toString().take(8)}" },
                packageId = pkgId,
                menuId = item.menuId,
                menuNameSnapshot = item.menuNameSnapshot.ifBlank { menuNameById[item.menuId] ?: "Menu" },
                quantityPerPortion = item.quantityPerPortion.max(BigDecimal("0.0001")).scale4(),
                notes = item.notes.trim(),
            )
        }
        val updated = if (existingId.isNullOrBlank()) {
            val code = "PKT-${(snap.cateringPackages.size + 1).toString().padStart(3, '0')}"
            val entry = StoredCateringPackage(
                id = pkgId,
                packageCode = code,
                packageName = cleanName,
                description = description.trim(),
                packageType = packageType.apiValue,
                sellingPricePerPortion = sellingPricePerPortion.scale2(),
                minimumOrder = minimumOrder,
                isActive = true,
                items = storedItems,
                createdAt = nowTs,
                updatedAt = nowTs,
            )
            listOf(entry) + snap.cateringPackages
        } else {
            snap.cateringPackages.map {
                if (it.id == existingId) {
                    it.copy(
                        packageName = cleanName,
                        description = description.trim(),
                        packageType = packageType.apiValue,
                        sellingPricePerPortion = sellingPricePerPortion.scale2(),
                        minimumOrder = minimumOrder,
                        items = storedItems,
                        updatedAt = nowTs,
                    )
                } else it
            }
        }
        persistLocked(snap.copy(cateringPackages = updated))
    }

    suspend fun toggleCateringPackageActive(packageId: String, isActive: Boolean): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val updated = snap.cateringPackages.map {
            if (it.id == packageId) it.copy(isActive = isActive, updatedAt = nowTs) else it
        }
        persistLocked(snap.copy(cateringPackages = updated))
    }

    suspend fun updateAllPackagesMinimumOrder(minimumOrder: Int): Result<Unit> = withLock {
        require(minimumOrder >= 1) { "Minimum order minimal 1 porsi." }
        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val updated = snap.cateringPackages.map {
            it.copy(minimumOrder = minimumOrder, updatedAt = nowTs)
        }
        persistLocked(snap.copy(cateringPackages = updated))
    }

    // ─── Versioned Recipe / BOM ───────────────────────────────────────────────

    suspend fun saveRecipe(
        menuId: String,
        recipeName: String,
        outputQuantity: BigDecimal,
        outputUnit: String,
        items: List<RecipeItemDetail>,
    ): Result<Unit> = withLock {
        require(menuId.isNotBlank()) { "Pilih menu untuk resep." }
        require(outputQuantity > BigDecimal.ZERO) { "Output resep harus lebih dari 0." }
        require(items.isNotEmpty()) { "Tambahkan minimal 1 bahan baku pada resep." }

        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val nextVersion = (snap.recipes.filter { it.menuId == menuId }.maxOfOrNull { it.version } ?: 0) + 1
        val recipeId = "rcp-${UUID.randomUUID().toString().take(8)}"
        val storedItems = items.map { ri ->
            require(ri.quantityRequired > BigDecimal.ZERO) { "Takaran bahan harus lebih dari 0." }
            StoredRecipeItem(
                id = "rcpi-${UUID.randomUUID().toString().take(8)}",
                recipeId = recipeId,
                ingredientId = ri.ingredientId,
                quantityRequired = ri.quantityRequired.scale4(),
                wasteTolerancePercent = ri.wasteTolerancePercent.max(BigDecimal.ZERO).scale2(),
                notes = ri.notes.trim(),
            )
        }
        val newRecipe = StoredRecipe(
            id = recipeId,
            menuId = menuId,
            recipeName = recipeName.trim().ifBlank { "Resep v$nextVersion" },
            outputQuantity = outputQuantity.scale4(),
            outputUnit = outputUnit.trim().ifBlank { "porsi" },
            version = nextVersion,
            isActive = true,
            items = storedItems,
            createdAt = nowTs,
        )
        // Deactivate previous versions for the same menu (preserve history)
        val existingDeactivated = snap.recipes.map {
            if (it.menuId == menuId && it.isActive) it.copy(isActive = false) else it
        }
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "SAVE_RECIPE",
            entityType = "recipes",
            createdAt = nowTs,
            newValueSummary = "Resep baru ${newRecipe.recipeName} (v$nextVersion, ${storedItems.size} bahan)",
        )
        persistLocked(
            snap.copy(
                recipes = listOf(newRecipe) + existingDeactivated,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
    }

    // ─── Catering Orders ──────────────────────────────────────────────────────

    suspend fun createCateringOrder(
        customerId: String,
        eventDate: String,
        eventTime: String,
        eventName: String,
        eventAddress: String,
        contactPerson: String,
        contactPhone: String,
        items: List<CateringOrderItem>,
        discountAmount: BigDecimal,
        deliveryFee: BigDecimal,
        additionalFee: BigDecimal,
        downPaymentRequired: BigDecimal,
        notes: String,
        initialStatus: CateringOrderStatus = CateringOrderStatus.DRAFT,
        newCustomerName: String = "",
        newCustomerPhone: String = "",
        initialPaymentMode: CateringInitialPaymentMode = CateringInitialPaymentMode.UNPAID,
        initialPaymentAmount: BigDecimal = BigDecimal.ZERO,
        initialPaymentMethod: PaymentMethod = PaymentMethod.CASH,
        onCreatedOrderId: (String) -> Unit = {},
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val today = Formatters.todayJakartaDate()

        var createdCustomer: StoredCustomer? = null
        val customer = if (customerId.isNotBlank()) {
            snap.customers.firstOrNull { it.id == customerId }
                ?: throw IllegalArgumentException("Pelanggan tidak ditemukan.")
        } else {
            val cleanNewName = newCustomerName.trim()
            require(cleanNewName.length >= 2) { "Nama pemesan wajib diisi minimal 2 huruf." }
            val cleanNewPhone = newCustomerPhone.trim()
            require(cleanNewPhone.count { it.isDigit() } >= 8) { "Nomor WhatsApp pemesan minimal 8 digit." }
            val newCode = "PLG-${(snap.customers.size + 1).toString().padStart(4, '0')}"
            StoredCustomer(
                id = "cust-${UUID.randomUUID().toString().take(8)}",
                customerCode = newCode,
                name = cleanNewName,
                phone = cleanNewPhone,
                email = "",
                address = eventAddress.trim(),
                customerType = CustomerType.PERSONAL.apiValue,
                notes = "",
                isActive = true,
                createdAt = nowTs,
                updatedAt = nowTs,
            ).also { createdCustomer = it }
        }

        require(eventName.trim().length >= 2) { "Nama acara wajib diisi." }
        require(eventDate.length == 10) { "Tanggal acara tidak valid (YYYY-MM-DD)." }
        require(items.isNotEmpty()) { "Tambahkan minimal 1 item paket atau menu." }
        require(items.all { it.quantityPortions > 0 }) { "Jumlah porsi harus lebih dari 0." }

        val orderId = "co-${UUID.randomUUID().toString().take(8)}"
        val orderNumber = nextOrderNumber(snap, today)
        val totals = CateringEngine.calculateOrderTotals(items, discountAmount, deliveryFee, additionalFee)

        val resolvedPaidAmount: BigDecimal = when (initialPaymentMode) {
            CateringInitialPaymentMode.UNPAID -> BigDecimal.ZERO
            CateringInitialPaymentMode.DP -> {
                require(totals.grandTotal > BigDecimal.ZERO) { "Total pesanan harus lebih dari Rp0 untuk mencatat DP." }
                require(initialPaymentAmount > BigDecimal.ZERO) { "Nominal DP harus lebih dari Rp0." }
                require(initialPaymentAmount <= totals.grandTotal) {
                    "Nominal DP tidak boleh melebihi total tagihan (${Formatters.formatRupiah(totals.grandTotal)})."
                }
                initialPaymentAmount
            }
            CateringInitialPaymentMode.PAID_FULL -> {
                require(totals.grandTotal > BigDecimal.ZERO) { "Total pesanan harus lebih dari Rp0 untuk pelunasan." }
                totals.grandTotal
            }
        }

        val resolvedOrderStatus = when {
            resolvedPaidAmount > BigDecimal.ZERO && initialStatus == CateringOrderStatus.DRAFT ->
                CateringOrderStatus.CONFIRMED
            else -> initialStatus
        }

        val resolvedDownPaymentRequired = when (initialPaymentMode) {
            CateringInitialPaymentMode.UNPAID -> downPaymentRequired.max(BigDecimal.ZERO).min(totals.grandTotal)
            CateringInitialPaymentMode.DP -> resolvedPaidAmount
            CateringInitialPaymentMode.PAID_FULL -> BigDecimal.ZERO
        }

        val storedItems = items.map { item ->
            val sub = item.unitPrice.max(BigDecimal.ZERO)
                .multiply(BigDecimal(item.quantityPortions))
                .setScale(2, RoundingMode.HALF_UP)
            StoredCateringOrderItem(
                id = "coi-${UUID.randomUUID().toString().take(8)}",
                cateringOrderId = orderId,
                packageId = item.packageId,
                menuId = item.menuId,
                itemNameSnapshot = item.itemNameSnapshot.trim(),
                quantityPortions = item.quantityPortions,
                unitPrice = item.unitPrice.max(BigDecimal.ZERO).scale2(),
                subtotal = sub.scale2(),
                notes = item.notes.trim(),
            )
        }
        val order = StoredCateringOrder(
            id = orderId,
            orderNumber = orderNumber,
            customerId = customer.id,
            customerNameSnapshot = customer.name,
            orderDate = today,
            eventDate = eventDate,
            eventTime = eventTime.ifBlank { "11:00" },
            eventName = eventName.trim(),
            eventAddress = eventAddress.trim().ifBlank { customer.address },
            contactPerson = contactPerson.trim().ifBlank { customer.name },
            contactPhone = contactPhone.trim().ifBlank { customer.phone },
            totalPortions = totals.totalPortions,
            subtotal = totals.subtotal.scale2(),
            discountAmount = totals.discountAmount.scale2(),
            deliveryFee = totals.deliveryFee.scale2(),
            additionalFee = totals.additionalFee.scale2(),
            grandTotal = totals.grandTotal.scale2(),
            downPaymentRequired = resolvedDownPaymentRequired.scale2(),
            notes = notes.trim(),
            orderStatus = resolvedOrderStatus.apiValue,
            createdBy = "u-warung",
            createdAt = nowTs,
            updatedAt = nowTs,
            items = storedItems,
        )

        var newPayment: StoredCateringPayment? = null
        var newCashTx: StoredCashTransaction? = null
        if (resolvedPaidAmount > BigDecimal.ZERO) {
            val targetAccId = resolveAccountId(snap, initialPaymentMethod)
            val payId = "cpay-${UUID.randomUUID().toString().take(8)}"
            val payNumber = "PAY-${today.replace("-", "")}-${(snap.cateringPayments.size + 1).toString().padStart(4, '0')}"
            val payNote = if (initialPaymentMode == CateringInitialPaymentMode.PAID_FULL) {
                "Pelunasan penuh order $orderNumber"
            } else {
                "DP awal order $orderNumber"
            }
            newPayment = StoredCateringPayment(
                id = payId,
                cateringOrderId = orderId,
                paymentNumber = payNumber,
                idempotencyKey = "init-$orderId",
                paymentDate = today,
                amount = resolvedPaidAmount.scale2(),
                paymentMethod = initialPaymentMethod.apiValue,
                cashAccountId = targetAccId,
                referenceNumber = "",
                paymentStatus = CateringPaymentStatus.PAID.apiValue,
                notes = payNote,
                createdBy = "u-warung",
                createdAt = nowTs,
            )
            newCashTx = StoredCashTransaction(
                id = "ctx-${UUID.randomUUID().toString().take(8)}",
                cashAccountId = targetAccId,
                transactionType = "catering_payment",
                amount = resolvedPaidAmount.scale2(),
                referenceType = "catering_payment",
                referenceId = payId,
                transactionDate = today,
                note = "Bayar catering $orderNumber ($payNumber - ${initialPaymentMethod.label})",
                createdAt = nowTs,
            )
        }

        val paymentSummarySuffix = when {
            resolvedPaidAmount > BigDecimal.ZERO -> " • ${initialPaymentMode.label} ${Formatters.formatRupiah(resolvedPaidAmount)} (${initialPaymentMethod.label})"
            else -> ""
        }
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "CREATE_CATERING_ORDER",
            entityType = "catering_orders",
            createdAt = nowTs,
            newValueSummary = "Order $orderNumber (${order.eventName}, ${order.totalPortions} porsi, ${Formatters.formatRupiah(totals.grandTotal)}$paymentSummarySuffix)",
        )
        persistLocked(
            snap.copy(
                customers = createdCustomer?.let { listOf(it) + snap.customers } ?: snap.customers,
                cateringOrders = listOf(order) + snap.cateringOrders,
                cateringPayments = newPayment?.let { listOf(it) + snap.cateringPayments } ?: snap.cateringPayments,
                cashTransactions = newCashTx?.let { listOf(it) + snap.cashTransactions } ?: snap.cashTransactions,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
        onCreatedOrderId(orderId)
    }

    suspend fun transitionCateringOrderStatus(
        orderId: String,
        newStatus: CateringOrderStatus,
        reason: String = "",
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val target = snap.cateringOrders.firstOrNull { it.id == orderId }
            ?: throw IllegalArgumentException("Order catering tidak ditemukan.")
        val current = CateringOrderStatus.fromApi(target.orderStatus)
        if (current == newStatus) return@withLock
        val allowed = CateringEngine.allowedNextStatuses(current)
        require(newStatus in allowed) {
            "Perubahan status dari ${current.label} ke ${newStatus.label} tidak diizinkan."
        }
        val cleanReason = reason.trim()
        if (newStatus == CateringOrderStatus.CANCELLED) {
            require(cleanReason.length >= 3) { "Alasan pembatalan wajib diisi minimal 3 karakter." }
        }

        val nowTs = Formatters.nowJakartaIso()
        val updatedOrders = snap.cateringOrders.map {
            if (it.id == orderId) {
                it.copy(
                    orderStatus = newStatus.apiValue,
                    cancelReason = if (newStatus == CateringOrderStatus.CANCELLED) cleanReason else it.cancelReason,
                    updatedAt = nowTs,
                )
            } else it
        }

        // On cancel: release un-issued stock allocations & cancel pending batches;
        // DO NOT auto-return materials that were already physically issued.
        val updatedBatches = if (newStatus == CateringOrderStatus.CANCELLED) {
            snap.productionBatches.map { batch ->
                if (batch.cateringOrderId == orderId) {
                    val releasedMaterials = batch.materials.map { mat ->
                        val issued = mat.issuedQuantity.bd()
                        val keptAlloc = issued.min(mat.allocatedQuantity.bd()).max(BigDecimal.ZERO)
                        mat.copy(allocatedQuantity = keptAlloc.scale4())
                    }
                    batch.copy(
                        productionStatus = ProductionStatus.CANCELLED.apiValue,
                        materials = releasedMaterials,
                        notes = listOf(batch.notes, "Dibatalkan bersama order: $cleanReason")
                            .filter { it.isNotBlank() }.joinToString(" | "),
                    )
                } else batch
            }
        } else {
            snap.productionBatches
        }

        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = if (newStatus == CateringOrderStatus.CANCELLED) "CANCEL_CATERING_ORDER" else "UPDATE_CATERING_STATUS",
            entityType = "catering_orders",
            createdAt = nowTs,
            newValueSummary = "${target.orderNumber}: ${current.label} → ${newStatus.label}" +
                if (cleanReason.isNotBlank()) " ($cleanReason)" else "",
        )
        persistLocked(
            snap.copy(
                cateringOrders = updatedOrders,
                productionBatches = updatedBatches,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
    }

    // ─── Quotations ───────────────────────────────────────────────────────────

    suspend fun createOrReviseQuotation(
        orderId: String,
        validUntil: String,
        termsConditions: String,
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val order = snap.cateringOrders.firstOrNull { it.id == orderId }
            ?: throw IllegalArgumentException("Order catering tidak ditemukan.")
        val today = Formatters.todayJakartaDate()
        val nowTs = Formatters.nowJakartaIso()
        val prevForOrder = snap.cateringQuotations.filter { it.cateringOrderId == orderId }
        val revision = (prevForOrder.maxOfOrNull { it.revisionNumber } ?: 0) + 1
        val qId = "quo-${UUID.randomUUID().toString().take(8)}"
        val qNumber = "QUO-${order.orderNumber.removePrefix("CAT-")}-R$revision"
        val items = order.items.map {
            StoredCateringQuotationItem(
                id = "quoi-${UUID.randomUUID().toString().take(8)}",
                quotationId = qId,
                itemNameSnapshot = it.itemNameSnapshot,
                quantityPortions = it.quantityPortions,
                unitPrice = it.unitPrice,
                subtotal = it.subtotal,
                notes = it.notes,
            )
        }
        val quo = StoredCateringQuotation(
            id = qId,
            quotationNumber = qNumber,
            cateringOrderId = order.id,
            revisionNumber = revision,
            quotationDate = today,
            validUntil = validUntil.ifBlank { order.eventDate },
            subtotal = order.subtotal,
            discount = order.discountAmount,
            deliveryFee = order.deliveryFee,
            additionalFee = order.additionalFee,
            total = order.grandTotal,
            quotationStatus = if (revision > 1) QuotationStatus.REVISED.apiValue else QuotationStatus.SENT.apiValue,
            termsConditions = termsConditions.trim().ifBlank {
                "DP minimal 30% saat konfirmasi. Pelunasan paling lambat H-1 sebelum acara."
            },
            createdBy = "u-warung",
            createdAt = nowTs,
            items = items,
        )
        val updatedOrders = snap.cateringOrders.map {
            if (it.id == order.id && CateringOrderStatus.fromApi(it.orderStatus) == CateringOrderStatus.DRAFT) {
                it.copy(orderStatus = CateringOrderStatus.QUOTATION.apiValue, updatedAt = nowTs)
            } else it
        }
        val updatedQuotations = listOf(quo) + snap.cateringQuotations.map {
            if (it.cateringOrderId == order.id && it.quotationStatus == QuotationStatus.SENT.apiValue) {
                it.copy(quotationStatus = QuotationStatus.EXPIRED.apiValue)
            } else it
        }
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "CREATE_QUOTATION",
            entityType = "catering_quotations",
            createdAt = nowTs,
            newValueSummary = "Penawaran $qNumber untuk ${order.orderNumber} (${Formatters.formatRupiah(order.grandTotal.bd())})",
        )
        persistLocked(
            snap.copy(
                cateringOrders = updatedOrders,
                cateringQuotations = updatedQuotations,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
    }

    suspend fun acceptQuotation(quotationId: String): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val quo = snap.cateringQuotations.firstOrNull { it.id == quotationId }
            ?: throw IllegalArgumentException("Penawaran tidak ditemukan.")
        val nowTs = Formatters.nowJakartaIso()
        val updatedQuos = snap.cateringQuotations.map {
            when {
                it.id == quotationId -> it.copy(quotationStatus = QuotationStatus.ACCEPTED.apiValue)
                it.cateringOrderId == quo.cateringOrderId && it.quotationStatus == QuotationStatus.SENT.apiValue ->
                    it.copy(quotationStatus = QuotationStatus.REJECTED.apiValue)
                else -> it
            }
        }
        val updatedOrders = snap.cateringOrders.map {
            if (it.id == quo.cateringOrderId) {
                val st = CateringOrderStatus.fromApi(it.orderStatus)
                if (st == CateringOrderStatus.DRAFT || st == CateringOrderStatus.QUOTATION || st == CateringOrderStatus.WAITING_CONFIRMATION) {
                    it.copy(orderStatus = CateringOrderStatus.CONFIRMED.apiValue, updatedAt = nowTs)
                } else it
            } else it
        }
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "ACCEPT_QUOTATION",
            entityType = "catering_quotations",
            createdAt = nowTs,
            newValueSummary = "Penawaran ${quo.quotationNumber} disetujui pelanggan",
        )
        persistLocked(
            snap.copy(
                cateringQuotations = updatedQuos,
                cateringOrders = updatedOrders,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
    }

    // ─── Payments & Reversal ──────────────────────────────────────────────────

    suspend fun recordCateringPayment(
        orderId: String,
        idempotencyKey: String,
        amount: BigDecimal,
        paymentMethod: PaymentMethod,
        cashAccountId: String?,
        paymentDate: String,
        referenceNumber: String,
        notes: String,
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        if (idempotencyKey.isNotBlank() && snap.cateringPayments.any { it.idempotencyKey == idempotencyKey }) {
            return@withLock
        }
        val order = snap.cateringOrders.firstOrNull { it.id == orderId }
            ?: throw IllegalArgumentException("Order catering tidak ditemukan.")
        val status = CateringOrderStatus.fromApi(order.orderStatus)
        require(status != CateringOrderStatus.CANCELLED) { "Tidak bisa mencatat pembayaran pada order yang dibatalkan." }

        val existingPayments = mapPayments(snap).filter { it.cateringOrderId == orderId }
        val summary = CateringEngine.calculatePaymentSummary(order.grandTotal.bd(), existingPayments, order.eventDate, orderStatus = status)
        when (val valid = CateringEngine.validateCateringPayment(summary.remaining, amount)) {
            is ValidationResult.Invalid -> throw IllegalArgumentException(valid.reason)
            ValidationResult.Valid -> Unit
        }

        val nowTs = Formatters.nowJakartaIso()
        val payDate = paymentDate.ifBlank { Formatters.todayJakartaDate() }
        val targetAccId = cashAccountId?.takeIf { it.isNotBlank() } ?: resolveAccountId(snap, paymentMethod)
        val payId = "cpay-${UUID.randomUUID().toString().take(8)}"
        val payNumber = "PAY-${payDate.replace("-", "")}-${(snap.cateringPayments.size + 1).toString().padStart(4, '0')}"

        val payment = StoredCateringPayment(
            id = payId,
            cateringOrderId = order.id,
            paymentNumber = payNumber,
            idempotencyKey = idempotencyKey,
            paymentDate = payDate,
            amount = amount.scale2(),
            paymentMethod = paymentMethod.apiValue,
            cashAccountId = targetAccId,
            referenceNumber = referenceNumber.trim(),
            paymentStatus = CateringPaymentStatus.PAID.apiValue,
            notes = notes.trim(),
            createdBy = "u-warung",
            createdAt = nowTs,
        )
        val cashTx = StoredCashTransaction(
            id = "ctx-${UUID.randomUUID().toString().take(8)}",
            cashAccountId = targetAccId,
            transactionType = "catering_payment",
            amount = amount.scale2(),
            referenceType = "catering_payment",
            referenceId = payId,
            transactionDate = payDate,
            note = "Bayar catering ${order.orderNumber} ($payNumber - ${paymentMethod.label})",
            createdAt = nowTs,
        )
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "RECORD_CATERING_PAYMENT",
            entityType = "catering_payments",
            createdAt = nowTs,
            newValueSummary = "$payNumber untuk ${order.orderNumber}: ${Formatters.formatRupiah(amount)} (${paymentMethod.label})",
        )
        persistLocked(
            snap.copy(
                cateringPayments = listOf(payment) + snap.cateringPayments,
                cashTransactions = listOf(cashTx) + snap.cashTransactions,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
    }

    suspend fun reverseOrRefundCateringPayment(
        paymentId: String,
        asRefund: Boolean,
        reason: String,
    ): Result<Unit> = withLock {
        val cleanReason = reason.trim()
        require(cleanReason.length >= 3) { "Isi alasan refund / pembatalan minimal 3 karakter." }
        val snap = getSnapshotLocked()
        val pay = snap.cateringPayments.firstOrNull { it.id == paymentId }
            ?: throw IllegalArgumentException("Pembayaran tidak ditemukan.")
        require(pay.paymentStatus == CateringPaymentStatus.PAID.apiValue) {
            "Hanya pembayaran berstatus Berhasil yang dapat di-refund atau dibatalkan."
        }
        val order = snap.cateringOrders.firstOrNull { it.id == pay.cateringOrderId }
        val nowTs = Formatters.nowJakartaIso()
        val today = Formatters.todayJakartaDate()
        val newStatus = if (asRefund) CateringPaymentStatus.REFUNDED else CateringPaymentStatus.REVERSED

        val updatedPayments = snap.cateringPayments.map {
            if (it.id == paymentId) it.copy(paymentStatus = newStatus.apiValue, reversalReason = cleanReason) else it
        }
        val reversalTx = StoredCashTransaction(
            id = "ctx-${UUID.randomUUID().toString().take(8)}",
            cashAccountId = pay.cashAccountId,
            transactionType = if (asRefund) "catering_refund" else "catering_payment_reversal",
            amount = (-pay.amount.bd()).scale2(),
            referenceType = "catering_payment_reversal",
            referenceId = pay.id,
            transactionDate = today,
            note = "${if (asRefund) "Refund" else "Batal"} ${pay.paymentNumber} (${order?.orderNumber ?: ""}): $cleanReason",
            createdAt = nowTs,
        )
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = if (asRefund) "REFUND_CATERING_PAYMENT" else "REVERSE_CATERING_PAYMENT",
            entityType = "catering_payments",
            createdAt = nowTs,
            newValueSummary = "${if (asRefund) "Refund" else "Reversal"} ${pay.paymentNumber} ${Formatters.formatRupiah(pay.amount.bd())}: $cleanReason",
        )
        persistLocked(
            snap.copy(
                cateringPayments = updatedPayments,
                cashTransactions = listOf(reversalTx) + snap.cashTransactions,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
    }

    // ─── Production Batches & 3-Layer Stock ───────────────────────────────────

    suspend fun createOrSyncProductionBatch(
        orderId: String,
        productionDate: String,
        notes: String,
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val orderDto = mapOrders(snap).firstOrNull { it.id == orderId }
            ?: throw IllegalArgumentException("Order catering tidak ditemukan.")
        val ingMap = snap.ingredients.associate {
            it.id to Ingredient(it.id, it.categoryId, it.name, it.baseUnit, it.currentStock.bd(), it.minimumStock.bd(), it.averageCost.bd(), it.isActive)
        }
        val menuRecipes = snap.menuRecipes.mapNotNull { rec ->
            val ing = ingMap[rec.ingredientId] ?: return@mapNotNull null
            MenuRecipeItem(rec.id, rec.menuId, rec.ingredientId, ing.name, ing.baseUnit, ing.averageCost, rec.qtyRequired.bd())
        }
        val reqs = CateringEngine.calculateMaterialRequirements(
            order = orderDto,
            packages = mapPackages(snap),
            menuRecipes = menuRecipes,
            recipes = mapRecipes(snap, ingMap),
            ingredients = ingMap.values.toList(),
            allBatches = mapProductionBatches(snap),
            allOrders = mapOrders(snap),
        )
        val existing = snap.productionBatches.firstOrNull {
            it.cateringOrderId == orderId && it.productionStatus != ProductionStatus.CANCELLED.apiValue
        }
        val batchId = existing?.id ?: "pb-${UUID.randomUUID().toString().take(8)}"
        val existingMatByIng = existing?.materials?.associateBy { it.ingredientId }.orEmpty()
        val materials = reqs.map { row ->
            val prev = existingMatByIng[row.ingredientId]
            StoredProductionMaterial(
                id = prev?.id ?: "pm-${UUID.randomUUID().toString().take(8)}",
                productionBatchId = batchId,
                ingredientId = row.ingredientId,
                ingredientNameSnapshot = row.ingredientName,
                baseUnit = row.baseUnit,
                plannedQuantity = row.totalRequired.scale4(),
                allocatedQuantity = prev?.allocatedQuantity ?: "0.0000",
                issuedQuantity = prev?.issuedQuantity ?: "0.0000",
                actualQuantity = prev?.actualQuantity ?: "0.0000",
                returnedQuantity = prev?.returnedQuantity ?: "0.0000",
                wasteQuantity = prev?.wasteQuantity ?: "0.0000",
                unitCostSnapshot = prev?.unitCostSnapshot ?: row.averageCost.scale2(),
                totalCost = prev?.totalCost ?: "0.00",
            )
        }
        val updatedBatches = if (existing == null) {
            val bNumber = "PRD-${orderDto.orderNumber.removePrefix("CAT-")}"
            val batch = StoredProductionBatch(
                id = batchId,
                batchNumber = bNumber,
                cateringOrderId = orderDto.id,
                productionDate = productionDate.ifBlank { orderDto.eventDate },
                plannedPortions = orderDto.totalPortions,
                productionStatus = ProductionStatus.PLANNED.apiValue,
                supervisorId = "u-warung",
                notes = notes.trim(),
                materials = materials,
            )
            listOf(batch) + snap.productionBatches
        } else {
            snap.productionBatches.map {
                if (it.id == existing.id) {
                    it.copy(
                        productionDate = productionDate.ifBlank { it.productionDate },
                        plannedPortions = orderDto.totalPortions,
                        notes = notes.trim().ifBlank { it.notes },
                        materials = materials,
                    )
                } else it
            }
        }
        persistLocked(snap.copy(productionBatches = updatedBatches))
    }

    suspend fun allocateBatchMaterials(batchId: String): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val batch = snap.productionBatches.firstOrNull { it.id == batchId }
            ?: throw IllegalArgumentException("Batch produksi tidak ditemukan.")
        require(batch.productionStatus != ProductionStatus.CANCELLED.apiValue) { "Batch sudah dibatalkan." }

        val ingStockMap = snap.ingredients.associate { it.id to it.currentStock.bd() }
        // Compute allocations already held by OTHER active batches
        val activeOrderIds = snap.cateringOrders
            .filter { CateringOrderStatus.fromApi(it.orderStatus).isActiveOrder }
            .map { it.id }.toSet()
        val otherAlloc = HashMap<String, BigDecimal>()
        for (b in snap.productionBatches) {
            if (b.id == batchId || b.productionStatus == ProductionStatus.CANCELLED.apiValue || b.cateringOrderId !in activeOrderIds) continue
            for (m in b.materials) {
                val held = (m.allocatedQuantity.bd() - m.issuedQuantity.bd()).max(BigDecimal.ZERO)
                if (held > BigDecimal.ZERO) {
                    otherAlloc[m.ingredientId] = (otherAlloc[m.ingredientId] ?: BigDecimal.ZERO) + held
                }
            }
        }

        val updatedMaterials = batch.materials.map { m ->
            val planned = m.plannedQuantity.bd()
            val issued = m.issuedQuantity.bd()
            val physical = ingStockMap[m.ingredientId] ?: BigDecimal.ZERO
            val availableForBatch = (physical - (otherAlloc[m.ingredientId] ?: BigDecimal.ZERO)).max(BigDecimal.ZERO)
            val neededRemaining = (planned - issued).max(BigDecimal.ZERO)
            val targetAlloc = issued + neededRemaining.min(availableForBatch)
            m.copy(allocatedQuantity = targetAlloc.scale4())
        }
        val updatedBatches = snap.productionBatches.map {
            if (it.id == batchId) it.copy(
                productionStatus = if (it.productionStatus == ProductionStatus.PLANNED.apiValue) ProductionStatus.PREPARING.apiValue else it.productionStatus,
                materials = updatedMaterials,
            ) else it
        }
        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "ALLOCATE_PRODUCTION_STOCK",
            entityType = "production_batches",
            createdAt = Formatters.nowJakartaIso(),
            newValueSummary = "Alokasi stok untuk ${batch.batchNumber} (${updatedMaterials.size} bahan)",
        )
        persistLocked(snap.copy(productionBatches = updatedBatches, auditLogs = listOf(audit) + snap.auditLogs))
    }

    suspend fun issueProductionMaterial(
        batchId: String,
        ingredientId: String,
        quantity: BigDecimal,
        note: String = "",
    ): Result<Unit> = withLock {
        require(quantity > BigDecimal.ZERO) { "Jumlah bahan keluar harus lebih dari 0." }
        val snap = getSnapshotLocked()
        val batch = snap.productionBatches.firstOrNull { it.id == batchId }
            ?: throw IllegalArgumentException("Batch produksi tidak ditemukan.")
        val ingMap = snap.ingredients.associateBy { it.id }.toMutableMap()
        val ing = ingMap[ingredientId] ?: throw IllegalArgumentException("Bahan tidak ditemukan.")
        val currentStock = ing.currentStock.bd()
        require(currentStock >= quantity) {
            "Stok fisik ${ing.name} tidak cukup (sisa ${Formatters.formatStock(currentStock, ing.baseUnit)}, butuh ${Formatters.formatStock(quantity, ing.baseUnit)})."
        }

        val nowTs = Formatters.nowJakartaIso()
        val unitCost = ing.averageCost.bd()
        ingMap[ingredientId] = ing.copy(currentStock = (currentStock - quantity).scale4())

        val movement = StoredStockMovement(
            id = "sm-${UUID.randomUUID().toString().take(8)}",
            ingredientId = ingredientId,
            userId = "u-warung",
            movementType = StockMovementType.PRODUCTION_ISSUE.apiValue,
            quantity = (-quantity).scale4(),
            unitCost = unitCost.scale2(),
            referenceType = "production_batch",
            referenceId = batchId,
            note = note.trim().ifBlank { "Keluar produksi ${batch.batchNumber}" },
            createdAt = nowTs,
        )

        val updatedMaterials = batch.materials.map { m ->
            if (m.ingredientId == ingredientId) {
                val newIssued = m.issuedQuantity.bd() + quantity
                val newAlloc = m.allocatedQuantity.bd().max(newIssued)
                val netUsed = (newIssued - m.returnedQuantity.bd()).max(BigDecimal.ZERO)
                val totalCost = (netUsed + m.wasteQuantity.bd()).multiply(unitCost)
                m.copy(
                    allocatedQuantity = newAlloc.scale4(),
                    issuedQuantity = newIssued.scale4(),
                    actualQuantity = netUsed.scale4(),
                    unitCostSnapshot = unitCost.scale2(),
                    totalCost = totalCost.scale2(),
                )
            } else m
        }
        val updatedBatches = snap.productionBatches.map {
            if (it.id == batchId) it.copy(
                productionStatus = if (it.productionStatus == ProductionStatus.PLANNED.apiValue || it.productionStatus == ProductionStatus.PREPARING.apiValue) {
                    ProductionStatus.IN_PROGRESS.apiValue
                } else it.productionStatus,
                startedAt = it.startedAt ?: nowTs,
                materials = updatedMaterials,
            ) else it
        }
        persistLocked(
            snap.copy(
                ingredients = snap.ingredients.map { ingMap[it.id] ?: it },
                stockMovements = listOf(movement) + snap.stockMovements,
                productionBatches = updatedBatches,
            )
        )
    }

    suspend fun returnProductionMaterial(
        batchId: String,
        ingredientId: String,
        quantity: BigDecimal,
        note: String = "",
    ): Result<Unit> = withLock {
        require(quantity > BigDecimal.ZERO) { "Jumlah retur bahan harus lebih dari 0." }
        val snap = getSnapshotLocked()
        val batch = snap.productionBatches.firstOrNull { it.id == batchId }
            ?: throw IllegalArgumentException("Batch produksi tidak ditemukan.")
        val mat = batch.materials.firstOrNull { it.ingredientId == ingredientId }
            ?: throw IllegalArgumentException("Bahan tidak ada pada batch ini.")
        val maxReturn = (mat.issuedQuantity.bd() - mat.returnedQuantity.bd()).max(BigDecimal.ZERO)
        require(quantity <= maxReturn) {
            "Retur melebihi bahan yang sudah dikeluarkan (${Formatters.formatStock(maxReturn, mat.baseUnit)})."
        }

        val ingMap = snap.ingredients.associateBy { it.id }.toMutableMap()
        val ing = ingMap[ingredientId] ?: throw IllegalArgumentException("Bahan tidak ditemukan.")
        val nowTs = Formatters.nowJakartaIso()
        val costSnapshot = mat.unitCostSnapshot.bd().takeIf { it > BigDecimal.ZERO } ?: ing.averageCost.bd()

        ingMap[ingredientId] = ing.copy(currentStock = (ing.currentStock.bd() + quantity).scale4())
        val movement = StoredStockMovement(
            id = "sm-${UUID.randomUUID().toString().take(8)}",
            ingredientId = ingredientId,
            userId = "u-warung",
            movementType = StockMovementType.PRODUCTION_RETURN.apiValue,
            quantity = quantity.scale4(),
            unitCost = costSnapshot.scale2(),
            referenceType = "production_batch",
            referenceId = batchId,
            note = note.trim().ifBlank { "Sisa produksi kembali ${batch.batchNumber}" },
            createdAt = nowTs,
        )
        val updatedMaterials = batch.materials.map { m ->
            if (m.ingredientId == ingredientId) {
                val newReturned = m.returnedQuantity.bd() + quantity
                val netUsed = (m.issuedQuantity.bd() - newReturned).max(BigDecimal.ZERO)
                val totalCost = (netUsed + m.wasteQuantity.bd()).multiply(costSnapshot)
                m.copy(
                    returnedQuantity = newReturned.scale4(),
                    actualQuantity = netUsed.scale4(),
                    totalCost = totalCost.scale2(),
                )
            } else m
        }
        val updatedBatches = snap.productionBatches.map {
            if (it.id == batchId) it.copy(materials = updatedMaterials) else it
        }
        persistLocked(
            snap.copy(
                ingredients = snap.ingredients.map { ingMap[it.id] ?: it },
                stockMovements = listOf(movement) + snap.stockMovements,
                productionBatches = updatedBatches,
            )
        )
    }

    suspend fun recordProductionWaste(
        batchId: String,
        ingredientId: String,
        quantity: BigDecimal,
        note: String = "",
    ): Result<Unit> = withLock {
        require(quantity > BigDecimal.ZERO) { "Jumlah waste harus lebih dari 0." }
        val snap = getSnapshotLocked()
        val batch = snap.productionBatches.firstOrNull { it.id == batchId }
            ?: throw IllegalArgumentException("Batch produksi tidak ditemukan.")
        val ing = snap.ingredients.firstOrNull { it.id == ingredientId }
            ?: throw IllegalArgumentException("Bahan tidak ditemukan.")
        val nowTs = Formatters.nowJakartaIso()
        val costSnapshot = ing.averageCost.bd()

        val movement = StoredStockMovement(
            id = "sm-${UUID.randomUUID().toString().take(8)}",
            ingredientId = ingredientId,
            userId = "u-warung",
            movementType = StockMovementType.WASTE.apiValue,
            quantity = (-quantity).scale4(),
            unitCost = costSnapshot.scale2(),
            referenceType = "production_waste",
            referenceId = batchId,
            note = note.trim().ifBlank { "Susut / waste produksi ${batch.batchNumber}" },
            createdAt = nowTs,
        )
        val updatedMaterials = batch.materials.map { m ->
            if (m.ingredientId == ingredientId) {
                val newWaste = m.wasteQuantity.bd() + quantity
                val netUsed = m.actualQuantity.bd().takeIf { it > BigDecimal.ZERO }
                    ?: (m.issuedQuantity.bd() - m.returnedQuantity.bd()).max(BigDecimal.ZERO)
                val unit = m.unitCostSnapshot.bd().takeIf { it > BigDecimal.ZERO } ?: costSnapshot
                m.copy(
                    wasteQuantity = newWaste.scale4(),
                    totalCost = (netUsed + newWaste).multiply(unit).scale2(),
                )
            } else m
        }
        val updatedBatches = snap.productionBatches.map {
            if (it.id == batchId) it.copy(materials = updatedMaterials) else it
        }
        val updatedIngredients = snap.ingredients.map {
            if (it.id == ingredientId) {
                it.copy(currentStock = (it.currentStock.bd() - quantity).max(BigDecimal.ZERO).scale4())
            } else it
        }
        persistLocked(
            snap.copy(
                ingredients = updatedIngredients,
                stockMovements = listOf(movement) + snap.stockMovements,
                productionBatches = updatedBatches,
            )
        )
    }

    suspend fun updateProductionStatus(
        batchId: String,
        newStatus: ProductionStatus,
        actualPortions: Int,
        notes: String = "",
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val updatedBatches = snap.productionBatches.map { b ->
            if (b.id == batchId) {
                b.copy(
                    productionStatus = newStatus.apiValue,
                    actualPortions = if (actualPortions > 0) actualPortions else b.actualPortions,
                    startedAt = if (newStatus == ProductionStatus.IN_PROGRESS && b.startedAt == null) nowTs else b.startedAt,
                    completedAt = if (newStatus == ProductionStatus.COMPLETED) nowTs else b.completedAt,
                    notes = notes.trim().ifBlank { b.notes },
                )
            } else b
        }
        persistLocked(snap.copy(productionBatches = updatedBatches))
    }

    // ─── Deliveries ───────────────────────────────────────────────────────────

    suspend fun saveDelivery(
        existingId: String?,
        orderId: String,
        deliveryDate: String,
        deliveryTime: String,
        recipientName: String,
        recipientPhone: String,
        deliveryAddress: String,
        driverName: String,
        vehicleDescription: String,
        deliveryFeeActual: BigDecimal,
        notes: String,
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val order = snap.cateringOrders.firstOrNull { it.id == orderId }
            ?: throw IllegalArgumentException("Order catering tidak ditemukan.")
        val delId = existingId?.takeIf { it.isNotBlank() } ?: "del-${UUID.randomUUID().toString().take(8)}"
        val updated = if (existingId.isNullOrBlank()) {
            val number = "KRM-${order.orderNumber.removePrefix("CAT-")}-${(snap.deliveries.count { it.cateringOrderId == orderId } + 1)}"
            val items = order.items.map {
                StoredDeliveryItem(
                    id = "deli-${UUID.randomUUID().toString().take(8)}",
                    deliveryId = delId,
                    cateringOrderItemId = it.id,
                    itemNameSnapshot = it.itemNameSnapshot,
                    plannedQuantity = it.quantityPortions,
                    deliveredQuantity = 0,
                    returnedQuantity = 0,
                )
            }
            val del = StoredDelivery(
                id = delId,
                cateringOrderId = order.id,
                deliveryNumber = number,
                deliveryDate = deliveryDate.ifBlank { order.eventDate },
                deliveryTime = deliveryTime.ifBlank { order.eventTime },
                recipientName = recipientName.trim().ifBlank { order.contactPerson },
                recipientPhone = recipientPhone.trim().ifBlank { order.contactPhone },
                deliveryAddress = deliveryAddress.trim().ifBlank { order.eventAddress },
                driverName = driverName.trim(),
                vehicleDescription = vehicleDescription.trim(),
                deliveryStatus = DeliveryStatus.SCHEDULED.apiValue,
                deliveryFeeActual = deliveryFeeActual.max(BigDecimal.ZERO).scale2(),
                notes = notes.trim(),
                items = items,
            )
            listOf(del) + snap.deliveries
        } else {
            snap.deliveries.map {
                if (it.id == existingId) {
                    it.copy(
                        deliveryDate = deliveryDate.ifBlank { it.deliveryDate },
                        deliveryTime = deliveryTime.ifBlank { it.deliveryTime },
                        recipientName = recipientName.trim().ifBlank { it.recipientName },
                        recipientPhone = recipientPhone.trim().ifBlank { it.recipientPhone },
                        deliveryAddress = deliveryAddress.trim().ifBlank { it.deliveryAddress },
                        driverName = driverName.trim(),
                        vehicleDescription = vehicleDescription.trim(),
                        deliveryFeeActual = deliveryFeeActual.max(BigDecimal.ZERO).scale2(),
                        notes = notes.trim(),
                    )
                } else it
            }
        }
        persistLocked(snap.copy(deliveries = updated))
    }

    suspend fun updateDeliveryStatus(
        deliveryId: String,
        newStatus: DeliveryStatus,
        proofUrl: String? = null,
        deliveredCounts: Map<String, Int> = emptyMap(),
        notes: String = "",
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val nowTs = Formatters.nowJakartaIso()
        val updated = snap.deliveries.map { d ->
            if (d.id == deliveryId) {
                val updatedItems = d.items.map { item ->
                    val newDel = deliveredCounts[item.id]
                        ?: if (newStatus == DeliveryStatus.DELIVERED && item.deliveredQuantity == 0) item.plannedQuantity else item.deliveredQuantity
                    item.copy(deliveredQuantity = newDel.coerceAtLeast(0))
                }
                d.copy(
                    deliveryStatus = newStatus.apiValue,
                    proofUrl = proofUrl ?: d.proofUrl,
                    receivedAt = if (newStatus == DeliveryStatus.DELIVERED) (d.receivedAt ?: nowTs) else d.receivedAt,
                    notes = notes.trim().ifBlank { d.notes },
                    items = updatedItems,
                )
            } else d
        }
        persistLocked(snap.copy(deliveries = updated))
    }

    suspend fun updateCateringOrder(
        orderId: String,
        eventDate: String,
        eventTime: String,
        eventName: String,
        eventAddress: String,
        contactPerson: String,
        contactPhone: String,
        items: List<CateringOrderItem>,
        discountAmount: BigDecimal,
        deliveryFee: BigDecimal,
        additionalFee: BigDecimal,
        notes: String,
    ): Result<Unit> = withLock {
        val snap = getSnapshotLocked()
        val targetOrder = snap.cateringOrders.firstOrNull { it.id == orderId }
            ?: throw IllegalArgumentException("Order catering tidak ditemukan.")
        val status = CateringOrderStatus.fromApi(targetOrder.orderStatus)
        require(status != CateringOrderStatus.CANCELLED) { "Tidak dapat mengedit order yang sudah dibatalkan." }

        require(eventName.trim().length >= 2) { "Nama acara wajib diisi." }
        require(eventDate.length == 10) { "Tanggal acara tidak valid (YYYY-MM-DD)." }
        require(items.isNotEmpty()) { "Tambahkan minimal 1 item paket atau menu." }
        require(items.all { it.quantityPortions > 0 }) { "Jumlah porsi harus lebih dari 0." }

        val nowTs = Formatters.nowJakartaIso()
        val totals = CateringEngine.calculateOrderTotals(items, discountAmount, deliveryFee, additionalFee)
        val storedItems = items.map { item ->
            val sub = item.unitPrice.max(BigDecimal.ZERO)
                .multiply(BigDecimal(item.quantityPortions))
                .setScale(2, RoundingMode.HALF_UP)
            StoredCateringOrderItem(
                id = item.id.ifBlank { "coi-${UUID.randomUUID().toString().take(8)}" },
                cateringOrderId = orderId,
                packageId = item.packageId,
                menuId = item.menuId,
                itemNameSnapshot = item.itemNameSnapshot.trim(),
                quantityPortions = item.quantityPortions,
                unitPrice = item.unitPrice.max(BigDecimal.ZERO).scale2(),
                subtotal = sub.scale2(),
                notes = item.notes.trim(),
            )
        }

        val updatedOrders = snap.cateringOrders.map { o ->
            if (o.id == orderId) {
                o.copy(
                    eventDate = eventDate,
                    eventTime = eventTime.ifBlank { "11:00" },
                    eventName = eventName.trim(),
                    eventAddress = eventAddress.trim().ifBlank { o.eventAddress },
                    contactPerson = contactPerson.trim().ifBlank { o.contactPerson },
                    contactPhone = contactPhone.trim().ifBlank { o.contactPhone },
                    totalPortions = totals.totalPortions,
                    subtotal = totals.subtotal.scale2(),
                    discountAmount = totals.discountAmount.scale2(),
                    deliveryFee = totals.deliveryFee.scale2(),
                    additionalFee = totals.additionalFee.scale2(),
                    grandTotal = totals.grandTotal.scale2(),
                    notes = notes.trim(),
                    updatedAt = nowTs,
                    items = storedItems,
                )
            } else o
        }

        val audit = StoredAuditLog(
            id = "aud-${UUID.randomUUID().toString().take(8)}",
            action = "UPDATE_CATERING_ORDER",
            entityType = "catering_orders",
            createdAt = nowTs,
            newValueSummary = "Edit order ${targetOrder.orderNumber}: ${totals.totalPortions} porsi (${Formatters.formatRupiah(totals.grandTotal)})",
        )
        persistLocked(
            snap.copy(
                cateringOrders = updatedOrders,
                auditLogs = listOf(audit) + snap.auditLogs,
            )
        )
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun nextOrderNumber(snap: LocalStoreSnapshot, date: String): String {
        val prefix = "CAT-${date.replace("-", "")}-"
        var maxSeq = 0
        for (o in snap.cateringOrders) {
            if (o.orderNumber.startsWith(prefix)) {
                val parsed = o.orderNumber.removePrefix(prefix).toIntOrNull()
                if (parsed != null && parsed > maxSeq) maxSeq = parsed
            }
        }
        return "$prefix${(maxSeq + 1).toString().padStart(4, '0')}"
    }

    private fun String.bd(): BigDecimal = toBigDecimalOrNull() ?: BigDecimal.ZERO
    private fun BigDecimal.scale2(): String = setScale(2, RoundingMode.HALF_UP).toPlainString()
    private fun BigDecimal.scale4(): String = setScale(4, RoundingMode.HALF_UP).toPlainString()
}
