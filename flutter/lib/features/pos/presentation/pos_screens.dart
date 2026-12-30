import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';

import '../../../app/application/warung_controller.dart';
import '../../../core/design_system/warung_tokens.dart';
import '../../../core/design_system/widgets.dart';
import '../../../core/financial_engine.dart';
import '../../../core/values.dart';

class PosScreen extends ConsumerStatefulWidget {
  const PosScreen({required this.state, super.key});
  final WarungState state;

  @override
  ConsumerState<PosScreen> createState() => _PosScreenState();
}

class _PosScreenState extends ConsumerState<PosScreen> {
  final _search = TextEditingController();
  String? _categoryId;
  bool _history = false;

  @override
  void dispose() {
    _search.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = widget.state;
    final activeMenus = state.rows('menus').where((row) => row['is_active'] != false).toList();
    final categories = state.rows('menu_categories').where((row) => row['is_active'] != false).toList();
    final categoryNames = {
      for (final cat in categories) '${cat['id']}': '${cat['name']}',
    };
    final filtered = activeMenus.where((menu) {
      final matchesText = '${menu['name']}'.toLowerCase().contains(_search.text.toLowerCase());
      final matchesCategory = _categoryId == null || '${menu['category_id']}' == _categoryId;
      return matchesText && matchesCategory;
    }).toList();

    return Column(
      children: [
        Container(
          width: double.infinity,
          decoration: const BoxDecoration(
            color: WarungTokens.surface,
            border: Border(bottom: BorderSide(color: WarungTokens.border)),
          ),
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
          child: ResponsiveContent(
            child: Row(
              children: [
                SegmentedButton<bool>(
                  segments: [
                    const ButtonSegment(
                      value: false,
                      label: Text('Kasir'),
                      icon: Icon(Icons.point_of_sale_outlined, size: 18),
                    ),
                    ButtonSegment(
                      value: true,
                      label: Text('Riwayat (${state.rows('sales').length})'),
                      icon: const Icon(Icons.receipt_long_outlined, size: 18),
                    ),
                  ],
                  selected: {_history},
                  onSelectionChanged: (value) => setState(() => _history = value.first),
                ),
              ],
            ),
          ),
        ),
        Expanded(
          child: _history
              ? _SalesHistoryView(state: state)
              : LayoutBuilder(
                  builder: (context, constraints) {
                    final isSplit = constraints.maxWidth >= WarungTokens.posSplitBreakpoint;
                    if (isSplit) {
                      return Row(
                        children: [
                          Expanded(
                            flex: 64,
                            child: _MenuCatalogPane(
                              state: state,
                              searchController: _search,
                              categories: categories,
                              categoryNames: categoryNames,
                              selectedCategoryId: _categoryId,
                              activeMenuCount: activeMenus.length,
                              filteredMenus: filtered,
                              onSearchChanged: () => setState(() {}),
                              onCategorySelected: (id) => setState(() => _categoryId = id),
                              bottomPadding: 20,
                            ),
                          ),
                          const VerticalDivider(width: 1),
                          SizedBox(
                            width: 390,
                            child: ColoredBox(
                              color: WarungTokens.surface,
                              child: _CheckoutPane(
                                state: state,
                                activeMenus: activeMenus,
                                onSaleCompleted: _showReceipt,
                              ),
                            ),
                          ),
                        ],
                      );
                    }

                    final totalItems = state.cart.values.fold<int>(0, (sum, qty) => sum + qty);
                    final total = ref.read(warungControllerProvider.notifier).cartTotals.net;
                    return Stack(
                      children: [
                        _MenuCatalogPane(
                          state: state,
                          searchController: _search,
                          categories: categories,
                          categoryNames: categoryNames,
                          selectedCategoryId: _categoryId,
                          activeMenuCount: activeMenus.length,
                          filteredMenus: filtered,
                          onSearchChanged: () => setState(() {}),
                          onCategorySelected: (id) => setState(() => _categoryId = id),
                          bottomPadding: totalItems > 0 ? 92 : 20,
                        ),
                        if (totalItems > 0)
                          Positioned(
                            left: 16,
                            right: 16,
                            bottom: 12,
                            child: FilledButton(
                              onPressed: () => _openCheckoutSheet(activeMenus),
                              style: FilledButton.styleFrom(
                                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
                              ),
                              child: Row(
                                children: [
                                  Container(
                                    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
                                    decoration: BoxDecoration(
                                      color: WarungTokens.accent,
                                      borderRadius: BorderRadius.circular(6),
                                    ),
                                    child: Text(
                                      '$totalItems',
                                      style: WarungTokens.moneySmallStyle(color: Colors.white, weight: FontWeight.w700),
                                    ),
                                  ),
                                  const SizedBox(width: 12),
                                  const Expanded(
                                    child: Text('Lihat Pesanan', style: TextStyle(fontWeight: FontWeight.w600)),
                                  ),
                                  Text(
                                    formatRupiah(total),
                                    style: WarungTokens.moneyMediumStyle(color: Colors.white),
                                  ),
                                ],
                              ),
                            ),
                          ),
                      ],
                    );
                  },
                ),
        ),
      ],
    );
  }

  Future<void> _openCheckoutSheet(List<Map<String, dynamic>> activeMenus) async {
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: WarungTokens.surface,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(16)),
      ),
      builder: (sheetContext) => FractionallySizedBox(
        heightFactor: 0.88,
        child: Consumer(
          builder: (context, ref, _) => _CheckoutPane(
            state: ref.watch(warungControllerProvider),
            activeMenus: activeMenus,
            onSaleCompleted: (receipt) async {
              if (sheetContext.mounted) Navigator.pop(sheetContext);
              await _showReceipt(receipt);
            },
          ),
        ),
      ),
    );
  }

  Future<void> _showReceipt(Map<String, dynamic> receipt) async {
    final total = Money.from(receipt['total']);
    final items = (receipt['sale_items'] as List? ?? const []).map((item) {
      return '${item['qty']}× ${item['menu_name_snapshot'] ?? item['name']}  ${formatRupiah(Money.from(item['line_total']))}';
    }).join('\n');
    final payments = (receipt['payments'] as List? ?? const []).map((item) {
      return '${paymentMethodLabel('${item['payment_method']}')}: ${formatRupiah(Money.from(item['amount']))}';
    }).join('\n');
    final text = [
      '=== WarungKu ===',
      'No: ${receipt['invoice_number']}',
      'Tanggal: ${displayDate('${receipt['business_date']}')}',
      '------------------------',
      items,
      '------------------------',
      'TOTAL: ${formatRupiah(total)}',
      if (payments.isNotEmpty) payments,
      'Terima kasih!',
    ].join('\n');

    await showDialog<void>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        icon: const Icon(Icons.check_circle_outline, color: WarungTokens.positive, size: 32),
        title: const Text('Transaksi Berhasil'),
        content: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 360),
          child: SelectableText(
            text,
            style: const TextStyle(fontFamily: WarungTokens.monoFontFamily, fontSize: 13, height: 1.5),
          ),
        ),
        actions: [
          TextButton.icon(
            onPressed: () async {
              await Clipboard.setData(ClipboardData(text: text));
              if (dialogContext.mounted) {
                ScaffoldMessenger.of(dialogContext).showSnackBar(
                  const SnackBar(content: Text('Struk disalin ke clipboard.')),
                );
              }
            },
            icon: const Icon(Icons.copy_outlined, size: 18),
            label: const Text('Salin'),
          ),
          OutlinedButton.icon(
            onPressed: () => Share.share(text, subject: 'Struk ${receipt['invoice_number']}'),
            icon: const Icon(Icons.share_outlined, size: 18),
            label: const Text('Bagikan'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialogContext),
            child: const Text('Transaksi Baru'),
          ),
        ],
      ),
    );
    if (mounted) {
      ref.read(warungControllerProvider.notifier).dismissReceipt();
    }
  }
}

class _MenuCatalogPane extends ConsumerWidget {
  const _MenuCatalogPane({
    required this.state,
    required this.searchController,
    required this.categories,
    required this.categoryNames,
    required this.selectedCategoryId,
    required this.activeMenuCount,
    required this.filteredMenus,
    required this.onSearchChanged,
    required this.onCategorySelected,
    required this.bottomPadding,
  });

  final WarungState state;
  final TextEditingController searchController;
  final List<Map<String, dynamic>> categories;
  final Map<String, String> categoryNames;
  final String? selectedCategoryId;
  final int activeMenuCount;
  final List<Map<String, dynamic>> filteredMenus;
  final VoidCallback onSearchChanged;
  final ValueChanged<String?> onCategorySelected;
  final double bottomPadding;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final controller = ref.read(warungControllerProvider.notifier);
    return Column(
      children: [
        Container(
          color: WarungTokens.surface,
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
          child: Column(
            children: [
              TextField(
                controller: searchController,
                onChanged: (_) => onSearchChanged(),
                decoration: const InputDecoration(
                  prefixIcon: Icon(Icons.search, size: 20, color: WarungTokens.muted),
                  hintText: 'Cari nama menu...',
                ),
              ),
              SizedBox(
                height: 52,
                child: ListView(
                  scrollDirection: Axis.horizontal,
                  padding: const EdgeInsets.symmetric(vertical: 8),
                  children: [
                    Padding(
                      padding: const EdgeInsets.only(right: 8),
                      child: ChoiceChip(
                        label: Text('Semua ($activeMenuCount)'),
                        selected: selectedCategoryId == null,
                        onSelected: (_) => onCategorySelected(null),
                      ),
                    ),
                    for (final category in categories)
                      Padding(
                        padding: const EdgeInsets.only(right: 8),
                        child: ChoiceChip(
                          label: Text('${category['name']}'),
                          selected: selectedCategoryId == '${category['id']}',
                          onSelected: (_) => onCategorySelected('${category['id']}'),
                        ),
                      ),
                  ],
                ),
              ),
            ],
          ),
        ),
        const Divider(height: 1),
        Expanded(
          child: filteredMenus.isEmpty
              ? const EmptyNotice('Menu tidak ditemukan. Coba kata kunci atau kategori lain.', icon: Icons.restaurant_menu)
              : GridView.builder(
                  padding: EdgeInsets.fromLTRB(16, 14, 16, bottomPadding),
                  gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
                    maxCrossAxisExtent: 230,
                    crossAxisSpacing: 12,
                    mainAxisSpacing: 12,
                    childAspectRatio: 0.86,
                  ),
                  itemCount: filteredMenus.length,
                  itemBuilder: (context, index) {
                    final menu = filteredMenus[index];
                    final menuId = '${menu['id']}';
                    final qty = state.cart[menuId] ?? 0;
                    final selected = qty > 0;
                    final photo = menuPhotoAsset(
                      categoryId: '${menu['category_id'] ?? ''}',
                      categoryName: categoryNames['${menu['category_id']}'],
                      menuName: '${menu['name'] ?? ''}',
                    );
                    return Material(
                      color: WarungTokens.surface,
                      borderRadius: BorderRadius.circular(WarungTokens.radiusMedium),
                      clipBehavior: Clip.antiAlias,
                      child: InkWell(
                        onTap: () => controller.addToCart(menuId),
                        child: Container(
                          decoration: BoxDecoration(
                            borderRadius: BorderRadius.circular(WarungTokens.radiusMedium),
                            border: Border.all(
                              color: selected ? WarungTokens.ink : WarungTokens.border,
                              width: selected ? 1.5 : 1,
                            ),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Stack(
                                children: [
                                  AspectRatio(
                                    aspectRatio: 4 / 3,
                                    child: Image.asset(photo, fit: BoxFit.cover),
                                  ),
                                  if (selected)
                                    Positioned(
                                      top: 8,
                                      right: 8,
                                      child: Container(
                                        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                                        decoration: BoxDecoration(
                                          color: WarungTokens.accent,
                                          borderRadius: BorderRadius.circular(6),
                                        ),
                                        child: Text(
                                          '${qty}x',
                                          style: WarungTokens.moneySmallStyle(color: Colors.white, weight: FontWeight.w700),
                                        ),
                                      ),
                                    ),
                                ],
                              ),
                              Expanded(
                                child: Padding(
                                  padding: const EdgeInsets.fromLTRB(10, 8, 6, 4),
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                    children: [
                                      Text(
                                        '${menu['name']}',
                                        maxLines: 2,
                                        overflow: TextOverflow.ellipsis,
                                        style: const TextStyle(
                                          fontWeight: FontWeight.w600,
                                          fontSize: 13,
                                          height: 1.25,
                                          color: WarungTokens.ink,
                                        ),
                                      ),
                                      Row(
                                        children: [
                                          Expanded(
                                            child: Text(
                                              moneyFromRow(menu, 'price'),
                                              style: WarungTokens.moneySmallStyle(
                                                color: selected ? WarungTokens.accent : WarungTokens.inkSecondary,
                                                weight: FontWeight.w600,
                                              ),
                                              maxLines: 1,
                                              overflow: TextOverflow.ellipsis,
                                            ),
                                          ),
                                          if (selected)
                                            IconButton(
                                              tooltip: 'Kurangi ${menu['name']}',
                                              onPressed: () => controller.updateCartQuantity(menuId, -1),
                                              icon: const Icon(Icons.remove_circle_outline, size: 20, color: WarungTokens.ink),
                                            ),
                                          IconButton(
                                            tooltip: 'Tambah ${menu['name']}',
                                            onPressed: () => controller.addToCart(menuId),
                                            icon: const Icon(Icons.add_circle, size: 22, color: WarungTokens.ink),
                                          ),
                                        ],
                                      ),
                                    ],
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    );
                  },
                ),
        ),
      ],
    );
  }
}

class _CheckoutPane extends ConsumerStatefulWidget {
  const _CheckoutPane({
    required this.state,
    required this.activeMenus,
    required this.onSaleCompleted,
  });

  final WarungState state;
  final List<Map<String, dynamic>> activeMenus;
  final Future<void> Function(Map<String, dynamic> receipt) onSaleCompleted;

  @override
  ConsumerState<_CheckoutPane> createState() => _CheckoutPaneState();
}

class _CheckoutPaneState extends ConsumerState<_CheckoutPane> {
  final _discount = TextEditingController();
  final _note = TextEditingController();
  final _cashTendered = TextEditingController();
  final _splitCash = TextEditingController();
  final _splitQris = TextEditingController();
  final _splitTransfer = TextEditingController();
  bool _splitMode = false;
  String _singleMethod = 'cash';

  @override
  void dispose() {
    _discount.dispose();
    _note.dispose();
    _cashTendered.dispose();
    _splitCash.dispose();
    _splitQris.dispose();
    _splitTransfer.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final state = widget.state;
    final controller = ref.read(warungControllerProvider.notifier);
    final menuMap = {for (final menu in widget.activeMenus) '${menu['id']}': menu};
    final totals = controller.cartTotals;
    final lines = state.cart.entries
        .where((entry) => menuMap.containsKey(entry.key))
        .map((entry) => MapEntry(menuMap[entry.key]!, entry.value))
        .toList();

    final amounts = _splitMode
        ? [
            PaymentAmount('cash', Money.from(_splitCash.text.isEmpty ? '0' : _splitCash.text)),
            PaymentAmount('qris', Money.from(_splitQris.text.isEmpty ? '0' : _splitQris.text)),
            PaymentAmount('transfer', Money.from(_splitTransfer.text.isEmpty ? '0' : _splitTransfer.text)),
          ].where((p) => p.amount > Money.zero).toList()
        : totals.net > Money.zero
            ? [PaymentAmount(_singleMethod, totals.net)]
            : <PaymentAmount>[];

    final validation = state.orderDiscount > totals.gross
        ? const Validation.invalid('Diskon tidak boleh melebihi subtotal pesanan.')
        : FinancialEngine.validateSplitPayments(totals.net, amounts);

    final tendered = Money.from(_cashTendered.text.isEmpty ? '0' : _cashTendered.text);
    final change = (tendered - totals.net).max(Money.zero);

    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text('Pesanan Saat Ini', style: Theme.of(context).textTheme.headlineSmall),
            if (lines.isNotEmpty)
              TextButton.icon(
                onPressed: () {
                  controller.clearCart();
                  _discount.clear();
                  _note.clear();
                  _cashTendered.clear();
                  _splitCash.clear();
                  _splitQris.clear();
                  _splitTransfer.clear();
                },
                icon: const Icon(Icons.delete_outline, size: 18, color: WarungTokens.negative),
                label: const Text('Kosongkan', style: TextStyle(color: WarungTokens.negative)),
              ),
          ],
        ),
        const SizedBox(height: 8),
        if (lines.isEmpty)
          const EmptyNotice('Pilih menu di katalog untuk mulai membuat pesanan.', icon: Icons.shopping_bag_outlined)
        else ...[
          const Divider(),
          for (final line in lines) ...[
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 6),
              child: Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          '${line.key['name']}',
                          style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                        Text(
                          '${moneyFromRow(line.key, 'price')} × ${line.value}',
                          style: WarungTokens.moneySmallStyle(color: WarungTokens.muted),
                        ),
                      ],
                    ),
                  ),
                  IconButton(
                    tooltip: 'Kurangi',
                    onPressed: () => controller.updateCartQuantity('${line.key['id']}', -1),
                    icon: const Icon(Icons.remove_circle_outline, size: 20),
                  ),
                  Text('${line.value}', style: WarungTokens.moneySmallStyle(weight: FontWeight.w700)),
                  IconButton(
                    tooltip: 'Tambah',
                    onPressed: () => controller.updateCartQuantity('${line.key['id']}', 1),
                    icon: const Icon(Icons.add_circle_outline, size: 20),
                  ),
                ],
              ),
            ),
            const Divider(),
          ],
          const SizedBox(height: 12),
          Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _discount,
                  keyboardType: TextInputType.number,
                  inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                  onChanged: (raw) => controller.setOrderDiscount(raw.isEmpty ? Money.zero : Money.rupiah(int.tryParse(raw) ?? 0)),
                  decoration: const InputDecoration(labelText: 'Diskon (Rp)'),
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: TextField(
                  controller: _note,
                  onChanged: controller.setOrderNote,
                  decoration: const InputDecoration(labelText: 'Catatan'),
                ),
              ),
            ],
          ),
          const SizedBox(height: 14),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Text('Subtotal', style: TextStyle(color: WarungTokens.inkSecondary)),
              Text(formatRupiah(totals.gross), style: WarungTokens.moneySmallStyle()),
            ],
          ),
          if (totals.totalDiscount > Money.zero) ...[
            const SizedBox(height: 4),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text('Diskon', style: TextStyle(color: WarungTokens.negative)),
                Text('-${formatRupiah(totals.totalDiscount)}', style: WarungTokens.moneySmallStyle(color: WarungTokens.negative)),
              ],
            ),
          ],
          const SizedBox(height: 8),
          const Divider(),
          const SizedBox(height: 8),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Text('Total Tagihan', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
              Text(formatRupiah(totals.net), style: WarungTokens.moneyLargeStyle()),
            ],
          ),
          const SizedBox(height: 14),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Text('Bayar Campuran', style: TextStyle(fontWeight: FontWeight.w600, fontSize: 13)),
              Switch(
                value: _splitMode,
                onChanged: (value) => setState(() => _splitMode = value),
              ),
            ],
          ),
          if (!_splitMode) ...[
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                for (final method in const ['cash', 'qris', 'transfer'])
                  ChoiceChip(
                    label: Text(paymentMethodLabel(method)),
                    selected: _singleMethod == method,
                    onSelected: (_) => setState(() => _singleMethod = method),
                  ),
              ],
            ),
            if (_singleMethod == 'cash') ...[
              const SizedBox(height: 10),
              TextField(
                controller: _cashTendered,
                keyboardType: TextInputType.number,
                inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                onChanged: (_) => setState(() {}),
                decoration: const InputDecoration(labelText: 'Uang Diterima (Rp)'),
              ),
              if (tendered >= totals.net && tendered > Money.zero)
                Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(
                    'Kembalian: ${formatRupiah(change)}',
                    style: WarungTokens.moneyMediumStyle(color: WarungTokens.positive),
                  ),
                ),
            ],
          ] else ...[
            const SizedBox(height: 8),
            TextField(
              controller: _splitCash,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              onChanged: (_) => setState(() {}),
              decoration: const InputDecoration(labelText: 'Nominal Tunai (Rp)'),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: _splitQris,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              onChanged: (_) => setState(() {}),
              decoration: const InputDecoration(labelText: 'Nominal QRIS (Rp)'),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: _splitTransfer,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              onChanged: (_) => setState(() {}),
              decoration: const InputDecoration(labelText: 'Nominal Transfer Bank (Rp)'),
            ),
          ],
          if (!validation.isValid) ...[
            const SizedBox(height: 8),
            Text(validation.error!, style: const TextStyle(fontSize: 12, color: WarungTokens.negative)),
          ],
          const SizedBox(height: 16),
          SizedBox(
            width: double.infinity,
            child: FilledButton(
              onPressed: validation.isValid && !state.isActionInFlight
                  ? () async {
                      await controller.completeSale(amounts);
                      final receipt = ref.read(warungControllerProvider).lastReceipt;
                      if (receipt != null) {
                        _discount.clear();
                        _note.clear();
                        _cashTendered.clear();
                        _splitCash.clear();
                        _splitQris.clear();
                        _splitTransfer.clear();
                        await widget.onSaleCompleted(receipt);
                      }
                    }
                  : null,
              child: Text(state.isActionInFlight ? 'Memproses Pembayaran...' : 'Proses Pembayaran'),
            ),
          ),
        ],
      ],
    );
  }
}

class _SalesHistoryView extends ConsumerWidget {
  const _SalesHistoryView({required this.state});
  final WarungState state;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final controller = ref.read(warungControllerProvider.notifier);
    final sales = state.rows('sales');
    if (sales.isEmpty) {
      return const EmptyNotice('Belum ada transaksi penjualan.', icon: Icons.receipt_long_outlined);
    }
    return ResponsiveContent(
      child: PosSection(
        showTopBorder: true,
        padding: EdgeInsets.zero,
        child: ListView.separated(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
          itemCount: sales.length,
          separatorBuilder: (_, __) => const Divider(),
          itemBuilder: (context, index) {
            final sale = sales[index];
            final voided = sale['status'] == 'voided';
            final payments = sale['payments'] is List ? (sale['payments'] as List) : const [];
            final methods = payments.map((item) => paymentMethodLabel('${item['payment_method']}')).toSet().join(' + ');
            return ListTile(
              contentPadding: const EdgeInsets.symmetric(vertical: 4),
              title: Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    rowTitle(sale, 'invoice_number'),
                    style: WarungTokens.moneySmallStyle(weight: FontWeight.w600),
                  ),
                  StatusTag(
                    label: saleStatusLabel('${sale['status']}'),
                    color: voided ? WarungTokens.negative : WarungTokens.positive,
                    background: voided ? WarungTokens.negativeSoft : WarungTokens.positiveSoft,
                  ),
                ],
              ),
              subtitle: Padding(
                padding: const EdgeInsets.only(top: 4),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Expanded(
                      child: Text(
                        '${displayTimestamp(sale['created_at']?.toString())} • ${methods.isEmpty ? '-' : methods}',
                        style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                      ),
                    ),
                    Text(
                      moneyFromRow(sale, 'total'),
                      style: WarungTokens.moneySmallStyle(
                        color: voided ? WarungTokens.negative : WarungTokens.ink,
                        weight: FontWeight.w700,
                      ),
                    ),
                  ],
                ),
              ),
              trailing: state.isOwner && !voided
                  ? IconButton(
                      tooltip: 'Batalkan transaksi',
                      onPressed: () async {
                        final reason = await askText(
                          context,
                          title: 'Batalkan ${rowTitle(sale, 'invoice_number')}',
                          label: 'Alasan pembatalan (wajib)',
                        );
                        if (reason != null && reason.trim().length >= 3) {
                          await controller.voidSale('${sale['id']}', reason);
                        }
                      },
                      icon: const Icon(Icons.cancel_outlined, color: WarungTokens.negative, size: 20),
                    )
                  : null,
            );
          },
        ),
      ),
    );
  }
}
