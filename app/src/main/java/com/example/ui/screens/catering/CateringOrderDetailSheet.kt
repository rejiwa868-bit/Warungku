package com.example.ui.screens.catering

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import com.example.ui.icons.WhatsAppActionButton
import com.example.ui.icons.paymentMethodVisual
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CateringEngine
import com.example.core.CateringPdfGenerator
import com.example.core.Formatters
import com.example.domain.BusinessSettings
import com.example.domain.CateringOrder
import com.example.domain.CateringOrderStatus
import com.example.domain.CateringPaymentStatus
import com.example.domain.ExpenseScope
import com.example.domain.PaymentMethod
import com.example.domain.QuotationStatus
import com.example.ui.state.CatalogSlice
import com.example.ui.state.CateringSlice
import com.example.ui.state.OperationsSlice
import com.example.ui.state.WarungAction
import com.example.ui.swiftui.SwiftAlert
import com.example.ui.swiftui.SwiftButton
import com.example.ui.swiftui.SwiftButtonStyle
import com.example.ui.swiftui.SwiftChip
import com.example.ui.swiftui.SwiftDivider
import com.example.ui.swiftui.SwiftSection
import com.example.ui.swiftui.SwiftSheet
import com.example.ui.swiftui.SwiftTextField
import com.example.ui.theme.warungColors
import java.math.BigDecimal

private val DETAIL_SECTIONS = listOf(
    "Info", "Item", "Penawaran", "Bayar", "Bahan", "Produksi", "Kirim", "Biaya", "Profit", "Riwayat",
)

@Composable
fun CateringOrderDetailSheet(
    order: CateringOrder,
    catering: CateringSlice,
    catalog: CatalogSlice,
    operations: OperationsSlice,
    settings: BusinessSettings?,
    onDispatch: (WarungAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.warungColors
    var sectionIndex by rememberSaveable(order.id) { mutableIntStateOf(0) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var refundTargetPaymentId by remember { mutableStateOf<String?>(null) }
    var refundReason by remember { mutableStateOf("") }
    var showEditOrderSheet by remember { mutableStateOf(false) }

    val orderPayments = remember(catering.payments, order.id) {
        catering.payments.filter { it.cateringOrderId == order.id }
    }
    val paySummary = remember(order, orderPayments) {
        CateringEngine.calculatePaymentSummary(order.grandTotal, orderPayments, order.eventDate, orderStatus = order.orderStatus)
    }
    val orderQuotes = remember(catering.quotations, order.id) {
        catering.quotations.filter { it.cateringOrderId == order.id }
    }
    val orderBatches = remember(catering.productionBatches, order.id) {
        catering.productionBatches.filter { it.cateringOrderId == order.id }
    }
    val orderDeliveries = remember(catering.deliveries, order.id) {
        catering.deliveries.filter { it.cateringOrderId == order.id }
    }
    val orderExpenses = remember(operations.expenses, order.id) {
        operations.expenses.filter { it.cateringOrderId == order.id }
    }
    val materialReqs = remember(order, catering, catalog) {
        CateringEngine.calculateMaterialRequirements(
            order = order,
            packages = catering.packages,
            menuRecipes = catalog.menuRecipes,
            recipes = catering.recipes,
            ingredients = catalog.ingredients,
            allBatches = catering.productionBatches,
            allOrders = catering.orders,
        )
    }
    val profit = remember(order, orderPayments, orderBatches, orderExpenses, catering, catalog) {
        CateringEngine.calculateOrderProfit(
            order = order,
            payments = orderPayments,
            batches = orderBatches,
            expenses = orderExpenses,
            packages = catering.packages,
            menus = catalog.menus,
            menuRecipes = catalog.menuRecipes,
            recipes = catering.recipes,
            ingredients = catalog.ingredients,
        )
    }

    SwiftSheet(
        title = order.orderNumber,
        onDismiss = onDismiss,
        leadingLabel = "Tutup",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Section selector chips (scrollable for 10 sections)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DETAIL_SECTIONS.forEachIndexed { idx, label ->
                    SwiftChip(
                        label = label,
                        selected = sectionIndex == idx,
                        onClick = { sectionIndex = idx },
                        modifier = Modifier.testTag("detail_sec_$idx"),
                    )
                }
            }

            when (sectionIndex) {
                0 -> { // Info
                    val (bg, fg) = orderStatusColors(order.orderStatus)
                    SwiftSection(header = "Ringkasan Pesanan", contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(order.eventName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.ink)
                            CateringBadge(order.orderStatus.label, bg, fg)
                        }
                        Spacer(Modifier.height(6.dp))
                        DetailLine("Pelanggan", order.customerNameSnapshot)
                        DetailLine("Jadwal Acara", "${Formatters.formatDisplayDate(order.eventDate)} • ${order.eventTime}")
                        DetailLine("Lokasi", order.eventAddress.ifBlank { "-" })
                        DetailLine("PIC Kontak", "${order.contactPerson} (${order.contactPhone})")
                        DetailLine("Jumlah Porsi", "${order.totalPortions} porsi")
                        DetailLine("Grand Total", Formatters.formatRupiah(order.grandTotal))
                        if (!order.cancelReason.isNullOrBlank()) {
                            DetailLine("Alasan Batal", order.cancelReason)
                        }
                        if (order.notes.isNotBlank()) {
                            DetailLine("Catatan", order.notes)
                        }
                        Spacer(Modifier.height(10.dp))
                        val notaText = remember(settings, order, paySummary, orderPayments) {
                            buildCateringNotaText(settings, order, paySummary, orderPayments)
                        }
                        val hasWaNumber = normalizeWhatsAppPhone(order.contactPhone) != null
                        WhatsAppActionButton(
                            label = if (hasWaNumber) {
                                "Kirim Nota ke WA (${order.contactPhone})"
                            } else {
                                "Kirim Nota ke WhatsApp"
                            },
                            fullWidth = true,
                            onClick = {
                                openWhatsAppChatOrFallback(context, order.contactPhone, notaText)
                            },
                            modifier = Modifier.testTag("catering_share_wa_btn"),
                        )
                        Spacer(Modifier.height(8.dp))
                        SwiftButton(
                            label = "Bagikan Nota Struk",
                            icon = Lucide.Share2,
                            style = SwiftButtonStyle.SECONDARY,
                            fullWidth = true,
                            onClick = {
                                shareNotaText(context, notaText, "Bagikan Nota ${order.orderNumber}")
                            },
                            modifier = Modifier.testTag("catering_share_generic_btn"),
                        )
                        if (order.orderStatus != CateringOrderStatus.CANCELLED) {
                            Spacer(Modifier.height(8.dp))
                            SwiftButton(
                                label = "Edit Pesanan & Biaya",
                                style = SwiftButtonStyle.SECONDARY,
                                fullWidth = true,
                                onClick = { showEditOrderSheet = true },
                                modifier = Modifier.testTag("catering_edit_order_btn"),
                            )
                        }
                    }

                    val nextStatuses = CateringEngine.allowedNextStatuses(order.orderStatus)
                    if (nextStatuses.isNotEmpty()) {
                        SwiftSection(header = "Ubah Status Pesanan", contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                nextStatuses.forEach { st ->
                                    SwiftButton(
                                        label = st.label,
                                        style = if (st == CateringOrderStatus.CANCELLED) SwiftButtonStyle.DESTRUCTIVE else SwiftButtonStyle.TINTED,
                                        onClick = {
                                            if (st == CateringOrderStatus.CANCELLED) {
                                                showCancelDialog = true
                                            } else {
                                                onDispatch(WarungAction.Catering.TransitionOrderStatus(order.id, st))
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> { // Item
                    SwiftSection(header = "Daftar Paket & Menu", contentPadding = PaddingValues(14.dp)) {
                        order.items.forEachIndexed { idx, item ->
                            if (idx > 0) SwiftDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemNameSnapshot, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text("${item.quantityPortions} porsi × ${Formatters.formatRupiah(item.unitPrice)}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                }
                                Text(Formatters.formatRupiah(item.subtotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        SwiftDivider()
                        Spacer(Modifier.height(6.dp))
                        DetailLine("Subtotal", Formatters.formatRupiah(order.subtotal))
                        if (order.discountAmount > BigDecimal.ZERO) DetailLine("Diskon", "-${Formatters.formatRupiah(order.discountAmount)}")
                        if (order.deliveryFee > BigDecimal.ZERO) DetailLine("Ongkir", Formatters.formatRupiah(order.deliveryFee))
                        if (order.additionalFee > BigDecimal.ZERO) DetailLine("Biaya Tambahan", Formatters.formatRupiah(order.additionalFee))
                        DetailLine("Grand Total", Formatters.formatRupiah(order.grandTotal))
                    }
                }

                2 -> { // Penawaran
                    var validUntil by remember { mutableStateOf(order.eventDate) }
                    var terms by remember { mutableStateOf("DP minimal 30% saat konfirmasi. Pelunasan H-1 sebelum acara.") }
                    SwiftSection(header = "Buat / Revisi Penawaran", contentPadding = PaddingValues(12.dp)) {
                        SwiftTextField(value = validUntil, onValueChange = { validUntil = it }, label = "Berlaku s/d (YYYY-MM-DD)", placeholder = "2027-01-10")
                        Spacer(Modifier.height(8.dp))
                        SwiftTextField(value = terms, onValueChange = { terms = it }, label = "Syarat & Ketentuan", singleLine = false, minLines = 2)
                        Spacer(Modifier.height(10.dp))
                        SwiftButton(
                            label = if (orderQuotes.isEmpty()) "Buat Penawaran" else "Buat Revisi Baru",
                            fullWidth = true,
                            onClick = { onDispatch(WarungAction.Catering.CreateOrReviseQuotation(order.id, validUntil, terms)) },
                        )
                    }
                    orderQuotes.forEach { q ->
                        SwiftSection(header = "${q.quotationNumber} • Revisi ${q.revisionNumber}", contentPadding = PaddingValues(12.dp)) {
                            DetailLine("Status", q.quotationStatus.label)
                            DetailLine("Tanggal", Formatters.formatDisplayDate(q.quotationDate))
                            DetailLine("Total", Formatters.formatRupiah(q.total))
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SwiftButton(
                                    label = "Cetak PDF",
                                    icon = Lucide.FileText,
                                    style = SwiftButtonStyle.TINTED,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runCatching {
                                            val file = CateringPdfGenerator.generateQuotationPdf(context, settings, order, q)
                                            CateringPdfGenerator.sharePdf(context, file, "Penawaran ${q.quotationNumber}")
                                        }.onFailure {
                                            onDispatch(WarungAction.System.NotifyUser("Gagal membuat PDF: ${it.message}", isError = true))
                                        }
                                    },
                                )
                                if (q.quotationStatus == QuotationStatus.SENT || q.quotationStatus == QuotationStatus.REVISED) {
                                    SwiftButton(
                                        label = "Setujui",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onDispatch(WarungAction.Catering.AcceptQuotation(q.id)) },
                                    )
                                }
                            }
                        }
                    }
                }

                3 -> { // Bayar
                    var amountText by remember { mutableStateOf(if (paySummary.remaining > BigDecimal.ZERO) paySummary.remaining.toBigInteger().toString() else "") }
                    var selectedMethod by remember { mutableStateOf(PaymentMethod.TRANSFER) }
                    var refText by remember { mutableStateOf("") }
                    val (rBg, rFg) = receivableColors(paySummary.status)

                    SwiftSection(header = "Ringkasan Tagihan", contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Sisa Tagihan", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                            CateringBadge(paySummary.status.label, rBg, rFg)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(Formatters.formatRupiah(paySummary.remaining), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = colors.ink)
                        Spacer(Modifier.height(6.dp))
                        DetailLine("Total Tagihan", Formatters.formatRupiah(paySummary.grandTotal))
                        DetailLine("Sudah Dibayar (Bersih)", Formatters.formatRupiah(paySummary.netPaid))
                        if (paySummary.refundedTotal > BigDecimal.ZERO) {
                            DetailLine("Refund", Formatters.formatRupiah(paySummary.refundedTotal))
                        }
                        Spacer(Modifier.height(10.dp))
                        val paymentNotaText = remember(settings, order, paySummary, orderPayments) {
                            buildCateringNotaText(settings, order, paySummary, orderPayments)
                        }
                        WhatsAppActionButton(
                            label = "Kirim Nota Pembayaran ke WA",
                            fullWidth = true,
                            onClick = {
                                openWhatsAppChatOrFallback(context, order.contactPhone, paymentNotaText)
                            },
                            modifier = Modifier.testTag("catering_payment_wa_btn"),
                        )
                    }

                    if (order.orderStatus != CateringOrderStatus.CANCELLED && paySummary.remaining > BigDecimal.ZERO) {
                        SwiftSection(header = "Catat Pembayaran & Pelunasan", contentPadding = PaddingValues(12.dp)) {
                            SwiftTextField(
                                value = amountText,
                                onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                                label = "Nominal Bayar / Pelunasan (Rp)",
                                placeholder = "0",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                inputTag = "catering_pay_amount",
                            )
                            Spacer(Modifier.height(6.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                SwiftChip(
                                    label = "Sisa: ${Formatters.formatRupiah(paySummary.remaining)}",
                                    selected = (amountText.toBigDecimalOrNull() ?: BigDecimal.ZERO).compareTo(paySummary.remaining) == 0,
                                    onClick = { amountText = paySummary.remaining.toBigInteger().toString() },
                                )
                                listOf("50000", "100000", "200000", "500000").forEach { preset ->
                                    SwiftChip(
                                        label = Formatters.formatRupiah(preset.toBigDecimal()),
                                        selected = amountText == preset,
                                        onClick = { amountText = preset },
                                    )
                                }
                            }
                            val enteredAmt = amountText.toBigDecimalOrNull() ?: BigDecimal.ZERO
                            val cashChange = if (selectedMethod == PaymentMethod.CASH && enteredAmt > paySummary.remaining) {
                                enteredAmt - paySummary.remaining
                            } else {
                                BigDecimal.ZERO
                            }
                            if (cashChange > BigDecimal.ZERO) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Kembalian Cash: ${Formatters.formatRupiah(cashChange)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.positiveDark,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                PaymentMethod.entries.forEach { method ->
                                    val visual = paymentMethodVisual(method)
                                    SwiftChip(
                                        label = method.label,
                                        selected = selectedMethod == method,
                                        leadingIcon = visual.icon,
                                        iconTint = visual.tint,
                                        onClick = { selectedMethod = method },
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            SwiftTextField(value = refText, onValueChange = { refText = it }, label = "No. Referensi (opsional)", placeholder = "Opsional...")
                            Spacer(Modifier.height(10.dp))
                            SwiftButton(
                                label = "Simpan Pembayaran & Buat Nota",
                                fullWidth = true,
                                enabled = enteredAmt > BigDecimal.ZERO,
                                modifier = Modifier.testTag("catering_pay_submit"),
                                onClick = {
                                    onDispatch(
                                        WarungAction.Catering.RecordPayment(
                                            orderId = order.id,
                                            amount = enteredAmt,
                                            paymentMethod = selectedMethod,
                                            referenceNumber = refText,
                                        )
                                    )
                                    amountText = ""
                                    refText = ""
                                },
                            )
                        }
                    }

                    if (orderPayments.isNotEmpty()) {
                        SwiftSection(header = "Riwayat Pembayaran", contentPadding = PaddingValues(12.dp)) {
                            orderPayments.forEachIndexed { idx, p ->
                                if (idx > 0) SwiftDivider()
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${p.paymentNumber} • ${p.paymentMethod.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(Formatters.formatRupiah(p.amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = colors.accentDark)
                                    }
                                    Text("${Formatters.formatDisplayDate(p.paymentDate)} • ${p.paymentStatus.label}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                    if (!p.reversalReason.isNullOrBlank()) {
                                        Text("Alasan: ${p.reversalReason}", style = MaterialTheme.typography.bodySmall, color = colors.negative)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SwiftButton(
                                            label = "Kwitansi PDF",
                                            icon = Lucide.FileText,
                                            style = SwiftButtonStyle.TINTED,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                runCatching {
                                                    val f = CateringPdfGenerator.generatePaymentReceiptPdf(
                                                        context, settings, order, p,
                                                        Formatters.formatRupiah(paySummary.netPaid),
                                                        Formatters.formatRupiah(paySummary.remaining),
                                                    )
                                                    CateringPdfGenerator.sharePdf(context, f, "Kwitansi ${p.paymentNumber}")
                                                }.onFailure {
                                                    onDispatch(WarungAction.System.NotifyUser("Gagal cetak kwitansi: ${it.message}", isError = true))
                                                }
                                            },
                                        )
                                        if (p.paymentStatus == CateringPaymentStatus.PAID) {
                                            SwiftButton(
                                                label = "Refund",
                                                style = SwiftButtonStyle.SECONDARY,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    refundTargetPaymentId = p.id
                                                    refundReason = ""
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> { // Bahan (3-layer stock requirement table)
                    SwiftSection(header = "Kebutuhan Bahan (BOM + Waste)", contentPadding = PaddingValues(12.dp)) {
                        if (materialReqs.isEmpty()) {
                            Text("Belum ada resep terhubung ke item order ini. Atur resep di tab Master.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                        } else {
                            materialReqs.forEachIndexed { idx, row ->
                                if (idx > 0) SwiftDivider()
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(row.ingredientName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        CateringBadge(
                                            label = if (row.shortage > BigDecimal.ZERO) "Kurang ${Formatters.formatStock(row.shortage, row.baseUnit)}" else "Aman",
                                            background = if (row.shortage > BigDecimal.ZERO) colors.negativeBg else colors.positiveBg,
                                            foreground = if (row.shortage > BigDecimal.ZERO) colors.negative else colors.positiveDark,
                                        )
                                    }
                                    Text(
                                        "Butuh: ${Formatters.formatStock(row.totalRequired, row.baseUnit)} (waste ${row.wastePercent.stripTrailingZeros().toPlainString()}%) • Estimasi ${Formatters.formatRupiah(row.estimatedCost)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted,
                                    )
                                    Text(
                                        "Fisik: ${Formatters.formatStock(row.physicalStock, row.baseUnit)} • Teralokasi Lain: ${Formatters.formatStock(row.allocatedOtherOrders, row.baseUnit)} • Tersedia: ${Formatters.formatStock(row.availableStock, row.baseUnit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                5 -> { // Produksi
                    SwiftSection(header = "Batch Produksi", contentPadding = PaddingValues(12.dp)) {
                        SwiftButton(
                            label = if (orderBatches.isEmpty()) "Buat Batch Produksi & Hitung Bahan" else "Sinkron Ulang Kebutuhan Bahan",
                            fullWidth = true,
                            onClick = { onDispatch(WarungAction.Catering.SyncProductionBatch(order.id, order.eventDate)) },
                        )
                        if (orderBatches.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            orderBatches.forEach { batch ->
                                val (pBg, pFg) = productionStatusColors(batch.productionStatus)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(batch.batchNumber, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                    CateringBadge(batch.productionStatus.label, pBg, pFg)
                                }
                                Text("Target: ${batch.plannedPortions} porsi • Aktual: ${batch.actualPortions} porsi • ${batch.materials.size} bahan", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                Spacer(Modifier.height(6.dp))
                                SwiftButton(
                                    label = "Alokasikan Stok Bahan",
                                    style = SwiftButtonStyle.TINTED,
                                    fullWidth = true,
                                    onClick = { onDispatch(WarungAction.Catering.AllocateBatchMaterials(batch.id)) },
                                )
                            }
                        }
                    }
                }

                6 -> { // Kirim
                    SwiftSection(header = "Pengiriman Acara", contentPadding = PaddingValues(12.dp)) {
                        SwiftButton(
                            label = if (orderDeliveries.isEmpty()) "Buat Jadwal Pengiriman" else "Tambah Pengiriman Susulan",
                            fullWidth = true,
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
                        orderDeliveries.forEach { d ->
                            Spacer(Modifier.height(10.dp))
                            SwiftDivider()
                            Spacer(Modifier.height(8.dp))
                            val (dBg, dFg) = deliveryStatusColors(d.deliveryStatus)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(d.deliveryNumber, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                CateringBadge(d.deliveryStatus.label, dBg, dFg)
                            }
                            Text("${Formatters.formatDisplayDate(d.deliveryDate)} ${d.deliveryTime} • ${d.recipientName}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        }
                    }
                }

                7 -> { // Biaya langsung
                    SwiftSection(header = "Biaya Langsung Order", contentPadding = PaddingValues(12.dp)) {
                        if (orderExpenses.isEmpty()) {
                            Text("Belum ada biaya langsung terhubung ke order ini. Pilih order ini saat mencatat biaya di tab Uang.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                        } else {
                            orderExpenses.forEachIndexed { idx, e ->
                                if (idx > 0) SwiftDivider()
                                DetailLine(
                                    e.note.ifBlank { e.expenseScope.label },
                                    Formatters.formatRupiah(e.amount),
                                )
                            }
                        }
                    }
                }

                8 -> { // Profit
                    SwiftSection(header = "Profitabilitas Order", contentPadding = PaddingValues(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Margin Kontribusi", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                            CateringBadge(
                                label = profit.costBasisLabel,
                                background = when (profit.costBasisLabel) {
                                    "Aktual" -> colors.positiveBg
                                    "Estimasi" -> colors.warningBg
                                    else -> colors.subtleBg
                                },
                                foreground = when (profit.costBasisLabel) {
                                    "Aktual" -> colors.positiveDark
                                    "Estimasi" -> colors.warningDark
                                    else -> colors.muted
                                },
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${Formatters.formatRupiah(profit.contributionMargin)} (${profit.marginPercent.toPlainString()}%)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (profit.contributionMargin >= BigDecimal.ZERO) colors.positiveDark else colors.negative,
                        )
                        Spacer(Modifier.height(8.dp))
                        SwiftDivider()
                        Spacer(Modifier.height(6.dp))
                        DetailLine("Nilai Order", Formatters.formatRupiah(profit.orderValue))
                        DetailLine("HPP Bahan Aktual", Formatters.formatRupiah(profit.actualMaterialCost))
                        DetailLine("HPP Bahan Estimasi", Formatters.formatRupiah(profit.estimatedMaterialCost))
                        DetailLine("Biaya Langsung", Formatters.formatRupiah(profit.directExpenses))
                        DetailLine("Total Biaya", Formatters.formatRupiah(profit.totalCost))
                    }
                }

                9 -> { // Riwayat
                    val logs = operations.auditLogs.filter { it.newValueSummary.contains(order.orderNumber) }
                    SwiftSection(header = "Jejak Audit Order", contentPadding = PaddingValues(12.dp)) {
                        if (logs.isEmpty()) {
                            Text("Belum ada jejak audit tambahan untuk order ini.", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                        } else {
                            logs.forEachIndexed { idx, log ->
                                if (idx > 0) SwiftDivider()
                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Text(log.action, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.accent)
                                    Text(log.newValueSummary, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                                    Text(Formatters.formatDisplayTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showCancelDialog) {
        SwiftAlert(
            title = "Batalkan Order ${order.orderNumber}?",
            message = "Alokasi bahan yang belum dipakai akan dilepas otomatis. Bahan yang sudah terpakai tetap tercatat untuk audit.",
            confirmLabel = "Ya, Batalkan",
            cancelLabel = "Kembali",
            isDestructive = true,
            confirmEnabled = cancelReason.trim().length >= 3,
            onDismiss = { showCancelDialog = false },
            onConfirm = {
                onDispatch(WarungAction.Catering.TransitionOrderStatus(order.id, CateringOrderStatus.CANCELLED, cancelReason))
                showCancelDialog = false
                cancelReason = ""
            },
            bodyContent = {
                SwiftTextField(
                    value = cancelReason,
                    onValueChange = { cancelReason = it },
                    label = "Alasan Pembatalan *",
                    placeholder = "Tulis alasan pembatalan...",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.padding(top = 6.dp),
                )
            },
        )
    }

    if (refundTargetPaymentId != null) {
        SwiftAlert(
            title = "Refund Pembayaran?",
            message = "Riwayat asli tetap tersimpan dan jurnal balik otomatis dicatat ke buku kas.",
            confirmLabel = "Proses Refund",
            cancelLabel = "Batal",
            isDestructive = true,
            confirmEnabled = refundReason.trim().length >= 3,
            onDismiss = { refundTargetPaymentId = null },
            onConfirm = {
                onDispatch(WarungAction.Catering.ReverseOrRefundPayment(refundTargetPaymentId!!, asRefund = true, reason = refundReason))
                refundTargetPaymentId = null
                refundReason = ""
            },
            bodyContent = {
                SwiftTextField(
                    value = refundReason,
                    onValueChange = { refundReason = it },
                    label = "Alasan Refund *",
                    placeholder = "Tulis alasan refund...",
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.padding(top = 6.dp),
                )
            },
        )
    }

    if (showEditOrderSheet) {
        EditCateringOrderSheet(
            order = order,
            packages = catering.packages,
            menus = catalog.menus,
            onDismiss = { showEditOrderSheet = false },
            onSave = { action ->
                onDispatch(action)
                showEditOrderSheet = false
            },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val colors = MaterialTheme.warungColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.muted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = colors.ink)
    }
}
