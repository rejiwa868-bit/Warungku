package com.example.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Formatters
import com.example.data.local.AppMode
import com.example.data.remote.CompleteSaleResponse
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
import com.example.domain.PaymentSplit
import com.example.domain.PurchaseItemDraft
import com.example.domain.PurchaseRecord
import com.example.domain.QrisSettlement
import com.example.domain.SaleRecord
import com.example.domain.StaffProfile
import com.example.domain.StockMovement
import com.example.domain.StockMovementType
import kotlinx.coroutines.flow.StateFlow
import java.math.BigDecimal
import java.util.UUID

import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class ReportPeriod(val label: String) {
    TODAY("Hari Ini"),
    WEEK("7 Hari"),
    MONTH("Bulan Ini"),
    LAST_MONTH("Bulan Lalu");

    fun dateRange(): Pair<String, String> = when (this) {
        TODAY -> {
            val today = Formatters.todayJakartaDate()
            today to today
        }
        WEEK -> Formatters.daysAgoJakartaDate(6) to Formatters.todayJakartaDate()
        MONTH -> Formatters.startOfMonthJakartaDate() to Formatters.todayJakartaDate()
        LAST_MONTH -> Formatters.startOfLastMonthJakartaDate() to Formatters.endOfLastMonthJakartaDate()
    }
}

/**
 * Kontrak dua arah ala SwiftUI @Binding untuk menyambungkan komponen UI dengan state atau aksi.
 */
@Stable
class ViewBinding<T>(
    val value: T,
    val onChange: (T) -> Unit,
)

fun <T> MutableState<T>.asBinding(): ViewBinding<T> = ViewBinding(
    value = value,
    onChange = { value = it },
)

fun <T> bindingOf(value: T, onChange: (T) -> Unit): ViewBinding<T> = ViewBinding(value, onChange)

@Immutable
data class SessionSlice(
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
    val businessSettings: BusinessSettings? = null,
) {
    val isPreviewMode: Boolean get() = appMode == AppMode.LOCAL_PREVIEW
}

@Immutable
data class CatalogSlice(
    val menuCategories: List<MenuCategory> = emptyList(),
    val menus: List<MenuItem> = emptyList(),
    val menuRecipes: List<MenuRecipeItem> = emptyList(),
    val ingredientCategories: List<IngredientCategory> = emptyList(),
    val ingredients: List<Ingredient> = emptyList(),
    val expenseCategories: List<ExpenseCategory> = emptyList(),
)

@Immutable
data class OperationsSlice(
    val accountBalances: List<CashAccountBalance> = emptyList(),
    val sales: List<SaleRecord> = emptyList(),
    val stockMovements: List<StockMovement> = emptyList(),
    val purchases: List<PurchaseRecord> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val cashTransactions: List<CashTransaction> = emptyList(),
    val qrisSettlements: List<QrisSettlement> = emptyList(),
    val cashClosings: List<CashClosing> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
)

@Immutable
data class ReportSlice(
    val todayReport: FinancialReport? = null,
    val periodReport: FinancialReport? = null,
    val periodReports: Map<ReportPeriod, FinancialReport> = emptyMap(),
    val selectedPeriod: ReportPeriod = ReportPeriod.TODAY,
    val customStartDate: String = Formatters.todayJakartaDate(),
    val customEndDate: String = Formatters.todayJakartaDate(),
)

@Immutable
data class PosCartSlice(
    val selectedMenuCategoryId: String? = null,
    val cartItems: List<CartItem> = emptyList(),
    val orderDiscount: BigDecimal = BigDecimal.ZERO,
    val orderNote: String = "",
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val lastCompletedSale: CompleteSaleResponse? = null,
    val lastCompletedReceiptItems: List<CartItem> = emptyList(),
    val lastCompletedPayments: List<PaymentSplit> = emptyList(),
)

@Immutable
data class FeedbackSlice(
    val isDataLoading: Boolean = false,
    val dataError: String? = null,
    val actionInFlight: Boolean = false,
    val snackbarMessage: String? = null,
    val snackbarIsError: Boolean = false,
)

/**
 * Single Source of Truth terstruktur dengan irisan domain @Immutable bergaya SwiftUI.
 */
@Immutable
data class WarungAppState(
    val session: SessionSlice = SessionSlice(),
    val catalog: CatalogSlice = CatalogSlice(),
    val operations: OperationsSlice = OperationsSlice(),
    val reports: ReportSlice = ReportSlice(),
    val pos: PosCartSlice = PosCartSlice(),
    val feedback: FeedbackSlice = FeedbackSlice(),
)

/**
 * Daftar aksi satu arah terpusat (Unidirectional Data Flow) untuk seluruh interaksi aplikasi.
 */
sealed interface WarungAction {
    sealed interface Pos : WarungAction {
        data class SelectCategory(val categoryId: String?) : Pos
        data class AddToCart(val menu: MenuItem) : Pos
        data class UpdateCartQty(val menuId: String, val delta: Int) : Pos
        data class UpdateCartItemDiscount(val menuId: String, val discount: BigDecimal) : Pos
        data class UpdateOrderDiscount(val discount: BigDecimal) : Pos
        data class UpdateOrderNote(val note: String) : Pos
        data object ClearCart : Pos
        data class CompleteSale(val payments: List<PaymentSplit>) : Pos
        data object DismissReceipt : Pos
        data class VoidSale(val saleId: String, val reason: String) : Pos
        data class UpdateSale(
            val saleId: String,
            val items: List<CartItem>,
            val orderDiscount: BigDecimal,
            val payments: List<PaymentSplit>,
            val note: String,
        ) : Pos
    }

    sealed interface Inventory : WarungAction {
        data class AdjustStock(
            val ingredient: Ingredient,
            val movementType: StockMovementType,
            val quantity: BigDecimal,
            val note: String,
        ) : Inventory

        data class SaveIngredient(
            val existingId: String?,
            val categoryId: String,
            val name: String,
            val baseUnit: String,
            val minimumStock: BigDecimal,
            val averageCost: BigDecimal,
        ) : Inventory

        data class PostPurchase(
            val supplierName: String,
            val paymentStatus: String,
            val cashAccountId: String?,
            val items: List<PurchaseItemDraft>,
            val note: String,
        ) : Inventory

        data class SettlePurchasePayable(
            val purchaseId: String,
            val cashAccountId: String,
        ) : Inventory

        data class SaveMenu(
            val existingId: String?,
            val categoryId: String,
            val name: String,
            val price: BigDecimal,
            val costEstimate: BigDecimal,
            val isActive: Boolean,
            val imageUrl: String? = null,
        ) : Inventory

        data class DeleteMenu(
            val menuId: String,
            val menuName: String,
        ) : Inventory

        data class CreateMenuCategory(val name: String) : Inventory

        data class AddRecipeIngredient(
            val menuId: String,
            val ingredientId: String,
            val qtyRequired: BigDecimal,
        ) : Inventory

        data class DeleteRecipeIngredient(val recipeItemId: String) : Inventory
    }

    sealed interface Finance : WarungAction {
        data class PostExpense(
            val categoryId: String,
            val amount: BigDecimal,
            val paymentMethod: String,
            val cashAccountId: String?,
            val note: String,
            val receiptUrl: String?,
        ) : Finance

        data class CloseCashDay(
            val expectedCash: BigDecimal,
            val actualBalances: Map<String, BigDecimal>,
            val actualCashInput: BigDecimal,
            val note: String,
        ) : Finance
    }

    sealed interface Reports : WarungAction {
        data class SelectPeriod(val period: ReportPeriod) : Reports
        data class UpdateBusinessSettings(
            val name: String,
            val address: String,
            val autoDeductRecipeStock: Boolean,
        ) : Reports

        data object ResetPreviewData : Reports
    }

    sealed interface System : WarungAction {
        data object RefreshAll : System
        data class NotifyUser(val message: String, val isError: Boolean = false) : System
        data object ClearSnackbar : System
    }
}

@Stable
interface WarungStore {
    val state: StateFlow<WarungAppState>
    fun send(action: WarungAction)
}

val LocalWarungStore = staticCompositionLocalOf<WarungStore> {
    error("WarungStore belum disediakan di Environment")
}

@Composable
fun rememberWarungStore(): WarungStore = LocalWarungStore.current

@Composable
fun rememberWarungState(): WarungAppState =
    LocalWarungStore.current.state.collectAsStateWithLifecycle().value

@Composable
fun <T> rememberWarungSlice(selector: (WarungAppState) -> T): T {
    val store = LocalWarungStore.current
    val initial = remember(store) { selector(store.state.value) }
    val sliceFlow = remember(store) {
        store.state.map(selector).distinctUntilChanged()
    }
    return sliceFlow.collectAsStateWithLifecycle(initialValue = initial).value
}
