package com.example.data.repository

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
import java.math.BigDecimal

interface WarungDataSource {
    suspend fun listStaffProfiles(): Result<List<StaffProfile>>

    suspend fun getBusinessSettings(): Result<BusinessSettings?>
    suspend fun updateBusinessSettings(
        id: String,
        businessName: String,
        businessAddress: String,
        autoDeductRecipeStock: Boolean,
    ): Result<Unit>

    suspend fun getAccountBalances(): Result<List<CashAccountBalance>>

    suspend fun getMenuCategories(): Result<List<MenuCategory>>
    suspend fun createMenuCategory(name: String, sortOrder: Int): Result<Unit>
    suspend fun getMenus(): Result<List<MenuItem>>
    suspend fun saveMenu(
        existingId: String?,
        categoryId: String,
        name: String,
        price: BigDecimal,
        costEstimate: BigDecimal,
        isActive: Boolean,
        imageUrl: String? = null,
    ): Result<Unit>

    suspend fun deleteMenu(menuId: String): Result<Unit>

    suspend fun getMenuRecipes(ingredients: List<Ingredient>): Result<List<MenuRecipeItem>>
    suspend fun addMenuRecipeItem(menuId: String, ingredientId: String, qtyRequired: BigDecimal): Result<Unit>
    suspend fun deleteMenuRecipeItem(recipeItemId: String): Result<Unit>

    suspend fun completeSale(
        userId: String,
        idempotencyKey: String,
        items: List<CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ): Result<CompleteSaleResponse>

    suspend fun updateSale(
        saleId: String,
        actorId: String,
        items: List<CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ): Result<Unit>

    suspend fun voidSale(saleId: String, actorId: String, reason: String): Result<Unit>
    suspend fun getSales(): Result<List<SaleRecord>>

    suspend fun getIngredientCategories(): Result<List<IngredientCategory>>
    suspend fun getIngredients(): Result<List<Ingredient>>
    suspend fun saveIngredient(
        existingId: String?,
        categoryId: String,
        name: String,
        baseUnit: String,
        minimumStock: BigDecimal,
        averageCost: BigDecimal,
    ): Result<Unit>

    suspend fun getStockMovements(): Result<List<StockMovement>>
    suspend fun adjustStock(
        ingredientId: String,
        userId: String,
        movementType: StockMovementType,
        quantity: BigDecimal,
        unitCost: BigDecimal,
        note: String,
    ): Result<Unit>

    suspend fun getPurchases(): Result<List<PurchaseRecord>>
    suspend fun postPurchase(
        userId: String,
        supplierName: String,
        purchaseDate: String,
        paymentStatus: String,
        cashAccountId: String?,
        items: List<PurchaseItemDraft>,
        note: String,
    ): Result<Unit>

    suspend fun settlePurchasePayable(
        purchaseId: String,
        userId: String,
        cashAccountId: String,
        note: String,
    ): Result<Unit>

    suspend fun getExpenseCategories(): Result<List<ExpenseCategory>>
    suspend fun getExpenses(): Result<List<ExpenseRecord>>
    suspend fun postExpense(
        userId: String,
        categoryId: String,
        amount: BigDecimal,
        paymentMethod: String,
        cashAccountId: String?,
        expenseDate: String,
        note: String,
        receiptUrl: String? = null,
    ): Result<Unit>

    suspend fun getCashTransactions(): Result<List<CashTransaction>>
    suspend fun transferCash(
        userId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: BigDecimal,
        note: String,
    ): Result<Unit>

    suspend fun getQrisSettlements(): Result<List<QrisSettlement>>
    suspend fun settleQris(
        userId: String,
        sourceQrisAccountId: String,
        destAccountId: String,
        grossAmount: BigDecimal,
        feeAmount: BigDecimal,
        referenceNumber: String,
        note: String,
    ): Result<Unit>

    suspend fun getCashClosings(): Result<List<CashClosing>>
    suspend fun closeCashDay(
        userId: String,
        businessDate: String,
        actualBalances: Map<String, BigDecimal>,
        note: String,
    ): Result<Unit>

    suspend fun getFinancialReport(startDate: String, endDate: String): Result<FinancialReport>
    suspend fun getAuditLogs(): Result<List<AuditLogEntry>>

    suspend fun exportBackupJson(): Result<String>
    suspend fun importBackupJson(jsonString: String): Result<Unit>
}
