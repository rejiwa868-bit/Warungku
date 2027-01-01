package com.example.data.local

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class StoredBusinessUnit(
    val id: String,
    val code: String,
    val name: String,
    val isActive: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class StoredCustomer(
    val id: String,
    val customerCode: String,
    val name: String,
    val phone: String,
    val email: String = "",
    val address: String = "",
    val customerType: String = "personal",
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredCateringPackageItem(
    val id: String,
    val packageId: String,
    val menuId: String,
    val menuNameSnapshot: String = "",
    val quantityPerPortion: String = "1.0000",
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredCateringPackage(
    val id: String,
    val packageCode: String,
    val packageName: String,
    val description: String = "",
    val packageType: String = "nasi_box_reguler",
    val sellingPricePerPortion: String = "0.00",
    val minimumOrder: Int = 10,
    val imageUrl: String? = null,
    val isActive: Boolean = true,
    val items: List<StoredCateringPackageItem> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredRecipeItem(
    val id: String,
    val recipeId: String,
    val ingredientId: String,
    val quantityRequired: String = "0.0000",
    val wasteTolerancePercent: String = "0.00",
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredRecipe(
    val id: String,
    val menuId: String,
    val recipeName: String,
    val outputQuantity: String = "1.0000",
    val outputUnit: String = "porsi",
    val version: Int = 1,
    val isActive: Boolean = true,
    val items: List<StoredRecipeItem> = emptyList(),
    val createdAt: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredCateringOrderItem(
    val id: String,
    val cateringOrderId: String,
    val packageId: String? = null,
    val menuId: String? = null,
    val itemNameSnapshot: String,
    val quantityPortions: Int,
    val unitPrice: String,
    val subtotal: String,
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredCateringOrder(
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
    val subtotal: String,
    val discountAmount: String = "0.00",
    val deliveryFee: String = "0.00",
    val additionalFee: String = "0.00",
    val grandTotal: String,
    val downPaymentRequired: String = "0.00",
    val notes: String = "",
    val orderStatus: String = "draft",
    val cancelReason: String? = null,
    val createdBy: String = "u-warung",
    val createdAt: String = "",
    val updatedAt: String = "",
    val items: List<StoredCateringOrderItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class StoredCateringQuotationItem(
    val id: String,
    val quotationId: String,
    val itemNameSnapshot: String,
    val quantityPortions: Int,
    val unitPrice: String,
    val subtotal: String,
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredCateringQuotation(
    val id: String,
    val quotationNumber: String,
    val cateringOrderId: String,
    val revisionNumber: Int = 1,
    val quotationDate: String,
    val validUntil: String,
    val subtotal: String,
    val discount: String,
    val deliveryFee: String,
    val additionalFee: String = "0.00",
    val total: String,
    val quotationStatus: String = "sent",
    val termsConditions: String = "",
    val createdBy: String = "u-warung",
    val createdAt: String = "",
    val items: List<StoredCateringQuotationItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class StoredCateringPayment(
    val id: String,
    val cateringOrderId: String,
    val paymentNumber: String,
    val idempotencyKey: String = "",
    val paymentDate: String,
    val amount: String,
    val paymentMethod: String = "cash",
    val cashAccountId: String = "acc-cash",
    val referenceNumber: String = "",
    val paymentStatus: String = "paid",
    val reversalReason: String? = null,
    val notes: String = "",
    val createdBy: String = "u-warung",
    val createdAt: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredProductionMaterial(
    val id: String,
    val productionBatchId: String,
    val ingredientId: String,
    val ingredientNameSnapshot: String = "",
    val baseUnit: String = "",
    val plannedQuantity: String = "0.0000",
    val allocatedQuantity: String = "0.0000",
    val issuedQuantity: String = "0.0000",
    val actualQuantity: String = "0.0000",
    val returnedQuantity: String = "0.0000",
    val wasteQuantity: String = "0.0000",
    val unitCostSnapshot: String = "0.00",
    val totalCost: String = "0.00",
)

@JsonClass(generateAdapter = true)
data class StoredProductionBatch(
    val id: String,
    val batchNumber: String,
    val cateringOrderId: String,
    val productionDate: String,
    val plannedPortions: Int,
    val actualPortions: Int = 0,
    val productionStatus: String = "planned",
    val supervisorId: String = "u-warung",
    val startedAt: String? = null,
    val completedAt: String? = null,
    val notes: String = "",
    val materials: List<StoredProductionMaterial> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class StoredDeliveryItem(
    val id: String,
    val deliveryId: String,
    val cateringOrderItemId: String,
    val itemNameSnapshot: String = "",
    val plannedQuantity: Int = 0,
    val deliveredQuantity: Int = 0,
    val returnedQuantity: Int = 0,
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class StoredDelivery(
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
    val deliveryStatus: String = "scheduled",
    val deliveryFeeActual: String = "0.00",
    val proofUrl: String? = null,
    val receivedAt: String? = null,
    val notes: String = "",
    val items: List<StoredDeliveryItem> = emptyList(),
)
