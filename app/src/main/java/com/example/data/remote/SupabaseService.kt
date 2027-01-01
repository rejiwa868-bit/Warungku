package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface SupabaseService {

    // --- Supabase Auth ---
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(@Body body: AuthSignInRequest): Response<AuthSessionResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshSession(@Body body: AuthRefreshRequest): Response<AuthSessionResponse>

    @POST("auth/v1/logout")
    suspend fun signOut(): Response<Unit>

    // --- Staff & PIN ---
    @POST("rest/v1/rpc/list_staff_profiles")
    suspend fun listStaffProfiles(): Response<List<StaffProfileDto>>

    @POST("rest/v1/rpc/verify_staff_pin")
    suspend fun verifyStaffPin(@Body body: VerifyPinRequest): Response<StaffProfileDto>

    // --- Business Settings ---
    @GET("rest/v1/business_settings?select=*&limit=1")
    suspend fun getBusinessSettings(): Response<List<BusinessSettingsDto>>

    @PATCH("rest/v1/business_settings")
    suspend fun updateBusinessSettings(
        @Query("id") idFilter: String,
        @Body body: BusinessSettingsUpdateDto,
    ): Response<Unit>

    // --- Cash Accounts & Ledger ---
    @POST("rest/v1/rpc/get_account_balances")
    suspend fun getAccountBalances(): Response<List<AccountBalanceDto>>

    @GET("rest/v1/cash_transactions?select=*&order=created_at.desc&limit=100")
    suspend fun getCashTransactions(): Response<List<CashTransactionDto>>

    @POST("rest/v1/rpc/transfer_cash")
    suspend fun transferCash(@Body body: TransferCashRequest): Response<Map<String, Any?>>

    @POST("rest/v1/rpc/settle_qris")
    suspend fun settleQris(@Body body: SettleQrisRequest): Response<Map<String, Any?>>

    @GET("rest/v1/qris_settlements?select=*&order=settlement_date.desc,created_at.desc&limit=50")
    suspend fun getQrisSettlements(): Response<List<QrisSettlementDto>>

    // --- Menus & Recipes ---
    @GET("rest/v1/menu_categories?select=*&order=sort_order.asc,name.asc")
    suspend fun getMenuCategories(): Response<List<MenuCategoryDto>>

    @POST("rest/v1/menu_categories")
    suspend fun createMenuCategory(@Body body: MenuCategoryUpsertDto): Response<Unit>

    @GET("rest/v1/menus?select=*&order=name.asc")
    suspend fun getMenus(): Response<List<MenuDto>>

    @POST("rest/v1/menus")
    suspend fun createMenu(@Body body: MenuUpsertDto): Response<Unit>

    @PATCH("rest/v1/menus")
    suspend fun updateMenu(
        @Query("id") idFilter: String,
        @Body body: MenuUpsertDto,
    ): Response<Unit>

    @DELETE("rest/v1/menus")
    suspend fun deleteMenu(@Query("id") idFilter: String): Response<Unit>

    @GET("rest/v1/menu_recipes?select=*")
    suspend fun getMenuRecipes(): Response<List<MenuRecipeDto>>

    @POST("rest/v1/menu_recipes")
    suspend fun addMenuRecipeItem(@Body body: MenuRecipeInsertDto): Response<Unit>

    @DELETE("rest/v1/menu_recipes")
    suspend fun deleteMenuRecipeItem(@Query("id") idFilter: String): Response<Unit>

    // --- POS Sales ---
    @POST("rest/v1/rpc/complete_sale")
    suspend fun completeSale(@Body body: CompleteSaleRequest): Response<CompleteSaleResponse>

    @POST("rest/v1/rpc/void_sale")
    suspend fun voidSale(@Body body: VoidSaleRequest): Response<Map<String, Any?>>

    @GET("rest/v1/sales?select=*,sale_items(*),payments(*)&order=created_at.desc&limit=100")
    suspend fun getSales(): Response<List<SaleDto>>

    // --- Inventory & Purchases ---
    @GET("rest/v1/ingredient_categories?select=*&order=name.asc")
    suspend fun getIngredientCategories(): Response<List<IngredientCategoryDto>>

    @GET("rest/v1/ingredients?select=*&order=name.asc")
    suspend fun getIngredients(): Response<List<IngredientDto>>

    @POST("rest/v1/ingredients")
    suspend fun createIngredient(@Body body: IngredientUpsertDto): Response<Unit>

    @PATCH("rest/v1/ingredients")
    suspend fun updateIngredient(
        @Query("id") idFilter: String,
        @Body body: IngredientUpsertDto,
    ): Response<Unit>

    @GET("rest/v1/stock_movements?select=*&order=created_at.desc&limit=100")
    suspend fun getStockMovements(): Response<List<StockMovementDto>>

    @POST("rest/v1/rpc/adjust_stock")
    suspend fun adjustStock(@Body body: AdjustStockRequest): Response<Map<String, Any?>>

    @GET("rest/v1/purchases?select=*&order=purchase_date.desc,created_at.desc&limit=50")
    suspend fun getPurchases(): Response<List<PurchaseDto>>

    @POST("rest/v1/rpc/post_purchase")
    suspend fun postPurchase(@Body body: PostPurchaseRequest): Response<Map<String, Any?>>

    @POST("rest/v1/rpc/settle_purchase_payable")
    suspend fun settlePurchasePayable(@Body body: SettlePurchasePayableRequest): Response<Map<String, Any?>>

    // --- Expenses & Closings ---
    @GET("rest/v1/expense_categories?select=*&order=name.asc")
    suspend fun getExpenseCategories(): Response<List<ExpenseCategoryDto>>

    @GET("rest/v1/expenses?select=*&order=expense_date.desc,created_at.desc&limit=100")
    suspend fun getExpenses(): Response<List<ExpenseDto>>

    @POST("rest/v1/rpc/post_expense")
    suspend fun postExpense(@Body body: PostExpenseRequest): Response<Map<String, Any?>>

    @GET("rest/v1/cash_closings?select=*&order=business_date.desc&limit=30")
    suspend fun getCashClosings(): Response<List<CashClosingDto>>

    @POST("rest/v1/rpc/close_cash_day")
    suspend fun closeCashDay(@Body body: CloseCashDayRequest): Response<Map<String, Any?>>

    // --- Financial Reports & Audit ---
    @POST("rest/v1/rpc/get_financial_reports")
    suspend fun getFinancialReports(@Body body: FinancialReportsRequest): Response<FinancialReportDto>

    @GET("rest/v1/audit_logs?select=id,action,entity_type,created_at,new_value&order=created_at.desc&limit=50")
    suspend fun getAuditLogs(): Response<List<AuditLogDto>>
}
