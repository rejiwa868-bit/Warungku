package com.example.ui.screens.catering

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.domain.CateringOrder
import com.example.domain.ProductionBatch
import com.example.domain.ProductionMaterial
import com.example.domain.ProductionStatus
import com.example.ui.state.CatalogSlice
import com.example.ui.state.CateringSlice
import com.example.ui.state.WarungAction
import com.example.ui.swiftui.SwiftAlert
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftChip
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.theme.warungColors
import java.math.BigDecimal

private enum class StockOpMode(val label: String) {
    ISSUE("Keluarkan"),
    RETURN("Retur Sisa"),
    WASTE("Catat Waste"),
}

private data class StockOpTarget(
    val batch: ProductionBatch,
    val material: ProductionMaterial,
    val mode: StockOpMode,
)

@Composable
fun CateringProductionTab(
    catering: CateringSlice,
    catalog: CatalogSlice,
    onDispatch: (WarungAction) -> Unit,
    onOpenOrder: (CateringOrder) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val orderById = remember(catering.orders) { catering.orders.associateBy { it.id } }
    val ingById = remember(catalog.ingredients) { catalog.ingredients.associateBy { it.id } }
    var stockTarget by remember { mutableStateOf<StockOpTarget?>(null) }
    var qtyInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    // Global 3-layer stock snapshot per ingredient
    val totalAllocatedMap = remember(catering.productionBatches, catering.orders) {
        val activeIds = catering.orders.filter { it.orderStatus.isActiveOrder }.map { it.id }.toSet()
        val map = HashMap<String, BigDecimal>()
        for (b in catering.productionBatches) {
            if (b.cateringOrderId !in activeIds || b.productionStatus == ProductionStatus.CANCELLED) continue
            for (m in b.materials) {
                val held = (m.allocatedQuantity - m.issuedQuantity).max(BigDecimal.ZERO)
                if (held > BigDecimal.ZERO) {
                    map[m.ingredientId] = (map[m.ingredientId] ?: BigDecimal.ZERO) + held
                }
            }
        }
        map
    }

    val activeOrdersWithoutBatch = remember(catering.orders, catering.productionBatches) {
        val batchedOrderIds = catering.productionBatches
            .filter { it.productionStatus != ProductionStatus.CANCELLED }
            .map { it.cateringOrderId }.toSet()
        catering.orders.filter { it.orderStatus.isActiveOrder && it.id !in batchedOrderIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("catering_production_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (totalAllocatedMap.isNotEmpty()) {
            item {
                SwiftSection(header = "Ringkasan Stok 3 Lapis (Aktif)", contentPadding = PaddingValues(12.dp)) {
                    totalAllocatedMap.entries.forEachIndexed { idx, (ingId, allocated) ->
                        if (idx > 0) SwiftDivider()
                        val ing = ingById[ingId]
                        if (ing != null) {
                            val available = (ing.currentStock - allocated).max(BigDecimal.ZERO)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(ing.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Fisik ${Formatters.formatStock(ing.currentStock, ing.baseUnit)} • Alok ${Formatters.formatStock(allocated, ing.baseUnit)} • Sedia ${Formatters.formatStock(available, ing.baseUnit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (available <= BigDecimal.ZERO) colors.negative else colors.muted,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeOrdersWithoutBatch.isNotEmpty()) {
            item {
                SwiftSection(header = "Siapkan Batch Baru", contentPadding = PaddingValues(12.dp)) {
                    activeOrdersWithoutBatch.forEachIndexed { idx, order ->
                        if (idx > 0) SwiftDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.eventName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("${order.orderNumber} • ${order.totalPortions} porsi • ${Formatters.formatDisplayDate(order.eventDate)}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                            SwiftButton(
                                label = "Buat Batch",
                                style = SwiftButtonStyle.TINTED,
                                onClick = { onDispatch(WarungAction.Catering.SyncProductionBatch(order.id, order.eventDate)) },
                            )
                        }
                    }
                }
            }
        }

        if (catering.productionBatches.isEmpty() && activeOrdersWithoutBatch.isEmpty()) {
            item {
                SwiftSection(contentPadding = PaddingValues(20.dp)) {
                    Text(
                        text = "Belum ada batch produksi. Buat pesanan catering terlebih dahulu di tab Pesanan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                    )
                }
            }
        }

        items(catering.productionBatches, key = { it.id }) { batch ->
            val order = orderById[batch.cateringOrderId]
            val (pBg, pFg) = productionStatusColors(batch.productionStatus)
            SwiftSection(
                header = "${batch.batchNumber} • ${order?.eventName ?: "Order Catering"}",
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Tgl: ${Formatters.formatDisplayDate(batch.productionDate)} • Target ${batch.plannedPortions} porsi",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                    CateringBadge(batch.productionStatus.label, pBg, pFg)
                }
                Spacer(Modifier.height(8.dp))

                if (batch.productionStatus != ProductionStatus.CANCELLED) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SwiftButton(
                            label = "Alokasikan Bahan",
                            style = SwiftButtonStyle.TINTED,
                            onClick = { onDispatch(WarungAction.Catering.AllocateBatchMaterials(batch.id)) },
                        )
                        listOf(
                            ProductionStatus.PREPARING,
                            ProductionStatus.IN_PROGRESS,
                            ProductionStatus.QUALITY_CHECK,
                            ProductionStatus.COMPLETED,
                        ).forEach { st ->
                            if (st != batch.productionStatus) {
                                SwiftChip(
                                    label = st.label,
                                    selected = false,
                                    onClick = {
                                        onDispatch(
                                            WarungAction.Catering.UpdateProductionStatus(
                                                batch.id, st,
                                                actualPortions = if (st == ProductionStatus.COMPLETED) batch.plannedPortions else batch.actualPortions,
                                            )
                                        )
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (batch.materials.isEmpty()) {
                    Text(
                        text = "Belum ada bahan dari resep pada batch ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                    )
                } else {
                    batch.materials.forEachIndexed { idx, mat ->
                        if (idx > 0) SwiftDivider()
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(mat.ingredientNameSnapshot.ifBlank { ingById[mat.ingredientId]?.name ?: "Bahan" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Rencana: ${Formatters.formatStock(mat.plannedQuantity, mat.baseUnit)} • Alok: ${Formatters.formatStock(mat.allocatedQuantity, mat.baseUnit)} • Keluar: ${Formatters.formatStock(mat.issuedQuantity, mat.baseUnit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted,
                            )
                            Text(
                                "Pakai Bersih: ${Formatters.formatStock(mat.actualQuantity, mat.baseUnit)} • Retur: ${Formatters.formatStock(mat.returnedQuantity, mat.baseUnit)} • Waste: ${Formatters.formatStock(mat.wasteQuantity, mat.baseUnit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkSecondary,
                            )
                            if (batch.productionStatus != ProductionStatus.CANCELLED) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SwiftButton(
                                        label = "Keluar",
                                        style = SwiftButtonStyle.TINTED,
                                        onClick = {
                                            val defaultQty = (mat.plannedQuantity - mat.issuedQuantity).max(BigDecimal.ZERO)
                                            qtyInput = defaultQty.stripTrailingZeros().toPlainString()
                                            noteInput = ""
                                            stockTarget = StockOpTarget(batch, mat, StockOpMode.ISSUE)
                                        },
                                    )
                                    SwiftButton(
                                        label = "Retur",
                                        style = SwiftButtonStyle.SECONDARY,
                                        onClick = {
                                            qtyInput = ""
                                            noteInput = ""
                                            stockTarget = StockOpTarget(batch, mat, StockOpMode.RETURN)
                                        },
                                    )
                                    SwiftButton(
                                        label = "Waste",
                                        style = SwiftButtonStyle.SECONDARY,
                                        onClick = {
                                            qtyInput = ""
                                            noteInput = ""
                                            stockTarget = StockOpTarget(batch, mat, StockOpMode.WASTE)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                if (order != null) {
                    Spacer(Modifier.height(6.dp))
                    SwiftButton(
                        label = "Lihat Order ${order.orderNumber}",
                        style = SwiftButtonStyle.SECONDARY,
                        fullWidth = true,
                        onClick = { onOpenOrder(order) },
                    )
                }
            }
        }
    }

    val target = stockTarget
    if (target != null) {
        val parsedQty = qtyInput.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
        SwiftAlert(
            title = "${target.mode.label} • ${target.material.ingredientNameSnapshot}",
            message = "Batch ${target.batch.batchNumber} (satuan: ${target.material.baseUnit})",
            confirmLabel = "Simpan",
            cancelLabel = "Batal",
            confirmEnabled = parsedQty > BigDecimal.ZERO,
            onDismiss = { stockTarget = null },
            onConfirm = {
                when (target.mode) {
                    StockOpMode.ISSUE -> onDispatch(
                        WarungAction.Catering.IssueProductionMaterial(target.batch.id, target.material.ingredientId, parsedQty, noteInput)
                    )
                    StockOpMode.RETURN -> onDispatch(
                        WarungAction.Catering.ReturnProductionMaterial(target.batch.id, target.material.ingredientId, parsedQty, noteInput)
                    )
                    StockOpMode.WASTE -> onDispatch(
                        WarungAction.Catering.RecordProductionWaste(target.batch.id, target.material.ingredientId, parsedQty, noteInput)
                    )
                }
                stockTarget = null
            },
            bodyContent = {
                SwiftTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it },
                    label = "Jumlah (${target.material.baseUnit})",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                SwiftTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = "Catatan (opsional)",
                    placeholder = "Opsional...",
                )
            },
        )
    }
}
