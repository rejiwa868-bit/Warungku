package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode

enum class BusinessUnit(val apiValue: String, val label: String) {
    WARUNG("warung", "Warung"),
    CATERING("catering", "Catering"),
    SHARED("shared", "Bersama");

    companion object {
        fun fromApi(value: String?): BusinessUnit =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: WARUNG
    }
}

enum class CustomerType(val apiValue: String, val label: String) {
    PERSONAL("personal", "Perorangan"),
    COMPANY("company", "Instansi / Perusahaan");

    companion object {
        fun fromApi(value: String?): CustomerType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PERSONAL
    }
}

data class Customer(
    val id: String,
    val customerCode: String,
    val name: String,
    val phone: String,
    val email: String = "",
    val address: String = "",
    val customerType: CustomerType = CustomerType.PERSONAL,
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: String = "",
    val updatedAt: String = "",
)

enum class CateringPackageType(val apiValue: String, val label: String) {
    NASI_BOX_HEMAT("nasi_box_hemat", "Nasi Box Hemat"),
    NASI_BOX_REGULER("nasi_box_reguler", "Nasi Box Reguler"),
    NASI_BOX_PREMIUM("nasi_box_premium", "Nasi Box Premium"),
    SNACK_BOX("snack_box", "Snack Box"),
    PRASMANAN("prasmanan", "Paket Prasmanan"),
    RAPAT("rapat", "Paket Rapat"),
    ACARA_KELUARGA("acara_keluarga", "Acara Keluarga"),
    CUSTOM("custom", "Paket Custom");

    companion object {
        fun fromApi(value: String?): CateringPackageType =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: NASI_BOX_REGULER
    }
}

data class CateringPackageItem(
    val id: String,
    val packageId: String,
    val menuId: String,
    val menuNameSnapshot: String = "",
    val quantityPerPortion: BigDecimal = BigDecimal.ONE,
    val notes: String = "",
)

data class CateringPackage(
    val id: String,
    val packageCode: String,
    val packageName: String,
    val description: String = "",
    val packageType: CateringPackageType = CateringPackageType.NASI_BOX_REGULER,
    val sellingPricePerPortion: BigDecimal = BigDecimal.ZERO,
    val minimumOrder: Int = 10,
    val imageUrl: String? = null,
    val isActive: Boolean = true,
    val items: List<CateringPackageItem> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = "",
)

data class RecipeItemDetail(
    val id: String,
    val recipeId: String,
    val ingredientId: String,
    val ingredientName: String = "",
    val baseUnit: String = "",
    val quantityRequired: BigDecimal = BigDecimal.ZERO,
    val wasteTolerancePercent: BigDecimal = BigDecimal.ZERO,
    val notes: String = "",
)

data class Recipe(
    val id: String,
    val menuId: String,
    val recipeName: String,
    val outputQuantity: BigDecimal = BigDecimal.ONE,
    val outputUnit: String = "porsi",
    val version: Int = 1,
    val isActive: Boolean = true,
    val items: List<RecipeItemDetail> = emptyList(),
    val createdAt: String = "",
)

enum class CateringOrderStatus(val apiValue: String, val label: String) {
    DRAFT("draft", "Draft"),
    QUOTATION("quotation", "Penawaran"),
    WAITING_CONFIRMATION("waiting_confirmation", "Menunggu Konfirmasi"),
    CONFIRMED("confirmed", "Terkonfirmasi"),
    SCHEDULED("scheduled", "Dijadwalkan"),
    IN_PRODUCTION("in_production", "Produksi"),
    READY("ready", "Siap Kirim"),
    DELIVERING("delivering", "Dikirim"),
    COMPLETED("completed", "Selesai"),
    CANCELLED("cancelled", "Dibatalkan");

    val isActiveOrder: Boolean
        get() = this != COMPLETED && this != CANCELLED

    companion object {
        fun fromApi(value: String?): CateringOrderStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

data class CateringOrderItem(
    val id: String,
    val cateringOrderId: String,
    val packageId: String? = null,
    val menuId: String? = null,
    val itemNameSnapshot: String,
    val quantityPortions: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal = unitPrice.multiply(BigDecimal(quantityPortions)).setScale(2, RoundingMode.HALF_UP),
    val notes: String = "",
)

data class CateringOrder(
    val id: String,
    val orderNumber: String,
    val customerId: String,
    val customerNameSnapshot: String = "",
    val orderDate: String,
    val eventDate: String,
    val eventTime: String = "11:00",
    val eventName: String,
    val eventAddress: String,
    val contactPerson: String,
    val contactPhone: String,
    val totalPortions: Int,
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal = BigDecimal.ZERO,
    val deliveryFee: BigDecimal = BigDecimal.ZERO,
    val additionalFee: BigDecimal = BigDecimal.ZERO,
    val grandTotal: BigDecimal,
    val downPaymentRequired: BigDecimal = BigDecimal.ZERO,
    val notes: String = "",
    val orderStatus: CateringOrderStatus = CateringOrderStatus.DRAFT,
    val cancelReason: String? = null,
    val createdBy: String = "u-warung",
    val createdAt: String = "",
    val updatedAt: String = "",
    val items: List<CateringOrderItem> = emptyList(),
)

enum class QuotationStatus(val apiValue: String, val label: String) {
    DRAFT("draft", "Draft"),
    SENT("sent", "Terkirim"),
    REVISED("revised", "Direvisi"),
    ACCEPTED("accepted", "Disetujui"),
    REJECTED("rejected", "Ditolak"),
    EXPIRED("expired", "Kedaluwarsa");

    companion object {
        fun fromApi(value: String?): QuotationStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

data class CateringQuotationItem(
    val id: String,
    val quotationId: String,
    val itemNameSnapshot: String,
    val quantityPortions: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal,
    val notes: String = "",
)

data class CateringQuotation(
    val id: String,
    val quotationNumber: String,
    val cateringOrderId: String,
    val revisionNumber: Int = 1,
    val quotationDate: String,
    val validUntil: String,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val deliveryFee: BigDecimal,
    val additionalFee: BigDecimal = BigDecimal.ZERO,
    val total: BigDecimal,
    val quotationStatus: QuotationStatus = QuotationStatus.SENT,
    val termsConditions: String = "",
    val createdBy: String = "u-warung",
    val createdAt: String = "",
    val items: List<CateringQuotationItem> = emptyList(),
)

enum class CateringPaymentStatus(val apiValue: String, val label: String) {
    PENDING("pending", "Menunggu"),
    PAID("paid", "Berhasil"),
    FAILED("failed", "Gagal"),
    REFUNDED("refunded", "Dikembalikan"),
    REVERSED("reversed", "Dibatalkan");

    companion object {
        fun fromApi(value: String?): CateringPaymentStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class ReceivableStatus(val apiValue: String, val label: String) {
    UNPAID("unpaid", "Belum Bayar"),
    PARTIAL("partial", "Sebagian (DP)"),
    PAID("paid", "Lunas"),
    OVERDUE("overdue", "Jatuh Tempo"),
}

enum class CateringInitialPaymentMode(val label: String) {
    UNPAID("Belum Bayar"),
    DP("DP"),
    PAID_FULL("Lunas"),
}

data class CateringPayment(
    val id: String,
    val cateringOrderId: String,
    val paymentNumber: String,
    val idempotencyKey: String = "",
    val paymentDate: String,
    val amount: BigDecimal,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val cashAccountId: String = "acc-cash",
    val referenceNumber: String = "",
    val paymentStatus: CateringPaymentStatus = CateringPaymentStatus.PAID,
    val reversalReason: String? = null,
    val notes: String = "",
    val createdBy: String = "u-warung",
    val createdAt: String = "",
)

enum class ProductionStatus(val apiValue: String, val label: String) {
    PLANNED("planned", "Direncanakan"),
    PREPARING("preparing", "Persiapan"),
    IN_PROGRESS("in_progress", "Sedang Dimasak"),
    QUALITY_CHECK("quality_check", "Cek Kualitas"),
    COMPLETED("completed", "Selesai"),
    CANCELLED("cancelled", "Dibatalkan");

    companion object {
        fun fromApi(value: String?): ProductionStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: PLANNED
    }
}

data class ProductionMaterial(
    val id: String,
    val productionBatchId: String,
    val ingredientId: String,
    val ingredientNameSnapshot: String = "",
    val baseUnit: String = "",
    val plannedQuantity: BigDecimal = BigDecimal.ZERO,
    val allocatedQuantity: BigDecimal = BigDecimal.ZERO,
    val issuedQuantity: BigDecimal = BigDecimal.ZERO,
    val actualQuantity: BigDecimal = BigDecimal.ZERO,
    val returnedQuantity: BigDecimal = BigDecimal.ZERO,
    val wasteQuantity: BigDecimal = BigDecimal.ZERO,
    val unitCostSnapshot: BigDecimal = BigDecimal.ZERO,
    val totalCost: BigDecimal = BigDecimal.ZERO,
)

data class ProductionBatch(
    val id: String,
    val batchNumber: String,
    val cateringOrderId: String,
    val productionDate: String,
    val plannedPortions: Int,
    val actualPortions: Int = 0,
    val productionStatus: ProductionStatus = ProductionStatus.PLANNED,
    val supervisorId: String = "u-warung",
    val startedAt: String? = null,
    val completedAt: String? = null,
    val notes: String = "",
    val materials: List<ProductionMaterial> = emptyList(),
)

enum class DeliveryStatus(val apiValue: String, val label: String) {
    SCHEDULED("scheduled", "Dijadwalkan"),
    PREPARING("preparing", "Disiapkan"),
    DISPATCHED("dispatched", "Berangkat"),
    DELIVERED("delivered", "Diterima"),
    FAILED("failed", "Gagal"),
    RETURNED("returned", "Retur");

    companion object {
        fun fromApi(value: String?): DeliveryStatus =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: SCHEDULED
    }
}

data class DeliveryItem(
    val id: String,
    val deliveryId: String,
    val cateringOrderItemId: String,
    val itemNameSnapshot: String = "",
    val plannedQuantity: Int = 0,
    val deliveredQuantity: Int = 0,
    val returnedQuantity: Int = 0,
    val notes: String = "",
)

data class Delivery(
    val id: String,
    val cateringOrderId: String,
    val deliveryNumber: String,
    val deliveryDate: String,
    val deliveryTime: String = "10:00",
    val recipientName: String,
    val recipientPhone: String,
    val deliveryAddress: String,
    val driverName: String = "",
    val vehicleDescription: String = "",
    val deliveryStatus: DeliveryStatus = DeliveryStatus.SCHEDULED,
    val deliveryFeeActual: BigDecimal = BigDecimal.ZERO,
    val proofUrl: String? = null,
    val receivedAt: String? = null,
    val notes: String = "",
    val items: List<DeliveryItem> = emptyList(),
)

enum class ExpenseScope(val apiValue: String, val label: String) {
    DIRECT("direct", "Langsung Catering"),
    SHARED("shared", "Bersama Warung & Catering"),
    GENERAL("general", "Operasional Umum");

    companion object {
        fun fromApi(value: String?): ExpenseScope =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: GENERAL
    }
}

data class MaterialRequirementRow(
    val ingredientId: String,
    val ingredientName: String,
    val baseUnit: String,
    val baseRequired: BigDecimal,
    val wastePercent: BigDecimal,
    val totalRequired: BigDecimal,
    val physicalStock: BigDecimal,
    val allocatedOtherOrders: BigDecimal,
    val allocatedThisOrder: BigDecimal,
    val availableStock: BigDecimal,
    val shortage: BigDecimal,
    val averageCost: BigDecimal,
    val estimatedCost: BigDecimal,
)

data class CateringPaymentSummary(
    val grandTotal: BigDecimal,
    val paidTotal: BigDecimal,
    val refundedTotal: BigDecimal,
    val pendingTotal: BigDecimal,
    val netPaid: BigDecimal,
    val remaining: BigDecimal,
    val status: ReceivableStatus,
)

data class OrderProfitSummary(
    val orderId: String,
    val orderNumber: String,
    val eventName: String,
    val eventDate: String,
    val orderStatus: CateringOrderStatus,
    val orderValue: BigDecimal,
    val netPaid: BigDecimal,
    val receivable: BigDecimal,
    val actualMaterialCost: BigDecimal,
    val estimatedMaterialCost: BigDecimal,
    val directExpenses: BigDecimal,
    val totalCost: BigDecimal,
    val contributionMargin: BigDecimal,
    val marginPercent: BigDecimal,
    val costBasisLabel: String, // "Aktual" / "Estimasi" / "Belum Lengkap"
)

data class CombinedBusinessReport(
    val startDate: String,
    val endDate: String,
    val warungNetSales: BigDecimal,
    val warungCogsEstimate: BigDecimal,
    val warungExpenses: BigDecimal,
    val warungProfitEstimate: BigDecimal,
    val cateringRecognizedRevenue: BigDecimal,
    val cateringDpReceived: BigDecimal,
    val cateringTotalReceivable: BigDecimal,
    val cateringActiveOrders: Int,
    val cateringCompletedOrders: Int,
    val cateringCancelledOrders: Int,
    val cateringActualHpp: BigDecimal,
    val cateringDirectExpenses: BigDecimal,
    val cateringProfit: BigDecimal,
    val sharedExpenses: BigDecimal,
    val totalPurchases: BigDecimal,
    val totalCashIn: BigDecimal,
    val totalCashOut: BigDecimal,
    val combinedRevenue: BigDecimal,
    val combinedTotalExpenses: BigDecimal,
    val combinedOperatingProfit: BigDecimal,
    val profitBasisLabel: String,
)
