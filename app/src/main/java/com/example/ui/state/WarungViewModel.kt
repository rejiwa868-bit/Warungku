package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.FinancialEngine
import com.example.core.Formatters
import com.example.core.ValidationResult
import com.example.data.local.AppMode
import com.example.data.local.LocalInteractiveWarungStore
import com.example.data.local.SessionStore
import com.example.data.repository.WarungDataSource
import com.example.data.repository.WarungRepository
import com.example.domain.BusinessUnit
import com.example.domain.CateringOrder
import com.example.domain.CateringPackage
import com.example.domain.CateringPayment
import com.example.domain.CateringQuotation
import com.example.domain.CombinedBusinessReport
import com.example.domain.Customer
import com.example.domain.Delivery
import com.example.domain.ExpenseScope
import com.example.domain.Ingredient
import com.example.domain.MenuItem
import com.example.domain.PaymentSplit
import com.example.domain.ProductionBatch
import com.example.domain.PurchaseItemDraft
import com.example.domain.Recipe
import com.example.domain.StaffProfile
import com.example.domain.StockMovementType
import com.example.domain.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class WarungViewModel(application: Application) : AndroidViewModel(application), WarungStore {
    private val sessionStore = SessionStore(application.applicationContext)
    private val localStore = LocalInteractiveWarungStore(application.applicationContext)
    private val cloudRepository = WarungRepository(sessionStore)

    private val _state = MutableStateFlow(WarungAppState())
    override val state: StateFlow<WarungAppState> = _state.asStateFlow()

    private var refreshJob: Job? = null
    private var reportJob: Job? = null
    private val mutationGuard = AtomicBoolean(false)

    private fun activeDataSource(): WarungDataSource =
        if (_state.value.session.isPreviewMode) localStore else cloudRepository

    override suspend fun exportBackupJson(): Result<String> = withContext(Dispatchers.IO) {
        activeDataSource().exportBackupJson()
    }

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val configured = cloudRepository.isSupabaseConfigured()
            val staffList = localStore.listStaffProfiles().getOrDefault(emptyList())
            val resolved = StaffProfile(
                id = staffList.firstOrNull()?.id ?: "u-warung",
                name = "Warung Tiga Siti",
                email = "",
                phone = "",
                role = UserRole.OWNER,
                isActive = true,
            )
            sessionStore.saveActiveStaff(resolved)
            _state.update {
                it.copy(
                    session = it.session.copy(
                        isBootstrapping = false,
                        appMode = AppMode.LOCAL_PREVIEW,
                        isSupabaseConfigured = configured,
                        hasCloudSession = false,
                        staffProfiles = staffList,
                        activeStaff = resolved,
                        authError = null,
                        pinError = null,
                    ),
                    feedback = it.feedback.copy(dataError = null),
                )
            }
            refreshAllData()
        }
    }

    override fun send(action: WarungAction) {
        when (action) {
            is WarungAction.Pos.SelectCategory ->
                _state.update { it.copy(pos = it.pos.copy(selectedMenuCategoryId = action.categoryId)) }
            is WarungAction.Pos.AddToCart -> addToCart(action.menu)
            is WarungAction.Pos.UpdateCartQty -> updateCartItemQty(action.menuId, action.delta)
            is WarungAction.Pos.UpdateCartItemDiscount -> updateCartItemDiscount(action.menuId, action.discount)
            is WarungAction.Pos.UpdateOrderDiscount ->
                _state.update { it.copy(pos = it.pos.copy(orderDiscount = action.discount.max(BigDecimal.ZERO))) }
            is WarungAction.Pos.UpdateOrderNote ->
                _state.update { it.copy(pos = it.pos.copy(orderNote = action.note)) }
            WarungAction.Pos.ClearCart -> clearCart()
            is WarungAction.Pos.CompleteSale -> completeSale(action.payments)
            WarungAction.Pos.DismissReceipt -> dismissReceipt()
            is WarungAction.Pos.VoidSale -> voidSale(action.saleId, action.reason)
            is WarungAction.Pos.UpdateSale -> updateSale(
                action.saleId,
                action.items,
                action.orderDiscount,
                action.payments,
                action.note,
            )

            is WarungAction.Inventory.AdjustStock ->
                adjustStock(action.ingredient, action.movementType, action.quantity, action.note)
            is WarungAction.Inventory.SaveIngredient ->
                saveIngredient(
                    action.existingId,
                    action.categoryId,
                    action.name,
                    action.baseUnit,
                    action.minimumStock,
                    action.averageCost,
                )
            is WarungAction.Inventory.PostPurchase ->
                postPurchase(
                    action.supplierName,
                    action.paymentStatus,
                    action.cashAccountId,
                    action.items,
                    action.note,
                    action.businessUnit,
                    action.cateringOrderId,
                    action.purchasePurpose,
                )
            is WarungAction.Inventory.SettlePurchasePayable ->
                settlePurchasePayable(action.purchaseId, action.cashAccountId)
            is WarungAction.Inventory.SaveMenu ->
                saveMenu(
                    action.existingId,
                    action.categoryId,
                    action.name,
                    action.price,
                    action.costEstimate,
                    action.isActive,
                    action.imageUrl,
                )
            is WarungAction.Inventory.DeleteMenu -> deleteMenu(action.menuId, action.menuName)
            is WarungAction.Inventory.CreateMenuCategory -> createMenuCategory(action.name)
            is WarungAction.Inventory.AddRecipeIngredient ->
                addRecipeIngredient(action.menuId, action.ingredientId, action.qtyRequired)
            is WarungAction.Inventory.DeleteRecipeIngredient -> deleteRecipeIngredient(action.recipeItemId)

            is WarungAction.Finance.PostExpense ->
                postExpense(
                    action.categoryId,
                    action.amount,
                    action.paymentMethod,
                    action.cashAccountId,
                    action.note,
                    action.receiptUrl,
                    action.businessUnit,
                    action.cateringOrderId,
                    action.expenseScope,
                )
            is WarungAction.Finance.CloseCashDay ->
                closeCashDay(
                    action.expectedCash,
                    action.actualBalances,
                    action.actualCashInput,
                    action.note,
                )

            is WarungAction.Reports.SelectPeriod -> selectReportPeriod(action.period)
            is WarungAction.Reports.UpdateBusinessSettings ->
                updateBusinessSettings(action.name, action.address, action.autoDeductRecipeStock)
            WarungAction.Reports.ResetPreviewData -> resetPreviewData()

            is WarungAction.Catering -> handleCateringAction(action)

            WarungAction.System.RefreshAll -> refreshAllData()
            is WarungAction.System.NotifyUser -> updateSnackbar(action.message, action.isError)
            is WarungAction.System.ImportBackupJson -> launchMutation(
                errorFallback = "Gagal memulihkan data dari file backup.",
                block = { warungRepo.importBackupJson(action.jsonString) },
                onSuccess = { latest, _ ->
                    refreshAllData()
                    latest to "Data warung berhasil dipulihkan dari backup!"
                },
            )
            WarungAction.System.ClearSnackbar ->
                _state.update { it.copy(feedback = it.feedback.copy(snackbarMessage = null, snackbarIsError = false)) }
        }
    }

    private fun updateSnackbar(msg: String, isError: Boolean) {
        _state.update { it.copy(feedback = it.feedback.copy(snackbarMessage = msg, snackbarIsError = isError)) }
    }

    private fun showSuccess(msg: String) = updateSnackbar(msg, isError = false)
    private fun showError(msg: String) = updateSnackbar(msg, isError = true)

    private fun buildPeriodRanges(): List<Triple<String, String, String>> =
        ReportPeriod.entries.map { period ->
            val (start, end) = period.dateRange()
            Triple(period.name, start, end)
        }

    private fun LocalInteractiveWarungStore.LocalStoreBundle.toRefreshBundle(): RefreshBundle {
        val mappedReports = HashMap<ReportPeriod, com.example.domain.FinancialReport>(periodReports.size)
        val mappedCombined = HashMap<ReportPeriod, CombinedBusinessReport>(combinedReports.size)
        for (period in ReportPeriod.entries) {
            periodReports[period.name]?.let { mappedReports[period] = it }
            combinedReports[period.name]?.let { mappedCombined[period] = it }
        }
        return RefreshBundle(
            settings = settings,
            balances = balances,
            menuCats = menuCategories,
            menus = menus,
            ingCats = ingredientCategories,
            ingredients = ingredients,
            recipes = recipes,
            expCats = expenseCategories,
            sales = sales,
            movements = movements,
            purchases = purchases,
            expenses = expenses,
            cashTx = cashTransactions,
            settlements = settlements,
            closings = closings,
            auditLogs = auditLogs,
            periodReports = mappedReports,
            customers = customers,
            cateringPackages = cateringPackages,
            advancedRecipes = advancedRecipes,
            cateringOrders = cateringOrders,
            cateringQuotations = cateringQuotations,
            cateringPayments = cateringPayments,
            productionBatches = productionBatches,
            deliveries = deliveries,
            combinedReports = mappedCombined,
        )
    }

    private fun applyRefreshBundle(st: WarungAppState, bundle: RefreshBundle): WarungAppState {
        val selPeriod = st.reports.selectedPeriod
        val (selStart, selEnd) = selPeriod.dateRange()
        val todayRep = bundle.periodReports[ReportPeriod.TODAY]
        val periodRep = bundle.periodReports[selPeriod] ?: todayRep
        return st.copy(
            session = st.session.copy(businessSettings = bundle.settings),
            catalog = st.catalog.copy(
                menuCategories = bundle.menuCats,
                menus = bundle.menus,
                menuRecipes = bundle.recipes,
                ingredientCategories = bundle.ingCats,
                ingredients = bundle.ingredients,
                expenseCategories = bundle.expCats,
            ),
            operations = st.operations.copy(
                accountBalances = bundle.balances,
                sales = bundle.sales,
                stockMovements = bundle.movements,
                purchases = bundle.purchases,
                expenses = bundle.expenses,
                cashTransactions = bundle.cashTx,
                qrisSettlements = bundle.settlements,
                cashClosings = bundle.closings,
                auditLogs = bundle.auditLogs,
            ),
            reports = st.reports.copy(
                todayReport = todayRep,
                periodReport = periodRep,
                periodReports = bundle.periodReports,
                customStartDate = selStart,
                customEndDate = selEnd,
            ),
            catering = st.catering.copy(
                customers = bundle.customers,
                packages = bundle.cateringPackages,
                recipes = bundle.advancedRecipes,
                orders = bundle.cateringOrders,
                quotations = bundle.cateringQuotations,
                payments = bundle.cateringPayments,
                productionBatches = bundle.productionBatches,
                deliveries = bundle.deliveries,
                combinedReports = bundle.combinedReports,
            ),
            feedback = st.feedback.copy(
                isDataLoading = false,
                dataError = null,
            ),
        )
    }

    private inline fun <T> launchMutation(
        errorFallback: String,
        crossinline block: suspend () -> Result<T>,
        crossinline onSuccess: (WarungAppState, T) -> Pair<WarungAppState, String>,
    ) {
        if (!mutationGuard.compareAndSet(false, true)) return
        val isLocal = _state.value.session.isPreviewMode
        viewModelScope.launch {
            _state.update { it.copy(feedback = it.feedback.copy(actionInFlight = true)) }
            try {
                val (result, refreshedLocal) = withContext(Dispatchers.IO) {
                    val res = block()
                    val bundle = if (res.isSuccess && isLocal) {
                        localStore.loadAllBundle(buildPeriodRanges()).getOrNull()?.toRefreshBundle()
                    } else {
                        null
                    }
                    res to bundle
                }
                result
                    .onSuccess { value ->
                        _state.update { current ->
                            val (updated, msg) = onSuccess(current, value)
                            val withData = if (refreshedLocal != null) {
                                applyRefreshBundle(updated, refreshedLocal)
                            } else {
                                updated
                            }
                            withData.copy(
                                feedback = withData.feedback.copy(
                                    actionInFlight = false,
                                    snackbarMessage = if (msg.isNotBlank()) msg else withData.feedback.snackbarMessage,
                                    snackbarIsError = if (msg.isNotBlank()) false else withData.feedback.snackbarIsError,
                                ),
                            )
                        }
                        if (!isLocal || refreshedLocal == null) {
                            refreshAllData()
                        }
                    }
                    .onFailure { err ->
                        _state.update {
                            it.copy(
                                feedback = it.feedback.copy(
                                    actionInFlight = false,
                                    snackbarMessage = err.message ?: errorFallback,
                                    snackbarIsError = true,
                                ),
                            )
                        }
                    }
            } finally {
                mutationGuard.set(false)
            }
        }
    }

    private fun refreshAllData() {
        val current = _state.value
        if (!current.session.isPreviewMode && !current.session.hasCloudSession) return
        val ds = activeDataSource()
        val isLocal = current.session.isPreviewMode
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(feedback = it.feedback.copy(isDataLoading = true, dataError = null)) }
            try {
                val bundle = withContext(Dispatchers.IO) {
                    if (isLocal) {
                        localStore.loadAllBundle(buildPeriodRanges()).getOrThrow().toRefreshBundle()
                    } else {
                        val settings = ds.getBusinessSettings().getOrNull()
                        val balances = ds.getAccountBalances().getOrThrow()
                        val menuCats = ds.getMenuCategories().getOrThrow()
                        val menus = ds.getMenus().getOrThrow()
                        val ingCats = ds.getIngredientCategories().getOrThrow()
                        val ingredients = ds.getIngredients().getOrThrow()
                        val recipes = ds.getMenuRecipes(ingredients).getOrDefault(emptyList())
                        val expCats = ds.getExpenseCategories().getOrThrow()
                        val sales = ds.getSales().getOrThrow()
                        val movements = ds.getStockMovements().getOrThrow()
                        val purchases = ds.getPurchases().getOrThrow()
                        val expenses = ds.getExpenses().getOrThrow()
                        val cashTx = ds.getCashTransactions().getOrThrow()
                        val settlements = ds.getQrisSettlements().getOrDefault(emptyList())
                        val closings = ds.getCashClosings().getOrThrow()
                        val auditLogs = ds.getAuditLogs().getOrDefault(emptyList())

                        val periodMap = mutableMapOf<ReportPeriod, com.example.domain.FinancialReport>()
                        val (tStart, tEnd) = ReportPeriod.TODAY.dateRange()
                        ds.getFinancialReport(tStart, tEnd).getOrNull()?.let { periodMap[ReportPeriod.TODAY] = it }
                        val sel = _state.value.reports.selectedPeriod
                        if (sel != ReportPeriod.TODAY) {
                            val (sStart, sEnd) = sel.dateRange()
                            ds.getFinancialReport(sStart, sEnd).getOrNull()?.let { periodMap[sel] = it }
                        }
                        RefreshBundle(
                            settings = settings,
                            balances = balances,
                            menuCats = menuCats,
                            menus = menus,
                            ingCats = ingCats,
                            ingredients = ingredients,
                            recipes = recipes,
                            expCats = expCats,
                            sales = sales,
                            movements = movements,
                            purchases = purchases,
                            expenses = expenses,
                            cashTx = cashTx,
                            settlements = settlements,
                            closings = closings,
                            auditLogs = auditLogs,
                            periodReports = periodMap,
                        )
                    }
                }

                _state.update { st -> applyRefreshBundle(st, bundle) }
            } catch (ex: kotlinx.coroutines.CancellationException) {
                throw ex
            } catch (ex: Exception) {
                _state.update {
                    it.copy(
                        feedback = it.feedback.copy(
                            isDataLoading = false,
                            dataError = ex.message ?: "Gagal membuka catatan warung.",
                        ),
                    )
                }
            }
        }
    }

    private fun addToCart(menu: MenuItem) {
        _state.update { current ->
            val updatedItems = current.pos.cartItems.toMutableList()
            val idx = updatedItems.indexOfFirst { it.menu.id == menu.id }
            if (idx >= 0) {
                updatedItems[idx] = updatedItems[idx].copy(qty = updatedItems[idx].qty + 1)
            } else {
                updatedItems.add(com.example.domain.CartItem(menu = menu, qty = 1))
            }
            current.copy(pos = current.pos.copy(cartItems = updatedItems, lastCompletedSale = null))
        }
    }

    private fun updateCartItemQty(menuId: String, delta: Int) {
        _state.update { current ->
            val updated = current.pos.cartItems.mapNotNull { item ->
                if (item.menu.id != menuId) {
                    item
                } else {
                    val newQty = item.qty + delta
                    if (newQty <= 0) null else item.copy(qty = newQty)
                }
            }
            current.copy(pos = current.pos.copy(cartItems = updated))
        }
    }

    private fun updateCartItemDiscount(menuId: String, discount: BigDecimal) {
        _state.update { current ->
            val updated = current.pos.cartItems.map { item ->
                if (item.menu.id == menuId) {
                    val safeDisc = discount.max(BigDecimal.ZERO).min(item.lineGross)
                    item.copy(itemDiscount = safeDisc)
                } else {
                    item
                }
            }
            current.copy(pos = current.pos.copy(cartItems = updated))
        }
    }

    private fun clearCart() {
        _state.update {
            it.copy(
                pos = it.pos.copy(
                    cartItems = emptyList(),
                    orderDiscount = BigDecimal.ZERO,
                    orderNote = "",
                    idempotencyKey = UUID.randomUUID().toString(),
                ),
            )
        }
    }

    private fun dismissReceipt() {
        _state.update {
            it.copy(
                pos = it.pos.copy(
                    lastCompletedSale = null,
                    lastCompletedReceiptItems = emptyList(),
                    lastCompletedPayments = emptyList(),
                ),
            )
        }
    }

    private fun completeSale(payments: List<PaymentSplit>) {
        val current = _state.value
        val staff = current.session.activeStaff ?: return showError("Pilih staf aktif terlebih dahulu.")
        if (current.pos.cartItems.isEmpty()) return showError("Keranjang masih kosong.")
        if (current.feedback.actionInFlight) return

        val totals = FinancialEngine.calculateCartTotals(current.pos.cartItems, current.pos.orderDiscount)
        when (val validation = FinancialEngine.validateSplitPayments(totals.netTotal, payments)) {
            is ValidationResult.Invalid -> {
                showError(validation.reason)
                return
            }
            ValidationResult.Valid -> Unit
        }

        val snapshotItems = current.pos.cartItems
        launchMutation(
            errorFallback = "Gagal menyimpan jualan.",
            block = {
                activeDataSource().completeSale(
                    userId = staff.id,
                    idempotencyKey = current.pos.idempotencyKey,
                    items = snapshotItems,
                    orderDiscount = current.pos.orderDiscount,
                    payments = payments,
                    note = current.pos.orderNote,
                )
            },
            onSuccess = { latest, resp ->
                val next = latest.copy(
                    pos = latest.pos.copy(
                        cartItems = emptyList(),
                        orderDiscount = BigDecimal.ZERO,
                        orderNote = "",
                        idempotencyKey = UUID.randomUUID().toString(),
                        lastCompletedSale = resp,
                        lastCompletedReceiptItems = snapshotItems,
                        lastCompletedPayments = payments,
                    ),
                )
                next to "Jualan ${resp.invoiceNumber} disimpan."
            },
        )
    }

    private fun voidSale(saleId: String, reason: String) {
        val actorId = _state.value.session.activeStaff?.id ?: "u-warung"
        if (reason.trim().length < 3) {
            return showError("Isi alasan batal minimal 3 huruf.")
        }
        launchMutation(
            errorFallback = "Gagal membatalkan jualan.",
            block = { activeDataSource().voidSale(saleId, actorId, reason) },
            onSuccess = { latest, _ -> latest to "Jualan dibatalkan & uang serta bahan sudah dikembalikan." },
        )
    }

    private fun updateSale(
        saleId: String,
        items: List<com.example.domain.CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ) {
        val actorId = _state.value.session.activeStaff?.id ?: "u-warung"
        if (items.isEmpty()) return showError("Pesanan minimal harus punya 1 menu.")
        val totals = FinancialEngine.calculateCartTotals(items, orderDiscount)
        when (val validation = FinancialEngine.validateSplitPayments(totals.netTotal, payments)) {
            is ValidationResult.Invalid -> return showError(validation.reason)
            ValidationResult.Valid -> Unit
        }
        launchMutation(
            errorFallback = "Gagal mengubah pesanan.",
            block = { activeDataSource().updateSale(saleId, actorId, items, orderDiscount, payments, note) },
            onSuccess = { latest, _ -> latest to "Pesanan diperbarui & catatan uang sudah disesuaikan." },
        )
    }

    private fun adjustStock(
        ingredient: Ingredient,
        movementType: StockMovementType,
        quantity: BigDecimal,
        note: String,
    ) {
        val staff = _state.value.session.activeStaff ?: return showError("Data warung belum siap.")
        when (val validation = FinancialEngine.validateStockAdjustment(ingredient.currentStock, movementType, quantity, note)) {
            is ValidationResult.Invalid -> return showError(validation.reason)
            ValidationResult.Valid -> Unit
        }
        launchMutation(
            errorFallback = "Gagal mengubah catatan bahan.",
            block = {
                activeDataSource().adjustStock(
                    ingredient.id,
                    staff.id,
                    movementType,
                    quantity,
                    ingredient.averageCost,
                    note,
                )
            },
            onSuccess = { latest, _ -> latest to "Catatan bahan ${ingredient.name} disimpan." },
        )
    }

    private fun saveIngredient(
        existingId: String?,
        categoryId: String,
        name: String,
        baseUnit: String,
        minimumStock: BigDecimal,
        averageCost: BigDecimal,
    ) {
        if (name.isBlank() || baseUnit.isBlank()) {
            return showError("Nama bahan dan satuannya wajib diisi.")
        }
        launchMutation(
            errorFallback = "Gagal menyimpan bahan.",
            block = { activeDataSource().saveIngredient(existingId, categoryId, name, baseUnit, minimumStock, averageCost) },
            onSuccess = { latest, _ -> latest to "Bahan warung disimpan." },
        )
    }

    private fun postPurchase(
        supplierName: String,
        paymentStatus: String,
        cashAccountId: String?,
        items: List<PurchaseItemDraft>,
        note: String,
        businessUnit: BusinessUnit = BusinessUnit.WARUNG,
        cateringOrderId: String? = null,
        purchasePurpose: String = "general",
    ) {
        val staff = _state.value.session.activeStaff ?: return showError("Data warung belum siap.")
        if (items.isEmpty()) return showError("Tambahkan minimal satu bahan belanja.")
        if (paymentStatus == "paid" && cashAccountId.isNullOrBlank()) {
            return showError("Pilih pakai uang mana untuk bayar belanja.")
        }
        val isLocal = _state.value.session.isPreviewMode
        launchMutation(
            errorFallback = "Gagal menyimpan belanja.",
            block = {
                if (isLocal) {
                    localStore.postPurchaseWithUnit(
                        userId = staff.id,
                        supplierName = supplierName,
                        purchaseDate = Formatters.todayJakartaDate(),
                        paymentStatus = paymentStatus,
                        cashAccountId = cashAccountId,
                        items = items,
                        note = note,
                        businessUnit = businessUnit,
                        cateringOrderId = cateringOrderId,
                        purchasePurpose = purchasePurpose,
                    )
                } else {
                    activeDataSource().postPurchase(
                        userId = staff.id,
                        supplierName = supplierName,
                        purchaseDate = Formatters.todayJakartaDate(),
                        paymentStatus = paymentStatus,
                        cashAccountId = cashAccountId,
                        items = items,
                        note = note,
                    )
                }
            },
            onSuccess = { latest, _ -> latest to "Belanja disimpan & sisa bahan bertambah." },
        )
    }

    private fun settlePurchasePayable(purchaseId: String, cashAccountId: String) {
        val staff = _state.value.session.activeStaff ?: return showError("Data warung belum siap.")
        launchMutation(
            errorFallback = "Gagal membayar bon belanja.",
            block = { activeDataSource().settlePurchasePayable(purchaseId, staff.id, cashAccountId, "Bayar bon belanja") },
            onSuccess = { latest, _ -> latest to "Bon belanja sudah dibayar lunas." },
        )
    }

    private fun saveMenu(
        existingId: String?,
        categoryId: String,
        name: String,
        price: BigDecimal,
        costEstimate: BigDecimal,
        isActive: Boolean,
        imageUrl: String?,
    ) {
        if (name.isBlank() || price < BigDecimal.ZERO) {
            return showError("Nama menu dan harga valid wajib diisi.")
        }
        launchMutation(
            errorFallback = "Gagal menyimpan menu.",
            block = { activeDataSource().saveMenu(existingId, categoryId, name, price, costEstimate, isActive, imageUrl) },
            onSuccess = { latest, _ -> latest to "Data menu berhasil disimpan." },
        )
    }

    private fun deleteMenu(menuId: String, menuName: String) {
        launchMutation(
            errorFallback = "Gagal menghapus menu.",
            block = { activeDataSource().deleteMenu(menuId) },
            onSuccess = { latest, _ ->
                val cleanedCart = latest.pos.cartItems.filterNot { it.menu.id == menuId }
                latest.copy(pos = latest.pos.copy(cartItems = cleanedCart)) to "Menu \"$menuName\" berhasil dihapus."
            },
        )
    }

    private fun createMenuCategory(name: String) {
        if (name.isBlank()) return showError("Nama kategori wajib diisi.")
        val nextSortOrder = _state.value.catalog.menuCategories.size + 1
        launchMutation(
            errorFallback = "Gagal menambah kategori.",
            block = { activeDataSource().createMenuCategory(name, nextSortOrder) },
            onSuccess = { latest, _ -> latest to "Kategori menu ditambahkan." },
        )
    }

    private fun addRecipeIngredient(menuId: String, ingredientId: String, qtyRequired: BigDecimal) {
        if (qtyRequired <= BigDecimal.ZERO) return showError("Takaran masak harus lebih dari 0.")
        launchMutation(
            errorFallback = "Gagal menambah takaran bahan.",
            block = { activeDataSource().addMenuRecipeItem(menuId, ingredientId, qtyRequired) },
            onSuccess = { latest, _ -> latest to "Takaran bahan ditambahkan." },
        )
    }

    private fun deleteRecipeIngredient(recipeItemId: String) {
        launchMutation(
            errorFallback = "Gagal menghapus takaran bahan.",
            block = { activeDataSource().deleteMenuRecipeItem(recipeItemId) },
            onSuccess = { latest, _ -> latest to "Takaran bahan dihapus." },
        )
    }

    private fun updateBusinessSettings(name: String, address: String, autoDeductRecipeStock: Boolean) {
        val current = _state.value.session.businessSettings ?: return
        if (name.isBlank()) return showError("Nama warung tidak boleh kosong.")
        launchMutation(
            errorFallback = "Gagal memperbarui info warung.",
            block = {
                activeDataSource().updateBusinessSettings(current.id, name.trim(), address.trim(), autoDeductRecipeStock)
            },
            onSuccess = { latest, _ -> latest to "Info warung diperbarui." },
        )
    }

    private fun postExpense(
        categoryId: String,
        amount: BigDecimal,
        paymentMethod: String,
        cashAccountId: String?,
        note: String,
        receiptUrl: String?,
        businessUnit: BusinessUnit = BusinessUnit.WARUNG,
        cateringOrderId: String? = null,
        expenseScope: ExpenseScope = ExpenseScope.GENERAL,
    ) {
        val staff = _state.value.session.activeStaff ?: return showError("Data warung belum siap.")
        if (amount <= BigDecimal.ZERO) return showError("Jumlah uang harus lebih dari Rp0.")
        if (paymentMethod != "payable" && cashAccountId.isNullOrBlank()) {
            return showError("Pilih sumber uangnya.")
        }
        val isLocal = _state.value.session.isPreviewMode
        launchMutation(
            errorFallback = "Gagal menyimpan catatan uang.",
            block = {
                if (isLocal) {
                    localStore.postExpenseWithUnit(
                        userId = staff.id,
                        categoryId = categoryId,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        cashAccountId = cashAccountId,
                        expenseDate = Formatters.todayJakartaDate(),
                        note = note,
                        receiptUrl = receiptUrl,
                        businessUnit = businessUnit,
                        cateringOrderId = cateringOrderId,
                        expenseScope = expenseScope,
                    )
                } else {
                    activeDataSource().postExpense(
                        userId = staff.id,
                        categoryId = categoryId,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        cashAccountId = cashAccountId,
                        expenseDate = Formatters.todayJakartaDate(),
                        note = note,
                        receiptUrl = receiptUrl,
                    )
                }
            },
            onSuccess = { latest, _ -> latest to "Catatan uang disimpan." },
        )
    }

    private fun closeCashDay(
        expectedCash: BigDecimal,
        actualBalances: Map<String, BigDecimal>,
        actualCashInput: BigDecimal,
        note: String,
    ) {
        val actorId = _state.value.session.activeStaff?.id ?: "u-warung"
        val (_, validation) = FinancialEngine.calculateCashClosingDifference(expectedCash, actualCashInput, note)
        if (validation is ValidationResult.Invalid) {
            return showError(validation.reason)
        }
        launchMutation(
            errorFallback = "Gagal menyimpan hitungan laci.",
            block = { activeDataSource().closeCashDay(actorId, Formatters.todayJakartaDate(), actualBalances, note) },
            onSuccess = { latest, _ -> latest to "Hitungan laci hari ini disimpan." },
        )
    }

    private fun selectReportPeriod(period: ReportPeriod) {
        val (start, end) = period.dateRange()
        val cached = _state.value.reports.periodReports[period]
        _state.update {
            it.copy(
                reports = it.reports.copy(
                    selectedPeriod = period,
                    customStartDate = start,
                    customEndDate = end,
                    periodReport = cached ?: it.reports.periodReport,
                ),
            )
        }
        if (cached != null && _state.value.session.isPreviewMode) return
        reportJob?.cancel()
        reportJob = viewModelScope.launch {
            withContext(Dispatchers.IO) {
                activeDataSource().getFinancialReport(start, end)
            }
                .onSuccess { rep ->
                    _state.update {
                        it.copy(
                            reports = it.reports.copy(
                                periodReport = rep,
                                periodReports = it.reports.periodReports + (period to rep),
                            ),
                        )
                    }
                }
                .onFailure { err -> showError(err.message ?: "Gagal memuat catatan.") }
        }
    }

    private fun resetPreviewData() {
        if (!_state.value.session.isPreviewMode) return
        if (!mutationGuard.compareAndSet(false, true)) return
        viewModelScope.launch {
            _state.update { it.copy(feedback = it.feedback.copy(actionInFlight = true)) }
            try {
                val (resetRes, bundle, staffList) = withContext(Dispatchers.IO) {
                    val res = localStore.resetToSeed()
                    if (res.isSuccess) {
                        val staff = localStore.listStaffProfiles().getOrDefault(emptyList())
                        val loaded = localStore.loadAllBundle(buildPeriodRanges()).getOrNull()?.toRefreshBundle()
                        Triple(res, loaded, staff)
                    } else {
                        Triple(res, null, emptyList())
                    }
                }
                resetRes
                    .onSuccess {
                        val owner = staffList.firstOrNull { it.role == UserRole.OWNER } ?: staffList.firstOrNull()
                        if (owner != null) {
                            withContext(Dispatchers.IO) { sessionStore.saveActiveStaff(owner) }
                        }
                        _state.update { latest ->
                            val updated = latest.copy(
                                session = latest.session.copy(
                                    staffProfiles = staffList,
                                    activeStaff = owner ?: latest.session.activeStaff,
                                ),
                                pos = PosCartSlice(),
                            )
                            val withData = if (bundle != null) applyRefreshBundle(updated, bundle) else updated
                            withData.copy(
                                feedback = withData.feedback.copy(
                                    actionInFlight = false,
                                    snackbarMessage = "Catatan berhasil dikembalikan ke awal.",
                                    snackbarIsError = false,
                                ),
                            )
                        }
                        if (bundle == null) refreshAllData()
                    }
                    .onFailure { err ->
                        _state.update {
                            it.copy(
                                feedback = it.feedback.copy(
                                    actionInFlight = false,
                                    snackbarMessage = err.message ?: "Gagal mengembalikan catatan.",
                                    snackbarIsError = true,
                                ),
                            )
                        }
                    }
            } finally {
                mutationGuard.set(false)
            }
        }
    }

    private fun handleCateringAction(action: WarungAction.Catering) {
        when (action) {
            is WarungAction.Catering.SaveCustomer -> launchMutation(
                errorFallback = "Gagal menyimpan pelanggan.",
                block = {
                    localStore.saveCustomer(
                        action.existingId, action.name, action.phone, action.email,
                        action.address, action.customerType, action.notes,
                    )
                },
                onSuccess = { latest, _ -> latest to "Data pelanggan disimpan." },
            )
            is WarungAction.Catering.ArchiveCustomer -> launchMutation(
                errorFallback = "Gagal mengarsipkan pelanggan.",
                block = { localStore.softDeleteCustomer(action.customerId) },
                onSuccess = { latest, _ -> latest to "Pelanggan ${action.customerName} diarsipkan." },
            )
            is WarungAction.Catering.SavePackage -> launchMutation(
                errorFallback = "Gagal menyimpan paket catering.",
                block = {
                    localStore.saveCateringPackage(
                        action.existingId, action.packageName, action.description,
                        action.packageType, action.sellingPricePerPortion, action.minimumOrder, action.items,
                    )
                },
                onSuccess = { latest, _ -> latest to "Paket catering disimpan." },
            )
            is WarungAction.Catering.TogglePackageActive -> launchMutation(
                errorFallback = "Gagal mengubah status paket.",
                block = { localStore.toggleCateringPackageActive(action.packageId, action.isActive) },
                onSuccess = { latest, _ ->
                    latest to if (action.isActive) "Paket diaktifkan." else "Paket dinonaktifkan."
                },
            )
            is WarungAction.Catering.UpdateAllPackagesMinimumOrder -> launchMutation(
                errorFallback = "Gagal mengubah minimum order semua paket.",
                block = { localStore.updateAllPackagesMinimumOrder(action.minimumOrder) },
                onSuccess = { latest, _ ->
                    latest to "Minimum order semua paket diatur ke ${action.minimumOrder} porsi."
                },
            )
            is WarungAction.Catering.SaveRecipe -> launchMutation(
                errorFallback = "Gagal menyimpan resep BOM.",
                block = {
                    localStore.saveRecipe(
                        action.menuId, action.recipeName, action.outputQuantity, action.outputUnit, action.items,
                    )
                },
                onSuccess = { latest, _ -> latest to "Resep versi baru disimpan." },
            )
            is WarungAction.Catering.CreateOrder -> {
                var createdOrderId: String? = null
                launchMutation(
                    errorFallback = "Gagal membuat pesanan catering.",
                    block = {
                        localStore.createCateringOrder(
                            customerId = action.customerId,
                            eventDate = action.eventDate,
                            eventTime = action.eventTime,
                            eventName = action.eventName,
                            eventAddress = action.eventAddress,
                            contactPerson = action.contactPerson,
                            contactPhone = action.contactPhone,
                            items = action.items,
                            discountAmount = action.discountAmount,
                            deliveryFee = action.deliveryFee,
                            additionalFee = action.additionalFee,
                            downPaymentRequired = action.downPaymentRequired,
                            notes = action.notes,
                            initialStatus = action.initialStatus,
                            newCustomerName = action.newCustomerName,
                            newCustomerPhone = action.newCustomerPhone,
                            initialPaymentMode = action.initialPaymentMode,
                            initialPaymentAmount = action.initialPaymentAmount,
                            initialPaymentMethod = action.initialPaymentMethod,
                            onCreatedOrderId = { createdOrderId = it },
                        )
                    },
                    onSuccess = { latest, _ ->
                        latest.copy(
                            catering = latest.catering.copy(lastCreatedOrderId = createdOrderId),
                        ) to "Pesanan catering berhasil dibuat."
                    },
                )
            }
            WarungAction.Catering.DismissCreatedOrderReceipt -> {
                _state.update { it.copy(catering = it.catering.copy(lastCreatedOrderId = null)) }
            }
            is WarungAction.Catering.UpdateOrder -> {
                launchMutation(
                    errorFallback = "Gagal memperbarui pesanan catering.",
                    block = {
                        localStore.updateCateringOrder(
                            orderId = action.orderId,
                            eventDate = action.eventDate,
                            eventTime = action.eventTime,
                            eventName = action.eventName,
                            eventAddress = action.eventAddress,
                            contactPerson = action.contactPerson,
                            contactPhone = action.contactPhone,
                            items = action.items,
                            discountAmount = action.discountAmount,
                            deliveryFee = action.deliveryFee,
                            additionalFee = action.additionalFee,
                            notes = action.notes,
                        )
                    },
                    onSuccess = { latest, _ -> latest to "Pesanan catering berhasil diperbarui." },
                )
            }
            WarungAction.Catering.DismissPaymentReceipt -> {
                _state.update { it.copy(catering = it.catering.copy(lastCreatedPaymentId = null)) }
            }
            is WarungAction.Catering.TransitionOrderStatus -> launchMutation(
                errorFallback = "Gagal mengubah status pesanan.",
                block = { localStore.transitionCateringOrderStatus(action.orderId, action.newStatus, action.reason) },
                onSuccess = { latest, _ -> latest to "Status pesanan diperbarui ke ${action.newStatus.label}." },
            )
            is WarungAction.Catering.CreateOrReviseQuotation -> launchMutation(
                errorFallback = "Gagal membuat penawaran.",
                block = { localStore.createOrReviseQuotation(action.orderId, action.validUntil, action.termsConditions) },
                onSuccess = { latest, _ -> latest to "Penawaran harga berhasil dibuat." },
            )
            is WarungAction.Catering.AcceptQuotation -> launchMutation(
                errorFallback = "Gagal menyetujui penawaran.",
                block = { localStore.acceptQuotation(action.quotationId) },
                onSuccess = { latest, _ -> latest to "Penawaran disetujui & pesanan terkonfirmasi." },
            )
            is WarungAction.Catering.RecordPayment -> launchMutation(
                errorFallback = "Gagal mencatat pembayaran catering.",
                block = {
                    localStore.recordCateringPayment(
                        action.orderId, action.idempotencyKey, action.amount, action.paymentMethod,
                        action.cashAccountId, action.paymentDate, action.referenceNumber, action.notes,
                    )
                },
                onSuccess = { latest, _ ->
                    val newPayment = latest.catering.payments.filter { it.cateringOrderId == action.orderId }.maxByOrNull { it.createdAt }
                    latest.copy(
                        catering = latest.catering.copy(lastCreatedPaymentId = newPayment?.id)
                    ) to "Pembayaran catering dicatat ke buku kas."
                },
            )
            is WarungAction.Catering.ReverseOrRefundPayment -> launchMutation(
                errorFallback = "Gagal memproses refund / pembatalan.",
                block = { localStore.reverseOrRefundCateringPayment(action.paymentId, action.asRefund, action.reason) },
                onSuccess = { latest, _ ->
                    latest to if (action.asRefund) "Refund dicatat & saldo kas disesuaikan." else "Pembayaran dibatalkan."
                },
            )
            is WarungAction.Catering.SyncProductionBatch -> launchMutation(
                errorFallback = "Gagal membuat batch produksi.",
                block = { localStore.createOrSyncProductionBatch(action.orderId, action.productionDate, action.notes) },
                onSuccess = { latest, _ -> latest to "Batch produksi & kebutuhan bahan diperbarui." },
            )
            is WarungAction.Catering.AllocateBatchMaterials -> launchMutation(
                errorFallback = "Gagal mengalokasikan bahan.",
                block = { localStore.allocateBatchMaterials(action.batchId) },
                onSuccess = { latest, _ -> latest to "Stok bahan berhasil dialokasikan (stok fisik belum berkurang)." },
            )
            is WarungAction.Catering.IssueProductionMaterial -> launchMutation(
                errorFallback = "Gagal mengeluarkan bahan produksi.",
                block = { localStore.issueProductionMaterial(action.batchId, action.ingredientId, action.quantity, action.note) },
                onSuccess = { latest, _ -> latest to "Bahan dikeluarkan ke dapur produksi." },
            )
            is WarungAction.Catering.ReturnProductionMaterial -> launchMutation(
                errorFallback = "Gagal mengembalikan sisa bahan.",
                block = { localStore.returnProductionMaterial(action.batchId, action.ingredientId, action.quantity, action.note) },
                onSuccess = { latest, _ -> latest to "Sisa bahan dikembalikan ke stok gudang." },
            )
            is WarungAction.Catering.RecordProductionWaste -> launchMutation(
                errorFallback = "Gagal mencatat waste produksi.",
                block = { localStore.recordProductionWaste(action.batchId, action.ingredientId, action.quantity, action.note) },
                onSuccess = { latest, _ -> latest to "Waste / susut bahan produksi dicatat." },
            )
            is WarungAction.Catering.UpdateProductionStatus -> launchMutation(
                errorFallback = "Gagal mengubah status produksi.",
                block = { localStore.updateProductionStatus(action.batchId, action.newStatus, action.actualPortions, action.notes) },
                onSuccess = { latest, _ -> latest to "Status produksi diperbarui ke ${action.newStatus.label}." },
            )
            is WarungAction.Catering.SaveDelivery -> launchMutation(
                errorFallback = "Gagal menyimpan jadwal pengiriman.",
                block = {
                    localStore.saveDelivery(
                        action.existingId, action.orderId, action.deliveryDate, action.deliveryTime,
                        action.recipientName, action.recipientPhone, action.deliveryAddress,
                        action.driverName, action.vehicleDescription, action.deliveryFeeActual, action.notes,
                    )
                },
                onSuccess = { latest, _ -> latest to "Jadwal pengiriman catering disimpan." },
            )
            is WarungAction.Catering.UpdateDeliveryStatus -> launchMutation(
                errorFallback = "Gagal memperbarui status pengiriman.",
                block = {
                    localStore.updateDeliveryStatus(
                        action.deliveryId, action.newStatus, action.proofUrl, action.deliveredCounts, action.notes,
                    )
                },
                onSuccess = { latest, _ -> latest to "Status pengiriman diperbarui ke ${action.newStatus.label}." },
            )
        }
    }

    private data class RefreshBundle(
        val settings: com.example.domain.BusinessSettings?,
        val balances: List<com.example.domain.CashAccountBalance>,
        val menuCats: List<com.example.domain.MenuCategory>,
        val menus: List<MenuItem>,
        val ingCats: List<com.example.domain.IngredientCategory>,
        val ingredients: List<Ingredient>,
        val recipes: List<com.example.domain.MenuRecipeItem>,
        val expCats: List<com.example.domain.ExpenseCategory>,
        val sales: List<com.example.domain.SaleRecord>,
        val movements: List<com.example.domain.StockMovement>,
        val purchases: List<com.example.domain.PurchaseRecord>,
        val expenses: List<com.example.domain.ExpenseRecord>,
        val cashTx: List<com.example.domain.CashTransaction>,
        val settlements: List<com.example.domain.QrisSettlement>,
        val closings: List<com.example.domain.CashClosing>,
        val auditLogs: List<com.example.domain.AuditLogEntry>,
        val periodReports: Map<ReportPeriod, com.example.domain.FinancialReport>,
        val customers: List<Customer> = emptyList(),
        val cateringPackages: List<CateringPackage> = emptyList(),
        val advancedRecipes: List<Recipe> = emptyList(),
        val cateringOrders: List<CateringOrder> = emptyList(),
        val cateringQuotations: List<CateringQuotation> = emptyList(),
        val cateringPayments: List<CateringPayment> = emptyList(),
        val productionBatches: List<ProductionBatch> = emptyList(),
        val deliveries: List<Delivery> = emptyList(),
        val combinedReports: Map<ReportPeriod, CombinedBusinessReport> = emptyMap(),
    )
}
