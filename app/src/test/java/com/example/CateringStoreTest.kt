package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.Formatters
import com.example.data.local.LocalInteractiveWarungStore
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringPackageItem
import com.example.domain.CateringPackageType
import com.example.domain.CustomerType
import com.example.domain.PaymentMethod
import com.example.domain.RecipeItemDetail
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CateringStoreTest {

    private lateinit var store: LocalInteractiveWarungStore

    @Before
    fun setup() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        store = LocalInteractiveWarungStore(ctx)
        store.resetToSeed().getOrThrow()
    }

    @Test
    fun `full catering lifecycle - customer, order, idempotent payment, stock 3-layer, return and cancel`() = runTest {
        val today = Formatters.todayJakartaDate()
        val ranges = listOf(Triple("TODAY", today, today))

        // 1. Save customer & versioned recipe (100g rice per portion)
        store.saveCustomer(null, "PT Maju Jaya", "08123456789", "info@maju.id", "Jl. Sudirman", CustomerType.COMPANY, "").getOrThrow()
        store.saveRecipe(
            menuId = "menu-nasi-putih",
            recipeName = "Nasi Box Catering",
            outputQuantity = BigDecimal.ONE,
            outputUnit = "porsi",
            items = listOf(RecipeItemDetail("t1", "", "ing-beras", "Beras Pandan Wangi", "kg", BigDecimal("0.1000"), BigDecimal.ZERO)),
        ).getOrThrow()

        var bundle = store.loadAllBundle(ranges).getOrThrow()
        val customer = bundle.customers.first()
        val initialRiceStock = bundle.ingredients.first { it.id == "ing-beras" }.currentStock

        // 2. Save package & create 100-portion order
        store.saveCateringPackage(
            existingId = null,
            packageName = "Nasi Box Rapat",
            description = "Paket 100 porsi",
            packageType = CateringPackageType.RAPAT,
            sellingPricePerPortion = BigDecimal("25000"),
            minimumOrder = 20,
            items = listOf(CateringPackageItem("p1", "", "menu-nasi-putih", "Nasi Putih", BigDecimal.ONE)),
        ).getOrThrow()
        bundle = store.loadAllBundle(ranges).getOrThrow()
        val pkg = bundle.cateringPackages.first()

        store.createCateringOrder(
            customerId = customer.id,
            eventDate = today,
            eventTime = "12:00",
            eventName = "Rapat Tahunan",
            eventAddress = "Gedung A",
            contactPerson = "Pak Budi",
            contactPhone = "08123456789",
            items = listOf(CateringOrderItem("i1", "", packageId = pkg.id, itemNameSnapshot = pkg.packageName, quantityPortions = 100, unitPrice = BigDecimal("25000"))),
            discountAmount = BigDecimal.ZERO,
            deliveryFee = BigDecimal.ZERO,
            additionalFee = BigDecimal.ZERO,
            downPaymentRequired = BigDecimal("1000000"),
            notes = "",
            initialStatus = CateringOrderStatus.CONFIRMED,
        ).getOrThrow()

        bundle = store.loadAllBundle(ranges).getOrThrow()
        val order = bundle.cateringOrders.first()
        assertEquals(0, BigDecimal("2500000.00").compareTo(order.grandTotal))

        // 3. Idempotent payment recording & anti-overpay
        val idemKey = "idem-pay-001"
        store.recordCateringPayment(order.id, idemKey, BigDecimal("1000000"), PaymentMethod.TRANSFER, "acc-bank", today, "REF-1", "DP").getOrThrow()
        store.recordCateringPayment(order.id, idemKey, BigDecimal("1000000"), PaymentMethod.TRANSFER, "acc-bank", today, "REF-1", "DP").getOrThrow() // duplicate ignored!
        val overpayRes = store.recordCateringPayment(order.id, "idem-overpay", BigDecimal("2000000"), PaymentMethod.CASH, "acc-cash", today, "", "")
        assertTrue(overpayRes.isFailure)

        bundle = store.loadAllBundle(ranges).getOrThrow()
        assertEquals(1, bundle.cateringPayments.size)
        val bankBal = bundle.balances.first { it.accountId == "acc-bank" }.currentBalance
        assertEquals(0, BigDecimal("1000000.00").compareTo(bankBal))

        // 4. Production batch: allocate 10kg (no physical deduction), issue 10kg, return 0.5kg -> net used 9.5kg!
        store.createOrSyncProductionBatch(order.id, today, "Batch 1").getOrThrow()
        bundle = store.loadAllBundle(ranges).getOrThrow()
        val batch = bundle.productionBatches.first()
        store.allocateBatchMaterials(batch.id).getOrThrow()

        bundle = store.loadAllBundle(ranges).getOrThrow()
        assertEquals(0, initialRiceStock.compareTo(bundle.ingredients.first { it.id == "ing-beras" }.currentStock))

        store.issueProductionMaterial(batch.id, "ing-beras", BigDecimal("10.0000"), "Ambil 10kg").getOrThrow()
        store.returnProductionMaterial(batch.id, "ing-beras", BigDecimal("0.5000"), "Sisa 0.5kg").getOrThrow()

        bundle = store.loadAllBundle(ranges).getOrThrow()
        val afterRice = bundle.ingredients.first { it.id == "ing-beras" }.currentStock
        assertEquals(0, (initialRiceStock - BigDecimal("9.5000")).compareTo(afterRice))
        val updatedMat = bundle.productionBatches.first().materials.first { it.ingredientId == "ing-beras" }
        assertEquals(0, BigDecimal("9.5000").compareTo(updatedMat.actualQuantity))

        // 5. Refund payment -> cash balance restored, history preserved
        val pay = bundle.cateringPayments.first()
        store.reverseOrRefundCateringPayment(pay.id, asRefund = true, reason = "Acara batal").getOrThrow()
        bundle = store.loadAllBundle(ranges).getOrThrow()
        assertEquals(0, BigDecimal("0.00").compareTo(bundle.balances.first { it.accountId == "acc-bank" }.currentBalance))

        // 6. Cancel order requires reason >= 3 chars
        val badCancel = store.transitionCateringOrderStatus(order.id, CateringOrderStatus.CANCELLED, "")
        assertTrue(badCancel.isFailure)
        store.transitionCateringOrderStatus(order.id, CateringOrderStatus.CANCELLED, "Dibatalkan pelanggan").getOrThrow()
        bundle = store.loadAllBundle(ranges).getOrThrow()
        assertEquals(CateringOrderStatus.CANCELLED, bundle.cateringOrders.first().orderStatus)
    }

    @Test
    fun `price list seed provides 12 Bungkus and Kotak packages with configurable minimum order`() = runTest {
        val today = Formatters.todayJakartaDate()
        val ranges = listOf(Triple("TODAY", today, today))

        var bundle = store.loadAllBundle(ranges).getOrThrow()
        val pkgs = bundle.cateringPackages
        assertEquals(12, pkgs.size)
        assertEquals(6, pkgs.count { it.packageName.contains("(Bungkus)") })
        assertEquals(6, pkgs.count { it.packageName.contains("(Kotak)") })

        val ayamBungkus = pkgs.first { it.packageCode == "PKT-001" }
        val ayamKotak = pkgs.first { it.packageCode == "PKT-002" }
        val ikanBakarBungkus = pkgs.first { it.packageCode == "PKT-007" }
        val ikanBakarKotak = pkgs.first { it.packageCode == "PKT-008" }
        val ikanGorengKotak = pkgs.first { it.packageCode == "PKT-012" }

        assertEquals(0, BigDecimal("15000.00").compareTo(ayamBungkus.sellingPricePerPortion))
        assertEquals(0, BigDecimal("17000.00").compareTo(ayamKotak.sellingPricePerPortion))
        assertEquals(0, BigDecimal("23000.00").compareTo(ikanBakarBungkus.sellingPricePerPortion))
        assertTrue(ikanBakarBungkus.description.contains("Rp23.000 - Rp28.000"))
        assertEquals(0, BigDecimal("25000.00").compareTo(ikanBakarKotak.sellingPricePerPortion))
        assertTrue(ikanBakarKotak.description.contains("Rp25.000 - Rp30.000"))
        assertEquals(0, BigDecimal("25000.00").compareTo(ikanGorengKotak.sellingPricePerPortion))
        assertTrue(ikanGorengKotak.description.contains("Rp25.000 - Rp28.000"))

        // Update bulk minimum order to 25 portions
        store.updateAllPackagesMinimumOrder(25).getOrThrow()
        bundle = store.loadAllBundle(ranges).getOrThrow()
        assertTrue(bundle.cateringPackages.all { it.minimumOrder == 25 })

        // Override single package minimum order to 5 portions
        store.saveCateringPackage(
            existingId = ayamBungkus.id,
            packageName = ayamBungkus.packageName,
            description = ayamBungkus.description,
            packageType = ayamBungkus.packageType,
            sellingPricePerPortion = ayamBungkus.sellingPricePerPortion,
            minimumOrder = 5,
            items = ayamBungkus.items,
        ).getOrThrow()
        bundle = store.loadAllBundle(ranges).getOrThrow()
        assertEquals(5, bundle.cateringPackages.first { it.id == ayamBungkus.id }.minimumOrder)
        assertEquals(25, bundle.cateringPackages.first { it.id == ayamKotak.id }.minimumOrder)
    }
}
