package com.example.ui.screens.catering

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderStatus
import com.example.domain.DeliveryStatus
import com.example.domain.ProductionStatus
import com.example.domain.ReceivableStatus
import com.example.ui.state.WarungAction
import com.example.ui.state.rememberWarungSlice
import com.example.ui.state.rememberWarungStore
import com.example.ui.swiftui.SwiftSegmentedPicker
import com.example.ui.theme.warungColors
import com.example.ui.theme.warungLayout

private val CATERING_TABS = listOf("Ringkasan", "Pesanan", "Produksi", "Kirim", "Master")

@Composable
fun CateringScreen() {
    val store = rememberWarungStore()
    val catering = rememberWarungSlice { it.catering }
    val catalog = rememberWarungSlice { it.catalog }
    val operations = rememberWarungSlice { it.operations }
    val settings = rememberWarungSlice { it.session.businessSettings }
    val layout = MaterialTheme.warungLayout

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var activeOrderId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateOrder by rememberSaveable { mutableStateOf(false) }

    val selectedOrder: CateringOrder? = remember(catering.orders, activeOrderId) {
        activeOrderId?.let { id -> catering.orders.firstOrNull { it.id == id } }
    }
    val createdReceiptOrder: CateringOrder? = remember(catering.orders, catering.lastCreatedOrderId) {
        catering.lastCreatedOrderId?.let { id -> catering.orders.firstOrNull { it.id == id } }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = layout.screenHorizontalPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SwiftSegmentedPicker(
                options = CATERING_TABS,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                optionTag = { idx -> "catering_tab_$idx" },
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    0 -> CateringOverviewTab(
                        catering = catering,
                        onOpenOrder = { activeOrderId = it.id },
                        onNewOrder = {
                            selectedTab = 1
                            showCreateOrder = true
                        },
                        onGoToMaster = { selectedTab = 4 },
                    )
                    1 -> CateringOrdersTab(
                        catering = catering,
                        catalog = catalog,
                        onOpenOrder = { activeOrderId = it.id },
                        onNewOrder = { showCreateOrder = true },
                    )
                    2 -> CateringProductionTab(
                        catering = catering,
                        catalog = catalog,
                        onDispatch = store::send,
                        onOpenOrder = { activeOrderId = it.id },
                    )
                    3 -> CateringDeliveryTab(
                        catering = catering,
                        onDispatch = store::send,
                        onOpenOrder = { activeOrderId = it.id },
                    )
                    4 -> CateringMasterTab(
                        catering = catering,
                        catalog = catalog,
                        onDispatch = store::send,
                    )
                }
            }
        }
    }

    if (showCreateOrder) {
        CreateCateringOrderSheet(
            customers = catering.customers.filter { it.isActive },
            packages = catering.packages.filter { it.isActive },
            menus = catalog.menus.filter { it.isActive },
            onDismiss = { showCreateOrder = false },
            onGoToCustomers = {
                showCreateOrder = false
                selectedTab = 4
            },
            onSave = { action ->
                store.send(action)
                showCreateOrder = false
            },
        )
    }

    if (selectedOrder != null) {
        CateringOrderDetailSheet(
            order = selectedOrder,
            catering = catering,
            catalog = catalog,
            operations = operations,
            settings = settings,
            onDispatch = store::send,
            onDismiss = { activeOrderId = null },
        )
    }

    if (createdReceiptOrder != null) {
        CateringOrderNotaReceiptSheet(
            order = createdReceiptOrder,
            payments = catering.payments,
            settings = settings,
            onNotify = { msg, err -> store.send(WarungAction.System.NotifyUser(msg, err)) },
            onDismiss = { store.send(WarungAction.Catering.DismissCreatedOrderReceipt) },
        )
    }

    val createdPayment = remember(catering.payments, catering.lastCreatedPaymentId) {
        catering.lastCreatedPaymentId?.let { id -> catering.payments.firstOrNull { it.id == id } }
    }
    val createdPaymentOrder = remember(catering.orders, createdPayment) {
        createdPayment?.let { p -> catering.orders.firstOrNull { it.id == p.cateringOrderId } }
    }

    if (createdPayment != null && createdPaymentOrder != null) {
        CateringPaymentReceiptSheet(
            order = createdPaymentOrder,
            payment = createdPayment,
            payments = catering.payments,
            settings = settings,
            onDismiss = { store.send(WarungAction.Catering.DismissPaymentReceipt) },
        )
    }
}

@Composable
internal fun CateringBadge(
    label: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
) {
    com.example.ui.swiftui.SwiftBadgePill(
        label = label,
        background = background,
        foreground = foreground,
        modifier = modifier,
    )
}

@Composable
internal fun orderStatusColors(status: CateringOrderStatus): Pair<Color, Color> {
    val c = MaterialTheme.warungColors
    return when (status) {
        CateringOrderStatus.DRAFT -> c.subtleBg to c.muted
        CateringOrderStatus.QUOTATION, CateringOrderStatus.WAITING_CONFIRMATION -> c.warningBg to c.warningDark
        CateringOrderStatus.CONFIRMED, CateringOrderStatus.SCHEDULED -> c.infoBg to c.info
        CateringOrderStatus.IN_PRODUCTION, CateringOrderStatus.READY, CateringOrderStatus.DELIVERING -> c.accentSoft to c.accentDark
        CateringOrderStatus.COMPLETED -> c.positiveBg to c.positiveDark
        CateringOrderStatus.CANCELLED -> c.negativeBg to c.negative
    }
}

@Composable
internal fun receivableColors(status: ReceivableStatus): Pair<Color, Color> {
    val c = MaterialTheme.warungColors
    return when (status) {
        ReceivableStatus.PAID -> c.positiveBg to c.positiveDark
        ReceivableStatus.PARTIAL -> c.warningBg to c.warningDark
        ReceivableStatus.OVERDUE -> c.negativeBg to c.negative
        ReceivableStatus.UNPAID -> c.subtleBg to c.muted
    }
}

@Composable
internal fun productionStatusColors(status: ProductionStatus): Pair<Color, Color> {
    val c = MaterialTheme.warungColors
    return when (status) {
        ProductionStatus.PLANNED -> c.subtleBg to c.muted
        ProductionStatus.PREPARING -> c.infoBg to c.info
        ProductionStatus.IN_PROGRESS -> c.warningBg to c.warningDark
        ProductionStatus.QUALITY_CHECK -> c.accentSoft to c.accentDark
        ProductionStatus.COMPLETED -> c.positiveBg to c.positiveDark
        ProductionStatus.CANCELLED -> c.negativeBg to c.negative
    }
}

@Composable
internal fun deliveryStatusColors(status: DeliveryStatus): Pair<Color, Color> {
    val c = MaterialTheme.warungColors
    return when (status) {
        DeliveryStatus.SCHEDULED -> c.subtleBg to c.muted
        DeliveryStatus.PREPARING -> c.infoBg to c.info
        DeliveryStatus.DISPATCHED -> c.warningBg to c.warningDark
        DeliveryStatus.DELIVERED -> c.positiveBg to c.positiveDark
        DeliveryStatus.FAILED, DeliveryStatus.RETURNED -> c.negativeBg to c.negative
    }
}
