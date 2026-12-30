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
import com.example.data.remote.CompleteSaleResponse
import com.example.data.repository.WarungDataSource
import com.example.data.repository.WarungRepository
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
import com.example.domain.PaymentSplit
import com.example.domain.PurchaseItemDraft
import com.example.domain.PurchaseRecord
import com.example.domain.QrisSettlement
import com.example.domain.SaleRecord
import com.example.domain.StaffProfile
import com.example.domain.StockMovement
import com.example.domain.StockMovementType
import com.example.domain.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

enum class ReportPeriod(val label: String) {
    TODAY("Hari Ini"),
    WEEK("7 Hari"),
    MONTH("Bulan Ini"),
}

data class WarungUiState(
    val isBootstrapping: Boolean = true,
    val appMode: AppMode = AppMode.LOCAL_PREVIEW,
    val isSupabaseConfigured: Boolean = true,
    val hasCloudSession: Boolean = false,
    val cloudEmail: String = "",
    val staffProfiles: List<StaffProfile> = emptyList(),
    val activeStaff: StaffProfile? = null,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val pinError: String? = null,
    val pinLockRemainingSeconds: Int = 0,
    val isDataLoading: Boolean = false,
    val dataError: String? = null,
    val actionInFlight: Boolean = false,
    val snackbarMessage: String? = null,
    val snackbarIsError: Boolean = false,

    // Master & Financial State
    val businessSettings: BusinessSettings? = null,
    val accountBalances: List<CashAccountBalance> = emptyList(),
    val menuCategories: List<MenuCategory> = emptyList(),
    val menus: List<MenuItem> = emptyList(),
    val menuRecipes: List<MenuRecipeItem> = emptyList(),
    val ingredientCategories: List<IngredientCategory> = emptyList(),
    val ingredients: List<Ingredient> = emptyList(),
    val expenseCategories: List<ExpenseCategory> = emptyList(),

    // Operational State
    val sales: List<SaleRecord> = emptyList(),
    val stockMovements: List<StockMovement> = emptyList(),
    val purchases: List<PurchaseRecord> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val cashTransactions: List<CashTransaction> = emptyList(),
    val qrisSettlements: List<QrisSettlement> = emptyList(),
    val cashClosings: List<CashClosing> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),

    // Dashboard & Reports
    val todayReport: FinancialReport? = null,
    val periodReport: FinancialReport? = null,
    val selectedPeriod: ReportPeriod = ReportPeriod.TODAY,
    val customStartDate: String = Formatters.todayJakartaDate(),
    val customEndDate: String = Formatters.todayJakartaDate(),

    // POS Cart State
    val selectedMenuCategoryId: String? = null,
    val cartItems: List<CartItem> = emptyList(),
    val orderDiscount: BigDecimal = BigDecimal.ZERO,
    val orderNote: String = "",
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val lastCompletedSale: CompleteSaleResponse? = null,
    val lastCompletedReceiptItems: List<CartItem> = emptyList(),
    val lastCompletedPayments: List<PaymentSplit> = emptyList(),
) {
    val isPreviewMode: Boolean get() = appMode == AppMode.LOCAL_PREVIEW
}

class WarungViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application.applicationContext)
    private val localStore = LocalInteractiveWarungStore(application.applicationContext)
    private val cloudRepository = WarungRepository(sessionStore)

    private fun activeDataSource(): WarungDataSource =
        if (_uiState.value.isPreviewMode) localStore else cloudRepository

    private val _uiState = MutableStateFlow(WarungUiState())
    val uiState: StateFlow<WarungUiState> = _uiState.asStateFlow()

    private var failedPinAttempts = 0

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val stored = sessionStore.current()
            val configured = cloudRepository.isSupabaseConfigured()
            if (stored.appMode == AppMode.LOCAL_PREVIEW) {
                startLocalPreviewSession(preferredStaffId = stored.activeStaffId, configured = configured)
            } else {
                cloudRepository.hydrateTokenFromStore()
                val restoredStaff = if (stored.hasActiveStaff) {
                    StaffProfile(
                        id = stored.activeStaffId,
                        name = stored.activeStaffName,
                        email = stored.activeStaffEmail,
                        phone = "",
                        role = stored.activeStaffRole ?: UserRole.CASHIER,
                        isActive = true,
                    )
                } else null

                _uiState.update {
                    it.copy(
                        isBootstrapping = false,
                        appMode = AppMode.SUPABASE_CLOUD,
                        isSupabaseConfigured = configured,
                        hasCloudSession = stored.hasCloudSession && configured,
                        cloudEmail = stored.cloudEmail,
                        activeStaff = restoredStaff,
                    )
                }
                if (stored.hasCloudSession && configured) {
                    loadStaffProfiles()
                    if (restoredStaff != null) {
                        refreshAllData()
                    }
                }
            }
        }
    }

    private suspend fun startLocalPreviewSession(preferredStaffId: String, configured: Boolean) {
        val staffList = localStore.listStaffProfiles().getOrDefault(emptyList())
        val resolved = staffList.firstOrNull { it.id == preferredStaffId }
            ?: staffList.firstOrNull { it.role == UserRole.OWNER }
            ?: staffList.firstOrNull()
        if (resolved != null && preferredStaffId != resolved.id) {
            sessionStore.saveActiveStaff(resolved)
        }
        _uiState.update {
            it.copy(
                isBootstrapping = false,
                appMode = AppMode.LOCAL_PREVIEW,
                isSupabaseConfigured = configured,
                hasCloudSession = false,
                staffProfiles = staffList,
                activeStaff = resolved,
                authError = null,
                pinError = null,
                dataError = null,
            )
        }
        refreshAllData()
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, snackbarIsError = false) }
    }

    fun notifyUser(msg: String, isError: Boolean = false) {
        _uiState.update { it.copy(snackbarMessage = msg, snackbarIsError = isError) }
    }

    private fun showSuccess(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg, snackbarIsError = false) }
    }

    private fun showError(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg, snackbarIsError = true) }
    }

    fun signInCloud(email: String, password: String) {
        if (email.isBlank() || !email.contains("@")) {
            _uiState.update { it.copy(authError = "Masukkan email akun Supabase yang valid.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(authError = "Kata sandi minimal 6 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            cloudRepository.signInCloud(email, password)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            hasCloudSession = true,
                            cloudEmail = email.trim(),
                            activeStaff = null,
                        )
                    }
                    loadStaffProfiles()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isAuthBusy = false, authError = err.message ?: "Gagal masuk ke Supabase.")
                    }
                }
        }
    }

    fun loadStaffProfiles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, pinError = null) }
            activeDataSource().listStaffProfiles()
                .onSuccess { list ->
                    _uiState.update { it.copy(isAuthBusy = false, staffProfiles = list) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isAuthBusy = false, pinError = err.message ?: "Gagal memuat daftar staf.")
                    }
                }
        }
    }

    fun verifyStaffPin(staffId: String, pin: String) {
        if (pin.length != 4 || pin.any { !it.isDigit() }) {
            _uiState.update { it.copy(pinError = "PIN harus 4 digit angka.") }
            return
        }
        if (failedPinAttempts >= 5) {
            _uiState.update { it.copy(pinError = "Terlalu banyak percobaan PIN gagal. Silakan login ulang.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, pinError = null) }
            cloudRepository.verifyAndSwitchStaff(staffId, pin)
                .onSuccess { staff ->
                    failedPinAttempts = 0
                    _uiState.update { it.copy(isAuthBusy = false, activeStaff = staff, pinError = null) }
                    refreshAllData()
                }
                .onFailure { err ->
                    failedPinAttempts += 1
                    _uiState.update {
                        it.copy(
                            isAuthBusy = false,
                            pinError = err.message ?: "PIN tidak sesuai.",
                        )
                    }
                }
        }
    }

    fun switchRoleQuick(staff: StaffProfile) {
        viewModelScope.launch {
            sessionStore.saveActiveStaff(staff)
            _uiState.update { it.copy(activeStaff = staff, pinError = null) }
            showSuccess("Peran aktif: ${staff.name} (${staff.role.label})")
            refreshAllData()
        }
    }

    fun requestStaffSwitch() {
        viewModelScope.launch {
            sessionStore.clearStaffSelection()
            _uiState.update { it.copy(activeStaff = null, pinError = null) }
            loadStaffProfiles()
        }
    }

    fun resetPreviewData() {
        if (!_uiState.value.isPreviewMode) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            localStore.resetToSeed()
                .onSuccess {
                    val staffList = localStore.listStaffProfiles().getOrDefault(emptyList())
                    val owner = staffList.firstOrNull { it.role == UserRole.OWNER } ?: staffList.firstOrNull()
                    if (owner != null) sessionStore.saveActiveStaff(owner)
                    _uiState.update {
                        it.copy(
                            actionInFlight = false,
                            staffProfiles = staffList,
                            activeStaff = owner ?: it.activeStaff,
                            cartItems = emptyList(),
                            orderDiscount = BigDecimal.ZERO,
                            orderNote = "",
                            idempotencyKey = UUID.randomUUID().toString(),
                            lastCompletedSale = null,
                        )
                    }
                    showSuccess("Data preview berhasil direset ke kondisi awal.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal mereset data preview.")
                }
        }
    }

    fun enableCloudMode() {
        val configured = cloudRepository.isSupabaseConfigured()
        _uiState.value = WarungUiState(
            isBootstrapping = false,
            appMode = AppMode.SUPABASE_CLOUD,
            isSupabaseConfigured = configured,
            hasCloudSession = false,
            cloudEmail = "",
        )
        viewModelScope.launch {
            sessionStore.switchMode(AppMode.SUPABASE_CLOUD, clearStaff = true)
            cloudRepository.hydrateTokenFromStore()
            val stored = sessionStore.current()
            val hasSession = stored.hasCloudSession && configured
            if (hasSession) {
                _uiState.update {
                    it.copy(
                        hasCloudSession = true,
                        cloudEmail = stored.cloudEmail,
                    )
                }
                loadStaffProfiles()
            }
        }
    }

    fun enableLocalPreviewMode() {
        viewModelScope.launch {
            sessionStore.switchMode(AppMode.LOCAL_PREVIEW, clearStaff = true)
            failedPinAttempts = 0
            startLocalPreviewSession(preferredStaffId = "", configured = cloudRepository.isSupabaseConfigured())
        }
    }

    fun signOutCloud() {
        viewModelScope.launch {
            cloudRepository.signOutCloud()
            failedPinAttempts = 0
            _uiState.value = WarungUiState(
                isBootstrapping = false,
                appMode = AppMode.SUPABASE_CLOUD,
                isSupabaseConfigured = cloudRepository.isSupabaseConfigured(),
                hasCloudSession = false,
            )
        }
    }

    fun refreshAllData() {
        val current = _uiState.value
        if (!current.isPreviewMode && !current.hasCloudSession) return
        val ds = activeDataSource()
        viewModelScope.launch {
            _uiState.update { it.copy(isDataLoading = true, dataError = null) }
            try {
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
                val today = Formatters.todayJakartaDate()
                val todayRep = ds.getFinancialReport(today, today).getOrNull()

                val st = _uiState.value
                val periodRep = if (st.customStartDate == today && st.customEndDate == today) {
                    todayRep
                } else {
                    ds.getFinancialReport(st.customStartDate, st.customEndDate).getOrNull()
                }

                val auditLogs = if (st.activeStaff?.role == UserRole.OWNER) {
                    ds.getAuditLogs().getOrDefault(emptyList())
                } else emptyList()

                _uiState.update {
                    it.copy(
                        isDataLoading = false,
                        dataError = null,
                        businessSettings = settings,
                        accountBalances = balances,
                        menuCategories = menuCats,
                        menus = menus,
                        menuRecipes = recipes,
                        ingredientCategories = ingCats,
                        ingredients = ingredients,
                        expenseCategories = expCats,
                        sales = sales,
                        stockMovements = movements,
                        purchases = purchases,
                        expenses = expenses,
                        cashTransactions = cashTx,
                        qrisSettlements = settlements,
                        cashClosings = closings,
                        todayReport = todayRep,
                        periodReport = periodRep,
                        auditLogs = auditLogs,
                    )
                }
            } catch (ex: Exception) {
                _uiState.update {
                    it.copy(
                        isDataLoading = false,
                        dataError = ex.message ?: "Gagal memuat data operasional warung.",
                    )
                }
            }
        }
    }

    // --- POS Cart Actions ---
    fun selectMenuCategory(categoryId: String?) {
        _uiState.update { it.copy(selectedMenuCategoryId = categoryId) }
    }

    fun addToCart(menu: MenuItem) {
        _uiState.update { state ->
            val current = state.cartItems.toMutableList()
            val idx = current.indexOfFirst { it.menu.id == menu.id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(qty = current[idx].qty + 1)
            } else {
                current.add(CartItem(menu = menu, qty = 1))
            }
            state.copy(cartItems = current, lastCompletedSale = null)
        }
    }

    fun updateCartItemQty(menuId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.cartItems.mapNotNull { item ->
                if (item.menu.id != menuId) item
                else {
                    val newQty = item.qty + delta
                    if (newQty <= 0) null else item.copy(qty = newQty)
                }
            }
            state.copy(cartItems = updated)
        }
    }

    fun updateCartItemDiscount(menuId: String, discount: BigDecimal) {
        _uiState.update { state ->
            val updated = state.cartItems.map { item ->
                if (item.menu.id == menuId) {
                    val safeDisc = discount.max(BigDecimal.ZERO).min(item.lineGross)
                    item.copy(itemDiscount = safeDisc)
                } else item
            }
            state.copy(cartItems = updated)
        }
    }

    fun updateOrderDiscount(discount: BigDecimal) {
        _uiState.update { it.copy(orderDiscount = discount.max(BigDecimal.ZERO)) }
    }

    fun updateOrderNote(note: String) {
        _uiState.update { it.copy(orderNote = note) }
    }

    fun clearCart() {
        _uiState.update {
            it.copy(
                cartItems = emptyList(),
                orderDiscount = BigDecimal.ZERO,
                orderNote = "",
                idempotencyKey = UUID.randomUUID().toString(),
            )
        }
    }

    fun dismissReceipt() {
        _uiState.update {
            it.copy(
                lastCompletedSale = null,
                lastCompletedReceiptItems = emptyList(),
                lastCompletedPayments = emptyList(),
            )
        }
    }

    fun completeSale(payments: List<PaymentSplit>) {
        val state = _uiState.value
        val staff = state.activeStaff ?: return showError("Pilih staf aktif terlebih dahulu.")
        if (state.cartItems.isEmpty()) return showError("Keranjang masih kosong.")
        if (state.actionInFlight) return

        val totals = FinancialEngine.calculateCartTotals(state.cartItems, state.orderDiscount)
        when (val validation = FinancialEngine.validateSplitPayments(totals.netTotal, payments)) {
            is ValidationResult.Invalid -> {
                showError(validation.reason)
                return
            }
            ValidationResult.Valid -> Unit
        }

        val snapshotItems = state.cartItems
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().completeSale(
                userId = staff.id,
                idempotencyKey = state.idempotencyKey,
                items = state.cartItems,
                orderDiscount = state.orderDiscount,
                payments = payments,
                note = state.orderNote,
            ).onSuccess { resp ->
                _uiState.update {
                    it.copy(
                        actionInFlight = false,
                        cartItems = emptyList(),
                        orderDiscount = BigDecimal.ZERO,
                        orderNote = "",
                        idempotencyKey = UUID.randomUUID().toString(),
                        lastCompletedSale = resp,
                        lastCompletedReceiptItems = snapshotItems,
                        lastCompletedPayments = payments,
                    )
                }
                showSuccess("Transaksi ${resp.invoiceNumber} berhasil disimpan.")
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(actionInFlight = false) }
                showError(err.message ?: "Gagal menyelesaikan transaksi.")
            }
        }
    }

    fun voidSale(saleId: String, reason: String) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        if (staff.role != UserRole.OWNER) {
            return showError("Hanya Owner yang dapat melakukan void transaksi.")
        }
        if (reason.trim().length < 3) {
            return showError("Alasan pembatalan wajib diisi minimal 3 karakter.")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().voidSale(saleId, staff.id, reason)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Transaksi berhasil di-void dan jurnal kas telah dibalik.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal membatalkan transaksi.")
                }
        }
    }

    // --- Inventory, Purchase, Menu & Recipes ---
    fun adjustStock(
        ingredient: Ingredient,
        movementType: StockMovementType,
        quantity: BigDecimal,
        note: String,
    ) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        when (val validation = FinancialEngine.validateStockAdjustment(ingredient.currentStock, movementType, quantity, note)) {
            is ValidationResult.Invalid -> return showError(validation.reason)
            ValidationResult.Valid -> Unit
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().adjustStock(ingredient.id, staff.id, movementType, quantity, ingredient.averageCost, note)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Mutasi stok ${ingredient.name} tercatat.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal memperbarui stok.")
                }
        }
    }

    fun saveIngredient(
        existingId: String?,
        categoryId: String,
        name: String,
        baseUnit: String,
        minimumStock: BigDecimal,
        averageCost: BigDecimal,
    ) {
        if (name.isBlank() || baseUnit.isBlank()) {
            return showError("Nama bahan dan satuan dasar wajib diisi.")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().saveIngredient(existingId, categoryId, name, baseUnit, minimumStock, averageCost)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Data bahan baku disimpan.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal menyimpan bahan baku.")
                }
        }
    }

    fun postPurchase(
        supplierName: String,
        paymentStatus: String,
        cashAccountId: String?,
        items: List<PurchaseItemDraft>,
        note: String,
    ) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        if (items.isEmpty()) return showError("Tambahkan minimal satu item pembelian.")
        if (paymentStatus == "paid" && cashAccountId.isNullOrBlank()) {
            return showError("Pilih akun kas untuk pembelian lunas.")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().postPurchase(
                userId = staff.id,
                supplierName = supplierName,
                purchaseDate = Formatters.todayJakartaDate(),
                paymentStatus = paymentStatus,
                cashAccountId = cashAccountId,
                items = items,
                note = note,
            ).onSuccess {
                _uiState.update { it.copy(actionInFlight = false) }
                showSuccess("Pembelian bahan berhasil dicatat & stok bertambah.")
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(actionInFlight = false) }
                showError(err.message ?: "Gagal menyimpan pembelian.")
            }
        }
    }

    fun settlePurchasePayable(purchaseId: String, cashAccountId: String) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().settlePurchasePayable(purchaseId, staff.id, cashAccountId, "Pelunasan utang pembelian")
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Utang pembelian berhasil dilunasi.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal melunasi pembelian.")
                }
        }
    }

    fun saveMenu(
        existingId: String?,
        categoryId: String,
        name: String,
        price: BigDecimal,
        costEstimate: BigDecimal,
        isActive: Boolean,
    ) {
        if (name.isBlank() || price < BigDecimal.ZERO) {
            return showError("Nama menu dan harga valid wajib diisi.")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().saveMenu(existingId, categoryId, name, price, costEstimate, isActive)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Data menu berhasil disimpan.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal menyimpan menu.")
                }
        }
    }

    fun createMenuCategory(name: String) {
        if (name.isBlank()) return showError("Nama kategori wajib diisi.")
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().createMenuCategory(name, _uiState.value.menuCategories.size + 1)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Kategori menu ditambahkan.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal menambah kategori.")
                }
        }
    }

    fun addRecipeIngredient(menuId: String, ingredientId: String, qtyRequired: BigDecimal) {
        if (qtyRequired <= BigDecimal.ZERO) return showError("Takaran resep harus lebih dari 0.")
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().addMenuRecipeItem(menuId, ingredientId, qtyRequired)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Komposisi resep ditambahkan.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal menambah komposisi resep.")
                }
        }
    }

    fun deleteRecipeIngredient(recipeItemId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().deleteMenuRecipeItem(recipeItemId)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Komposisi resep dihapus.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal menghapus komposisi resep.")
                }
        }
    }

    fun updateBusinessSettings(name: String, address: String, autoDeductRecipeStock: Boolean) {
        val current = _uiState.value.businessSettings ?: return
        if (name.isBlank()) return showError("Nama warung tidak boleh kosong.")
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().updateBusinessSettings(current.id, name.trim(), address.trim(), autoDeductRecipeStock)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Pengaturan warung diperbarui.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal memperbarui pengaturan.")
                }
        }
    }

    // --- Finance, QRIS Settlement & Cash Closing ---
    fun postExpense(
        categoryId: String,
        amount: BigDecimal,
        paymentMethod: String,
        cashAccountId: String?,
        note: String,
        receiptUrl: String?,
    ) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        if (amount <= BigDecimal.ZERO) return showError("Nominal harus lebih dari Rp0.")
        if (paymentMethod != "payable" && cashAccountId.isNullOrBlank()) {
            return showError("Pilih akun kas sumber pembayaran.")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().postExpense(
                userId = staff.id,
                categoryId = categoryId,
                amount = amount,
                paymentMethod = paymentMethod,
                cashAccountId = cashAccountId,
                expenseDate = Formatters.todayJakartaDate(),
                note = note,
                receiptUrl = receiptUrl,
            ).onSuccess {
                _uiState.update { it.copy(actionInFlight = false) }
                showSuccess("Catatan keuangan berhasil disimpan.")
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(actionInFlight = false) }
                showError(err.message ?: "Gagal menyimpan catatan keuangan.")
            }
        }
    }

    fun transferCash(fromId: String, toId: String, amount: BigDecimal, note: String) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        if (fromId == toId) return showError("Akun asal dan tujuan harus berbeda.")
        if (amount <= BigDecimal.ZERO) return showError("Nominal transfer harus lebih dari Rp0.")
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().transferCash(staff.id, fromId, toId, amount, note)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Transfer antar akun kas berhasil dicatat.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal melakukan transfer kas.")
                }
        }
    }

    fun settleQris(
        sourceQrisAccountId: String,
        destAccountId: String,
        grossAmount: BigDecimal,
        feeAmount: BigDecimal,
        referenceNumber: String,
        note: String,
    ) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        if (grossAmount <= BigDecimal.ZERO || feeAmount < BigDecimal.ZERO || grossAmount <= feeAmount) {
            return showError("Nominal settlement QRIS atau potongan MDR tidak valid.")
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().settleQris(
                userId = staff.id,
                sourceQrisAccountId = sourceQrisAccountId,
                destAccountId = destAccountId,
                grossAmount = grossAmount,
                feeAmount = feeAmount,
                referenceNumber = referenceNumber,
                note = note,
            ).onSuccess {
                _uiState.update { it.copy(actionInFlight = false) }
                showSuccess("Settlement QRIS berhasil dicairkan ke rekening tujuan.")
                refreshAllData()
            }.onFailure { err ->
                _uiState.update { it.copy(actionInFlight = false) }
                showError(err.message ?: "Gagal mencatat settlement QRIS.")
            }
        }
    }

    fun closeCashDay(expectedCash: BigDecimal, actualBalances: Map<String, BigDecimal>, actualCashInput: BigDecimal, note: String) {
        val staff = _uiState.value.activeStaff ?: return showError("Sesi staf tidak ditemukan.")
        if (staff.role != UserRole.OWNER) return showError("Hanya Owner yang dapat menutup kas harian.")
        val (_, validation) = FinancialEngine.calculateCashClosingDifference(expectedCash, actualCashInput, note)
        if (validation is ValidationResult.Invalid) {
            return showError(validation.reason)
        }
        viewModelScope.launch {
            _uiState.update { it.copy(actionInFlight = true) }
            activeDataSource().closeCashDay(staff.id, Formatters.todayJakartaDate(), actualBalances, note)
                .onSuccess {
                    _uiState.update { it.copy(actionInFlight = false) }
                    showSuccess("Tutup kas harian berhasil disimpan.")
                    refreshAllData()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(actionInFlight = false) }
                    showError(err.message ?: "Gagal melakukan tutup kas.")
                }
        }
    }

    // --- Reports ---
    fun selectReportPeriod(period: ReportPeriod) {
        val today = Formatters.todayJakartaDate()
        val start = when (period) {
            ReportPeriod.TODAY -> today
            ReportPeriod.WEEK -> Formatters.daysAgoJakartaDate(6)
            ReportPeriod.MONTH -> Formatters.startOfMonthJakartaDate()
        }
        _uiState.update {
            it.copy(selectedPeriod = period, customStartDate = start, customEndDate = today)
        }
        viewModelScope.launch {
            activeDataSource().getFinancialReport(start, today)
                .onSuccess { rep -> _uiState.update { it.copy(periodReport = rep) } }
                .onFailure { err -> showError(err.message ?: "Gagal memuat laporan periode.") }
        }
    }
}
