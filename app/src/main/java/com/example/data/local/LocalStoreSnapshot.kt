package com.example.data.local

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LocalStoreSnapshot(
    val businessSettings: StoredBusinessSettings,
    val staffProfiles: List<StoredStaffProfile>,
    val cashAccounts: List<StoredCashAccount>,
    val menuCategories: List<StoredMenuCategory>,
    val menus: List<StoredMenuItem>,
    val menuRecipes: List<StoredMenuRecipe>,
    val ingredientCategories: List<StoredIngredientCategory>,
    val ingredients: List<StoredIngredient>,
    val expenseCategories: List<StoredExpenseCategory>,
    val sales: List<StoredSale>,
    val stockMovements: List<StoredStockMovement>,
    val purchases: List<StoredPurchase>,
    val expenses: List<StoredExpense>,
    val cashTransactions: List<StoredCashTransaction>,
    val qrisSettlements: List<StoredQrisSettlement>,
    val cashClosings: List<StoredCashClosing>,
    val auditLogs: List<StoredAuditLog>,
    val businessUnits: List<StoredBusinessUnit> = emptyList(),
    val customers: List<StoredCustomer> = emptyList(),
    val cateringPackages: List<StoredCateringPackage> = emptyList(),
    val recipes: List<StoredRecipe> = emptyList(),
    val cateringOrders: List<StoredCateringOrder> = emptyList(),
    val cateringQuotations: List<StoredCateringQuotation> = emptyList(),
    val cateringPayments: List<StoredCateringPayment> = emptyList(),
    val productionBatches: List<StoredProductionBatch> = emptyList(),
    val deliveries: List<StoredDelivery> = emptyList(),
    val cateringPackageSeedVersion: Int = 0,
)

@JsonClass(generateAdapter = true)
data class StoredBusinessSettings(
    val id: String,
    val businessName: String,
    val businessAddress: String,
    val timezone: String,
    val currency: String,
    val autoDeductRecipeStock: Boolean,
)

@JsonClass(generateAdapter = true)
data class StoredStaffProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: String,
    val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class StoredCashAccount(
    val id: String,
    val name: String,
    val accountType: String,
    val openingBalance: String,
)

@JsonClass(generateAdapter = true)
data class StoredMenuCategory(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class StoredMenuItem(
    val id: String,
    val categoryId: String,
    val name: String,
    val price: String,
    val costEstimate: String,
    val imageUrl: String? = null,
    val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class StoredMenuRecipe(
    val id: String,
    val menuId: String,
    val ingredientId: String,
    val qtyRequired: String,
)

@JsonClass(generateAdapter = true)
data class StoredIngredientCategory(
    val id: String,
    val name: String,
    val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class StoredIngredient(
    val id: String,
    val categoryId: String,
    val name: String,
    val baseUnit: String,
    val currentStock: String,
    val minimumStock: String,
    val averageCost: String,
    val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class StoredExpenseCategory(
    val id: String,
    val name: String,
    val accountingType: String,
    val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class StoredSale(
    val id: String,
    val invoiceNumber: String,
    val userId: String,
    val idempotencyKey: String = "",
    val businessDate: String,
    val subtotal: String,
    val discount: String,
    val total: String,
    val cogsTotal: String,
    val cogsSource: String,
    val status: String,
    val note: String,
    val createdAt: String,
    val voidReason: String? = null,
    val items: List<StoredSaleItem>,
    val payments: List<StoredPayment>,
    val customerId: String? = null,
    val businessUnit: String = "warung",
    val salesChannel: String = "dine_in",
)

@JsonClass(generateAdapter = true)
data class StoredSaleItem(
    val id: String,
    val menuId: String,
    val menuNameSnapshot: String,
    val qty: Int,
    val priceSnapshot: String,
    val discount: String,
    val lineTotal: String,
)

@JsonClass(generateAdapter = true)
data class StoredPayment(
    val id: String,
    val paymentMethod: String,
    val amount: String,
    val status: String,
    val referenceNumber: String,
)

@JsonClass(generateAdapter = true)
data class StoredStockMovement(
    val id: String,
    val ingredientId: String,
    val userId: String,
    val movementType: String,
    val quantity: String,
    val unitCost: String,
    val referenceType: String,
    val referenceId: String = "",
    val note: String,
    val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class StoredPurchase(
    val id: String,
    val purchaseNumber: String,
    val purchaseDate: String,
    val supplierName: String,
    val totalAmount: String,
    val paymentStatus: String,
    val note: String,
    val createdAt: String,
    val businessUnit: String = "warung",
    val cateringOrderId: String? = null,
    val productionBatchId: String? = null,
    val purchasePurpose: String = "general",
)

@JsonClass(generateAdapter = true)
data class StoredExpense(
    val id: String,
    val categoryId: String,
    val amount: String,
    val paymentMethod: String,
    val paymentStatus: String,
    val cashAccountId: String? = null,
    val expenseDate: String,
    val note: String,
    val receiptUrl: String? = null,
    val createdAt: String,
    val businessUnit: String = "warung",
    val cateringOrderId: String? = null,
    val productionBatchId: String? = null,
    val expenseScope: String = "general",
    val expenseType: String = "operational",
)

@JsonClass(generateAdapter = true)
data class StoredCashTransaction(
    val id: String,
    val cashAccountId: String,
    val transactionType: String,
    val amount: String,
    val referenceType: String,
    val referenceId: String = "",
    val transactionDate: String,
    val note: String,
    val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class StoredQrisSettlement(
    val id: String,
    val sourceAccountId: String,
    val destinationAccountId: String,
    val grossAmount: String,
    val feeAmount: String,
    val netAmount: String,
    val settlementDate: String,
    val referenceNumber: String,
    val note: String,
)

@JsonClass(generateAdapter = true)
data class StoredCashClosing(
    val id: String,
    val businessDate: String,
    val openingCash: String,
    val expectedCash: String,
    val actualCash: String,
    val difference: String,
    val note: String,
    val closedAt: String,
)

@JsonClass(generateAdapter = true)
data class StoredAuditLog(
    val id: String,
    val action: String,
    val entityType: String,
    val createdAt: String,
    val newValueSummary: String,
)
