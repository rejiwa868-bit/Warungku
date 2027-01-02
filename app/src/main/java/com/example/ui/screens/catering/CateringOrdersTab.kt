package com.example.ui.screens.catering

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CateringEngine
import com.example.core.Formatters
import com.example.domain.CateringInitialPaymentMode
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderItem
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringPackage
import com.example.domain.Customer
import com.example.domain.MenuItem
import com.example.domain.PaymentMethod
import com.example.ui.icons.paymentMethodVisual
import com.example.ui.state.CatalogSlice
import com.example.ui.state.CateringSlice
import com.example.ui.state.WarungAction
import com.example.ui.swiftui.BentoCard
import com.example.ui.swiftui.BentoTone
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftChip
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftListRow
import com.example.ui.swiftui.SwiftSearchField
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSegmentedPicker
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.theme.warungColors
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

@Composable
fun CateringOrdersTab(
    catering: CateringSlice,
    catalog: CatalogSlice,
    onOpenOrder: (CateringOrder) -> Unit,
    onNewOrder: () -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var query by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var viewMode by rememberSaveable { mutableIntStateOf(0) } // 0=Daftar, 1=Kanban

    val paymentsByOrder = remember(catering.payments) {
        catering.payments.groupBy { it.cateringOrderId }
    }

    val filteredOrders = remember(catering.orders, query, statusFilter) {
        val q = query.trim().lowercase()
        catering.orders.filter { o ->
            val matchStatus = statusFilter == null || o.orderStatus.apiValue == statusFilter
            val matchQuery = q.isEmpty() ||
                o.orderNumber.lowercase().contains(q) ||
                o.eventName.lowercase().contains(q) ||
                o.customerNameSnapshot.lowercase().contains(q)
            matchStatus && matchQuery
        }.sortedByDescending { it.eventDate }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SwiftSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Cari nomor, acara, pelanggan...",
                modifier = Modifier.weight(1f).testTag("catering_orders_search"),
            )
            SwiftButton(
                label = "Buat",
                icon = Lucide.Plus,
                onClick = onNewOrder,
                modifier = Modifier.testTag("catering_orders_add_btn"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SwiftChip(
                label = "Semua (${catering.orders.size})",
                selected = statusFilter == null,
                onClick = { statusFilter = null },
            )
            CateringOrderStatus.entries.forEach { st ->
                val count = catering.orders.count { it.orderStatus == st }
                if (count > 0 || statusFilter == st.apiValue) {
                    SwiftChip(
                        label = "${st.label} ($count)",
                        selected = statusFilter == st.apiValue,
                        onClick = { statusFilter = if (statusFilter == st.apiValue) null else st.apiValue },
                    )
                }
            }
        }

        SwiftSegmentedPicker(
            options = listOf("Daftar Pesanan", "Papan Kanban"),
            selectedIndex = viewMode,
            onSelect = { viewMode = it },
            optionTag = { idx -> "catering_orders_view_$idx" },
        )

        if (viewMode == 1) {
            val kanbanColumns = remember {
                listOf(
                    "Draft & Penawaran" to setOf(CateringOrderStatus.DRAFT, CateringOrderStatus.QUOTATION, CateringOrderStatus.WAITING_CONFIRMATION),
                    "Terkonfirmasi" to setOf(CateringOrderStatus.CONFIRMED, CateringOrderStatus.SCHEDULED),
                    "Produksi" to setOf(CateringOrderStatus.IN_PRODUCTION),
                    "Siap & Kirim" to setOf(CateringOrderStatus.READY, CateringOrderStatus.DELIVERING),
                    "Selesai" to setOf(CateringOrderStatus.COMPLETED),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
                    .testTag("catering_kanban_board"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                kanbanColumns.forEach { (title, statuses) ->
                    val colOrders = filteredOrders.filter { it.orderStatus in statuses }
                    Column(
                        modifier = Modifier
                            .width(248.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BentoCard(
                            tone = if (colOrders.isNotEmpty()) BentoTone.ACCENT else BentoTone.NEUTRAL,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink,
                                )
                                CateringBadge("${colOrders.size}", colors.accentSoft, colors.accentDark)
                            }
                        }
                        if (colOrders.isEmpty()) {
                            BentoCard(
                                tone = BentoTone.NEUTRAL,
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(12.dp),
                            ) {
                                Text("Belum ada pesanan", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                            }
                        } else {
                            colOrders.forEach { order ->
                                val paySum = CateringEngine.calculatePaymentSummary(
                                    order.grandTotal, paymentsByOrder[order.id].orEmpty(), order.eventDate, orderStatus = order.orderStatus,
                                )
                                BentoCard(
                                    tone = BentoTone.NEUTRAL,
                                    cornerRadius = 16.dp,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = { onOpenOrder(order) },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            order.orderNumber,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.accent,
                                        )
                                        Icon(
                                            imageVector = Lucide.ChevronRight,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Text(
                                        order.eventName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${Formatters.formatDisplayDate(order.eventDate)} • ${order.totalPortions} porsi",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        Formatters.formatRupiah(order.grandTotal),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.ink,
                                    )
                                    Text(
                                        if (paySum.remaining > BigDecimal.ZERO) "Sisa ${Formatters.formatRupiah(paySum.remaining)}" else "Lunas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (paySum.remaining > BigDecimal.ZERO) colors.warningDark else colors.positiveDark,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("catering_orders_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (filteredOrders.isEmpty()) {
                item {
                    SwiftSection(contentPadding = PaddingValues(20.dp)) {
                        Text(
                            text = if (catering.orders.isEmpty()) "Belum ada pesanan catering." else "Tidak ada pesanan yang cocok.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted,
                        )
                    }
                }
            } else {
                items(filteredOrders, key = { it.id }) { order ->
                    val (stBg, stFg) = orderStatusColors(order.orderStatus)
                    val paySum = CateringEngine.calculatePaymentSummary(
                        order.grandTotal, paymentsByOrder[order.id].orEmpty(), order.eventDate, orderStatus = order.orderStatus,
                    )
                    val (rBg, rFg) = receivableColors(paySum.status)
                    SwiftSection(contentPadding = PaddingValues(0.dp)) {
                        SwiftListRow(
                            onClick = { onOpenOrder(order) },
                            showDisclosure = true,
                            modifier = Modifier.testTag("catering_order_card_${order.id}"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = order.orderNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent,
                                )
                                CateringBadge(order.orderStatus.label, stBg, stFg)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = order.eventName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${order.customerNameSnapshot} • ${Formatters.formatDisplayDate(order.eventDate)} ${order.eventTime} • ${order.totalPortions} porsi",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = Formatters.formatRupiah(order.grandTotal),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.ink,
                                )
                                CateringBadge(
                                    label = if (paySum.remaining > BigDecimal.ZERO) "${paySum.status.label} • Sisa ${Formatters.formatRupiah(paySum.remaining)}" else "Lunas",
                                    background = rBg,
                                    foreground = rFg,
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCateringOrderSheet(
    customers: List<Customer>,
    packages: List<CateringPackage>,
    menus: List<MenuItem>,
    onDismiss: () -> Unit,
    onGoToCustomers: () -> Unit,
    onSave: (WarungAction.Catering.CreateOrder) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var customerMode by rememberSaveable { mutableIntStateOf(if (customers.isEmpty()) 1 else 0) } // 0=Pilih Master, 1=Pemesan Baru
    var selectedCustomerId by remember { mutableStateOf(customers.firstOrNull()?.id ?: "") }
    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }

    var newCustomerName by remember { mutableStateOf("") }
    var newCustomerPhone by remember { mutableStateOf("") }

    var eventName by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf(Formatters.daysAgoJakartaDate(-3)) }
    var eventTime by remember { mutableStateOf("11:00") }
    var eventAddress by remember { mutableStateOf(selectedCustomer?.address ?: "") }
    var contactPerson by remember { mutableStateOf(selectedCustomer?.name ?: "") }
    var contactPhone by remember { mutableStateOf(selectedCustomer?.phone ?: "") }
    var discountText by remember { mutableStateOf("0") }
    var deliveryFeeText by remember { mutableStateOf("0") }
    var additionalFeeText by remember { mutableStateOf("0") }
    var dpRequiredText by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var qtyInput by remember { mutableStateOf("50") }

    var payModeIndex by rememberSaveable { mutableIntStateOf(0) } // 0=Belum Bayar, 1=DP, 2=Lunas
    val paymentMode = CateringInitialPaymentMode.entries[payModeIndex]
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var dpAmountText by remember { mutableStateOf("") }

    val draftItems = remember { mutableStateListOf<CateringOrderItem>() }
    val totals = CateringEngine.calculateOrderTotals(
        items = draftItems,
        discountAmount = discountText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
        deliveryFee = deliveryFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
        additionalFee = additionalFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
    )

    val dpAmount = dpAmountText.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val dpValidationError = when {
        paymentMode != CateringInitialPaymentMode.DP || dpAmountText.isBlank() -> null
        dpAmount <= BigDecimal.ZERO -> "Nominal DP harus lebih dari Rp0."
        totals.grandTotal > BigDecimal.ZERO && dpAmount > totals.grandTotal ->
            "DP melebihi total tagihan (${Formatters.formatRupiah(totals.grandTotal)})."
        else -> null
    }
    val newWaDigits = newCustomerPhone.count { it.isDigit() }
    val newWaError = if (customerMode == 1 && newCustomerPhone.isNotBlank() && newWaDigits < 8) {
        "Masukkan minimal 8 digit nomor WhatsApp (misal 0812...)."
    } else null

    val isCustomerValid = if (customerMode == 0) {
        selectedCustomerId.isNotBlank()
    } else {
        newCustomerName.trim().length >= 2 && newWaDigits >= 8
    }
    val isPaymentValid = when (paymentMode) {
        CateringInitialPaymentMode.UNPAID -> true
        CateringInitialPaymentMode.DP -> totals.grandTotal > BigDecimal.ZERO && dpAmount > BigDecimal.ZERO && dpAmount <= totals.grandTotal
        CateringInitialPaymentMode.PAID_FULL -> totals.grandTotal > BigDecimal.ZERO
    }
    val canSave = isCustomerValid && eventName.trim().length >= 2 &&
        eventDate.length == 10 && draftItems.isNotEmpty() &&
        totals.grandTotal > BigDecimal.ZERO && isPaymentValid

    SwiftSheet(
        title = "Buat Order Catering",
        onDismiss = onDismiss,
        trailingLabel = "Simpan",
        trailingEnabled = canSave,
        trailingTag = "save_catering_order_btn",
        onTrailingClick = {
            val resolvedCustomerId = if (customerMode == 0) selectedCustomerId else ""
            val resolvedContactName = if (customerMode == 1) {
                newCustomerName.trim()
            } else {
                contactPerson.trim().ifBlank { selectedCustomer?.name.orEmpty() }
            }
            val resolvedContactPhone = if (customerMode == 1) {
                newCustomerPhone.trim()
            } else {
                contactPhone.trim().ifBlank { selectedCustomer?.phone.orEmpty() }
            }
            val resolvedInitialPaid = when (paymentMode) {
                CateringInitialPaymentMode.UNPAID -> BigDecimal.ZERO
                CateringInitialPaymentMode.DP -> dpAmount
                CateringInitialPaymentMode.PAID_FULL -> totals.grandTotal
            }
            onSave(
                WarungAction.Catering.CreateOrder(
                    customerId = resolvedCustomerId,
                    newCustomerName = if (customerMode == 1) newCustomerName.trim() else "",
                    newCustomerPhone = if (customerMode == 1) newCustomerPhone.trim() else "",
                    eventDate = eventDate.trim(),
                    eventTime = eventTime.trim().ifBlank { "11:00" },
                    eventName = eventName.trim(),
                    eventAddress = eventAddress.trim().ifBlank { selectedCustomer?.address.orEmpty() },
                    contactPerson = resolvedContactName,
                    contactPhone = resolvedContactPhone,
                    items = draftItems.toList(),
                    discountAmount = discountText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    deliveryFee = deliveryFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    additionalFee = additionalFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    downPaymentRequired = dpRequiredText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    notes = notes.trim(),
                    initialStatus = CateringOrderStatus.DRAFT,
                    initialPaymentMode = paymentMode,
                    initialPaymentAmount = resolvedInitialPaid,
                    initialPaymentMethod = selectedPaymentMethod,
                )
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SwiftSection(header = "Pemesan & WhatsApp", contentPadding = PaddingValues(12.dp)) {
                SwiftSegmentedPicker(
                    options = listOf("Pilih Pelanggan", "Pemesan Baru"),
                    selectedIndex = customerMode,
                    onSelect = { customerMode = it },
                    optionTag = { idx -> "order_customer_mode_$idx" },
                )
                Spacer(Modifier.height(10.dp))
                if (customerMode == 0) {
                    if (customers.isEmpty()) {
                        Text(
                            text = "Belum ada pelanggan di daftar Master. Pilih tab Pemesan Baru di atas untuk mengetik langsung atau tambah di Master.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                        Spacer(Modifier.height(8.dp))
                        SwiftButton(
                            label = "Buka Tab Master",
                            style = SwiftButtonStyle.TINTED,
                            onClick = onGoToCustomers,
                            fullWidth = true,
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            customers.forEach { cust ->
                                SwiftChip(
                                    label = cust.name,
                                    selected = selectedCustomerId == cust.id,
                                    onClick = {
                                        selectedCustomerId = cust.id
                                        if (eventAddress.isBlank()) eventAddress = cust.address
                                        contactPerson = cust.name
                                        contactPhone = cust.phone
                                    },
                                    modifier = Modifier.testTag("order_customer_chip_${cust.id}"),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SwiftTextField(
                                value = contactPerson,
                                onValueChange = { contactPerson = it },
                                label = "Nama PIC / Pemesan",
                                placeholder = "Nama penerima",
                                modifier = Modifier.weight(1f),
                                inputTag = "order_contact_person_input",
                            )
                            SwiftTextField(
                                value = contactPhone,
                                onValueChange = { contactPhone = it },
                                label = "Nomor WhatsApp",
                                placeholder = "0812...",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f),
                                inputTag = "order_contact_phone_input",
                            )
                        }
                    }
                } else {
                    SwiftTextField(
                        value = newCustomerName,
                        onValueChange = { newCustomerName = it },
                        label = "Nama Pemesan *",
                        placeholder = "Misal: Ibu Sari / PT Maju Jaya",
                        inputTag = "order_new_cust_name",
                    )
                    Spacer(Modifier.height(8.dp))
                    SwiftTextField(
                        value = newCustomerPhone,
                        onValueChange = { newCustomerPhone = it },
                        label = "Nomor WhatsApp *",
                        placeholder = "Contoh: 08123456789",
                        errorText = newWaError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        inputTag = "order_new_cust_wa",
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Pemesan baru otomatis disimpan ke Master Pelanggan agar mudah dipilih lagi.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                    )
                }
            }

            SwiftSection(header = "Info Acara", contentPadding = PaddingValues(12.dp)) {
                SwiftTextField(
                    value = eventName,
                    onValueChange = { eventName = it },
                    label = "Nama Acara *",
                    placeholder = "Misal: Syukuran / Rapat Kantor",
                    inputTag = "order_event_name_input",
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwiftTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it },
                        label = "Tanggal (YYYY-MM-DD)",
                        placeholder = "2027-01-10",
                        modifier = Modifier.weight(1.4f),
                    )
                    SwiftTextField(
                        value = eventTime,
                        onValueChange = { eventTime = it },
                        label = "Jam",
                        placeholder = "10:00",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                SwiftTextField(
                    value = eventAddress,
                    onValueChange = { eventAddress = it },
                    label = "Alamat Acara",
                    placeholder = "Alamat lokasi pengantaran...",
                    singleLine = false,
                    minLines = 2,
                )
            }

            SwiftSection(header = "Tambah Paket / Menu", contentPadding = PaddingValues(12.dp)) {
                SwiftTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                    label = "Jumlah Porsi untuk Item yang Dipilih",
                    placeholder = "25",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(8.dp))
                val qty = (qtyInput.toIntOrNull() ?: 10).coerceAtLeast(1)
                if (packages.isNotEmpty()) {
                    Text("Paket Catering", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        packages.forEach { pkg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.accentSoft,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("order_pkg_chip_${pkg.id}")
                                    .clickable {
                                        val finalQty = qty.coerceAtLeast(pkg.minimumOrder)
                                        draftItems.add(
                                            CateringOrderItem(
                                                id = "tmp-${UUID.randomUUID().toString().take(6)}",
                                                cateringOrderId = "",
                                                packageId = pkg.id,
                                                itemNameSnapshot = pkg.packageName,
                                                quantityPortions = finalQty,
                                                unitPrice = pkg.sellingPricePerPortion,
                                            )
                                        )
                                    },
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(pkg.packageName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.accentDark)
                                    Text(
                                        "${Formatters.formatRupiah(pkg.sellingPricePerPortion)}/porsi • Min. ${pkg.minimumOrder}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted,
                                    )
                                    if (pkg.description.contains("Rentang", ignoreCase = true)) {
                                        Text(
                                            pkg.description.substringAfter("Rentang harga:").trim().let { "Rentang: $it" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text("Menu Satuan Warung", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    menus.forEach { menu ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.subtleBg,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("order_menu_chip_${menu.id}")
                                .clickable {
                                    draftItems.add(
                                        CateringOrderItem(
                                            id = "tmp-${UUID.randomUUID().toString().take(6)}",
                                            cateringOrderId = "",
                                            menuId = menu.id,
                                            itemNameSnapshot = menu.name,
                                            quantityPortions = qty,
                                            unitPrice = menu.price,
                                        )
                                    )
                                },
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(menu.name, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                                Text(Formatters.formatRupiah(menu.price), style = MaterialTheme.typography.labelSmall, color = colors.muted)
                            }
                        }
                    }
                }

                if (draftItems.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    SwiftDivider()
                    draftItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.itemNameSnapshot, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.ink)
                                Text("${item.quantityPortions} × ${Formatters.formatRupiah(item.unitPrice)}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                            Text(Formatters.formatRupiah(item.subtotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { draftItems.removeAt(idx) }) {
                                Icon(Lucide.Trash2, contentDescription = "Hapus item", tint = colors.negative)
                            }
                        }
                    }
                }
            }

            SwiftSection(header = "Biaya & Ringkasan", contentPadding = PaddingValues(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwiftTextField(
                        value = discountText,
                        onValueChange = { discountText = it.filter { ch -> ch.isDigit() } },
                        label = "Diskon (Rp)",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    SwiftTextField(
                        value = deliveryFeeText,
                        onValueChange = { deliveryFeeText = it.filter { ch -> ch.isDigit() } },
                        label = "Ongkir (Rp)",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                SwiftTextField(
                    value = additionalFeeText,
                    onValueChange = { additionalFeeText = it.filter { ch -> ch.isDigit() } },
                    label = "Biaya Tambahan (Rp)",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(8.dp))
                SwiftTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Catatan Pesanan",
                    placeholder = "Opsional...",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                SwiftDivider()
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total (${totals.totalPortions} porsi)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(Formatters.formatRupiah(totals.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colors.accentDark)
                }
            }

            SwiftSection(header = "Status & Metode Pembayaran", contentPadding = PaddingValues(12.dp)) {
                SwiftSegmentedPicker(
                    options = CateringInitialPaymentMode.entries.map { it.label },
                    selectedIndex = payModeIndex,
                    onSelect = { payModeIndex = it },
                    optionTag = { idx -> "order_pay_mode_$idx" },
                )
                Spacer(Modifier.height(10.dp))

                if (paymentMode == CateringInitialPaymentMode.UNPAID) {
                    SwiftTextField(
                        value = dpRequiredText,
                        onValueChange = { dpRequiredText = it.filter { ch -> ch.isDigit() } },
                        label = "Target DP (Opsional, Rp)",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pesanan disimpan tanpa transaksi kas masuk. Pembayaran bisa dicatat kapan saja.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                    )
                } else {
                    Text("Metode Pembayaran", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.inkSecondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            val visual = paymentMethodVisual(method)
                            SwiftChip(
                                label = method.label,
                                selected = selectedPaymentMethod == method,
                                leadingIcon = visual.icon,
                                iconTint = visual.tint,
                                onClick = { selectedPaymentMethod = method },
                                modifier = Modifier.testTag("order_pay_method_${method.apiValue}"),
                            )
                        }
                    }

                    if (paymentMode == CateringInitialPaymentMode.DP) {
                        Spacer(Modifier.height(10.dp))
                        SwiftTextField(
                            value = dpAmountText,
                            onValueChange = { dpAmountText = it.filter { ch -> ch.isDigit() } },
                            label = "Nominal DP Masuk (Rp) *",
                            placeholder = "Misal: 500000",
                            errorText = dpValidationError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            inputTag = "order_dp_amount",
                        )
                        if (totals.grandTotal > BigDecimal.ZERO) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(30, 50).forEach { pct ->
                                    val presetVal = totals.grandTotal
                                        .multiply(BigDecimal(pct))
                                        .divide(BigDecimal(100), 0, RoundingMode.HALF_UP)
                                        .toPlainString()
                                    SwiftChip(
                                        label = "DP $pct% (${Formatters.formatRupiah(BigDecimal(presetVal))})",
                                        selected = dpAmountText == presetVal,
                                        onClick = { dpAmountText = presetVal },
                                        modifier = Modifier.testTag("order_dp_preset_$pct"),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        val remainingPreview = (totals.grandTotal - dpAmount).max(BigDecimal.ZERO)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sisa Tagihan", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            Text(
                                text = Formatters.formatRupiah(remainingPreview),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.warningDark,
                            )
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                        BentoCard(
                            tone = BentoTone.POSITIVE,
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Dibayar Penuh (${selectedPaymentMethod.label})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.positiveDark,
                                )
                                Text(
                                    text = Formatters.formatRupiah(totals.grandTotal),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.positiveDark,
                                )
                            }
                            Text(
                                text = "Sisa Tagihan: Rp0 • Otomatis tercatat ke buku kas",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.positiveDark,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditCateringOrderSheet(
    order: CateringOrder,
    packages: List<CateringPackage>,
    menus: List<MenuItem>,
    onDismiss: () -> Unit,
    onSave: (WarungAction.Catering.UpdateOrder) -> Unit,
) {
    val colors = MaterialTheme.warungColors
    var eventName by remember { mutableStateOf(order.eventName) }
    var eventDate by remember { mutableStateOf(order.eventDate) }
    var eventTime by remember { mutableStateOf(order.eventTime) }
    var eventAddress by remember { mutableStateOf(order.eventAddress) }
    var contactPerson by remember { mutableStateOf(order.contactPerson) }
    var contactPhone by remember { mutableStateOf(order.contactPhone) }
    var discountText by remember { mutableStateOf(order.discountAmount.toBigInteger().toString()) }
    var deliveryFeeText by remember { mutableStateOf(order.deliveryFee.toBigInteger().toString()) }
    var additionalFeeText by remember { mutableStateOf(order.additionalFee.toBigInteger().toString()) }
    var notes by remember { mutableStateOf(order.notes) }
    var qtyInput by remember { mutableStateOf("50") }

    val draftItems = remember { mutableStateListOf<CateringOrderItem>().apply { addAll(order.items) } }
    val totals = CateringEngine.calculateOrderTotals(
        items = draftItems,
        discountAmount = discountText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
        deliveryFee = deliveryFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
        additionalFee = additionalFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
    )

    val canSave = eventName.trim().length >= 2 && eventDate.length == 10 && draftItems.isNotEmpty() && totals.grandTotal > BigDecimal.ZERO

    SwiftSheet(
        title = "Edit Order ${order.orderNumber}",
        onDismiss = onDismiss,
        trailingLabel = "Simpan",
        trailingEnabled = canSave,
        trailingTag = "save_edit_catering_order_btn",
        onTrailingClick = {
            onSave(
                WarungAction.Catering.UpdateOrder(
                    orderId = order.id,
                    eventDate = eventDate.trim(),
                    eventTime = eventTime.trim().ifBlank { "11:00" },
                    eventName = eventName.trim(),
                    eventAddress = eventAddress.trim(),
                    contactPerson = contactPerson.trim(),
                    contactPhone = contactPhone.trim(),
                    items = draftItems.toList(),
                    discountAmount = discountText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    deliveryFee = deliveryFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    additionalFee = additionalFeeText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    notes = notes.trim(),
                )
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SwiftSection(header = "Info Acara & Kontak", contentPadding = PaddingValues(12.dp)) {
                SwiftTextField(
                    value = eventName,
                    onValueChange = { eventName = it },
                    label = "Nama Acara *",
                    placeholder = "Misal: Syukuran",
                    inputTag = "edit_order_name",
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwiftTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it },
                        label = "Tanggal (YYYY-MM-DD)",
                        placeholder = "2027-01-10",
                        modifier = Modifier.weight(1.4f),
                    )
                    SwiftTextField(
                        value = eventTime,
                        onValueChange = { eventTime = it },
                        label = "Jam",
                        placeholder = "11:00",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                SwiftTextField(
                    value = eventAddress,
                    onValueChange = { eventAddress = it },
                    label = "Alamat Acara",
                    placeholder = "Lokasi pengantaran...",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwiftTextField(
                        value = contactPerson,
                        onValueChange = { contactPerson = it },
                        label = "PIC / Pemesan",
                        placeholder = "Nama kontak",
                        modifier = Modifier.weight(1f),
                    )
                    SwiftTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = "Nomor WhatsApp",
                        placeholder = "0812...",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SwiftSection(header = "Item Paket & Menu", contentPadding = PaddingValues(12.dp)) {
                SwiftTextField(
                    value = qtyInput,
                    onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                    label = "Jumlah Porsi untuk Item yang Ditambahkan",
                    placeholder = "25",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(8.dp))
                val qty = (qtyInput.toIntOrNull() ?: 10).coerceAtLeast(1)
                if (packages.isNotEmpty()) {
                    Text("Tambah Paket Catering", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        packages.forEach { pkg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.accentSoft,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        val finalQty = qty.coerceAtLeast(pkg.minimumOrder)
                                        draftItems.add(
                                            CateringOrderItem(
                                                id = "tmp-${UUID.randomUUID().toString().take(6)}",
                                                cateringOrderId = order.id,
                                                packageId = pkg.id,
                                                itemNameSnapshot = pkg.packageName,
                                                quantityPortions = finalQty,
                                                unitPrice = pkg.sellingPricePerPortion,
                                            )
                                        )
                                    },
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(pkg.packageName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.accentDark)
                                    Text("${Formatters.formatRupiah(pkg.sellingPricePerPortion)}/porsi", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text("Tambah Menu Satuan", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    menus.forEach { menu ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.subtleBg,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    draftItems.add(
                                        CateringOrderItem(
                                            id = "tmp-${UUID.randomUUID().toString().take(6)}",
                                            cateringOrderId = order.id,
                                            menuId = menu.id,
                                            itemNameSnapshot = menu.name,
                                            quantityPortions = qty,
                                            unitPrice = menu.price,
                                        )
                                    )
                                },
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(menu.name, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                                Text(Formatters.formatRupiah(menu.price), style = MaterialTheme.typography.labelSmall, color = colors.muted)
                            }
                        }
                    }
                }

                if (draftItems.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    SwiftDivider()
                    draftItems.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.itemNameSnapshot, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.ink)
                                Text("${item.quantityPortions} × ${Formatters.formatRupiah(item.unitPrice)}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                            Text(Formatters.formatRupiah(item.subtotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { draftItems.removeAt(idx) }) {
                                Icon(Lucide.Trash2, contentDescription = "Hapus item", tint = colors.negative)
                            }
                        }
                    }
                }
            }

            SwiftSection(header = "Biaya & Catatan", contentPadding = PaddingValues(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwiftTextField(
                        value = discountText,
                        onValueChange = { discountText = it.filter { ch -> ch.isDigit() } },
                        label = "Diskon (Rp)",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    SwiftTextField(
                        value = deliveryFeeText,
                        onValueChange = { deliveryFeeText = it.filter { ch -> ch.isDigit() } },
                        label = "Ongkir (Rp)",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                SwiftTextField(
                    value = additionalFeeText,
                    onValueChange = { additionalFeeText = it.filter { ch -> ch.isDigit() } },
                    label = "Biaya Tambahan (Rp)",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(8.dp))
                SwiftTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Catatan",
                    placeholder = "Opsional...",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(10.dp))
                SwiftDivider()
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Baru (${totals.totalPortions} porsi)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(Formatters.formatRupiah(totals.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colors.accentDark)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
