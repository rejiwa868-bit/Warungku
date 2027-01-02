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
import com.example.domain.BusinessUnit
import com.example.domain.CateringInitialPaymentMode
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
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
import com.example.domain.PaymentMethod
import com.example.domain.ProductionBatch
import com.example.domain.ProductionStatus
import com.example.domain.Recipe
import com.example.domain.RecipeItemDetail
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

@Immutable
data class CateringSlice(
    val customers: List<Customer> = emptyList(),
    val packages: List<CateringPackage> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val orders: List<CateringOrder> = emptyList(),
    val quotations: List<CateringQuotation> = emptyList(),
    val payments: List<CateringPayment> = emptyList(),
    val productionBatches: List<ProductionBatch> = emptyList(),
    val deliveries: List<Delivery> = emptyList(),
    val combinedReports: Map<ReportPeriod, CombinedBusinessReport> = emptyMap(),
    val lastCreatedOrderId: String? = null,
    val lastCreatedPaymentId: String? = null,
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
    val catering: CateringSlice = CateringSlice(),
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
            val businessUnit: BusinessUnit = BusinessUnit.WARUNG,
            val cateringOrderId: String? = null,
            val purchasePurpose: String = "general",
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
            val businessUnit: BusinessUnit = BusinessUnit.WARUNG,
            val cateringOrderId: String? = null,
            val expenseScope: ExpenseScope = ExpenseScope.GENERAL,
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

    sealed interface Catering : WarungAction {
        data class SaveCustomer(
            val existingId: String?,
            val name: String,
            val phone: String,
            val email: String = "",
            val address: String = "",
            val customerType: CustomerType = CustomerType.PERSONAL,
            val notes: String = "",
        ) : Catering

        data class ArchiveCustomer(val customerId: String, val customerName: String) : Catering

        data class SavePackage(
            val existingId: String?,
            val packageName: String,
            val description: String = "",
            val packageType: CateringPackageType = CateringPackageType.NASI_BOX_REGULER,
            val sellingPricePerPortion: BigDecimal,
            val minimumOrder: Int = 10,
            val items: List<CateringPackageItem>,
        ) : Catering

        data class TogglePackageActive(val packageId: String, val isActive: Boolean) : Catering

        data class UpdateAllPackagesMinimumOrder(val minimumOrder: Int) : Catering

        data class SaveRecipe(
            val menuId: String,
            val recipeName: String,
            val outputQuantity: BigDecimal,
            val outputUnit: String = "porsi",
            val items: List<RecipeItemDetail>,
        ) : Catering

        data class CreateOrder(
            val customerId: String,
            val newCustomerName: String = "",
            val newCustomerPhone: String = "",
            val eventDate: String,
            val eventTime: String = "11:00",
            val eventName: String,
            val eventAddress: String,
            val contactPerson: String,
            val contactPhone: String,
            val items: List<CateringOrderItem>,
            val discountAmount: BigDecimal = BigDecimal.ZERO,
            val deliveryFee: BigDecimal = BigDecimal.ZERO,
            val additionalFee: BigDecimal = BigDecimal.ZERO,
            val downPaymentRequired: BigDecimal = BigDecimal.ZERO,
            val notes: String = "",
            val initialStatus: CateringOrderStatus = CateringOrderStatus.DRAFT,
            val initialPaymentMode: CateringInitialPaymentMode = CateringInitialPaymentMode.UNPAID,
            val initialPaymentAmount: BigDecimal = BigDecimal.ZERO,
            val initialPaymentMethod: PaymentMethod = PaymentMethod.CASH,
        ) : Catering

        data class UpdateOrder(
            val orderId: String,
            val eventDate: String,
            val eventTime: String,
            val eventName: String,
            val eventAddress: String,
            val contactPerson: String,
            val contactPhone: String,
            val items: List<CateringOrderItem>,
            val discountAmount: BigDecimal,
            val deliveryFee: BigDecimal,
            val additionalFee: BigDecimal,
            val notes: String,
        ) : Catering

        data object DismissCreatedOrderReceipt : Catering
        data object DismissPaymentReceipt : Catering

        data class TransitionOrderStatus(
            val orderId: String,
            val newStatus: CateringOrderStatus,
            val reason: String = "",
        ) : Catering

        data class CreateOrReviseQuotation(
            val orderId: String,
            val validUntil: String,
            val termsConditions: String = "",
        ) : Catering

        data class AcceptQuotation(val quotationId: String) : Catering

        data class RecordPayment(
            val orderId: String,
            val idempotencyKey: String = UUID.randomUUID().toString(),
            val amount: BigDecimal,
            val paymentMethod: PaymentMethod,
            val cashAccountId: String? = null,
            val paymentDate: String = Formatters.todayJakartaDate(),
            val referenceNumber: String = "",
            val notes: String = "",
        ) : Catering

        data class ReverseOrRefundPayment(
            val paymentId: String,
            val asRefund: Boolean,
            val reason: String,
        ) : Catering

        data class SyncProductionBatch(
            val orderId: String,
            val productionDate: String,
            val notes: String = "",
        ) : Catering

        data class AllocateBatchMaterials(val batchId: String) : Catering

        data class IssueProductionMaterial(
            val batchId: String,
            val ingredientId: String,
            val quantity: BigDecimal,
            val note: String = "",
        ) : Catering

        data class ReturnProductionMaterial(
            val batchId: String,
            val ingredientId: String,
            val quantity: BigDecimal,
            val note: String = "",
        ) : Catering

        data class RecordProductionWaste(
            val batchId: String,
            val ingredientId: String,
            val quantity: BigDecimal,
            val note: String = "",
        ) : Catering

        data class UpdateProductionStatus(
            val batchId: String,
            val newStatus: ProductionStatus,
            val actualPortions: Int = 0,
            val notes: String = "",
        ) : Catering

        data class SaveDelivery(
            val existingId: String?,
            val orderId: String,
            val deliveryDate: String,
            val deliveryTime: String,
            val recipientName: String,
            val recipientPhone: String,
            val deliveryAddress: String,
            val driverName: String,
            val vehicleDescription: String,
            val deliveryFeeActual: BigDecimal = BigDecimal.ZERO,
            val notes: String = "",
        ) : Catering

        data class UpdateDeliveryStatus(
            val deliveryId: String,
            val newStatus: DeliveryStatus,
            val proofUrl: String? = null,
            val deliveredCounts: Map<String, Int> = emptyMap(),
            val notes: String = "",
        ) : Catering
    }

    sealed interface System : WarungAction {
        data object RefreshAll : System
        data class NotifyUser(val message: String, val isError: Boolean = false) : System
        data class ImportBackupJson(val jsonString: String) : System
        data object ClearSnackbar : System
    }
}

@Stable
interface WarungStore {
    val state: StateFlow<WarungAppState>
    fun send(action: WarungAction)
    suspend fun exportBackupJson(): Result<String>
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
