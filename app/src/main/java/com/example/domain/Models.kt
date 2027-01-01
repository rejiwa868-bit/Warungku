package com.example.domain

import java.math.BigDecimal

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
    data object Empty : UiState<Nothing>
}

enum class UserRole(val apiValue: String, val label: String) {
    OWNER("owner", "Pemilik"),
    CASHIER("cashier", "Kasir"),
    INVENTORY("inventory", "Stok & Dapur");

    companion object {
        fun fromApi(value: String?): UserRole =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: CASHIER
    }
}

enum class PaymentMethod(val apiValue: String, val label: String) {
    CASH("cash", "Uang Cash"),
    QRIS("qris", "Qris"),
    TRANSFER("transfer", "Transfer");

    companion object {
        fun fromApi(value: String?): PaymentMethod =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: CASH
    }
}

enum class AccountType(val apiValue: String, val label: String) {
    CASH("cash", "Uang Cash"),
    QRIS_CLEARING("qris_clearing", "Qris"),
    BANK("bank", "Transfer");

    companion object {
        fun fromApi(value: String?): AccountType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: CASH
    }
}

enum class AccountingType(val apiValue: String, val label: String) {
    OPERATING_EXPENSE("operating_expense", "Pengeluaran Warung"),
    OWNER_EQUITY("owner_equity", "Tambah Modal"),
    OWNER_DRAW("owner_draw", "Ambil Uang"),
    INVENTORY_PURCHASE("inventory_purchase", "Belanja Bahan"),
    PAYABLE_SETTLEMENT("payable_settlement", "Bayar Bon"),
    OTHER("other", "Lainnya");

    companion object {
        fun fromApi(value: String?): AccountingType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: OPERATING_EXPENSE
    }
}

enum class StockMovementType(val apiValue: String, val label: String, val isIncoming: Boolean) {
    OPENING("opening", "Stok Awal", true),
    PURCHASE("purchase", "Belanja Masuk (+)", true),
    ADJUSTMENT_IN("adjustment_in", "Tambah Catatan (+)", true),
    USAGE("usage", "Dipakai Masak (-)", false),
    WASTE("waste", "Rusak / Terbuang (-)", false),
    ADJUSTMENT_OUT("adjustment_out", "Kurangi Catatan (-)", false),
    SALE_DEDUCTION("sale_deduction", "Terpakai Jualan (-)", false),
    SALE_REVERSAL("sale_reversal", "Kembali Batal (+)", true),
    PRODUCTION_ISSUE("production_issue", "Keluar Produksi (-)", false),
    PRODUCTION_RETURN("production_return", "Retur Produksi (+)", true),
    PURCHASE_RETURN("purchase_return", "Retur Belanja (-)", false),
    TRANSFER("transfer", "Transfer Stok", false);

    companion object {
        fun fromApi(value: String?): StockMovementType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: USAGE
    }
}

data class StaffProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val isActive: Boolean,
)

data class BusinessSettings(
    val id: String,
    val businessName: String,
    val businessAddress: String,
    val timezone: String,
    val currency: String,
    val autoDeductRecipeStock: Boolean,
)

data class CashAccountBalance(
    val accountId: String,
    val name: String,
    val accountType: AccountType,
    val openingBalance: BigDecimal,
    val ledgerDelta: BigDecimal,
    val currentBalance: BigDecimal,
)

data class MenuCategory(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val isActive: Boolean,
)

data class MenuItem(
    val id: String,
    val categoryId: String,
    val name: String,
    val price: BigDecimal,
    val costEstimate: BigDecimal,
    val imageUrl: String?,
    val isActive: Boolean,
)

data class MenuRecipeItem(
    val id: String,
    val menuId: String,
    val ingredientId: String,
    val ingredientName: String,
    val baseUnit: String,
    val ingredientAverageCost: BigDecimal,
    val qtyRequired: BigDecimal,
) {
    val lineCost: BigDecimal get() = qtyRequired.multiply(ingredientAverageCost)
}

data class CartItem(
    val menu: MenuItem,
    val qty: Int,
    val itemDiscount: BigDecimal = BigDecimal.ZERO,
) {
    val lineGross: BigDecimal get() = menu.price.multiply(BigDecimal(qty))
    val lineNet: BigDecimal get() = (lineGross - itemDiscount).max(BigDecimal.ZERO)
}

data class PaymentSplit(
    val method: PaymentMethod,
    val amount: BigDecimal,
    val referenceNumber: String = "",
)

data class SaleRecord(
    val id: String,
    val invoiceNumber: String,
    val userId: String,
    val businessDate: String,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val total: BigDecimal,
    val cogsTotal: BigDecimal,
    val cogsSource: String,
    val status: String,
    val note: String,
    val createdAt: String,
    val voidReason: String?,
    val items: List<SaleItemRecord> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val customerId: String? = null,
    val businessUnit: BusinessUnit = BusinessUnit.WARUNG,
    val salesChannel: String = "pos",
)

data class SaleItemRecord(
    val id: String,
    val menuNameSnapshot: String,
    val qty: Int,
    val priceSnapshot: BigDecimal,
    val discount: BigDecimal,
    val lineTotal: BigDecimal,
    val menuId: String = "",
)

data class PaymentRecord(
    val id: String,
    val paymentMethod: PaymentMethod,
    val amount: BigDecimal,
    val status: String,
    val referenceNumber: String,
)

data class IngredientCategory(
    val id: String,
    val name: String,
    val isActive: Boolean,
)

data class Ingredient(
    val id: String,
    val categoryId: String,
    val name: String,
    val baseUnit: String,
    val currentStock: BigDecimal,
    val minimumStock: BigDecimal,
    val averageCost: BigDecimal,
    val isActive: Boolean,
) {
    val isLowStock: Boolean get() = currentStock <= minimumStock
}

data class StockMovement(
    val id: String,
    val ingredientId: String,
    val userId: String,
    val movementType: StockMovementType,
    val quantity: BigDecimal,
    val unitCost: BigDecimal,
    val referenceType: String,
    val note: String,
    val createdAt: String,
)

data class PurchaseRecord(
    val id: String,
    val purchaseNumber: String,
    val purchaseDate: String,
    val supplierName: String,
    val totalAmount: BigDecimal,
    val paymentStatus: String,
    val note: String,
    val createdAt: String,
    val businessUnit: BusinessUnit = BusinessUnit.WARUNG,
    val cateringOrderId: String? = null,
    val productionBatchId: String? = null,
    val purchasePurpose: String = "",
)

data class PurchaseItemDraft(
    val ingredient: Ingredient,
    val qty: BigDecimal,
    val unit: String,
    val conversionFactor: BigDecimal,
    val unitPrice: BigDecimal,
) {
    val baseQty: BigDecimal get() = qty.multiply(conversionFactor)
    val subtotal: BigDecimal get() = qty.multiply(unitPrice)
}

data class ExpenseCategory(
    val id: String,
    val name: String,
    val accountingType: AccountingType,
    val isActive: Boolean,
)

data class ExpenseRecord(
    val id: String,
    val categoryId: String,
    val amount: BigDecimal,
    val paymentMethod: String,
    val paymentStatus: String,
    val cashAccountId: String?,
    val expenseDate: String,
    val note: String,
    val receiptUrl: String?,
    val createdAt: String,
    val businessUnit: BusinessUnit = BusinessUnit.WARUNG,
    val cateringOrderId: String? = null,
    val productionBatchId: String? = null,
    val expenseScope: ExpenseScope = ExpenseScope.GENERAL,
    val expenseType: String = "",
)

data class CashTransaction(
    val id: String,
    val cashAccountId: String,
    val transactionType: String,
    val amount: BigDecimal,
    val referenceType: String,
    val transactionDate: String,
    val note: String,
    val createdAt: String,
)

data class QrisSettlement(
    val id: String,
    val sourceAccountId: String,
    val destinationAccountId: String,
    val grossAmount: BigDecimal,
    val feeAmount: BigDecimal,
    val netAmount: BigDecimal,
    val settlementDate: String,
    val referenceNumber: String,
    val note: String,
)

data class CashClosing(
    val id: String,
    val businessDate: String,
    val openingCash: BigDecimal,
    val expectedCash: BigDecimal,
    val actualCash: BigDecimal,
    val difference: BigDecimal,
    val note: String,
    val closedAt: String,
)

data class TopMenuStat(
    val name: String,
    val qtySold: Int,
    val revenue: BigDecimal,
)

data class FinancialReport(
    val startDate: String,
    val endDate: String,
    val grossSales: BigDecimal,
    val discounts: BigDecimal,
    val netSales: BigDecimal,
    val txCount: Int,
    val voidCount: Int,
    val cogsTotal: BigDecimal,
    val cogsIsEstimated: Boolean,
    val cogsSourceLabel: String,
    val grossProfit: BigDecimal,
    val operatingExpenses: BigDecimal,
    val operatingProfit: BigDecimal,
    val cashIn: BigDecimal,
    val cashOut: BigDecimal,
    val netCashFlow: BigDecimal,
    val ownerEquityIn: BigDecimal,
    val ownerDrawOut: BigDecimal,
    val topMenus: List<TopMenuStat>,
)

data class AuditLogEntry(
    val id: String,
    val action: String,
    val entityType: String,
    val createdAt: String,
    val newValueSummary: String,
)
