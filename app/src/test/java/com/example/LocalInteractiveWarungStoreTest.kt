package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.Formatters
import com.example.data.local.LocalInteractiveWarungStore
import com.example.domain.AccountType
import com.example.domain.CartItem
import com.example.domain.PaymentMethod
import com.example.domain.PaymentSplit
import com.example.domain.PurchaseItemDraft
import com.example.domain.StockMovementType
import com.example.ui.state.ReportPeriod
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalInteractiveWarungStoreTest {

    private lateinit var store: LocalInteractiveWarungStore

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        store = LocalInteractiveWarungStore(context)
        store.resetToSeed().getOrThrow()
    }

    @Test
    fun `seed resets all simulation transactions and balances to zero while keeping master data`() = runTest {
        val menus = store.getMenus().getOrThrow()
        val ingredients = store.getIngredients().getOrThrow()
        val balances = store.getAccountBalances().getOrThrow()
        val sales = store.getSales().getOrThrow()
        val purchases = store.getPurchases().getOrThrow()
        val expenses = store.getExpenses().getOrThrow()
        val cashTx = store.getCashTransactions().getOrThrow()
        val movements = store.getStockMovements().getOrThrow()
        val closings = store.getCashClosings().getOrThrow()
        val auditLogs = store.getAuditLogs().getOrThrow()

        assertEquals(14, menus.size)
        assertEquals(14, ingredients.size)
        assertTrue(sales.isEmpty())
        assertTrue(purchases.isEmpty())
        assertTrue(expenses.isEmpty())
        assertTrue(cashTx.isEmpty())
        assertTrue(movements.isEmpty())
        assertTrue(closings.isEmpty())
        assertTrue(auditLogs.isEmpty())

        assertEquals(0, balances.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal.ZERO))
        assertEquals(0, balances.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal.ZERO))
        assertEquals(0, balances.first { it.accountType == AccountType.BANK }.currentBalance.compareTo(BigDecimal.ZERO))
    }

    @Test
    fun `all four report periods start clean at zero`() = runTest {
        for (period in ReportPeriod.entries) {
            val (start, end) = period.dateRange()
            val rep = store.getFinancialReport(start, end).getOrThrow()
            assertEquals(0, rep.txCount)
            assertEquals(0, rep.voidCount)
            assertEquals(0, rep.netSales.compareTo(BigDecimal.ZERO))
            assertEquals(0, rep.operatingExpenses.compareTo(BigDecimal.ZERO))
            assertEquals(0, rep.cashIn.compareTo(BigDecimal.ZERO))
            assertEquals(0, rep.cashOut.compareTo(BigDecimal.ZERO))
        }
    }

    @Test
    fun `completeSale starts invoice at 0001 updates balances enforces idempotency and deducts stock`() = runTest {
        store.updateBusinessSettings("biz-1", "Warung Test", "Jl. Merdeka", autoDeductRecipeStock = true).getOrThrow()
        val ayamMenu = store.getMenus().getOrThrow().first { it.id == "menu-paket-ayam" }
        val ayamIngBefore = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock

        val resp1 = store.completeSale(
            userId = "u-warung",
            idempotencyKey = "idem-local-1",
            items = listOf(CartItem(ayamMenu, qty = 2)),
            orderDiscount = BigDecimal.ZERO,
            payments = listOf(
                PaymentSplit(PaymentMethod.CASH, BigDecimal("20000")),
                PaymentSplit(PaymentMethod.QRIS, BigDecimal("24000")),
            ),
            note = "Test split",
        ).getOrThrow()
        assertFalse(resp1.duplicate)
        val todayTag = Formatters.todayJakartaDate().replace("-", "")
        assertEquals("INV-$todayTag-0001", resp1.invoiceNumber)

        val resp2 = store.completeSale(
            userId = "u-warung",
            idempotencyKey = "idem-local-1",
            items = listOf(CartItem(ayamMenu, qty = 2)),
            orderDiscount = BigDecimal.ZERO,
            payments = listOf(
                PaymentSplit(PaymentMethod.CASH, BigDecimal("20000")),
                PaymentSplit(PaymentMethod.QRIS, BigDecimal("24000")),
            ),
            note = "Test split",
        ).getOrThrow()
        assertTrue(resp2.duplicate)
        assertEquals(resp1.invoiceNumber, resp2.invoiceNumber)

        val balances = store.getAccountBalances().getOrThrow()
        assertEquals(0, balances.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal("20000")))
        assertEquals(0, balances.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal("24000")))

        val ayamIngAfter = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock
        assertEquals(0, ayamIngAfter.compareTo(ayamIngBefore - BigDecimal("2")))

        // Void sale reverses balances back to Rp0 and restores recipe stock
        store.voidSale(resp1.id, "u-warung", "Salah transaksi").getOrThrow()
        val balancesAfterVoid = store.getAccountBalances().getOrThrow()
        assertEquals(0, balancesAfterVoid.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal.ZERO))
        assertEquals(0, balancesAfterVoid.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal.ZERO))
        val ayamIngRestored = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock
        assertEquals(0, ayamIngRestored.compareTo(ayamIngBefore))
    }

    @Test
    fun `qris settlement purchase settlement stock negative guard and reset work cleanly`() = runTest {
        // Negative stock guard
        val minyak = store.getIngredients().getOrThrow().first { it.id == "ing-minyak" }
        val badStockResult = store.adjustStock(
            ingredientId = minyak.id,
            userId = "u-warung",
            movementType = StockMovementType.WASTE,
            quantity = BigDecimal("999"),
            unitCost = minyak.averageCost,
            note = "Terlalu besar",
        )
        assertTrue(badStockResult.isFailure)

        // Seed real opening funds via a sale & owner capital so balances are positive
        val paketAyam = store.getMenus().getOrThrow().first { it.id == "menu-paket-ayam" }
        store.completeSale(
            userId = "u-warung",
            idempotencyKey = "idem-qris-fund",
            items = listOf(CartItem(paketAyam, qty = 5)),
            orderDiscount = BigDecimal.ZERO,
            payments = listOf(
                PaymentSplit(PaymentMethod.CASH, BigDecimal("50000")),
                PaymentSplit(PaymentMethod.QRIS, BigDecimal("60000")),
            ),
            note = "Dana transaksi",
        ).getOrThrow()

        // QRIS settlement
        store.settleQris(
            userId = "u-warung",
            sourceQrisAccountId = "acc-qris",
            destAccountId = "acc-bank",
            grossAmount = BigDecimal("60000"),
            feeAmount = BigDecimal("420"),
            referenceNumber = "REF-123",
            note = "Cairkan hari ini",
        ).getOrThrow()

        // Payable purchase + settlement
        store.postPurchase(
            userId = "u-warung",
            supplierName = "Pasar Baru",
            purchaseDate = Formatters.todayJakartaDate(),
            paymentStatus = "unpaid",
            cashAccountId = null,
            items = listOf(PurchaseItemDraft(minyak, BigDecimal("5"), minyak.baseUnit, BigDecimal.ONE, BigDecimal("18000"))),
            note = "Beli minyak tempo",
        ).getOrThrow()
        val unpaidPo = store.getPurchases().getOrThrow().first { it.supplierName == "Pasar Baru" }
        store.settlePurchasePayable(unpaidPo.id, "u-warung", "acc-cash", "Lunas kas").getOrThrow()

        val balances = store.getAccountBalances().getOrThrow()
        assertEquals(0, balances.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal.ZERO))
        assertEquals(0, balances.first { it.accountType == AccountType.BANK }.currentBalance.compareTo(BigDecimal("59580")))
        assertEquals(0, balances.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal("-40000")))

        // Reset restores everything back to zero
        store.resetToSeed().getOrThrow()
        val resetBalances = store.getAccountBalances().getOrThrow()
        assertEquals(0, resetBalances.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal.ZERO))
        assertTrue(store.getSales().getOrThrow().isEmpty())
    }

    @Test
    fun `saveMenu edits name price photo and deleteMenu keeps historical sales intact`() = runTest {
        val original = store.getMenus().getOrThrow().first { it.id == "menu-paket-ayam" }
        val photoUri = "file:///data/user/0/com.example/files/menu_photos/test.jpg"

        store.saveMenu(
            existingId = original.id,
            categoryId = original.categoryId,
            name = "Paket Ayam Spesial",
            price = BigDecimal("25000"),
            costEstimate = BigDecimal("11000"),
            isActive = true,
            imageUrl = photoUri,
        ).getOrThrow()

        val updated = store.getMenus().getOrThrow().first { it.id == original.id }
        assertEquals("Paket Ayam Spesial", updated.name)
        assertEquals(0, updated.price.compareTo(BigDecimal("25000")))
        assertEquals(photoUri, updated.imageUrl)

        store.saveMenu(
            existingId = original.id,
            categoryId = original.categoryId,
            name = "Paket Ayam Spesial",
            price = BigDecimal("25000"),
            costEstimate = BigDecimal("11000"),
            isActive = true,
            imageUrl = null,
        ).getOrThrow()
        assertEquals(null, store.getMenus().getOrThrow().first { it.id == original.id }.imageUrl)

        val resp = store.completeSale(
            userId = "u-warung",
            idempotencyKey = "idem-del-menu-1",
            items = listOf(CartItem(updated, qty = 1)),
            orderDiscount = BigDecimal.ZERO,
            payments = listOf(PaymentSplit(PaymentMethod.CASH, BigDecimal("25000"))),
            note = "Sebelum hapus",
        ).getOrThrow()

        store.deleteMenu(original.id).getOrThrow()
        assertTrue(store.getMenus().getOrThrow().none { it.id == original.id })
        val ingredients = store.getIngredients().getOrThrow()
        assertTrue(store.getMenuRecipes(ingredients).getOrThrow().none { it.menuId == original.id })

        val saleSnapshot = store.getSales().getOrThrow().first { it.id == resp.id }
        assertEquals("Paket Ayam Spesial", saleSnapshot.items.first().menuNameSnapshot)
    }

    @Test
    fun `updateSale reconciles cash balances and recipe stock across multiple edits and void`() = runTest {
        store.updateBusinessSettings("biz-1", "Warung Test", "Jl. Merdeka", autoDeductRecipeStock = true).getOrThrow()
        val menus = store.getMenus().getOrThrow()
        val ayamMenu = menus.first { it.id == "menu-paket-ayam" }
        val otherMenu = menus.first { it.id != ayamMenu.id }
        val ayamIngBefore = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock

        val saleResp = store.completeSale(
            userId = "u-warung",
            idempotencyKey = "idem-edit-sale-1",
            items = listOf(CartItem(ayamMenu, qty = 2)),
            orderDiscount = BigDecimal.ZERO,
            payments = listOf(PaymentSplit(PaymentMethod.CASH, BigDecimal("44000"))),
            note = "Awal",
        ).getOrThrow()

        val edit1Items = listOf(CartItem(ayamMenu, qty = 1), CartItem(otherMenu, qty = 1))
        val edit1Total = (ayamMenu.price + otherMenu.price) - BigDecimal("2000")
        store.updateSale(
            saleId = saleResp.id,
            actorId = "u-warung",
            items = edit1Items,
            orderDiscount = BigDecimal("2000"),
            payments = listOf(PaymentSplit(PaymentMethod.QRIS, edit1Total)),
            note = "Ubah ke QRIS",
        ).getOrThrow()

        val balances1 = store.getAccountBalances().getOrThrow()
        assertEquals(0, balances1.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal.ZERO))
        assertEquals(0, balances1.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(edit1Total))
        val ayamIng1 = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock
        assertEquals(0, ayamIng1.compareTo(ayamIngBefore - BigDecimal("1")))

        val edit2Total = ayamMenu.price.multiply(BigDecimal("3"))
        store.updateSale(
            saleId = saleResp.id,
            actorId = "u-warung",
            items = listOf(CartItem(ayamMenu, qty = 3)),
            orderDiscount = BigDecimal.ZERO,
            payments = listOf(PaymentSplit(PaymentMethod.CASH, edit2Total)),
            note = "Tambah porsi",
        ).getOrThrow()

        val balances2 = store.getAccountBalances().getOrThrow()
        assertEquals(0, balances2.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(edit2Total))
        assertEquals(0, balances2.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal.ZERO))
        val ayamIng2 = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock
        assertEquals(0, ayamIng2.compareTo(ayamIngBefore - BigDecimal("3")))

        store.voidSale(saleResp.id, "u-warung", "Batal setelah ubah").getOrThrow()
        val balancesVoid = store.getAccountBalances().getOrThrow()
        assertEquals(0, balancesVoid.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal.ZERO))
        assertEquals(0, balancesVoid.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal.ZERO))
        val ayamIngRestored = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock
        assertEquals(0, ayamIngRestored.compareTo(ayamIngBefore))
    }
}
