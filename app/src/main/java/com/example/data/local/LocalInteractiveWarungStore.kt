package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.data.remote.CompleteSaleResponse
import com.example.data.repository.WarungDataSource
import com.example.domain.AccountType
import com.example.domain.AccountingType
import com.example.domain.AuditLogEntry
import com.example.domain.BusinessSettings
import com.example.domain.CartItem
import com.example.domain.CashAccountBalance
import com.example.domain.CashClosing
import com.example.domain.CashTransaction
import com.example.domain.ExpenseCategory
import com.example.domain.ExpenseRecord
import com.example.domain.FinancialReport
import com.example.domain.Ingredient
import com.example.domain.IngredientCategory
import com.example.domain.MenuCategory
import com.example.domain.MenuItem
import com.example.domain.MenuRecipeItem
import com.example.domain.PaymentMethod
import com.example.domain.PaymentRecord
import com.example.domain.PaymentSplit
import com.example.domain.PurchaseItemDraft
import com.example.domain.PurchaseRecord
import com.example.domain.QrisSettlement
import com.example.domain.SaleItemRecord
import com.example.domain.SaleRecord
import com.example.domain.StaffProfile
import com.example.domain.StockMovement
import com.example.domain.StockMovementType
import com.example.domain.TopMenuStat
import com.example.core.CateringEngine
import com.example.domain.BusinessUnit
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringInitialPaymentMode
import com.example.domain.CateringPackage
import com.example.domain.CateringPackageItem
import com.example.domain.CateringPackageType
import com.example.domain.CateringPayment
import com.example.domain.CateringQuotation
import com.example.domain.CombinedBusinessReport
import com.example.domain.Customer
import com.example.domain.CustomerType
import com.example.domain.Delivery
import com.example.domain.DeliveryStatus
import com.example.domain.ExpenseScope
import com.example.domain.ProductionBatch
import com.example.domain.ProductionStatus
import com.example.domain.Recipe
import com.example.domain.RecipeItemDetail
import com.example.domain.UserRole
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

private val Context.localPreviewDataStore by preferencesDataStore(name = "warungku_local_preview_store")

class LocalInteractiveWarungStore(
    private val context: Context,
) : WarungDataSource {

    private val mutex = Mutex()
    private val moshi = Moshi.Builder().build()
    private val snapshotAdapter = moshi.adapter(LocalStoreSnapshot::class.java)
    private val snapshotKey = stringPreferencesKey("snapshot_json_v2")

    @Volatile
    private var cachedSnapshot: LocalStoreSnapshot? = null

    private val cateringOps = LocalCateringStoreOps(
        getSnapshotLocked = { getSnapshotLocked() },
        persistLocked = { persistLocked(it) },
        withLock = { block -> mutex.withLock { runCatching { block() } } },
        resolveAccountId = { snap, method -> resolveAccountIdForPayment(snap, method) },
    )

    data class LocalStoreBundle(
        val settings: BusinessSettings,
        val balances: List<CashAccountBalance>,
        val menuCategories: List<MenuCategory>,
        val menus: List<MenuItem>,
        val ingredientCategories: List<IngredientCategory>,
        val ingredients: List<Ingredient>,
        val recipes: List<MenuRecipeItem>,
        val expenseCategories: List<ExpenseCategory>,
        val sales: List<SaleRecord>,
        val movements: List<StockMovement>,
        val purchases: List<PurchaseRecord>,
        val expenses: List<ExpenseRecord>,
        val cashTransactions: List<CashTransaction>,
        val settlements: List<QrisSettlement>,
        val closings: List<CashClosing>,
        val auditLogs: List<AuditLogEntry>,
        val periodReports: Map<String, FinancialReport>,
        val customers: List<Customer> = emptyList(),
        val cateringPackages: List<CateringPackage> = emptyList(),
        val advancedRecipes: List<Recipe> = emptyList(),
        val cateringOrders: List<CateringOrder> = emptyList(),
        val cateringQuotations: List<CateringQuotation> = emptyList(),
        val cateringPayments: List<CateringPayment> = emptyList(),
        val productionBatches: List<ProductionBatch> = emptyList(),
        val deliveries: List<Delivery> = emptyList(),
        val combinedReports: Map<String, CombinedBusinessReport> = emptyMap(),
    )

    suspend fun loadAllBundle(
        periodRanges: List<Triple<String, String, String>>,
    ): Result<LocalStoreBundle> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            withContext(Dispatchers.Default) {
                val settings = snap.businessSettings.let { s ->
                    BusinessSettings(
                        id = s.id,
                        businessName = s.businessName,
                        businessAddress = s.businessAddress,
                        timezone = s.timezone,
                        currency = s.currency,
                        autoDeductRecipeStock = s.autoDeductRecipeStock,
                    )
                }
                val balances = computeAccountBalances(snap)
                val menuCats = snap.menuCategories.sortedBy { it.sortOrder }.map {
                    MenuCategory(it.id, it.name, it.sortOrder, it.isActive)
                }
                val menus = snap.menus.map {
                    MenuItem(
                        id = it.id,
                        categoryId = it.categoryId,
                        name = it.name,
                        price = it.price.bd(),
                        costEstimate = it.costEstimate.bd(),
                        imageUrl = it.imageUrl,
                        isActive = it.isActive,
                    )
                }
                val ingCats = snap.ingredientCategories.map { IngredientCategory(it.id, it.name, it.isActive) }
                val ingredients = snap.ingredients.map {
                    Ingredient(
                        id = it.id,
                        categoryId = it.categoryId,
                        name = it.name,
                        baseUnit = it.baseUnit,
                        currentStock = it.currentStock.bd(),
                        minimumStock = it.minimumStock.bd(),
                        averageCost = it.averageCost.bd(),
                        isActive = it.isActive,
                    )
                }
                val ingMap = HashMap<String, Ingredient>(ingredients.size)
                for (ing in ingredients) ingMap[ing.id] = ing
                val recipes = snap.menuRecipes.mapNotNull { rec ->
                    val ing = ingMap[rec.ingredientId] ?: return@mapNotNull null
                    MenuRecipeItem(
                        id = rec.id,
                        menuId = rec.menuId,
                        ingredientId = rec.ingredientId,
                        ingredientName = ing.name,
                        baseUnit = ing.baseUnit,
                        ingredientAverageCost = ing.averageCost,
                        qtyRequired = rec.qtyRequired.bd(),
                    )
                }
                val expCats = snap.expenseCategories.map {
                    ExpenseCategory(it.id, it.name, AccountingType.fromApi(it.accountingType), it.isActive)
                }
                val sales = snap.sales.map { s ->
                    SaleRecord(
                        id = s.id,
                        invoiceNumber = s.invoiceNumber,
                        userId = s.userId,
                        businessDate = s.businessDate,
                        subtotal = s.subtotal.bd(),
                        discount = s.discount.bd(),
                        total = s.total.bd(),
                        cogsTotal = s.cogsTotal.bd(),
                        cogsSource = s.cogsSource,
                        status = s.status,
                        note = s.note,
                        createdAt = s.createdAt,
                        voidReason = s.voidReason,
                        items = s.items.map {
                            SaleItemRecord(
                                id = it.id,
                                menuNameSnapshot = it.menuNameSnapshot,
                                qty = it.qty,
                                priceSnapshot = it.priceSnapshot.bd(),
                                discount = it.discount.bd(),
                                lineTotal = it.lineTotal.bd(),
                                menuId = it.menuId,
                            )
                        },
                        payments = s.payments.map {
                            PaymentRecord(
                                id = it.id,
                                paymentMethod = PaymentMethod.fromApi(it.paymentMethod),
                                amount = it.amount.bd(),
                                status = it.status,
                                referenceNumber = it.referenceNumber,
                            )
                        },
                    )
                }
                val movements = snap.stockMovements.map {
                    StockMovement(
                        id = it.id,
                        ingredientId = it.ingredientId,
                        userId = it.userId,
                        movementType = StockMovementType.fromApi(it.movementType),
                        quantity = it.quantity.bd(),
                        unitCost = it.unitCost.bd(),
                        referenceType = it.referenceType,
                        note = it.note,
                        createdAt = it.createdAt,
                    )
                }
                val purchases = snap.purchases.map {
                    PurchaseRecord(
                        id = it.id,
                        purchaseNumber = it.purchaseNumber,
                        purchaseDate = it.purchaseDate,
                        supplierName = it.supplierName,
                        totalAmount = it.totalAmount.bd(),
                        paymentStatus = it.paymentStatus,
                        note = it.note,
                        createdAt = it.createdAt,
                        businessUnit = BusinessUnit.fromApi(it.businessUnit),
                        cateringOrderId = it.cateringOrderId,
                        productionBatchId = it.productionBatchId,
                        purchasePurpose = it.purchasePurpose,
                    )
                }
                val expenses = snap.expenses.map {
                    ExpenseRecord(
                        id = it.id,
                        categoryId = it.categoryId,
                        amount = it.amount.bd(),
                        paymentMethod = it.paymentMethod,
                        paymentStatus = it.paymentStatus,
                        cashAccountId = it.cashAccountId,
                        expenseDate = it.expenseDate,
                        note = it.note,
                        receiptUrl = it.receiptUrl,
                        createdAt = it.createdAt,
                        businessUnit = BusinessUnit.fromApi(it.businessUnit),
                        cateringOrderId = it.cateringOrderId,
                        productionBatchId = it.productionBatchId,
                        expenseScope = ExpenseScope.fromApi(it.expenseScope),
                        expenseType = it.expenseType,
                    )
                }
                val cashTx = snap.cashTransactions.map {
                    CashTransaction(
                        id = it.id,
                        cashAccountId = it.cashAccountId,
                        transactionType = it.transactionType,
                        amount = it.amount.bd(),
                        referenceType = it.referenceType,
                        transactionDate = it.transactionDate,
                        note = it.note,
                        createdAt = it.createdAt,
                    )
                }
                val settlements = snap.qrisSettlements.map {
                    QrisSettlement(
                        id = it.id,
                        sourceAccountId = it.sourceAccountId,
                        destinationAccountId = it.destinationAccountId,
                        grossAmount = it.grossAmount.bd(),
                        feeAmount = it.feeAmount.bd(),
                        netAmount = it.netAmount.bd(),
                        settlementDate = it.settlementDate,
                        referenceNumber = it.referenceNumber,
                        note = it.note,
                    )
                }
                val closings = snap.cashClosings.map {
                    CashClosing(
                        id = it.id,
                        businessDate = it.businessDate,
                        openingCash = it.openingCash.bd(),
                        expectedCash = it.expectedCash.bd(),
                        actualCash = it.actualCash.bd(),
                        difference = it.difference.bd(),
                        note = it.note,
                        closedAt = it.closedAt,
                    )
                }
                val auditLogs = snap.auditLogs.map {
                    AuditLogEntry(it.id, it.action, it.entityType, it.createdAt, it.newValueSummary)
                }
                val periodReports = computeMultiPeriodReports(snap, periodRanges)
                val customers = cateringOps.mapCustomers(snap)
                val cateringPackages = cateringOps.mapPackages(snap)
                val advancedRecipes = cateringOps.mapRecipes(snap, ingMap)
                val cateringOrders = cateringOps.mapOrders(snap)
                val cateringQuotations = cateringOps.mapQuotations(snap)
                val cateringPayments = cateringOps.mapPayments(snap)
                val productionBatches = cateringOps.mapProductionBatches(snap)
                val deliveries = cateringOps.mapDeliveries(snap)
                val combinedReports = periodRanges.associate { (key, start, end) ->
                    key to CateringEngine.calculateCombinedBusinessReport(
                        startDate = start,
                        endDate = end,
                        sales = sales,
                        cateringOrders = cateringOrders,
                        cateringPayments = cateringPayments,
                        productionBatches = productionBatches,
                        expenses = expenses,
                        expenseCategories = expCats,
                        purchases = purchases,
                    )
                }
                LocalStoreBundle(
                    settings = settings,
                    balances = balances,
                    menuCategories = menuCats,
                    menus = menus,
                    ingredientCategories = ingCats,
                    ingredients = ingredients,
                    recipes = recipes,
                    expenseCategories = expCats,
                    sales = sales,
                    movements = movements,
                    purchases = purchases,
                    expenses = expenses,
                    cashTransactions = cashTx,
                    settlements = settlements,
                    closings = closings,
                    auditLogs = auditLogs,
                    periodReports = periodReports,
                    customers = customers,
                    cateringPackages = cateringPackages,
                    advancedRecipes = advancedRecipes,
                    cateringOrders = cateringOrders,
                    cateringQuotations = cateringQuotations,
                    cateringPayments = cateringPayments,
                    productionBatches = productionBatches,
                    deliveries = deliveries,
                    combinedReports = combinedReports,
                )
            }
        }
    }

    private suspend fun getSnapshotLocked(): LocalStoreSnapshot {
        cachedSnapshot?.let { return it }
        val prefs = context.localPreviewDataStore.data.first()
        val raw = prefs[snapshotKey]
        val loaded = if (!raw.isNullOrBlank()) {
            withContext(Dispatchers.Default) {
                runCatching { snapshotAdapter.fromJson(raw) }.getOrNull()
            }
        } else null
        val rawResolved = loaded ?: LocalPreviewSeedFactory.createInitialSeed().also { seed ->
            persistLocked(seed)
        }
        val normalizedSettings = if (
            rawResolved.businessSettings.businessName == "Warung Makan Sederhana WarungKu" ||
            rawResolved.businessSettings.businessName == "WarungKu"
        ) {
            rawResolved.businessSettings.copy(businessName = "Warung Tiga Siti")
        } else {
            rawResolved.businessSettings
        }
        val normalizedAccounts = rawResolved.cashAccounts.map { acc ->
            when (acc.accountType.lowercase(Locale.ROOT)) {
                "cash" -> if (acc.name == "Kas Tunai Laci" || acc.name == "Kas Tunai") acc.copy(name = "Uang Cash") else acc
                "qris_clearing" -> if (acc.name == "QRIS Clearing" || acc.name == "QRIS Belum Cair") acc.copy(name = "Qris") else acc
                "bank" -> if (acc.name == "Bank BCA Warung" || acc.name == "Rekening Bank") acc.copy(name = "Transfer") else acc
                else -> acc
            }
        }
        val normalizedExpenseCats = rawResolved.expenseCategories.map { cat ->
            when (cat.id) {
                "expcat-mdr" -> if (cat.name == "Biaya Admin Qris") cat.copy(name = "Potongan Qris") else cat
                "expcat-equity" -> if (cat.name == "Tambah Modal Usaha") cat.copy(name = "Tambah Modal") else cat
                "expcat-draw" -> if (cat.name == "Tarik Dana Usaha") cat.copy(name = "Ambil Uang") else cat
                "expcat-payable" -> if (cat.name == "Pelunasan Utang Usaha") cat.copy(name = "Bayar Bon Belanja") else cat
                else -> cat
            }
        }
        val needsPackageMigration = rawResolved.cateringPackageSeedVersion < CateringPackageSeed.CURRENT_SEED_VERSION
        val resolved = rawResolved.copy(
            businessSettings = normalizedSettings,
            cashAccounts = normalizedAccounts,
            expenseCategories = normalizedExpenseCats,
            cateringPackages = if (needsPackageMigration) {
                CateringPackageSeed.createPriceListPackages()
            } else {
                rawResolved.cateringPackages
            },
            cateringPackageSeedVersion = if (needsPackageMigration) {
                CateringPackageSeed.CURRENT_SEED_VERSION
            } else {
                rawResolved.cateringPackageSeedVersion
            },
        )
        if (needsPackageMigration) {
            persistLocked(resolved)
        } else {
            cachedSnapshot = resolved
        }
        return resolved
    }

    private suspend fun persistLocked(snapshot: LocalStoreSnapshot) {
        cachedSnapshot = snapshot
        val json = withContext(Dispatchers.Default) {
            snapshotAdapter.toJson(snapshot)
        }
        withContext(Dispatchers.IO) {
            context.localPreviewDataStore.edit { prefs ->
                prefs[snapshotKey] = json
            }
        }
    }

    suspend fun resetToSeed(): Result<Unit> = mutex.withLock {
        runCatching {
            val fresh = LocalPreviewSeedFactory.createInitialSeed()
            persistLocked(fresh)
        }
    }

    override suspend fun listStaffProfiles(): Result<List<StaffProfile>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().staffProfiles.filter { it.isActive }.map {
                StaffProfile(
                    id = it.id,
                    name = it.name,
                    email = it.email,
                    phone = it.phone,
                    role = UserRole.fromApi(it.role),
                    isActive = it.isActive,
                )
            }
        }
    }

    override suspend fun getBusinessSettings(): Result<BusinessSettings?> = mutex.withLock {
        runCatching {
            val s = getSnapshotLocked().businessSettings
            BusinessSettings(
                id = s.id,
                businessName = s.businessName,
                businessAddress = s.businessAddress,
                timezone = s.timezone,
                currency = s.currency,
                autoDeductRecipeStock = s.autoDeductRecipeStock,
            )
        }
    }

    override suspend fun updateBusinessSettings(
        id: String,
        businessName: String,
        businessAddress: String,
        autoDeductRecipeStock: Boolean,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val updatedSettings = snap.businessSettings.copy(
                businessName = businessName.trim(),
                businessAddress = businessAddress.trim(),
                autoDeductRecipeStock = autoDeductRecipeStock,
            )
            val log = StoredAuditLog(
                id = UUID.randomUUID().toString(),
                action = "UPDATE_SETTINGS",
                entityType = "business_settings",
                createdAt = nowJakartaIso(),
                newValueSummary = "Warung: ${updatedSettings.businessName}, Kurangi bahan otomatis: $autoDeductRecipeStock",
            )
            persistLocked(snap.copy(businessSettings = updatedSettings, auditLogs = listOf(log) + snap.auditLogs))
        }
    }

    override suspend fun getAccountBalances(): Result<List<CashAccountBalance>> = mutex.withLock {
        runCatching {
            computeAccountBalances(getSnapshotLocked())
        }
    }

    override suspend fun getMenuCategories(): Result<List<MenuCategory>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().menuCategories.sortedBy { it.sortOrder }.map {
                MenuCategory(it.id, it.name, it.sortOrder, it.isActive)
            }
        }
    }

    override suspend fun createMenuCategory(name: String, sortOrder: Int): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val trimmed = name.trim()
            require(trimmed.isNotBlank()) { "Nama kategori wajib diisi." }
            require(snap.menuCategories.none { it.name.equals(trimmed, ignoreCase = true) }) {
                "Kategori \"$trimmed\" sudah ada."
            }
            val newCat = StoredMenuCategory(
                id = "mcat-${UUID.randomUUID().toString().take(8)}",
                name = trimmed,
                sortOrder = sortOrder,
                isActive = true,
            )
            persistLocked(snap.copy(menuCategories = snap.menuCategories + newCat))
        }
    }

    override suspend fun getMenus(): Result<List<MenuItem>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().menus.map {
                MenuItem(
                    id = it.id,
                    categoryId = it.categoryId,
                    name = it.name,
                    price = it.price.bd(),
                    costEstimate = it.costEstimate.bd(),
                    imageUrl = it.imageUrl,
                    isActive = it.isActive,
                )
            }
        }
    }

    override suspend fun saveMenu(
        existingId: String?,
        categoryId: String,
        name: String,
        price: BigDecimal,
        costEstimate: BigDecimal,
        isActive: Boolean,
        imageUrl: String?,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val trimmed = name.trim()
            val cleanImageUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() }
            require(trimmed.isNotBlank() && price >= BigDecimal.ZERO) { "Nama menu dan harga valid wajib diisi." }
            val updatedMenus = if (existingId == null) {
                snap.menus + StoredMenuItem(
                    id = "menu-${UUID.randomUUID().toString().take(8)}",
                    categoryId = categoryId,
                    name = trimmed,
                    price = price.scale2(),
                    costEstimate = costEstimate.scale2(),
                    imageUrl = cleanImageUrl,
                    isActive = isActive,
                )
            } else {
                require(snap.menus.any { it.id == existingId }) { "Menu tidak ditemukan." }
                snap.menus.map { m ->
                    if (m.id == existingId) {
                        m.copy(
                            categoryId = categoryId,
                            name = trimmed,
                            price = price.scale2(),
                            costEstimate = costEstimate.scale2(),
                            imageUrl = cleanImageUrl,
                            isActive = isActive,
                        )
                    } else m
                }
            }
            val audit = StoredAuditLog(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                action = if (existingId == null) "CREATE_MENU" else "UPDATE_MENU",
                entityType = "menus",
                createdAt = nowJakartaIso(),
                newValueSummary = "Menu: $trimmed, Harga: ${Formatters.formatRupiah(price)}",
            )
            persistLocked(snap.copy(menus = updatedMenus, auditLogs = listOf(audit) + snap.auditLogs))
        }
    }

    override suspend fun deleteMenu(menuId: String): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val target = snap.menus.firstOrNull { it.id == menuId }
                ?: throw IllegalArgumentException("Menu tidak ditemukan.")
            val audit = StoredAuditLog(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                action = "DELETE_MENU",
                entityType = "menus",
                createdAt = nowJakartaIso(),
                newValueSummary = "Hapus menu: ${target.name} (${Formatters.formatRupiah(target.price.bd())})",
            )
            persistLocked(
                snap.copy(
                    menus = snap.menus.filterNot { it.id == menuId },
                    menuRecipes = snap.menuRecipes.filterNot { it.menuId == menuId },
                    auditLogs = listOf(audit) + snap.auditLogs,
                )
            )
        }
    }

    override suspend fun getMenuRecipes(ingredients: List<Ingredient>): Result<List<MenuRecipeItem>> = mutex.withLock {
        runCatching {
            val ingMap = ingredients.associateBy { it.id }
            getSnapshotLocked().menuRecipes.mapNotNull { rec ->
                val ing = ingMap[rec.ingredientId] ?: return@mapNotNull null
                MenuRecipeItem(
                    id = rec.id,
                    menuId = rec.menuId,
                    ingredientId = rec.ingredientId,
                    ingredientName = ing.name,
                    baseUnit = ing.baseUnit,
                    ingredientAverageCost = ing.averageCost,
                    qtyRequired = rec.qtyRequired.bd(),
                )
            }
        }
    }

    override suspend fun addMenuRecipeItem(menuId: String, ingredientId: String, qtyRequired: BigDecimal): Result<Unit> =
        mutex.withLock {
            runCatching {
                require(qtyRequired > BigDecimal.ZERO) { "Takaran masak harus lebih dari 0." }
                val snap = getSnapshotLocked()
                val existingIdx = snap.menuRecipes.indexOfFirst { it.menuId == menuId && it.ingredientId == ingredientId }
                val updated = if (existingIdx >= 0) {
                    snap.menuRecipes.mapIndexed { idx, rec ->
                        if (idx == existingIdx) rec.copy(qtyRequired = qtyRequired.scale4()) else rec
                    }
                } else {
                    snap.menuRecipes + StoredMenuRecipe(
                        id = "rec-${UUID.randomUUID().toString().take(8)}",
                        menuId = menuId,
                        ingredientId = ingredientId,
                        qtyRequired = qtyRequired.scale4(),
                    )
                }
                persistLocked(snap.copy(menuRecipes = updated))
            }
        }

    override suspend fun deleteMenuRecipeItem(recipeItemId: String): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            persistLocked(snap.copy(menuRecipes = snap.menuRecipes.filterNot { it.id == recipeItemId }))
        }
    }

    override suspend fun completeSale(
        userId: String,
        idempotencyKey: String,
        items: List<CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ): Result<CompleteSaleResponse> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val duplicate = snap.sales.firstOrNull { it.idempotencyKey.isNotBlank() && it.idempotencyKey == idempotencyKey }
            if (duplicate != null) {
                return@runCatching CompleteSaleResponse(
                    id = duplicate.id,
                    invoiceNumber = duplicate.invoiceNumber,
                    total = duplicate.total.bd().toDouble(),
                    businessDate = duplicate.businessDate,
                    status = duplicate.status,
                    duplicate = true,
                )
            }

            require(items.isNotEmpty()) { "Keranjang masih kosong." }
            val totals = FinancialEngine.calculateCartTotals(items, orderDiscount)
            when (val valid = FinancialEngine.validateSplitPayments(totals.netTotal, payments)) {
                is ValidationResult.Invalid -> throw IllegalArgumentException(valid.reason)
                ValidationResult.Valid -> Unit
            }

            val today = Formatters.todayJakartaDate()
            val nowTs = nowJakartaIso()
            val saleId = "sale-${UUID.randomUUID().toString().take(8)}"
            val invoiceNumber = nextInvoiceNumber(snap, today)

            val ingMap = HashMap<String, StoredIngredient>(snap.ingredients.size)
            for (ing in snap.ingredients) ingMap[ing.id] = ing
            val recipesByMenu = snap.menuRecipes.groupBy { it.menuId }
            val newMovements = mutableListOf<StoredStockMovement>()
            var cogsTotal = BigDecimal.ZERO
            var recipeItemCount = 0
            var stockMutated = false

            val saleItems = items.map { cartItem ->
                val itemRecipes = recipesByMenu[cartItem.menu.id].orEmpty()
                val qtyBd = BigDecimal(cartItem.qty)
                val unitCost = if (itemRecipes.isNotEmpty()) {
                    recipeItemCount++
                    var acc = BigDecimal.ZERO
                    for (rec in itemRecipes) {
                        val ing = ingMap[rec.ingredientId]
                        val avg = ing?.averageCost?.bd() ?: BigDecimal.ZERO
                        acc += rec.qtyRequired.bd().multiply(avg)
                    }
                    acc
                } else {
                    cartItem.menu.costEstimate
                }
                cogsTotal += unitCost.multiply(qtyBd)

                if (snap.businessSettings.autoDeductRecipeStock && itemRecipes.isNotEmpty()) {
                    for (rec in itemRecipes) {
                        val needed = rec.qtyRequired.bd().multiply(qtyBd)
                        val ing = ingMap[rec.ingredientId]
                            ?: throw IllegalStateException("Bahan masakan tidak ditemukan.")
                        val current = ing.currentStock.bd()
                        if (current < needed) {
                            throw IllegalStateException("Bahan ${ing.name} tidak cukup (sisa ${Formatters.formatStock(current, ing.baseUnit)}, butuh ${Formatters.formatStock(needed, ing.baseUnit)}).")
                        }
                        ingMap[ing.id] = ing.copy(currentStock = (current - needed).scale4())
                        stockMutated = true
                        newMovements += StoredStockMovement(
                            id = "sm-${UUID.randomUUID().toString().take(8)}",
                            ingredientId = ing.id,
                            userId = userId,
                            movementType = StockMovementType.SALE_DEDUCTION.apiValue,
                            quantity = (-needed).scale4(),
                            unitCost = ing.averageCost,
                            referenceType = "sale",
                            referenceId = saleId,
                            note = "Terpakai $invoiceNumber (${cartItem.menu.name} × ${cartItem.qty})",
                            createdAt = nowTs,
                        )
                    }
                }

                StoredSaleItem(
                    id = "sitem-${UUID.randomUUID().toString().take(8)}",
                    menuId = cartItem.menu.id,
                    menuNameSnapshot = cartItem.menu.name,
                    qty = cartItem.qty,
                    priceSnapshot = cartItem.menu.price.scale2(),
                    discount = cartItem.itemDiscount.scale2(),
                    lineTotal = cartItem.lineNet.scale2(),
                )
            }

            val cogsSource = when {
                recipeItemCount == items.size && items.isNotEmpty() -> "recipe"
                recipeItemCount == 0 -> "estimate"
                else -> "mixed"
            }

            val storedPayments = payments.map { split ->
                StoredPayment(
                    id = "pay-${UUID.randomUUID().toString().take(8)}",
                    paymentMethod = split.method.apiValue,
                    amount = split.amount.scale2(),
                    status = "paid",
                    referenceNumber = split.referenceNumber,
                )
            }

            val newCashTx = payments.map { split ->
                val targetAccountId = resolveAccountIdForPayment(snap, split.method)
                StoredCashTransaction(
                    id = "ctx-${UUID.randomUUID().toString().take(8)}",
                    cashAccountId = targetAccountId,
                    transactionType = "sale",
                    amount = split.amount.scale2(),
                    referenceType = "sale",
                    referenceId = saleId,
                    transactionDate = today,
                    note = "Jualan $invoiceNumber (${split.method.label})",
                    createdAt = nowTs,
                )
            }

            val newSale = StoredSale(
                id = saleId,
                invoiceNumber = invoiceNumber,
                userId = userId,
                idempotencyKey = idempotencyKey,
                businessDate = today,
                subtotal = totals.grossSales.scale2(),
                discount = totals.totalDiscount.scale2(),
                total = totals.netTotal.scale2(),
                cogsTotal = cogsTotal.scale2(),
                cogsSource = cogsSource,
                status = "completed",
                note = note.trim(),
                createdAt = nowTs,
                voidReason = null,
                items = saleItems,
                payments = storedPayments,
            )

            val updatedIngredients = if (stockMutated) snap.ingredients.map { ingMap[it.id] ?: it } else snap.ingredients
            persistLocked(
                snap.copy(
                    sales = prependOne(newSale, snap.sales),
                    ingredients = updatedIngredients,
                    stockMovements = if (newMovements.isEmpty()) snap.stockMovements else prependAll(newMovements, snap.stockMovements),
                    cashTransactions = prependAll(newCashTx, snap.cashTransactions),
                )
            )

            CompleteSaleResponse(
                id = saleId,
                invoiceNumber = invoiceNumber,
                total = totals.netTotal.toDouble(),
                businessDate = today,
                status = "completed",
                duplicate = false,
            )
        }
    }

    override suspend fun updateSale(
        saleId: String,
        actorId: String,
        items: List<CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val target = snap.sales.firstOrNull { it.id == saleId }
                ?: throw IllegalArgumentException("Catatan jualan tidak ditemukan.")
            require(target.status != "voided") { "Jualan yang sudah dibatalkan tidak bisa diubah." }
            require(items.isNotEmpty()) { "Pesanan minimal harus punya 1 menu." }

            val totals = FinancialEngine.calculateCartTotals(items, orderDiscount)
            when (val valid = FinancialEngine.validateSplitPayments(totals.netTotal, payments)) {
                is ValidationResult.Invalid -> throw IllegalArgumentException(valid.reason)
                ValidationResult.Valid -> Unit
            }

            val today = Formatters.todayJakartaDate()
            val nowTs = nowJakartaIso()

            // Reverse previous cash entries tied to this sale's current payments
            val reversalCashTx = target.payments.map { pay ->
                val method = PaymentMethod.fromApi(pay.paymentMethod)
                val targetAcc = resolveAccountIdForPayment(snap, method)
                StoredCashTransaction(
                    id = "ctx-${UUID.randomUUID().toString().take(8)}",
                    cashAccountId = targetAcc,
                    transactionType = "sale_update_reversal",
                    amount = (-pay.amount.bd()).scale2(),
                    referenceType = "sale_update",
                    referenceId = target.id,
                    transactionDate = target.businessDate,
                    note = "Koreksi lama ${target.invoiceNumber} (${method.label})",
                    createdAt = nowTs,
                )
            }

            // Compute net stock previously deducted for this sale (safe across multiple edits)
            val ingMap = snap.ingredients.associateBy { it.id }.toMutableMap()
            val netByIngredient = mutableMapOf<String, BigDecimal>()
            val lastUnitCostByIngredient = mutableMapOf<String, String>()
            snap.stockMovements
                .filter {
                    it.referenceId == target.id && (
                        it.movementType == StockMovementType.SALE_DEDUCTION.apiValue ||
                            it.movementType == StockMovementType.SALE_REVERSAL.apiValue
                        )
                }
                .forEach { mv ->
                    netByIngredient[mv.ingredientId] = (netByIngredient[mv.ingredientId] ?: BigDecimal.ZERO) + mv.quantity.bd()
                    lastUnitCostByIngredient.putIfAbsent(mv.ingredientId, mv.unitCost)
                }

            val newMovements = mutableListOf<StoredStockMovement>()
            netByIngredient.forEach { (ingId, netQty) ->
                if (netQty < BigDecimal.ZERO) {
                    val restoreQty = netQty.abs()
                    val ing = ingMap[ingId] ?: return@forEach
                    ingMap[ingId] = ing.copy(currentStock = (ing.currentStock.bd() + restoreQty).scale4())
                    newMovements += StoredStockMovement(
                        id = "sm-${UUID.randomUUID().toString().take(8)}",
                        ingredientId = ingId,
                        userId = actorId,
                        movementType = StockMovementType.SALE_REVERSAL.apiValue,
                        quantity = restoreQty.scale4(),
                        unitCost = lastUnitCostByIngredient[ingId] ?: ing.averageCost,
                        referenceType = "sale_update",
                        referenceId = target.id,
                        note = "Koreksi batal bahan ${target.invoiceNumber}",
                        createdAt = nowTs,
                    )
                }
            }

            val recipesByMenu = snap.menuRecipes.groupBy { it.menuId }
            var cogsTotal = BigDecimal.ZERO
            var recipeItemCount = 0
            var stockMutated = newMovements.isNotEmpty()
            val updatedSaleItems = items.map { cartItem ->
                val itemRecipes = recipesByMenu[cartItem.menu.id].orEmpty()
                val qtyBd = BigDecimal(cartItem.qty)
                val unitCost = if (itemRecipes.isNotEmpty()) {
                    recipeItemCount++
                    var acc = BigDecimal.ZERO
                    for (rec in itemRecipes) {
                        val ing = ingMap[rec.ingredientId]
                        val avg = ing?.averageCost?.bd() ?: BigDecimal.ZERO
                        acc += rec.qtyRequired.bd().multiply(avg)
                    }
                    acc
                } else {
                    cartItem.menu.costEstimate
                }
                cogsTotal += unitCost.multiply(qtyBd)

                if (snap.businessSettings.autoDeductRecipeStock && itemRecipes.isNotEmpty()) {
                    for (rec in itemRecipes) {
                        val needed = rec.qtyRequired.bd().multiply(qtyBd)
                        val ing = ingMap[rec.ingredientId]
                            ?: throw IllegalStateException("Bahan masakan tidak ditemukan.")
                        val current = ing.currentStock.bd()
                        if (current < needed) {
                            throw IllegalStateException("Bahan ${ing.name} tidak cukup (sisa ${Formatters.formatStock(current, ing.baseUnit)}, butuh ${Formatters.formatStock(needed, ing.baseUnit)}).")
                        }
                        ingMap[ing.id] = ing.copy(currentStock = (current - needed).scale4())
                        stockMutated = true
                        newMovements += StoredStockMovement(
                            id = "sm-${UUID.randomUUID().toString().take(8)}",
                            ingredientId = ing.id,
                            userId = actorId,
                            movementType = StockMovementType.SALE_DEDUCTION.apiValue,
                            quantity = (-needed).scale4(),
                            unitCost = ing.averageCost,
                            referenceType = "sale",
                            referenceId = target.id,
                            note = "Ubah ${target.invoiceNumber} (${cartItem.menu.name} × ${cartItem.qty})",
                            createdAt = nowTs,
                        )
                    }
                }

                StoredSaleItem(
                    id = "sitem-${UUID.randomUUID().toString().take(8)}",
                    menuId = cartItem.menu.id,
                    menuNameSnapshot = cartItem.menu.name,
                    qty = cartItem.qty,
                    priceSnapshot = cartItem.menu.price.scale2(),
                    discount = cartItem.itemDiscount.scale2(),
                    lineTotal = cartItem.lineNet.scale2(),
                )
            }

            val cogsSource = when {
                recipeItemCount == items.size && items.isNotEmpty() -> "recipe"
                recipeItemCount == 0 -> "estimate"
                else -> "mixed"
            }

            val storedPayments = payments.map { split ->
                StoredPayment(
                    id = "pay-${UUID.randomUUID().toString().take(8)}",
                    paymentMethod = split.method.apiValue,
                    amount = split.amount.scale2(),
                    status = "paid",
                    referenceNumber = split.referenceNumber,
                )
            }

            val newCashTx = payments.map { split ->
                val targetAccountId = resolveAccountIdForPayment(snap, split.method)
                StoredCashTransaction(
                    id = "ctx-${UUID.randomUUID().toString().take(8)}",
                    cashAccountId = targetAccountId,
                    transactionType = "sale",
                    amount = split.amount.scale2(),
                    referenceType = "sale",
                    referenceId = target.id,
                    transactionDate = target.businessDate.ifBlank { today },
                    note = "Ubah jualan ${target.invoiceNumber} (${split.method.label})",
                    createdAt = nowTs,
                )
            }

            val updatedSales = snap.sales.map { s ->
                if (s.id == target.id) {
                    s.copy(
                        subtotal = totals.grossSales.scale2(),
                        discount = totals.totalDiscount.scale2(),
                        total = totals.netTotal.scale2(),
                        cogsTotal = cogsTotal.scale2(),
                        cogsSource = cogsSource,
                        note = note.trim(),
                        items = updatedSaleItems,
                        payments = storedPayments,
                    )
                } else s
            }

            val audit = StoredAuditLog(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                action = "UPDATE_SALE",
                entityType = "sales",
                createdAt = nowTs,
                newValueSummary = "Ubah ${target.invoiceNumber}: ${Formatters.formatRupiah(target.total.bd())} → ${Formatters.formatRupiah(totals.netTotal)}",
            )

            persistLocked(
                snap.copy(
                    sales = updatedSales,
                    ingredients = if (stockMutated) snap.ingredients.map { ingMap[it.id] ?: it } else snap.ingredients,
                    stockMovements = if (newMovements.isEmpty()) snap.stockMovements else prependAll(newMovements, snap.stockMovements),
                    cashTransactions = prependAll(newCashTx + reversalCashTx, snap.cashTransactions),
                    auditLogs = prependOne(audit, snap.auditLogs),
                )
            )
        }
    }

    override suspend fun voidSale(saleId: String, actorId: String, reason: String): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val target = snap.sales.firstOrNull { it.id == saleId }
                ?: throw IllegalArgumentException("Catatan jualan tidak ditemukan.")
            require(target.status != "voided") { "Jualan ini sudah dibatalkan sebelumnya." }
            val cleanReason = reason.trim()
            require(cleanReason.length >= 3) { "Isi alasan pembatalan dulu." }

            val today = Formatters.todayJakartaDate()
            val nowTs = nowJakartaIso()

            val reversalCashTx = target.payments.map { pay ->
                val method = PaymentMethod.fromApi(pay.paymentMethod)
                val targetAcc = resolveAccountIdForPayment(snap, method)
                StoredCashTransaction(
                    id = "ctx-${UUID.randomUUID().toString().take(8)}",
                    cashAccountId = targetAcc,
                    transactionType = "sale_void_reversal",
                    amount = (-pay.amount.bd()).scale2(),
                    referenceType = "sale_void",
                    referenceId = target.id,
                    transactionDate = today,
                    note = "Batal ${target.invoiceNumber}: $cleanReason",
                    createdAt = nowTs,
                )
            }

            // Reverse net remaining recipe deductions tied to this sale (safe even after edits)
            val ingMap = snap.ingredients.associateBy { it.id }.toMutableMap()
            val netByIngredient = mutableMapOf<String, BigDecimal>()
            val lastUnitCostByIngredient = mutableMapOf<String, String>()
            snap.stockMovements
                .filter {
                    it.referenceId == target.id && (
                        it.movementType == StockMovementType.SALE_DEDUCTION.apiValue ||
                            it.movementType == StockMovementType.SALE_REVERSAL.apiValue
                        )
                }
                .forEach { mv ->
                    netByIngredient[mv.ingredientId] = (netByIngredient[mv.ingredientId] ?: BigDecimal.ZERO) + mv.quantity.bd()
                    lastUnitCostByIngredient.putIfAbsent(mv.ingredientId, mv.unitCost)
                }
            val reversalMovements = netByIngredient.mapNotNull { (ingId, netQty) ->
                if (netQty >= BigDecimal.ZERO) return@mapNotNull null
                val ing = ingMap[ingId] ?: return@mapNotNull null
                val restoreQty = netQty.abs()
                ingMap[ing.id] = ing.copy(currentStock = (ing.currentStock.bd() + restoreQty).scale4())
                StoredStockMovement(
                    id = "sm-${UUID.randomUUID().toString().take(8)}",
                    ingredientId = ing.id,
                    userId = actorId,
                    movementType = StockMovementType.SALE_REVERSAL.apiValue,
                    quantity = restoreQty.scale4(),
                    unitCost = lastUnitCostByIngredient[ingId] ?: ing.averageCost,
                    referenceType = "sale_void",
                    referenceId = target.id,
                    note = "Kembali batal ${target.invoiceNumber}",
                    createdAt = nowTs,
                )
            }

            val updatedSales = snap.sales.map { s ->
                if (s.id == saleId) {
                    s.copy(
                        status = "voided",
                        voidReason = cleanReason,
                        payments = s.payments.map { it.copy(status = "voided") },
                    )
                } else s
            }
            val audit = StoredAuditLog(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                action = "VOID_SALE",
                entityType = "sales",
                createdAt = nowTs,
                newValueSummary = "Nomor Nota: ${target.invoiceNumber}, Jumlah: ${Formatters.formatRupiah(target.total.bd())}, Alasan: $cleanReason",
            )
            persistLocked(
                snap.copy(
                    sales = updatedSales,
                    ingredients = if (reversalMovements.isEmpty()) snap.ingredients else snap.ingredients.map { ingMap[it.id] ?: it },
                    stockMovements = if (reversalMovements.isEmpty()) snap.stockMovements else prependAll(reversalMovements, snap.stockMovements),
                    cashTransactions = prependAll(reversalCashTx, snap.cashTransactions),
                    auditLogs = prependOne(audit, snap.auditLogs),
                )
            )
        }
    }

    override suspend fun getSales(): Result<List<SaleRecord>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().sales.map { s ->
                SaleRecord(
                    id = s.id,
                    invoiceNumber = s.invoiceNumber,
                    userId = s.userId,
                    businessDate = s.businessDate,
                    subtotal = s.subtotal.bd(),
                    discount = s.discount.bd(),
                    total = s.total.bd(),
                    cogsTotal = s.cogsTotal.bd(),
                    cogsSource = s.cogsSource,
                    status = s.status,
                    note = s.note,
                    createdAt = s.createdAt,
                    voidReason = s.voidReason,
                    items = s.items.map {
                        SaleItemRecord(
                            id = it.id,
                            menuNameSnapshot = it.menuNameSnapshot,
                            qty = it.qty,
                            priceSnapshot = it.priceSnapshot.bd(),
                            discount = it.discount.bd(),
                            lineTotal = it.lineTotal.bd(),
                            menuId = it.menuId,
                        )
                    },
                    payments = s.payments.map {
                        PaymentRecord(
                            id = it.id,
                            paymentMethod = PaymentMethod.fromApi(it.paymentMethod),
                            amount = it.amount.bd(),
                            status = it.status,
                            referenceNumber = it.referenceNumber,
                        )
                    },
                )
            }
        }
    }

    override suspend fun getIngredientCategories(): Result<List<IngredientCategory>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().ingredientCategories.map { IngredientCategory(it.id, it.name, it.isActive) }
        }
    }

    override suspend fun getIngredients(): Result<List<Ingredient>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().ingredients.map {
                Ingredient(
                    id = it.id,
                    categoryId = it.categoryId,
                    name = it.name,
                    baseUnit = it.baseUnit,
                    currentStock = it.currentStock.bd(),
                    minimumStock = it.minimumStock.bd(),
                    averageCost = it.averageCost.bd(),
                    isActive = it.isActive,
                )
            }
        }
    }

    override suspend fun saveIngredient(
        existingId: String?,
        categoryId: String,
        name: String,
        baseUnit: String,
        minimumStock: BigDecimal,
        averageCost: BigDecimal,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val trimmedName = name.trim()
            val trimmedUnit = baseUnit.trim()
            require(trimmedName.isNotBlank() && trimmedUnit.isNotBlank()) { "Nama bahan dan satuan wajib diisi." }
            val updated = if (existingId == null) {
                snap.ingredients + StoredIngredient(
                    id = "ing-${UUID.randomUUID().toString().take(8)}",
                    categoryId = categoryId,
                    name = trimmedName,
                    baseUnit = trimmedUnit,
                    currentStock = "0.0000",
                    minimumStock = minimumStock.scale4(),
                    averageCost = averageCost.scale2(),
                    isActive = true,
                )
            } else {
                snap.ingredients.map { ing ->
                    if (ing.id == existingId) {
                        ing.copy(
                            categoryId = categoryId,
                            name = trimmedName,
                            baseUnit = trimmedUnit,
                            minimumStock = minimumStock.scale4(),
                            averageCost = averageCost.scale2(),
                        )
                    } else ing
                }
            }
            persistLocked(snap.copy(ingredients = updated))
        }
    }

    override suspend fun getStockMovements(): Result<List<StockMovement>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().stockMovements.map {
                StockMovement(
                    id = it.id,
                    ingredientId = it.ingredientId,
                    userId = it.userId,
                    movementType = StockMovementType.fromApi(it.movementType),
                    quantity = it.quantity.bd(),
                    unitCost = it.unitCost.bd(),
                    referenceType = it.referenceType,
                    note = it.note,
                    createdAt = it.createdAt,
                )
            }
        }
    }

    override suspend fun adjustStock(
        ingredientId: String,
        userId: String,
        movementType: StockMovementType,
        quantity: BigDecimal,
        unitCost: BigDecimal,
        note: String,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val ing = snap.ingredients.firstOrNull { it.id == ingredientId }
                ?: throw IllegalArgumentException("Bahan baku tidak ditemukan.")
            when (val valid = FinancialEngine.validateStockAdjustment(ing.currentStock.bd(), movementType, quantity, note)) {
                is ValidationResult.Invalid -> throw IllegalArgumentException(valid.reason)
                ValidationResult.Valid -> Unit
            }
            val signedDelta = if (movementType.isIncoming) quantity else -quantity
            val newStock = ing.currentStock.bd() + signedDelta
            val mv = StoredStockMovement(
                id = "sm-${UUID.randomUUID().toString().take(8)}",
                ingredientId = ing.id,
                userId = userId,
                movementType = movementType.apiValue,
                quantity = signedDelta.scale4(),
                unitCost = unitCost.scale2(),
                referenceType = "manual_adjustment",
                note = note.trim(),
                createdAt = nowJakartaIso(),
            )
            persistLocked(
                snap.copy(
                    ingredients = snap.ingredients.map { if (it.id == ing.id) it.copy(currentStock = newStock.scale4()) else it },
                    stockMovements = listOf(mv) + snap.stockMovements,
                )
            )
        }
    }

    override suspend fun getPurchases(): Result<List<PurchaseRecord>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().purchases.map {
                PurchaseRecord(
                    id = it.id,
                    purchaseNumber = it.purchaseNumber,
                    purchaseDate = it.purchaseDate,
                    supplierName = it.supplierName,
                    totalAmount = it.totalAmount.bd(),
                    paymentStatus = it.paymentStatus,
                    note = it.note,
                    createdAt = it.createdAt,
                )
            }
        }
    }

    override suspend fun postPurchase(
        userId: String,
        supplierName: String,
        purchaseDate: String,
        paymentStatus: String,
        cashAccountId: String?,
        items: List<PurchaseItemDraft>,
        note: String,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(items.isNotEmpty()) { "Tambahkan minimal satu bahan belanja." }
            if (paymentStatus == "paid") {
                require(!cashAccountId.isNullOrBlank()) { "Pilih pakai uang mana untuk bayar belanja." }
            }
            val snap = getSnapshotLocked()
            val nowTs = nowJakartaIso()
            val poId = "po-${UUID.randomUUID().toString().take(8)}"
            val poNumber = "PO-${purchaseDate.replace("-", "")}-${(snap.purchases.size + 1).toString().padStart(4, '0')}"
            val totalAmount = FinancialEngine.calculatePurchaseTotal(items)

            val ingMap = snap.ingredients.associateBy { it.id }.toMutableMap()
            val newMovements = mutableListOf<StoredStockMovement>()

            items.forEach { draft ->
                val ing = ingMap[draft.ingredient.id]
                    ?: throw IllegalArgumentException("Bahan ${draft.ingredient.name} tidak ditemukan.")
                val curStock = ing.currentStock.bd()
                val curAvg = ing.averageCost.bd()
                val addedBaseQty = draft.baseQty
                val addedSubtotal = draft.subtotal
                val newAvg = FinancialEngine.calculateWeightedAverageCost(curStock, curAvg, addedBaseQty, addedSubtotal)
                val unitCostBase = if (addedBaseQty > BigDecimal.ZERO) {
                    addedSubtotal.divide(addedBaseQty, 2, RoundingMode.HALF_UP)
                } else BigDecimal.ZERO

                ingMap[ing.id] = ing.copy(
                    currentStock = (curStock + addedBaseQty).scale4(),
                    averageCost = newAvg.scale2(),
                )
                newMovements += StoredStockMovement(
                    id = "sm-${UUID.randomUUID().toString().take(8)}",
                    ingredientId = ing.id,
                    userId = userId,
                    movementType = StockMovementType.PURCHASE.apiValue,
                    quantity = addedBaseQty.scale4(),
                    unitCost = unitCostBase.scale2(),
                    referenceType = "purchase",
                    referenceId = poId,
                    note = "Belanja $poNumber (${supplierName.ifBlank { "Pasar / Toko" }})",
                    createdAt = nowTs,
                )
            }

            val newPo = StoredPurchase(
                id = poId,
                purchaseNumber = poNumber,
                purchaseDate = purchaseDate,
                supplierName = supplierName.trim(),
                totalAmount = totalAmount.scale2(),
                paymentStatus = paymentStatus,
                note = note.trim(),
                createdAt = nowTs,
            )

            val cashTx = if (paymentStatus == "paid" && cashAccountId != null) {
                listOf(
                    StoredCashTransaction(
                        id = "ctx-${UUID.randomUUID().toString().take(8)}",
                        cashAccountId = cashAccountId,
                        transactionType = "purchase",
                        amount = (-totalAmount).scale2(),
                        referenceType = "purchase",
                        referenceId = poId,
                        transactionDate = purchaseDate,
                        note = "Belanja bahan $poNumber (${supplierName.ifBlank { "Pasar" }})",
                        createdAt = nowTs,
                    )
                )
            } else emptyList()

            persistLocked(
                snap.copy(
                    purchases = listOf(newPo) + snap.purchases,
                    ingredients = snap.ingredients.map { ingMap[it.id] ?: it },
                    stockMovements = newMovements + snap.stockMovements,
                    cashTransactions = cashTx + snap.cashTransactions,
                )
            )
        }
    }

    override suspend fun settlePurchasePayable(
        purchaseId: String,
        userId: String,
        cashAccountId: String,
        note: String,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            val po = snap.purchases.firstOrNull { it.id == purchaseId }
                ?: throw IllegalArgumentException("Catatan belanja tidak ditemukan.")
            require(po.paymentStatus != "paid") { "Belanja ini sudah dibayar." }
            val today = Formatters.todayJakartaDate()
            val nowTs = nowJakartaIso()

            val updatedPurchases = snap.purchases.map {
                if (it.id == purchaseId) it.copy(paymentStatus = "paid") else it
            }
            val cashTx = StoredCashTransaction(
                id = "ctx-${UUID.randomUUID().toString().take(8)}",
                cashAccountId = cashAccountId,
                transactionType = "purchase_payable_settlement",
                amount = (-po.totalAmount.bd()).scale2(),
                referenceType = "purchase_settlement",
                referenceId = po.id,
                transactionDate = today,
                note = note.ifBlank { "Bayar bon ${po.purchaseNumber}" },
                createdAt = nowTs,
            )
            persistLocked(
                snap.copy(
                    purchases = updatedPurchases,
                    cashTransactions = listOf(cashTx) + snap.cashTransactions,
                )
            )
        }
    }

    override suspend fun getExpenseCategories(): Result<List<ExpenseCategory>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().expenseCategories.map {
                ExpenseCategory(it.id, it.name, AccountingType.fromApi(it.accountingType), it.isActive)
            }
        }
    }

    override suspend fun getExpenses(): Result<List<ExpenseRecord>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().expenses.map {
                ExpenseRecord(
                    id = it.id,
                    categoryId = it.categoryId,
                    amount = it.amount.bd(),
                    paymentMethod = it.paymentMethod,
                    paymentStatus = it.paymentStatus,
                    cashAccountId = it.cashAccountId,
                    expenseDate = it.expenseDate,
                    note = it.note,
                    receiptUrl = it.receiptUrl,
                    createdAt = it.createdAt,
                )
            }
        }
    }

    override suspend fun postExpense(
        userId: String,
        categoryId: String,
        amount: BigDecimal,
        paymentMethod: String,
        cashAccountId: String?,
        expenseDate: String,
        note: String,
        receiptUrl: String?,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(amount > BigDecimal.ZERO) { "Jumlah uang harus lebih dari Rp0." }
            val snap = getSnapshotLocked()
            val category = snap.expenseCategories.firstOrNull { it.id == categoryId }
                ?: throw IllegalArgumentException("Kategori tidak ditemukan.")
            val acctType = AccountingType.fromApi(category.accountingType)
            val isPayable = paymentMethod == "payable"
            if (!isPayable) {
                require(!cashAccountId.isNullOrBlank()) { "Pilih sumber uangnya." }
            }

            val nowTs = nowJakartaIso()
            val expId = "exp-${UUID.randomUUID().toString().take(8)}"
            val newExp = StoredExpense(
                id = expId,
                categoryId = categoryId,
                amount = amount.scale2(),
                paymentMethod = paymentMethod,
                paymentStatus = if (isPayable) "unpaid" else "paid",
                cashAccountId = if (isPayable) null else cashAccountId,
                expenseDate = expenseDate,
                note = note.trim(),
                receiptUrl = receiptUrl,
                createdAt = nowTs,
            )

            val newCashTx = if (!isPayable && cashAccountId != null) {
                val signedAmount = if (acctType == AccountingType.OWNER_EQUITY) amount else -amount
                val txType = when (acctType) {
                    AccountingType.OWNER_EQUITY -> "owner_equity"
                    AccountingType.OWNER_DRAW -> "owner_draw"
                    else -> "expense"
                }
                listOf(
                    StoredCashTransaction(
                        id = "ctx-${UUID.randomUUID().toString().take(8)}",
                        cashAccountId = cashAccountId,
                        transactionType = txType,
                        amount = signedAmount.scale2(),
                        referenceType = "expense",
                        referenceId = expId,
                        transactionDate = expenseDate,
                        note = note.trim().ifBlank { category.name },
                        createdAt = nowTs,
                    )
                )
            } else emptyList()

            persistLocked(
                snap.copy(
                    expenses = listOf(newExp) + snap.expenses,
                    cashTransactions = newCashTx + snap.cashTransactions,
                )
            )
        }
    }

    override suspend fun getCashTransactions(): Result<List<CashTransaction>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().cashTransactions.map {
                CashTransaction(
                    id = it.id,
                    cashAccountId = it.cashAccountId,
                    transactionType = it.transactionType,
                    amount = it.amount.bd(),
                    referenceType = it.referenceType,
                    transactionDate = it.transactionDate,
                    note = it.note,
                    createdAt = it.createdAt,
                )
            }
        }
    }

    override suspend fun transferCash(
        userId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: BigDecimal,
        note: String,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(fromAccountId != toAccountId) { "Tempat uang asal dan tujuan harus beda." }
            require(amount > BigDecimal.ZERO) { "Jumlah uang yang dipindah harus lebih dari Rp0." }
            val snap = getSnapshotLocked()
            val today = Formatters.todayJakartaDate()
            val nowTs = nowJakartaIso()
            val fromName = snap.cashAccounts.firstOrNull { it.id == fromAccountId }?.name ?: "Asal"
            val toName = snap.cashAccounts.firstOrNull { it.id == toAccountId }?.name ?: "Tujuan"
            val cleanNote = note.trim().ifBlank { "Pindah uang $fromName → $toName" }
            val refId = UUID.randomUUID().toString()

            val outTx = StoredCashTransaction(
                id = "ctx-${UUID.randomUUID().toString().take(8)}",
                cashAccountId = fromAccountId,
                transactionType = "transfer_out",
                amount = (-amount).scale2(),
                referenceType = "cash_transfer",
                referenceId = refId,
                transactionDate = today,
                note = cleanNote,
                createdAt = nowTs,
            )
            val inTx = StoredCashTransaction(
                id = "ctx-${UUID.randomUUID().toString().take(8)}",
                cashAccountId = toAccountId,
                transactionType = "transfer_in",
                amount = amount.scale2(),
                referenceType = "cash_transfer",
                referenceId = refId,
                transactionDate = today,
                note = cleanNote,
                createdAt = nowTs,
            )
            persistLocked(snap.copy(cashTransactions = listOf(inTx, outTx) + snap.cashTransactions))
        }
    }

    override suspend fun getQrisSettlements(): Result<List<QrisSettlement>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().qrisSettlements.map {
                QrisSettlement(
                    id = it.id,
                    sourceAccountId = it.sourceAccountId,
                    destinationAccountId = it.destinationAccountId,
                    grossAmount = it.grossAmount.bd(),
                    feeAmount = it.feeAmount.bd(),
                    netAmount = it.netAmount.bd(),
                    settlementDate = it.settlementDate,
                    referenceNumber = it.referenceNumber,
                    note = it.note,
                )
            }
        }
    }

    override suspend fun settleQris(
        userId: String,
        sourceQrisAccountId: String,
        destAccountId: String,
        grossAmount: BigDecimal,
        feeAmount: BigDecimal,
        referenceNumber: String,
        note: String,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(grossAmount > BigDecimal.ZERO && feeAmount >= BigDecimal.ZERO && grossAmount > feeAmount) {
                "Jumlah Qris atau potongannya tidak pas."
            }
            val snap = getSnapshotLocked()
            val balances = computeAccountBalances(snap)
            val qrisBalance = balances.firstOrNull { it.accountId == sourceQrisAccountId }?.currentBalance ?: BigDecimal.ZERO
            require(grossAmount <= qrisBalance) {
                "Jumlah (${Formatters.formatRupiah(grossAmount)}) melebihi uang Qris (${Formatters.formatRupiah(qrisBalance)})."
            }

            val today = Formatters.todayJakartaDate()
            val nowTs = nowJakartaIso()
            val netAmount = grossAmount - feeAmount
            val settleId = "qset-${UUID.randomUUID().toString().take(8)}"

            val settlement = StoredQrisSettlement(
                id = settleId,
                sourceAccountId = sourceQrisAccountId,
                destinationAccountId = destAccountId,
                grossAmount = grossAmount.scale2(),
                feeAmount = feeAmount.scale2(),
                netAmount = netAmount.scale2(),
                settlementDate = today,
                referenceNumber = referenceNumber.trim(),
                note = note.trim(),
            )
            val outTx = StoredCashTransaction(
                id = "ctx-${UUID.randomUUID().toString().take(8)}",
                cashAccountId = sourceQrisAccountId,
                transactionType = "qris_settlement_out",
                amount = (-grossAmount).scale2(),
                referenceType = "qris_settlement",
                referenceId = settleId,
                transactionDate = today,
                note = "Pindah Qris ${referenceNumber.ifBlank { settleId }}",
                createdAt = nowTs,
            )
            val inTx = StoredCashTransaction(
                id = "ctx-${UUID.randomUUID().toString().take(8)}",
                cashAccountId = destAccountId,
                transactionType = "qris_settlement_in",
                amount = netAmount.scale2(),
                referenceType = "qris_settlement",
                referenceId = settleId,
                transactionDate = today,
                note = "Pindah Qris masuk Transfer",
                createdAt = nowTs,
            )
            val mdrCat = snap.expenseCategories.firstOrNull {
                it.id == "expcat-mdr" || it.name.contains("Qris", ignoreCase = true) || it.name.contains("MDR", ignoreCase = true)
            } ?: snap.expenseCategories.firstOrNull { it.accountingType == AccountingType.OPERATING_EXPENSE.apiValue }
            val feeExpense = if (feeAmount > BigDecimal.ZERO && mdrCat != null) {
                listOf(
                    StoredExpense(
                        id = "exp-${UUID.randomUUID().toString().take(8)}",
                        categoryId = mdrCat.id,
                        amount = feeAmount.scale2(),
                        paymentMethod = "qris_mdr",
                        paymentStatus = "paid",
                        cashAccountId = null,
                        expenseDate = today,
                        note = "Potongan Qris (${referenceNumber.ifBlank { today }})",
                        receiptUrl = null,
                        createdAt = nowTs,
                    )
                )
            } else emptyList()

            persistLocked(
                snap.copy(
                    qrisSettlements = listOf(settlement) + snap.qrisSettlements,
                    cashTransactions = listOf(inTx, outTx) + snap.cashTransactions,
                    expenses = feeExpense + snap.expenses,
                )
            )
        }
    }

    override suspend fun getCashClosings(): Result<List<CashClosing>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().cashClosings.map {
                CashClosing(
                    id = it.id,
                    businessDate = it.businessDate,
                    openingCash = it.openingCash.bd(),
                    expectedCash = it.expectedCash.bd(),
                    actualCash = it.actualCash.bd(),
                    difference = it.difference.bd(),
                    note = it.note,
                    closedAt = it.closedAt,
                )
            }
        }
    }

    override suspend fun closeCashDay(
        userId: String,
        businessDate: String,
        actualBalances: Map<String, BigDecimal>,
        note: String,
    ): Result<Unit> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            require(snap.cashClosings.none { it.businessDate == businessDate }) {
                "Hitung laci tanggal $businessDate sudah disimpan."
            }

            val balances = computeAccountBalances(snap)
            val cashAccount = balances.firstOrNull { it.accountType == AccountType.CASH }
                ?: throw IllegalStateException("Tempat Uang Cash tidak ditemukan.")
            val expectedCash = cashAccount.currentBalance
            val actualCash = actualBalances[cashAccount.accountId] ?: expectedCash

            val (diff, validation) = FinancialEngine.calculateCashClosingDifference(expectedCash, actualCash, note)
            if (validation is ValidationResult.Invalid) {
                throw IllegalArgumentException(validation.reason)
            }

            val nowTs = nowJakartaIso()
            val closing = StoredCashClosing(
                id = "cl-${UUID.randomUUID().toString().take(8)}",
                businessDate = businessDate,
                openingCash = cashAccount.openingBalance.scale2(),
                expectedCash = expectedCash.scale2(),
                actualCash = actualCash.scale2(),
                difference = diff.scale2(),
                note = note.trim(),
                closedAt = nowTs,
            )
            val audit = StoredAuditLog(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                action = "CLOSE_CASH_DAY",
                entityType = "cash_closings",
                createdAt = nowTs,
                newValueSummary = "Tanggal: $businessDate, Catatan: ${Formatters.formatRupiah(expectedCash)}, Uang Asli: ${Formatters.formatRupiah(actualCash)}, Beda: ${Formatters.formatRupiah(diff)}",
            )
            persistLocked(
                snap.copy(
                    cashClosings = listOf(closing) + snap.cashClosings,
                    auditLogs = listOf(audit) + snap.auditLogs,
                )
            )
        }
    }

    override suspend fun getFinancialReport(startDate: String, endDate: String): Result<FinancialReport> = mutex.withLock {
        runCatching {
            val snap = getSnapshotLocked()
            withContext(Dispatchers.Default) {
                computeMultiPeriodReports(snap, listOf(Triple("single", startDate, endDate)))["single"]!!
            }
        }
    }

    private class ReportAccumulator(
        val key: String,
        val startDate: String,
        val endDate: String,
    ) {
        var grossSales: BigDecimal = BigDecimal.ZERO
        var discounts: BigDecimal = BigDecimal.ZERO
        var netSales: BigDecimal = BigDecimal.ZERO
        var cogsTotal: BigDecimal = BigDecimal.ZERO
        var completedCount: Int = 0
        var voidCount: Int = 0
        var anyNonRecipe: Boolean = false
        var anyRecipe: Boolean = false
        var operatingExpenses: BigDecimal = BigDecimal.ZERO
        var ownerEquityIn: BigDecimal = BigDecimal.ZERO
        var ownerDrawOut: BigDecimal = BigDecimal.ZERO
        var cashIn: BigDecimal = BigDecimal.ZERO
        var cashOut: BigDecimal = BigDecimal.ZERO
        val menuQty = HashMap<String, Int>()
        val menuRev = HashMap<String, BigDecimal>()

        fun toReport(): FinancialReport {
            val cogsIsEstimated = completedCount == 0 || anyNonRecipe
            val cogsSourceLabel = when {
                completedCount == 0 -> "Belum ada jualan"
                !anyNonRecipe -> "Hitungan Resep"
                !anyRecipe -> "Perkiraan Menu"
                else -> "Resep & Perkiraan"
            }
            val grossProfit = netSales - cogsTotal
            val operatingProfit = grossProfit - operatingExpenses
            val topMenus = menuQty.entries
                .map { (name, qty) ->
                    TopMenuStat(name = name, qtySold = qty, revenue = menuRev[name] ?: BigDecimal.ZERO)
                }
                .sortedWith(compareByDescending<TopMenuStat> { it.qtySold }.thenByDescending { it.revenue })
                .take(5)
            return FinancialReport(
                startDate = startDate,
                endDate = endDate,
                grossSales = grossSales,
                discounts = discounts,
                netSales = netSales,
                txCount = completedCount,
                voidCount = voidCount,
                cogsTotal = cogsTotal,
                cogsIsEstimated = cogsIsEstimated,
                cogsSourceLabel = cogsSourceLabel,
                grossProfit = grossProfit,
                operatingExpenses = operatingExpenses,
                operatingProfit = operatingProfit,
                cashIn = cashIn,
                cashOut = cashOut,
                netCashFlow = cashIn - cashOut,
                ownerEquityIn = ownerEquityIn,
                ownerDrawOut = ownerDrawOut,
                topMenus = topMenus,
            )
        }
    }

    private fun computeMultiPeriodReports(
        snap: LocalStoreSnapshot,
        periodRanges: List<Triple<String, String, String>>,
    ): Map<String, FinancialReport> {
        if (periodRanges.isEmpty()) return emptyMap()
        val accs = Array(periodRanges.size) { idx ->
            val (key, start, end) = periodRanges[idx]
            ReportAccumulator(key, start, end)
        }

        for (sale in snap.sales) {
            val bDate = sale.businessDate
            val status = sale.status
            var sub: BigDecimal? = null
            var disc: BigDecimal? = null
            var tot: BigDecimal? = null
            var cogs: BigDecimal? = null
            val isRecipe = sale.cogsSource == "recipe"
            for (acc in accs) {
                if (bDate < acc.startDate || bDate > acc.endDate) continue
                when (status) {
                    "voided" -> acc.voidCount++
                    "completed" -> {
                        if (sub == null) {
                            sub = sale.subtotal.bd()
                            disc = sale.discount.bd()
                            tot = sale.total.bd()
                            cogs = sale.cogsTotal.bd()
                        }
                        acc.completedCount++
                        acc.grossSales += sub
                        acc.discounts += disc!!
                        acc.netSales += tot!!
                        acc.cogsTotal += cogs!!
                        if (isRecipe) acc.anyRecipe = true else acc.anyNonRecipe = true
                        for (item in sale.items) {
                            val key = item.menuNameSnapshot
                            acc.menuQty[key] = (acc.menuQty[key] ?: 0) + item.qty
                            acc.menuRev[key] = (acc.menuRev[key] ?: BigDecimal.ZERO) + item.lineTotal.bd()
                        }
                    }
                }
            }
        }

        val catTypes = HashMap<String, AccountingType>(snap.expenseCategories.size)
        for (cat in snap.expenseCategories) {
            catTypes[cat.id] = AccountingType.fromApi(cat.accountingType)
        }

        for (exp in snap.expenses) {
            val eDate = exp.expenseDate
            val type = catTypes[exp.categoryId] ?: continue
            var amt: BigDecimal? = null
            for (acc in accs) {
                if (eDate < acc.startDate || eDate > acc.endDate) continue
                if (amt == null) amt = exp.amount.bd()
                when (type) {
                    AccountingType.OPERATING_EXPENSE -> acc.operatingExpenses += amt
                    AccountingType.OWNER_EQUITY -> acc.ownerEquityIn += amt
                    AccountingType.OWNER_DRAW -> acc.ownerDrawOut += amt
                    else -> Unit
                }
            }
        }

        for (tx in snap.cashTransactions) {
            if (tx.referenceType == "cash_transfer" || tx.referenceType == "qris_settlement") continue
            val tDate = tx.transactionDate
            var amt: BigDecimal? = null
            for (acc in accs) {
                if (tDate < acc.startDate || tDate > acc.endDate) continue
                if (amt == null) amt = tx.amount.bd()
                if (amt > BigDecimal.ZERO) acc.cashIn += amt
                else if (amt < BigDecimal.ZERO) acc.cashOut += amt.abs()
            }
        }

        val result = HashMap<String, FinancialReport>(accs.size)
        for (acc in accs) result[acc.key] = acc.toReport()
        return result
    }

    override suspend fun getAuditLogs(): Result<List<AuditLogEntry>> = mutex.withLock {
        runCatching {
            getSnapshotLocked().auditLogs.map {
                AuditLogEntry(it.id, it.action, it.entityType, it.createdAt, it.newValueSummary)
            }
        }
    }

    private fun computeAccountBalances(snap: LocalStoreSnapshot): List<CashAccountBalance> {
        val deltaMap = HashMap<String, BigDecimal>(snap.cashAccounts.size)
        for (tx in snap.cashTransactions) {
            deltaMap[tx.cashAccountId] = (deltaMap[tx.cashAccountId] ?: BigDecimal.ZERO) + tx.amount.bd()
        }
        return snap.cashAccounts.map { acc ->
            val opening = acc.openingBalance.bd()
            val delta = deltaMap[acc.id] ?: BigDecimal.ZERO
            CashAccountBalance(
                accountId = acc.id,
                name = acc.name,
                accountType = AccountType.fromApi(acc.accountType),
                openingBalance = opening,
                ledgerDelta = delta,
                currentBalance = opening + delta,
            )
        }
    }

    private fun resolveAccountIdForPayment(snap: LocalStoreSnapshot, method: PaymentMethod): String {
        val targetType = when (method) {
            PaymentMethod.CASH -> AccountType.CASH
            PaymentMethod.QRIS -> AccountType.QRIS_CLEARING
            PaymentMethod.TRANSFER -> AccountType.BANK
        }
        return snap.cashAccounts.firstOrNull { AccountType.fromApi(it.accountType) == targetType }?.id
            ?: snap.cashAccounts.first().id
    }

    private fun nextInvoiceNumber(snap: LocalStoreSnapshot, businessDate: String): String {
        val prefix = "INV-${businessDate.replace("-", "")}-"
        var maxSeq = 0
        for (sale in snap.sales) {
            if (sale.invoiceNumber.startsWith(prefix)) {
                val parsed = sale.invoiceNumber.removePrefix(prefix).toIntOrNull()
                if (parsed != null && parsed > maxSeq) maxSeq = parsed
            }
        }
        return "$prefix${(maxSeq + 1).toString().padStart(4, '0')}"
    }

    private fun <T> prependOne(item: T, existing: List<T>): List<T> {
        val result = ArrayList<T>(existing.size + 1)
        result.add(item)
        result.addAll(existing)
        return result
    }

    private fun <T> prependAll(items: List<T>, existing: List<T>): List<T> {
        val result = ArrayList<T>(items.size + existing.size)
        result.addAll(items)
        result.addAll(existing)
        return result
    }

    private fun nowJakartaIso(): String = Formatters.nowJakartaIso()

    suspend fun postPurchaseWithUnit(
        userId: String,
        supplierName: String,
        purchaseDate: String,
        paymentStatus: String,
        cashAccountId: String?,
        items: List<PurchaseItemDraft>,
        note: String,
        businessUnit: BusinessUnit = BusinessUnit.WARUNG,
        cateringOrderId: String? = null,
        productionBatchId: String? = null,
        purchasePurpose: String = "general",
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(items.isNotEmpty()) { "Tambahkan minimal satu bahan belanja." }
            if (paymentStatus == "paid") {
                require(!cashAccountId.isNullOrBlank()) { "Pilih pakai uang mana untuk bayar belanja." }
            }
            val snap = getSnapshotLocked()
            val nowTs = nowJakartaIso()
            val poId = "po-${UUID.randomUUID().toString().take(8)}"
            val poNumber = "PO-${purchaseDate.replace("-", "")}-${(snap.purchases.size + 1).toString().padStart(4, '0')}"
            val totalAmount = FinancialEngine.calculatePurchaseTotal(items)

            val ingMap = snap.ingredients.associateBy { it.id }.toMutableMap()
            val newMovements = mutableListOf<StoredStockMovement>()

            items.forEach { draft ->
                val ing = ingMap[draft.ingredient.id]
                    ?: throw IllegalArgumentException("Bahan ${draft.ingredient.name} tidak ditemukan.")
                val curStock = ing.currentStock.bd()
                val curAvg = ing.averageCost.bd()
                val addedBaseQty = draft.baseQty
                val addedSubtotal = draft.subtotal
                val newAvg = FinancialEngine.calculateWeightedAverageCost(curStock, curAvg, addedBaseQty, addedSubtotal)
                val unitCostBase = if (addedBaseQty > BigDecimal.ZERO) {
                    addedSubtotal.divide(addedBaseQty, 2, RoundingMode.HALF_UP)
                } else BigDecimal.ZERO

                ingMap[ing.id] = ing.copy(
                    currentStock = (curStock + addedBaseQty).scale4(),
                    averageCost = newAvg.scale2(),
                )
                newMovements += StoredStockMovement(
                    id = "sm-${UUID.randomUUID().toString().take(8)}",
                    ingredientId = ing.id,
                    userId = userId,
                    movementType = StockMovementType.PURCHASE.apiValue,
                    quantity = addedBaseQty.scale4(),
                    unitCost = unitCostBase.scale2(),
                    referenceType = "purchase",
                    referenceId = poId,
                    note = "Belanja $poNumber (${supplierName.ifBlank { "Pasar / Toko" }})",
                    createdAt = nowTs,
                )
            }

            val newPo = StoredPurchase(
                id = poId,
                purchaseNumber = poNumber,
                purchaseDate = purchaseDate,
                supplierName = supplierName.trim(),
                totalAmount = totalAmount.scale2(),
                paymentStatus = paymentStatus,
                note = note.trim(),
                createdAt = nowTs,
                businessUnit = businessUnit.apiValue,
                cateringOrderId = cateringOrderId?.takeIf { it.isNotBlank() },
                productionBatchId = productionBatchId?.takeIf { it.isNotBlank() },
                purchasePurpose = purchasePurpose.ifBlank { "general" },
            )

            val cashTx = if (paymentStatus == "paid" && cashAccountId != null) {
                listOf(
                    StoredCashTransaction(
                        id = "ctx-${UUID.randomUUID().toString().take(8)}",
                        cashAccountId = cashAccountId,
                        transactionType = "purchase",
                        amount = (-totalAmount).scale2(),
                        referenceType = "purchase",
                        referenceId = poId,
                        transactionDate = purchaseDate,
                        note = "Belanja bahan $poNumber (${supplierName.ifBlank { "Pasar" }})",
                        createdAt = nowTs,
                    )
                )
            } else emptyList()

            persistLocked(
                snap.copy(
                    purchases = listOf(newPo) + snap.purchases,
                    ingredients = snap.ingredients.map { ingMap[it.id] ?: it },
                    stockMovements = newMovements + snap.stockMovements,
                    cashTransactions = cashTx + snap.cashTransactions,
                )
            )
        }
    }

    suspend fun postExpenseWithUnit(
        userId: String,
        categoryId: String,
        amount: BigDecimal,
        paymentMethod: String,
        cashAccountId: String?,
        expenseDate: String,
        note: String,
        receiptUrl: String? = null,
        businessUnit: BusinessUnit = BusinessUnit.WARUNG,
        cateringOrderId: String? = null,
        productionBatchId: String? = null,
        expenseScope: ExpenseScope = ExpenseScope.GENERAL,
        expenseType: String = "operational",
    ): Result<Unit> = mutex.withLock {
        runCatching {
            require(amount > BigDecimal.ZERO) { "Jumlah uang harus lebih dari Rp0." }
            val snap = getSnapshotLocked()
            val category = snap.expenseCategories.firstOrNull { it.id == categoryId }
                ?: throw IllegalArgumentException("Kategori tidak ditemukan.")
            val acctType = AccountingType.fromApi(category.accountingType)
            val isPayable = paymentMethod == "payable"
            if (!isPayable) {
                require(!cashAccountId.isNullOrBlank()) { "Pilih sumber uangnya." }
            }

            val nowTs = nowJakartaIso()
            val expId = "exp-${UUID.randomUUID().toString().take(8)}"
            val newExp = StoredExpense(
                id = expId,
                categoryId = categoryId,
                amount = amount.scale2(),
                paymentMethod = paymentMethod,
                paymentStatus = if (isPayable) "unpaid" else "paid",
                cashAccountId = if (isPayable) null else cashAccountId,
                expenseDate = expenseDate,
                note = note.trim(),
                receiptUrl = receiptUrl,
                createdAt = nowTs,
                businessUnit = businessUnit.apiValue,
                cateringOrderId = cateringOrderId?.takeIf { it.isNotBlank() },
                productionBatchId = productionBatchId?.takeIf { it.isNotBlank() },
                expenseScope = expenseScope.apiValue,
                expenseType = expenseType.ifBlank { "operational" },
            )

            val newCashTx = if (!isPayable && cashAccountId != null) {
                val signedAmount = if (acctType == AccountingType.OWNER_EQUITY) amount else -amount
                val txType = when (acctType) {
                    AccountingType.OWNER_EQUITY -> "owner_equity"
                    AccountingType.OWNER_DRAW -> "owner_draw"
                    else -> "expense"
                }
                listOf(
                    StoredCashTransaction(
                        id = "ctx-${UUID.randomUUID().toString().take(8)}",
                        cashAccountId = cashAccountId,
                        transactionType = txType,
                        amount = signedAmount.scale2(),
                        referenceType = "expense",
                        referenceId = expId,
                        transactionDate = expenseDate,
                        note = note.trim().ifBlank { category.name },
                        createdAt = nowTs,
                    )
                )
            } else emptyList()

            persistLocked(
                snap.copy(
                    expenses = listOf(newExp) + snap.expenses,
                    cashTransactions = newCashTx + snap.cashTransactions,
                )
            )
        }
    }

    // ─── Catering Module Delegated Operations ─────────────────────────────────

    suspend fun saveCustomer(
        existingId: String?,
        name: String,
        phone: String,
        email: String,
        address: String,
        customerType: CustomerType,
        notes: String,
    ): Result<Unit> = cateringOps.saveCustomer(existingId, name, phone, email, address, customerType, notes)

    suspend fun softDeleteCustomer(customerId: String): Result<Unit> = cateringOps.softDeleteCustomer(customerId)

    suspend fun saveCateringPackage(
        existingId: String?,
        packageName: String,
        description: String,
        packageType: CateringPackageType,
        sellingPricePerPortion: BigDecimal,
        minimumOrder: Int,
        items: List<CateringPackageItem>,
    ): Result<Unit> = cateringOps.saveCateringPackage(existingId, packageName, description, packageType, sellingPricePerPortion, minimumOrder, items)

    suspend fun toggleCateringPackageActive(packageId: String, isActive: Boolean): Result<Unit> =
        cateringOps.toggleCateringPackageActive(packageId, isActive)

    suspend fun updateAllPackagesMinimumOrder(minimumOrder: Int): Result<Unit> =
        cateringOps.updateAllPackagesMinimumOrder(minimumOrder)

    suspend fun saveRecipe(
        menuId: String,
        recipeName: String,
        outputQuantity: BigDecimal,
        outputUnit: String,
        items: List<RecipeItemDetail>,
    ): Result<Unit> = cateringOps.saveRecipe(menuId, recipeName, outputQuantity, outputUnit, items)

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
    ): Result<Unit> = cateringOps.createCateringOrder(
        customerId, eventDate, eventTime, eventName, eventAddress, contactPerson, contactPhone,
        items, discountAmount, deliveryFee, additionalFee, downPaymentRequired, notes, initialStatus,
        newCustomerName, newCustomerPhone, initialPaymentMode, initialPaymentAmount, initialPaymentMethod,
        onCreatedOrderId,
    )

    suspend fun transitionCateringOrderStatus(
        orderId: String,
        newStatus: CateringOrderStatus,
        reason: String = "",
    ): Result<Unit> = cateringOps.transitionCateringOrderStatus(orderId, newStatus, reason)

    suspend fun createOrReviseQuotation(
        orderId: String,
        validUntil: String,
        termsConditions: String,
    ): Result<Unit> = cateringOps.createOrReviseQuotation(orderId, validUntil, termsConditions)

    suspend fun acceptQuotation(quotationId: String): Result<Unit> = cateringOps.acceptQuotation(quotationId)

    suspend fun recordCateringPayment(
        orderId: String,
        idempotencyKey: String,
        amount: BigDecimal,
        paymentMethod: PaymentMethod,
        cashAccountId: String?,
        paymentDate: String,
        referenceNumber: String,
        notes: String,
    ): Result<Unit> = cateringOps.recordCateringPayment(
        orderId, idempotencyKey, amount, paymentMethod, cashAccountId, paymentDate, referenceNumber, notes,
    )

    suspend fun reverseOrRefundCateringPayment(
        paymentId: String,
        asRefund: Boolean,
        reason: String,
    ): Result<Unit> = cateringOps.reverseOrRefundCateringPayment(paymentId, asRefund, reason)

    suspend fun createOrSyncProductionBatch(
        orderId: String,
        productionDate: String,
        notes: String,
    ): Result<Unit> = cateringOps.createOrSyncProductionBatch(orderId, productionDate, notes)

    suspend fun allocateBatchMaterials(batchId: String): Result<Unit> = cateringOps.allocateBatchMaterials(batchId)

    suspend fun issueProductionMaterial(
        batchId: String,
        ingredientId: String,
        quantity: BigDecimal,
        note: String = "",
    ): Result<Unit> = cateringOps.issueProductionMaterial(batchId, ingredientId, quantity, note)

    suspend fun returnProductionMaterial(
        batchId: String,
        ingredientId: String,
        quantity: BigDecimal,
        note: String = "",
    ): Result<Unit> = cateringOps.returnProductionMaterial(batchId, ingredientId, quantity, note)

    suspend fun recordProductionWaste(
        batchId: String,
        ingredientId: String,
        quantity: BigDecimal,
        note: String = "",
    ): Result<Unit> = cateringOps.recordProductionWaste(batchId, ingredientId, quantity, note)

    suspend fun updateProductionStatus(
        batchId: String,
        newStatus: ProductionStatus,
        actualPortions: Int,
        notes: String = "",
    ): Result<Unit> = cateringOps.updateProductionStatus(batchId, newStatus, actualPortions, notes)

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
    ): Result<Unit> = cateringOps.saveDelivery(
        existingId, orderId, deliveryDate, deliveryTime, recipientName, recipientPhone,
        deliveryAddress, driverName, vehicleDescription, deliveryFeeActual, notes,
    )

    suspend fun updateDeliveryStatus(
        deliveryId: String,
        newStatus: DeliveryStatus,
        proofUrl: String? = null,
        deliveredCounts: Map<String, Int> = emptyMap(),
        notes: String = "",
    ): Result<Unit> = cateringOps.updateDeliveryStatus(deliveryId, newStatus, proofUrl, deliveredCounts, notes)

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
    ): Result<Unit> = cateringOps.updateCateringOrder(
        orderId, eventDate, eventTime, eventName, eventAddress, contactPerson, contactPhone,
        items, discountAmount, deliveryFee, additionalFee, notes,
    )

    suspend fun exportBackupJson(): Result<String> = runCatching {
        mutex.withLock {
            val snap = getSnapshotLocked()
            snapshotAdapter.toJson(snap)
        }
    }

    suspend fun importBackupJson(jsonString: String): Result<Unit> = runCatching {
        mutex.withLock {
            val snap = snapshotAdapter.fromJson(jsonString)
                ?: throw IllegalArgumentException("Format file backup JSON tidak valid.")
            persistLocked(snap)
        }
    }

    private fun String.bd(): BigDecimal = toBigDecimalOrNull() ?: BigDecimal.ZERO
    private fun BigDecimal.scale2(): String = setScale(2, RoundingMode.HALF_UP).toPlainString()
    private fun BigDecimal.scale4(): String = setScale(4, RoundingMode.HALF_UP).toPlainString()
}
