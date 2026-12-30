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
    fun `seed contains realistic master data low stock alerts and balanced accounts`() = runTest {
        val menus = store.getMenus().getOrThrow()
        val ingredients = store.getIngredients().getOrThrow()
        val balances = store.getAccountBalances().getOrThrow()
        val sales = store.getSales().getOrThrow()
        val purchases = store.getPurchases().getOrThrow()

        assertEquals(14, menus.size)
        assertEquals(14, ingredients.size)
        assertTrue(ingredients.count { it.isLowStock } >= 3)
        assertEquals(5, sales.size)
        assertEquals(2, purchases.size)
        assertTrue(purchases.any { it.paymentStatus == "unpaid" })

        val cash = balances.first { it.accountType == AccountType.CASH }.currentBalance
        val qris = balances.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance
        val bank = balances.first { it.accountType == AccountType.BANK }.currentBalance
        assertEquals(0, cash.compareTo(BigDecimal("157000")))
        assertEquals(0, qris.compareTo(BigDecimal("60000")))
        assertEquals(0, bank.compareTo(BigDecimal("2574475")))
    }

    @Test
    fun `completeSale updates balances enforces idempotency and deducts stock when enabled`() = runTest {
        store.updateBusinessSettings("biz-1", "Warung Test", "Jl. Merdeka", autoDeductRecipeStock = true).getOrThrow()
        val ayamMenu = store.getMenus().getOrThrow().first { it.id == "menu-paket-ayam" }
        val ayamIngBefore = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock

        val resp1 = store.completeSale(
            userId = "u-kasir-1",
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

        val resp2 = store.completeSale(
            userId = "u-kasir-1",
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
        val cashAfter = balances.first { it.accountType == AccountType.CASH }.currentBalance
        val qrisAfter = balances.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance
        assertEquals(0, cashAfter.compareTo(BigDecimal("177000")))
        assertEquals(0, qrisAfter.compareTo(BigDecimal("84000")))

        val ayamIngAfter = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock
        assertEquals(0, ayamIngAfter.compareTo(ayamIngBefore - BigDecimal("2")))

        // Void sale reverses balances and restores recipe stock
        store.voidSale(resp1.id, "u-owner", "Salah transaksi").getOrThrow()
        val balancesAfterVoid = store.getAccountBalances().getOrThrow()
        assertEquals(0, balancesAfterVoid.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal("157000")))
        assertEquals(0, balancesAfterVoid.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal("60000")))
        val ayamIngRestored = store.getIngredients().getOrThrow().first { it.id == "ing-ayam" }.currentStock
        assertEquals(0, ayamIngRestored.compareTo(ayamIngBefore))
    }

    @Test
    fun `qris settlement purchase settlement and stock negative guard work cleanly`() = runTest {
        // Negative stock guard
        val minyak = store.getIngredients().getOrThrow().first { it.id == "ing-minyak" }
        val badStockResult = store.adjustStock(
            ingredientId = minyak.id,
            userId = "u-stok",
            movementType = StockMovementType.WASTE,
            quantity = BigDecimal("999"),
            unitCost = minyak.averageCost,
            note = "Terlalu besar",
        )
        assertTrue(badStockResult.isFailure)

        // QRIS settlement
        store.settleQris(
            userId = "u-owner",
            sourceQrisAccountId = "acc-qris",
            destAccountId = "acc-bank",
            grossAmount = BigDecimal("60000"),
            feeAmount = BigDecimal("420"),
            referenceNumber = "REF-123",
            note = "Cairkan hari ini",
        ).getOrThrow()

        // Payable purchase + settlement
        store.postPurchase(
            userId = "u-stok",
            supplierName = "Pasar Baru",
            purchaseDate = Formatters.todayJakartaDate(),
            paymentStatus = "unpaid",
            cashAccountId = null,
            items = listOf(PurchaseItemDraft(minyak, BigDecimal("5"), minyak.baseUnit, BigDecimal.ONE, BigDecimal("18000"))),
            note = "Beli minyak tempo",
        ).getOrThrow()
        val unpaidPo = store.getPurchases().getOrThrow().first { it.supplierName == "Pasar Baru" }
        store.settlePurchasePayable(unpaidPo.id, "u-owner", "acc-cash", "Lunas kas").getOrThrow()

        val balances = store.getAccountBalances().getOrThrow()
        assertEquals(0, balances.first { it.accountType == AccountType.QRIS_CLEARING }.currentBalance.compareTo(BigDecimal.ZERO))
        assertEquals(0, balances.first { it.accountType == AccountType.BANK }.currentBalance.compareTo(BigDecimal("2634055")))
        assertEquals(0, balances.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal("67000")))

        // Reset restores everything
        store.resetToSeed().getOrThrow()
        val resetBalances = store.getAccountBalances().getOrThrow()
        assertEquals(0, resetBalances.first { it.accountType == AccountType.CASH }.currentBalance.compareTo(BigDecimal("157000")))
    }
}
