package com.example.ui.screens.catering

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LocalShipping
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
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.domain.CateringOrder
import com.example.domain.Delivery
import com.example.domain.DeliveryStatus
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

@Composable
fun CateringDeliveryTab(
    catering: CateringSlice,
    onDispatch: (WarungAction) -> Unit,
    onOpenOrder: (CateringOrder) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    val orderById = remember(catering.orders) { catering.orders.associateBy { it.id } }
    var editingDelivery by remember { mutableStateOf<Delivery?>(null) }
    var pendingProofDeliveryId by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val delId = pendingProofDeliveryId
        pendingProofDeliveryId = null
        if (uri != null && delId != null) {
            onDispatch(
                WarungAction.Catering.UpdateDeliveryStatus(
                    deliveryId = delId,
                    newStatus = DeliveryStatus.DELIVERED,
                    proofUrl = uri.toString(),
                )
            )
        }
    }

    val ordersNeedingDelivery = remember(catering.orders, catering.deliveries) {
        val scheduledIds = catering.deliveries.map { it.cateringOrderId }.toSet()
        catering.orders.filter { it.orderStatus.isActiveOrder && it.id !in scheduledIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("catering_delivery_list"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ordersNeedingDelivery.isNotEmpty()) {
            item {
                SwiftSection(header = "Order Belum Dijadwalkan Kirim", contentPadding = PaddingValues(12.dp)) {
                    ordersNeedingDelivery.forEachIndexed { idx, order ->
                        if (idx > 0) SwiftDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(order.eventName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("${Formatters.formatDisplayDate(order.eventDate)} ${order.eventTime} • ${order.totalPortions} porsi", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                            SwiftButton(
                                label = "Jadwalkan",
                                icon = Icons.Outlined.LocalShipping,
                                style = SwiftButtonStyle.TINTED,
                                onClick = {
                                    onDispatch(
                                        WarungAction.Catering.SaveDelivery(
                                            existingId = null,
                                            orderId = order.id,
                                            deliveryDate = order.eventDate,
                                            deliveryTime = order.eventTime,
                                            recipientName = order.contactPerson,
                                            recipientPhone = order.contactPhone,
                                            deliveryAddress = order.eventAddress,
                                            driverName = "",
                                            vehicleDescription = "",
                                        )
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        if (catering.deliveries.isEmpty() && ordersNeedingDelivery.isEmpty()) {
            item {
                SwiftSection(contentPadding = PaddingValues(20.dp)) {
                    Text("Belum ada jadwal pengiriman catering.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                }
            }
        }

        items(catering.deliveries.sortedByDescending { it.deliveryDate }, key = { it.id }) { del ->
            val order = orderById[del.cateringOrderId]
            val (bg, fg) = deliveryStatusColors(del.deliveryStatus)
            SwiftSection(
                header = "${del.deliveryNumber} • ${order?.eventName ?: "Pengiriman"}",
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${Formatters.formatDisplayDate(del.deliveryDate)} • ${del.deliveryTime}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    CateringBadge(del.deliveryStatus.label, bg, fg)
                }
                Spacer(Modifier.height(4.dp))
                Text("Penerima: ${del.recipientName} (${del.recipientPhone})", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                Text("Alamat: ${del.deliveryAddress.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                Text("Kurir: ${del.driverName.ifBlank { "Belum diatur" }} • Kendaraan: ${del.vehicleDescription.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = colors.muted)

                if (del.items.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    SwiftDivider()
                    del.items.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.itemNameSnapshot, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                            Text("${item.deliveredQuantity}/${item.plannedQuantity} porsi", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = colors.accentDark)
                        }
                    }
                }
                if (!del.proofUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Bukti foto terlampir (${Formatters.formatDisplayTimestamp(del.receivedAt)})", style = MaterialTheme.typography.labelSmall, color = colors.positiveDark)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SwiftButton(label = "Atur Kurir", style = SwiftButtonStyle.SECONDARY, onClick = { editingDelivery = del })
                    SwiftButton(
                        label = "Bukti Foto",
                        icon = Icons.Outlined.CameraAlt,
                        style = SwiftButtonStyle.TINTED,
                        onClick = {
                            pendingProofDeliveryId = del.id
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    )
                    DeliveryStatus.entries.forEach { st ->
                        if (st != del.deliveryStatus) {
                            SwiftChip(
                                label = st.label,
                                selected = false,
                                onClick = { onDispatch(WarungAction.Catering.UpdateDeliveryStatus(del.id, st)) },
                            )
                        }
                    }
                }
                if (order != null) {
                    Spacer(Modifier.height(6.dp))
                    SwiftButton(
                        label = "Detail Order ${order.orderNumber}",
                        style = SwiftButtonStyle.SECONDARY,
                        fullWidth = true,
                        onClick = { onOpenOrder(order) },
                    )
                }
            }
        }
    }

    val editing = editingDelivery
    if (editing != null) {
        var driver by remember(editing.id) { mutableStateOf(editing.driverName) }
        var vehicle by remember(editing.id) { mutableStateOf(editing.vehicleDescription) }
        var notes by remember(editing.id) { mutableStateOf(editing.notes) }
        SwiftAlert(
            title = "Atur Kurir ${editing.deliveryNumber}",
            confirmLabel = "Simpan",
            cancelLabel = "Batal",
            onDismiss = { editingDelivery = null },
            onConfirm = {
                onDispatch(
                    WarungAction.Catering.SaveDelivery(
                        existingId = editing.id,
                        orderId = editing.cateringOrderId,
                        deliveryDate = editing.deliveryDate,
                        deliveryTime = editing.deliveryTime,
                        recipientName = editing.recipientName,
                        recipientPhone = editing.recipientPhone,
                        deliveryAddress = editing.deliveryAddress,
                        driverName = driver,
                        vehicleDescription = vehicle,
                        deliveryFeeActual = editing.deliveryFeeActual,
                        notes = notes,
                    )
                )
                editingDelivery = null
            },
            bodyContent = {
                SwiftTextField(value = driver, onValueChange = { driver = it }, label = "Nama Pengantar / Kurir", placeholder = "Nama kurir")
                SwiftTextField(value = vehicle, onValueChange = { vehicle = it }, label = "Kendaraan / Plat", placeholder = "Misal: Motor / B 1234 XX")
                SwiftTextField(value = notes, onValueChange = { notes = it }, label = "Catatan Kirim", placeholder = "Opsional...", singleLine = false, minLines = 2)
            },
        )
    }
}
