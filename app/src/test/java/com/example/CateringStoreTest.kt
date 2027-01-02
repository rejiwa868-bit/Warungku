package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.CateringEngine
import com.example.core.Formatters
import com.example.data.local.LocalInteractiveWarungStore
import com.example.domain.CateringInitialPaymentMode
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringPackageItem
import com.example.domain.CateringPackageType
import com.example.domain.CustomerType
import com.example.domain.PaymentMethod
import com.example.domain.ReceivableStatus
import com.example.domain.RecipeItemDetail
import com.example.ui.screens.catering.buildCateringNotaText
import com.example.ui.screens.catering.buildWhatsAppDirectUri
import com.example.ui.screens.catering.normalizeWhatsAppPhone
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

    @Test
    fun `create catering order with inline customer, DP QRIS, and Lunas Cash updates balances and nota`() = runTest {
        val today = Formatters.todayJakartaDate()
        val ranges = listOf(Triple("TODAY", today, today))
        val initialBundle = store.loadAllBundle(ranges).getOrThrow()
        val initialCustomersCount = initialBundle.customers.size
        val initialQris = initialBundle.balances.first { it.accountId == "acc-qris" }.currentBalance
        val initialCash = initialBundle.balances.first { it.accountId == "acc-cash" }.currentBalance

        var dpOrderId = ""
        store.createCateringOrder(
            customerId = "",
            eventDate = today,
            eventTime = "10:00",
            eventName = "Syukuran Ibu Ani",
            eventAddress = "Jl. Melati No. 12",
            contactPerson = "Ibu Ani",
            contactPhone = "0812-3456-7890",
            items = listOf(
                CateringOrderItem(
                    id = "i-dp",
                    cateringOrderId = "",
                    menuId = "menu-nasi-putih",
                    itemNameSnapshot = "Nasi Putih",
                    quantityPortions = 100,
                    unitPrice = BigDecimal("10000"),
                ),
            ),
            discountAmount = BigDecimal.ZERO,
            deliveryFee = BigDecimal.ZERO,
            additionalFee = BigDecimal.ZERO,
            downPaymentRequired = BigDecimal.ZERO,
            notes = "Mohon tepat waktu",
            initialStatus = CateringOrderStatus.DRAFT,
            newCustomerName = "Ibu Ani",
            newCustomerPhone = "0812-3456-7890",
            initialPaymentMode = CateringInitialPaymentMode.DP,
            initialPaymentAmount = BigDecimal("400000"),
            initialPaymentMethod = PaymentMethod.QRIS,
            onCreatedOrderId = { dpOrderId = it },
        ).getOrThrow()

        assertTrue(dpOrderId.isNotBlank())
        var bundle = store.loadAllBundle(ranges).getOrThrow()
        assertEquals(initialCustomersCount + 1, bundle.customers.size)
        val createdCustomer = bundle.customers.first { it.name == "Ibu Ani" }
        assertEquals("0812-3456-7890", createdCustomer.phone)

        val dpOrder = bundle.cateringOrders.first { it.id == dpOrderId }
        assertEquals(CateringOrderStatus.CONFIRMED, dpOrder.orderStatus)
        val dpPayments = bundle.cateringPayments.filter { it.cateringOrderId == dpOrderId }
        assertEquals(1, dpPayments.size)
        assertEquals(PaymentMethod.QRIS, dpPayments.first().paymentMethod)

        val dpSummary = CateringEngine.calculatePaymentSummary(
            dpOrder.grandTotal, dpPayments, dpOrder.eventDate, orderStatus = dpOrder.orderStatus,
        )
        assertEquals(ReceivableStatus.PARTIAL, dpSummary.status)
        assertEquals(0, BigDecimal("600000.00").compareTo(dpSummary.remaining))
        assertEquals(0, (initialQris + BigDecimal("400000.00")).compareTo(bundle.balances.first { it.accountId == "acc-qris" }.currentBalance))

        val notaText = buildCateringNotaText(bundle.settings, dpOrder, dpSummary, dpPayments)
        assertTrue(notaText.contains(dpOrder.orderNumber))
        assertTrue(notaText.contains("Ibu Ani"))
        assertTrue(notaText.contains("0812-3456-7890"))
        assertTrue(notaText.contains("Qris", ignoreCase = true))
        assertTrue(notaText.contains("Sisa Tagihan"))

        assertEquals("6281234567890", normalizeWhatsAppPhone("0812-3456-7890"))
        assertEquals("6281311112222", normalizeWhatsAppPhone("+62 813-1111-2222"))
        assertEquals(null, normalizeWhatsAppPhone("123"))
        assertTrue(buildWhatsAppDirectUri("0812-3456-7890", notaText).toString().startsWith("https://wa.me/6281234567890?text="))

        // Second order paid in full with Cash
        var lunasOrderId = ""
        store.createCateringOrder(
            customerId = createdCustomer.id,
            eventDate = today,
            eventTime = "13:00",
            eventName = "Acara Lunas",
            eventAddress = "Jl. Melati No. 12",
            contactPerson = "Ibu Ani",
            contactPhone = "0812-3456-7890",
            items = listOf(
                CateringOrderItem(
                    id = "i-lunas",
                    cateringOrderId = "",
                    menuId = "menu-nasi-putih",
                    itemNameSnapshot = "Nasi Putih",
                    quantityPortions = 20,
                    unitPrice = BigDecimal("15000"),
                ),
            ),
            discountAmount = BigDecimal.ZERO,
            deliveryFee = BigDecimal.ZERO,
            additionalFee = BigDecimal.ZERO,
            downPaymentRequired = BigDecimal.ZERO,
            notes = "",
            initialStatus = CateringOrderStatus.DRAFT,
            initialPaymentMode = CateringInitialPaymentMode.PAID_FULL,
            initialPaymentAmount = BigDecimal("300000"),
            initialPaymentMethod = PaymentMethod.CASH,
            onCreatedOrderId = { lunasOrderId = it },
        ).getOrThrow()

        bundle = store.loadAllBundle(ranges).getOrThrow()
        val lunasOrder = bundle.cateringOrders.first { it.id == lunasOrderId }
        val lunasPayments = bundle.cateringPayments.filter { it.cateringOrderId == lunasOrderId }
        val lunasSummary = CateringEngine.calculatePaymentSummary(
            lunasOrder.grandTotal, lunasPayments, lunasOrder.eventDate, orderStatus = lunasOrder.orderStatus,
        )
        assertEquals(ReceivableStatus.PAID, lunasSummary.status)
        assertEquals(0, BigDecimal.ZERO.compareTo(lunasSummary.remaining))
        assertEquals(0, (initialCash + BigDecimal("300000.00")).compareTo(bundle.balances.first { it.accountId == "acc-cash" }.currentBalance))
    }
}
