package com.example.data.repository

import com.example.core.Formatters
import com.example.data.local.SessionStore
import com.example.data.remote.AdjustStockRequest
import com.example.data.remote.AuthRefreshRequest
import com.example.data.remote.AuthSignInRequest
import com.example.data.remote.BusinessSettingsUpdateDto
import com.example.data.remote.CloseCashDayRequest
import com.example.data.remote.CompleteSaleItemDto
import com.example.data.remote.CompleteSalePaymentDto
import com.example.data.remote.CompleteSaleRequest
import com.example.data.remote.CompleteSaleResponse
import com.example.data.remote.FinancialReportsRequest
import com.example.data.remote.IngredientUpsertDto
import com.example.data.remote.MenuCategoryUpsertDto
import com.example.data.remote.MenuRecipeInsertDto
import com.example.data.remote.MenuUpsertDto
import com.example.data.remote.PostExpenseRequest
import com.example.data.remote.PostPurchaseRequest
import com.example.data.remote.PurchaseItemPayload
import com.example.data.remote.SettlePurchasePayableRequest
import com.example.data.remote.SettleQrisRequest
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseService
import com.example.data.remote.TransferCashRequest
import com.example.data.remote.VerifyPinRequest
import com.example.data.remote.VoidSaleRequest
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
import com.example.domain.UserRole
import org.json.JSONObject
import retrofit2.Response
import java.math.BigDecimal
import java.util.concurrent.atomic.AtomicReference

class WarungRepository(
    val sessionStore: SessionStore,
) : WarungDataSource {
    private val cachedToken = AtomicReference<String?>(null)

    private val api: SupabaseService = SupabaseConfig.createService {
        cachedToken.get()
    }

    suspend fun hydrateTokenFromStore() {
        val session = sessionStore.current()
        if (session.accessToken.isNotBlank()) {
            cachedToken.set(session.accessToken)
        }
    }

    fun isSupabaseConfigured(): Boolean = SupabaseConfig.isConfigured

    suspend fun signInCloud(email: String, password: String): Result<Unit> = runCatching {
        ensureConfigured()
        val resp = api.signInWithPassword(AuthSignInRequest(email.trim(), password))
        val body = unwrap(resp)
        cachedToken.set(body.accessToken)
        sessionStore.saveCloudSession(body.accessToken, body.refreshToken, body.user?.email ?: email.trim())
    }

    suspend fun refreshCloudSessionIfPossible(): Boolean {
        if (!isSupabaseConfigured()) return false
        val session = sessionStore.current()
        if (session.refreshToken.isBlank()) return false
        return try {
            val resp = api.refreshSession(AuthRefreshRequest(session.refreshToken))
            if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                cachedToken.set(body.accessToken)
                sessionStore.saveCloudSession(body.accessToken, body.refreshToken, body.user?.email ?: session.cloudEmail)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun signOutCloud() {
        try {
            if (isSupabaseConfigured() && !cachedToken.get().isNullOrBlank()) {
                api.signOut()
            }
        } catch (_: Exception) {
            // Always clear local session even if offline
        } finally {
            cachedToken.set(null)
            sessionStore.clearCloudCredentials()
        }
    }

    override suspend fun listStaffProfiles(): Result<List<StaffProfile>> = executeWithRefresh {
        unwrap(api.listStaffProfiles()).map {
            StaffProfile(
                id = it.id,
                name = it.name,
                email = it.email,
                phone = it.phone.orEmpty(),
                role = UserRole.fromApi(it.role),
                isActive = it.isActive,
            )
        }
    }

    suspend fun verifyAndSwitchStaff(userId: String, pin: String): Result<StaffProfile> = executeWithRefresh {
        val dto = unwrap(api.verifyStaffPin(VerifyPinRequest(userId, pin)))
        val profile = StaffProfile(
            id = dto.id,
            name = dto.name,
            email = dto.email,
            phone = dto.phone.orEmpty(),
            role = UserRole.fromApi(dto.role),
            isActive = dto.isActive,
        )
        sessionStore.saveActiveStaff(profile)
        profile
    }

    override suspend fun getBusinessSettings(): Result<BusinessSettings?> = executeWithRefresh {
        unwrap(api.getBusinessSettings()).firstOrNull()?.let {
            BusinessSettings(
                id = it.id,
                businessName = it.businessName,
                businessAddress = it.businessAddress.orEmpty(),
                timezone = it.timezone,
                currency = it.currency,
                autoDeductRecipeStock = it.autoDeductRecipeStock,
            )
        }
    }

    override suspend fun updateBusinessSettings(
        id: String,
        businessName: String,
        businessAddress: String,
        autoDeductRecipeStock: Boolean,
    ): Result<Unit> = executeWithRefresh {
        unwrapUnit(
            api.updateBusinessSettings(
                idFilter = "eq.$id",
                body = BusinessSettingsUpdateDto(businessName, businessAddress, autoDeductRecipeStock),
            )
        )
    }

    override suspend fun getAccountBalances(): Result<List<CashAccountBalance>> = executeWithRefresh {
        unwrap(api.getAccountBalances()).map {
            CashAccountBalance(
                accountId = it.accountId,
                name = it.name,
                accountType = AccountType.fromApi(it.accountType),
                openingBalance = BigDecimal.valueOf(it.openingBalance),
                ledgerDelta = BigDecimal.valueOf(it.ledgerDelta),
                currentBalance = BigDecimal.valueOf(it.currentBalance),
            )
        }
    }

    override suspend fun getMenuCategories(): Result<List<MenuCategory>> = executeWithRefresh {
        unwrap(api.getMenuCategories()).map {
            MenuCategory(it.id, it.name, it.sortOrder, it.isActive)
        }
    }

    override suspend fun createMenuCategory(name: String, sortOrder: Int): Result<Unit> = executeWithRefresh {
        unwrapUnit(api.createMenuCategory(MenuCategoryUpsertDto(name.trim(), sortOrder, true)))
    }

    override suspend fun getMenus(): Result<List<MenuItem>> = executeWithRefresh {
        unwrap(api.getMenus()).map {
            MenuItem(
                id = it.id,
                categoryId = it.categoryId,
                name = it.name,
                price = BigDecimal.valueOf(it.price),
                costEstimate = BigDecimal.valueOf(it.costEstimate),
                imageUrl = it.imageUrl,
                isActive = it.isActive,
            )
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
    ): Result<Unit> = executeWithRefresh {
        val dto = MenuUpsertDto(
            categoryId = categoryId,
            name = name.trim(),
            price = price.toDouble(),
            costEstimate = costEstimate.toDouble(),
            isActive = isActive,
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() },
        )
        if (existingId == null) {
            unwrapUnit(api.createMenu(dto))
        } else {
            unwrapUnit(api.updateMenu("eq.$existingId", dto))
        }
    }

    override suspend fun deleteMenu(menuId: String): Result<Unit> = executeWithRefresh {
        unwrapUnit(api.deleteMenu("eq.$menuId"))
    }

    override suspend fun getMenuRecipes(ingredients: List<Ingredient>): Result<List<MenuRecipeItem>> = executeWithRefresh {
        val ingMap = ingredients.associateBy { it.id }
        unwrap(api.getMenuRecipes()).mapNotNull { dto ->
            val ing = ingMap[dto.ingredientId] ?: return@mapNotNull null
            MenuRecipeItem(
                id = dto.id,
                menuId = dto.menuId,
                ingredientId = dto.ingredientId,
                ingredientName = ing.name,
                baseUnit = ing.baseUnit,
                ingredientAverageCost = ing.averageCost,
                qtyRequired = BigDecimal.valueOf(dto.qtyRequired),
            )
        }
    }

    override suspend fun addMenuRecipeItem(menuId: String, ingredientId: String, qtyRequired: BigDecimal): Result<Unit> =
        executeWithRefresh {
            unwrapUnit(api.addMenuRecipeItem(MenuRecipeInsertDto(menuId, ingredientId, qtyRequired.toDouble())))
        }

    override suspend fun deleteMenuRecipeItem(recipeItemId: String): Result<Unit> = executeWithRefresh {
        unwrapUnit(api.deleteMenuRecipeItem("eq.$recipeItemId"))
    }

    override suspend fun completeSale(
        userId: String,
        idempotencyKey: String,
        items: List<CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ): Result<CompleteSaleResponse> = executeWithRefresh {
        val req = CompleteSaleRequest(
            userId = userId,
            idempotencyKey = idempotencyKey,
            items = items.map { CompleteSaleItemDto(it.menu.id, it.qty, it.itemDiscount.toDouble()) },
            orderDiscount = orderDiscount.toDouble(),
            payments = payments.map { CompleteSalePaymentDto(it.method.apiValue, it.amount.toDouble(), it.referenceNumber) },
            note = note.trim(),
        )
        unwrap(api.completeSale(req))
    }

    override suspend fun updateSale(
        saleId: String,
        actorId: String,
        items: List<CartItem>,
        orderDiscount: BigDecimal,
        payments: List<PaymentSplit>,
        note: String,
    ): Result<Unit> = Result.failure(
        UnsupportedOperationException("Ubah pesanan saat ini hanya didukung di mode lokal."),
    )

    override suspend fun voidSale(saleId: String, actorId: String, reason: String): Result<Unit> = executeWithRefresh {
        unwrap(api.voidSale(VoidSaleRequest(saleId, actorId, reason.trim())))
        Unit
    }

    override suspend fun getSales(): Result<List<SaleRecord>> = executeWithRefresh {
        unwrap(api.getSales()).map { s ->
            SaleRecord(
                id = s.id,
                invoiceNumber = s.invoiceNumber,
                userId = s.userId,
                businessDate = s.businessDate,
                subtotal = BigDecimal.valueOf(s.subtotal),
                discount = BigDecimal.valueOf(s.discount),
                total = BigDecimal.valueOf(s.total),
                cogsTotal = BigDecimal.valueOf(s.cogsTotal),
                cogsSource = s.cogsSource,
                status = s.status,
                note = s.note.orEmpty(),
                createdAt = s.createdAt,
                voidReason = s.voidReason,
                items = s.saleItems.orEmpty().map {
                    SaleItemRecord(
                        id = it.id,
                        menuNameSnapshot = it.menuNameSnapshot,
                        qty = it.qty,
                        priceSnapshot = BigDecimal.valueOf(it.priceSnapshot),
                        discount = BigDecimal.valueOf(it.discount),
                        lineTotal = BigDecimal.valueOf(it.lineTotal),
                        menuId = it.menuId.orEmpty(),
                    )
                },
                payments = s.payments.orEmpty().map {
                    PaymentRecord(
                        id = it.id,
                        paymentMethod = PaymentMethod.fromApi(it.paymentMethod),
                        amount = BigDecimal.valueOf(it.amount),
                        status = it.status,
                        referenceNumber = it.referenceNumber.orEmpty(),
                    )
                },
            )
        }
    }

    override suspend fun getIngredientCategories(): Result<List<IngredientCategory>> = executeWithRefresh {
        unwrap(api.getIngredientCategories()).map {
            IngredientCategory(it.id, it.name, it.isActive)
        }
    }

    override suspend fun getIngredients(): Result<List<Ingredient>> = executeWithRefresh {
        unwrap(api.getIngredients()).map {
            Ingredient(
                id = it.id,
                categoryId = it.categoryId,
                name = it.name,
                baseUnit = it.baseUnit,
                currentStock = BigDecimal.valueOf(it.currentStock),
                minimumStock = BigDecimal.valueOf(it.minimumStock),
                averageCost = BigDecimal.valueOf(it.averageCost),
                isActive = it.isActive,
            )
        }
    }

    override suspend fun saveIngredient(
        existingId: String?,
        categoryId: String,
        name: String,
        baseUnit: String,
        minimumStock: BigDecimal,
        averageCost: BigDecimal,
    ): Result<Unit> = executeWithRefresh {
        val dto = IngredientUpsertDto(
            categoryId = categoryId,
            name = name.trim(),
            baseUnit = baseUnit.trim(),
            minimumStock = minimumStock.toDouble(),
            averageCost = averageCost.toDouble(),
            isActive = true,
        )
        if (existingId == null) {
            unwrapUnit(api.createIngredient(dto))
        } else {
            unwrapUnit(api.updateIngredient("eq.$existingId", dto))
        }
    }

    override suspend fun getStockMovements(): Result<List<StockMovement>> = executeWithRefresh {
        unwrap(api.getStockMovements()).map {
            StockMovement(
                id = it.id,
                ingredientId = it.ingredientId,
                userId = it.userId,
                movementType = StockMovementType.fromApi(it.movementType),
                quantity = BigDecimal.valueOf(it.quantity),
                unitCost = BigDecimal.valueOf(it.unitCost),
                referenceType = it.referenceType,
                note = it.note.orEmpty(),
                createdAt = it.createdAt,
            )
        }
    }

    override suspend fun adjustStock(
        ingredientId: String,
        userId: String,
        movementType: StockMovementType,
        quantity: BigDecimal,
        unitCost: BigDecimal,
        note: String,
    ): Result<Unit> = executeWithRefresh {
        unwrap(
            api.adjustStock(
                AdjustStockRequest(
                    ingredientId = ingredientId,
                    userId = userId,
                    movementType = movementType.apiValue,
                    quantity = quantity.toDouble(),
                    unitCost = unitCost.toDouble(),
                    note = note.trim(),
                )
            )
        )
        Unit
    }

    override suspend fun getPurchases(): Result<List<PurchaseRecord>> = executeWithRefresh {
        unwrap(api.getPurchases()).map {
            PurchaseRecord(
                id = it.id,
                purchaseNumber = it.purchaseNumber,
                purchaseDate = it.purchaseDate,
                supplierName = it.supplierName.orEmpty(),
                totalAmount = BigDecimal.valueOf(it.totalAmount),
                paymentStatus = it.paymentStatus,
                note = it.note.orEmpty(),
                createdAt = it.createdAt,
            )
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
    ): Result<Unit> = executeWithRefresh {
        unwrap(
            api.postPurchase(
                PostPurchaseRequest(
                    userId = userId,
                    supplierName = supplierName.trim(),
                    purchaseDate = purchaseDate,
                    paymentStatus = paymentStatus,
                    cashAccountId = if (paymentStatus == "paid") cashAccountId else null,
                    items = items.map {
                        PurchaseItemPayload(
                            ingredientId = it.ingredient.id,
                            qty = it.qty.toDouble(),
                            unit = it.unit,
                            conversionFactor = it.conversionFactor.toDouble(),
                            unitPrice = it.unitPrice.toDouble(),
                        )
                    },
                    note = note.trim(),
                )
            )
        )
        Unit
    }

    override suspend fun settlePurchasePayable(
        purchaseId: String,
        userId: String,
        cashAccountId: String,
        note: String,
    ): Result<Unit> = executeWithRefresh {
        unwrap(api.settlePurchasePayable(SettlePurchasePayableRequest(purchaseId, userId, cashAccountId, note.trim())))
        Unit
    }

    override suspend fun getExpenseCategories(): Result<List<ExpenseCategory>> = executeWithRefresh {
        unwrap(api.getExpenseCategories()).map {
            ExpenseCategory(it.id, it.name, AccountingType.fromApi(it.accountingType), it.isActive)
        }
    }

    override suspend fun getExpenses(): Result<List<ExpenseRecord>> = executeWithRefresh {
        unwrap(api.getExpenses()).map {
            ExpenseRecord(
                id = it.id,
                categoryId = it.categoryId,
                amount = BigDecimal.valueOf(it.amount),
                paymentMethod = it.paymentMethod,
                paymentStatus = it.paymentStatus,
                cashAccountId = it.cashAccountId,
                expenseDate = it.expenseDate,
                note = it.note.orEmpty(),
                receiptUrl = it.receiptUrl,
                createdAt = it.createdAt,
            )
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
    ): Result<Unit> = executeWithRefresh {
        unwrap(
            api.postExpense(
                PostExpenseRequest(
                    userId = userId,
                    categoryId = categoryId,
                    amount = amount.toDouble(),
                    paymentMethod = paymentMethod,
                    cashAccountId = cashAccountId,
                    expenseDate = expenseDate,
                    note = note.trim(),
                    receiptUrl = receiptUrl,
                )
            )
        )
        Unit
    }

    override suspend fun getCashTransactions(): Result<List<CashTransaction>> = executeWithRefresh {
        unwrap(api.getCashTransactions()).map {
            CashTransaction(
                id = it.id,
                cashAccountId = it.cashAccountId,
                transactionType = it.transactionType,
                amount = BigDecimal.valueOf(it.amount),
                referenceType = it.referenceType,
                transactionDate = it.transactionDate,
                note = it.note.orEmpty(),
                createdAt = it.createdAt,
            )
        }
    }

    override suspend fun transferCash(
        userId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: BigDecimal,
        note: String,
    ): Result<Unit> = executeWithRefresh {
        unwrap(
            api.transferCash(
                TransferCashRequest(
                    userId = userId,
                    fromAccountId = fromAccountId,
                    toAccountId = toAccountId,
                    amount = amount.toDouble(),
                    transferDate = Formatters.todayJakartaDate(),
                    note = note.trim(),
                )
            )
        )
        Unit
    }

    override suspend fun getQrisSettlements(): Result<List<QrisSettlement>> = executeWithRefresh {
        unwrap(api.getQrisSettlements()).map {
            QrisSettlement(
                id = it.id,
                sourceAccountId = it.sourceAccountId,
                destinationAccountId = it.destinationAccountId,
                grossAmount = BigDecimal.valueOf(it.grossAmount),
                feeAmount = BigDecimal.valueOf(it.feeAmount),
                netAmount = BigDecimal.valueOf(it.netAmount),
                settlementDate = it.settlementDate,
                referenceNumber = it.referenceNumber.orEmpty(),
                note = it.note.orEmpty(),
            )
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
    ): Result<Unit> = executeWithRefresh {
        unwrap(
            api.settleQris(
                SettleQrisRequest(
                    userId = userId,
                    sourceQrisAccountId = sourceQrisAccountId,
                    destAccountId = destAccountId,
                    grossAmount = grossAmount.toDouble(),
                    feeAmount = feeAmount.toDouble(),
                    settlementDate = Formatters.todayJakartaDate(),
                    referenceNumber = referenceNumber.trim(),
                    note = note.trim(),
                )
            )
        )
        Unit
    }

    override suspend fun getCashClosings(): Result<List<CashClosing>> = executeWithRefresh {
        unwrap(api.getCashClosings()).map {
            CashClosing(
                id = it.id,
                businessDate = it.businessDate,
                openingCash = BigDecimal.valueOf(it.openingCash),
                expectedCash = BigDecimal.valueOf(it.expectedCash),
                actualCash = BigDecimal.valueOf(it.actualCash),
                difference = BigDecimal.valueOf(it.difference),
                note = it.note.orEmpty(),
                closedAt = it.closedAt,
            )
        }
    }

    override suspend fun closeCashDay(
        userId: String,
        businessDate: String,
        actualBalances: Map<String, BigDecimal>,
        note: String,
    ): Result<Unit> = executeWithRefresh {
        unwrap(
            api.closeCashDay(
                CloseCashDayRequest(
                    userId = userId,
                    businessDate = businessDate,
                    actualBalances = actualBalances.mapValues { it.value.toDouble() },
                    note = note.trim(),
                )
            )
        )
        Unit
    }

    override suspend fun getFinancialReport(startDate: String, endDate: String): Result<FinancialReport> = executeWithRefresh {
        val dto = unwrap(api.getFinancialReports(FinancialReportsRequest(startDate, endDate)))
        FinancialReport(
            startDate = dto.startDate,
            endDate = dto.endDate,
            grossSales = BigDecimal.valueOf(dto.grossSales),
            discounts = BigDecimal.valueOf(dto.discounts),
            netSales = BigDecimal.valueOf(dto.netSales),
            txCount = dto.txCount,
            voidCount = dto.voidCount,
            cogsTotal = BigDecimal.valueOf(dto.cogsTotal),
            cogsIsEstimated = dto.cogsIsEstimated,
            cogsSourceLabel = dto.cogsSourceLabel,
            grossProfit = BigDecimal.valueOf(dto.grossProfit),
            operatingExpenses = BigDecimal.valueOf(dto.operatingExpenses),
            operatingProfit = BigDecimal.valueOf(dto.operatingProfit),
            cashIn = BigDecimal.valueOf(dto.cashIn),
            cashOut = BigDecimal.valueOf(dto.cashOut),
            netCashFlow = BigDecimal.valueOf(dto.netCashFlow),
            ownerEquityIn = BigDecimal.valueOf(dto.ownerEquityIn),
            ownerDrawOut = BigDecimal.valueOf(dto.ownerDrawOut),
            topMenus = dto.topMenus.map {
                TopMenuStat(it.name, it.qtySold, BigDecimal.valueOf(it.revenue))
            },
        )
    }

    override suspend fun getAuditLogs(): Result<List<AuditLogEntry>> = executeWithRefresh {
        unwrap(api.getAuditLogs()).map { dto ->
            val summary = dto.newValue?.entries?.joinToString(", ") { "${it.key}: ${it.value}" }.orEmpty()
            AuditLogEntry(dto.id, dto.action, dto.entityType, dto.createdAt, summary)
        }
    }

    private suspend fun <T> executeWithRefresh(block: suspend () -> T): Result<T> = runCatching {
        ensureConfigured()
        try {
            block()
        } catch (ex: HttpApiException) {
            if (ex.code == 401 && refreshCloudSessionIfPossible()) {
                block()
            } else {
                throw ex
            }
        }
    }

    private fun ensureConfigured() {
        if (!isSupabaseConfigured()) {
            throw IllegalStateException("SUPABASE_URL dan SUPABASE_ANON_KEY belum diisi di panel Secrets AI Studio.")
        }
    }

    private fun <T> unwrap(response: Response<T>): T {
        if (response.isSuccessful) {
            return response.body() ?: throw IllegalStateException("Respons server kosong.")
        }
        throw HttpApiException(response.code(), parseSupabaseError(response.errorBody()?.string(), response.code()))
    }

    private fun unwrapUnit(response: Response<Unit>) {
        if (!response.isSuccessful) {
            throw HttpApiException(response.code(), parseSupabaseError(response.errorBody()?.string(), response.code()))
        }
    }

    private fun parseSupabaseError(raw: String?, code: Int): String {
        if (raw.isNullOrBlank()) return "Permintaan gagal (HTTP $code)."
        return try {
            val json = JSONObject(raw)
            val msg = json.optString("message").ifBlank {
                json.optString("error_description").ifBlank {
                    json.optString("msg").ifBlank { json.optString("error") }
                }
            }
            when {
                msg.contains("Invalid login credentials", ignoreCase = true) -> "Email atau kata sandi Supabase salah."
                msg.isNotBlank() -> msg
                else -> "Terjadi kesalahan server (HTTP $code)."
            }
        } catch (_: Exception) {
            "Terjadi kesalahan koneksi (HTTP $code)."
        }
    }
}

class HttpApiException(val code: Int, message: String) : Exception(message)
