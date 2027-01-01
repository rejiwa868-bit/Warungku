package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthSignInRequest(
    val email: String,
    val password: String,
)

@JsonClass(generateAdapter = true)
data class AuthRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String,
)

@JsonClass(generateAdapter = true)
data class AuthSessionResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    val user: AuthUserDto? = null,
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String,
    val email: String? = null,
)

@JsonClass(generateAdapter = true)
data class StaffProfileDto(
    val id: String,
    val name: String,
    val email: String,
    val phone: String? = "",
    val role: String,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class VerifyPinRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_pin") val pin: String,
)

@JsonClass(generateAdapter = true)
data class BusinessSettingsDto(
    val id: String,
    @Json(name = "business_name") val businessName: String,
    @Json(name = "business_address") val businessAddress: String? = "",
    val timezone: String = "Asia/Jakarta",
    val currency: String = "IDR",
    @Json(name = "auto_deduct_recipe_stock") val autoDeductRecipeStock: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BusinessSettingsUpdateDto(
    @Json(name = "business_name") val businessName: String,
    @Json(name = "business_address") val businessAddress: String,
    @Json(name = "auto_deduct_recipe_stock") val autoDeductRecipeStock: Boolean,
)

@JsonClass(generateAdapter = true)
data class AccountBalanceDto(
    @Json(name = "account_id") val accountId: String,
    val name: String,
    @Json(name = "account_type") val accountType: String,
    @Json(name = "opening_balance") val openingBalance: Double = 0.0,
    @Json(name = "ledger_delta") val ledgerDelta: Double = 0.0,
    @Json(name = "current_balance") val currentBalance: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class MenuCategoryDto(
    val id: String,
    val name: String,
    @Json(name = "sort_order") val sortOrder: Int = 0,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class MenuCategoryUpsertDto(
    val name: String,
    @Json(name = "sort_order") val sortOrder: Int = 0,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class MenuDto(
    val id: String,
    @Json(name = "category_id") val categoryId: String,
    val name: String,
    val price: Double,
    @Json(name = "cost_estimate") val costEstimate: Double = 0.0,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class MenuUpsertDto(
    @Json(name = "category_id") val categoryId: String,
    val name: String,
    val price: Double,
    @Json(name = "cost_estimate") val costEstimate: Double,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "image_url") val imageUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class MenuRecipeDto(
    val id: String,
    @Json(name = "menu_id") val menuId: String,
    @Json(name = "ingredient_id") val ingredientId: String,
    @Json(name = "qty_required") val qtyRequired: Double,
)

@JsonClass(generateAdapter = true)
data class MenuRecipeInsertDto(
    @Json(name = "menu_id") val menuId: String,
    @Json(name = "ingredient_id") val ingredientId: String,
    @Json(name = "qty_required") val qtyRequired: Double,
)

@JsonClass(generateAdapter = true)
data class CompleteSaleItemDto(
    @Json(name = "menu_id") val menuId: String,
    val qty: Int,
    val discount: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class CompleteSalePaymentDto(
    @Json(name = "payment_method") val paymentMethod: String,
    val amount: Double,
    @Json(name = "reference_number") val referenceNumber: String = "",
)

@JsonClass(generateAdapter = true)
data class CompleteSaleRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_idempotency_key") val idempotencyKey: String,
    @Json(name = "p_items") val items: List<CompleteSaleItemDto>,
    @Json(name = "p_order_discount") val orderDiscount: Double,
    @Json(name = "p_payments") val payments: List<CompleteSalePaymentDto>,
    @Json(name = "p_note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class CompleteSaleResponse(
    val id: String,
    @Json(name = "invoice_number") val invoiceNumber: String,
    val total: Double,
    @Json(name = "business_date") val businessDate: String,
    val status: String,
    val duplicate: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class VoidSaleRequest(
    @Json(name = "p_sale_id") val saleId: String,
    @Json(name = "p_actor_id") val actorId: String,
    @Json(name = "p_reason") val reason: String,
)

@JsonClass(generateAdapter = true)
data class SaleDto(
    val id: String,
    @Json(name = "invoice_number") val invoiceNumber: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "business_date") val businessDate: String,
    val subtotal: Double,
    val discount: Double,
    val total: Double,
    @Json(name = "cogs_total") val cogsTotal: Double = 0.0,
    @Json(name = "cogs_source") val cogsSource: String = "estimate",
    val status: String,
    val note: String? = "",
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "void_reason") val voidReason: String? = null,
    @Json(name = "sale_items") val saleItems: List<SaleItemDto>? = emptyList(),
    val payments: List<PaymentDto>? = emptyList(),
)

@JsonClass(generateAdapter = true)
data class SaleItemDto(
    val id: String,
    @Json(name = "menu_name_snapshot") val menuNameSnapshot: String,
    val qty: Int,
    @Json(name = "price_snapshot") val priceSnapshot: Double,
    val discount: Double = 0.0,
    @Json(name = "line_total") val lineTotal: Double,
    @Json(name = "menu_id") val menuId: String? = null,
)

@JsonClass(generateAdapter = true)
data class PaymentDto(
    val id: String,
    @Json(name = "payment_method") val paymentMethod: String,
    val amount: Double,
    val status: String,
    @Json(name = "reference_number") val referenceNumber: String? = "",
)

@JsonClass(generateAdapter = true)
data class IngredientCategoryDto(
    val id: String,
    val name: String,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class IngredientDto(
    val id: String,
    @Json(name = "category_id") val categoryId: String,
    val name: String,
    @Json(name = "base_unit") val baseUnit: String,
    @Json(name = "current_stock") val currentStock: Double = 0.0,
    @Json(name = "minimum_stock") val minimumStock: Double = 0.0,
    @Json(name = "average_cost") val averageCost: Double = 0.0,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class IngredientUpsertDto(
    @Json(name = "category_id") val categoryId: String,
    val name: String,
    @Json(name = "base_unit") val baseUnit: String,
    @Json(name = "minimum_stock") val minimumStock: Double,
    @Json(name = "average_cost") val averageCost: Double,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class StockMovementDto(
    val id: String,
    @Json(name = "ingredient_id") val ingredientId: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "movement_type") val movementType: String,
    val quantity: Double,
    @Json(name = "unit_cost") val unitCost: Double = 0.0,
    @Json(name = "reference_type") val referenceType: String,
    val note: String? = "",
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class AdjustStockRequest(
    @Json(name = "p_ingredient_id") val ingredientId: String,
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_movement_type") val movementType: String,
    @Json(name = "p_quantity") val quantity: Double,
    @Json(name = "p_unit_cost") val unitCost: Double = 0.0,
    @Json(name = "p_note") val note: String,
)

@JsonClass(generateAdapter = true)
data class PurchaseItemPayload(
    @Json(name = "ingredient_id") val ingredientId: String,
    val qty: Double,
    val unit: String,
    @Json(name = "conversion_factor") val conversionFactor: Double,
    @Json(name = "unit_price") val unitPrice: Double,
)

@JsonClass(generateAdapter = true)
data class PostPurchaseRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_supplier_name") val supplierName: String,
    @Json(name = "p_purchase_date") val purchaseDate: String,
    @Json(name = "p_payment_status") val paymentStatus: String,
    @Json(name = "p_cash_account_id") val cashAccountId: String?,
    @Json(name = "p_items") val items: List<PurchaseItemPayload>,
    @Json(name = "p_note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class SettlePurchasePayableRequest(
    @Json(name = "p_purchase_id") val purchaseId: String,
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_cash_account_id") val cashAccountId: String,
    @Json(name = "p_note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class PurchaseDto(
    val id: String,
    @Json(name = "purchase_number") val purchaseNumber: String,
    @Json(name = "purchase_date") val purchaseDate: String,
    @Json(name = "supplier_name") val supplierName: String? = "",
    @Json(name = "total_amount") val totalAmount: Double,
    @Json(name = "payment_status") val paymentStatus: String,
    val note: String? = "",
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class ExpenseCategoryDto(
    val id: String,
    val name: String,
    @Json(name = "accounting_type") val accountingType: String,
    @Json(name = "is_active") val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class ExpenseDto(
    val id: String,
    @Json(name = "expense_category_id") val categoryId: String,
    val amount: Double,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "payment_status") val paymentStatus: String = "paid",
    @Json(name = "cash_account_id") val cashAccountId: String? = null,
    @Json(name = "expense_date") val expenseDate: String,
    val note: String? = "",
    @Json(name = "receipt_url") val receiptUrl: String? = null,
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class PostExpenseRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_category_id") val categoryId: String,
    @Json(name = "p_amount") val amount: Double,
    @Json(name = "p_payment_method") val paymentMethod: String,
    @Json(name = "p_cash_account_id") val cashAccountId: String?,
    @Json(name = "p_expense_date") val expenseDate: String,
    @Json(name = "p_note") val note: String = "",
    @Json(name = "p_receipt_url") val receiptUrl: String? = null,
)

@JsonClass(generateAdapter = true)
data class CashTransactionDto(
    val id: String,
    @Json(name = "cash_account_id") val cashAccountId: String,
    @Json(name = "transaction_type") val transactionType: String,
    val amount: Double,
    @Json(name = "reference_type") val referenceType: String,
    @Json(name = "transaction_date") val transactionDate: String,
    val note: String? = "",
    @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class TransferCashRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_from_account_id") val fromAccountId: String,
    @Json(name = "p_to_account_id") val toAccountId: String,
    @Json(name = "p_amount") val amount: Double,
    @Json(name = "p_transfer_date") val transferDate: String,
    @Json(name = "p_note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class SettleQrisRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_source_qris_account_id") val sourceQrisAccountId: String,
    @Json(name = "p_dest_account_id") val destAccountId: String,
    @Json(name = "p_gross_amount") val grossAmount: Double,
    @Json(name = "p_fee_amount") val feeAmount: Double,
    @Json(name = "p_settlement_date") val settlementDate: String,
    @Json(name = "p_reference_number") val referenceNumber: String = "",
    @Json(name = "p_note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class QrisSettlementDto(
    val id: String,
    @Json(name = "source_account_id") val sourceAccountId: String,
    @Json(name = "destination_account_id") val destinationAccountId: String,
    @Json(name = "gross_amount") val grossAmount: Double,
    @Json(name = "fee_amount") val feeAmount: Double,
    @Json(name = "net_amount") val netAmount: Double,
    @Json(name = "settlement_date") val settlementDate: String,
    @Json(name = "reference_number") val referenceNumber: String? = "",
    val note: String? = "",
)

@JsonClass(generateAdapter = true)
data class CloseCashDayRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_business_date") val businessDate: String,
    @Json(name = "p_actual_balances") val actualBalances: Map<String, Double>,
    @Json(name = "p_note") val note: String = "",
)

@JsonClass(generateAdapter = true)
data class CashClosingDto(
    val id: String,
    @Json(name = "business_date") val businessDate: String,
    @Json(name = "opening_cash") val openingCash: Double,
    @Json(name = "expected_cash") val expectedCash: Double,
    @Json(name = "actual_cash") val actualCash: Double,
    val difference: Double,
    val note: String? = "",
    @Json(name = "closed_at") val closedAt: String,
)

@JsonClass(generateAdapter = true)
data class FinancialReportsRequest(
    @Json(name = "p_start_date") val startDate: String,
    @Json(name = "p_end_date") val endDate: String,
)

@JsonClass(generateAdapter = true)
data class TopMenuStatDto(
    val name: String,
    @Json(name = "qty_sold") val qtySold: Int = 0,
    val revenue: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class FinancialReportDto(
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String,
    @Json(name = "gross_sales") val grossSales: Double = 0.0,
    val discounts: Double = 0.0,
    @Json(name = "net_sales") val netSales: Double = 0.0,
    @Json(name = "tx_count") val txCount: Int = 0,
    @Json(name = "void_count") val voidCount: Int = 0,
    @Json(name = "cogs_total") val cogsTotal: Double = 0.0,
    @Json(name = "cogs_is_estimated") val cogsIsEstimated: Boolean = true,
    @Json(name = "cogs_source_label") val cogsSourceLabel: String = "",
    @Json(name = "gross_profit") val grossProfit: Double = 0.0,
    @Json(name = "operating_expenses") val operatingExpenses: Double = 0.0,
    @Json(name = "operating_profit") val operatingProfit: Double = 0.0,
    @Json(name = "cash_in") val cashIn: Double = 0.0,
    @Json(name = "cash_out") val cashOut: Double = 0.0,
    @Json(name = "net_cash_flow") val netCashFlow: Double = 0.0,
    @Json(name = "owner_equity_in") val ownerEquityIn: Double = 0.0,
    @Json(name = "owner_draw_out") val ownerDrawOut: Double = 0.0,
    @Json(name = "top_menus") val topMenus: List<TopMenuStatDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AuditLogDto(
    val id: String,
    val action: String,
    @Json(name = "entity_type") val entityType: String,
    @Json(name = "created_at") val createdAt: String,
    @Json(name = "new_value") val newValue: Map<String, Any?>? = null,
)
