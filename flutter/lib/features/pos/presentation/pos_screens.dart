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
                      label: Text('Catatan Jualan (${state.rows('sales').length})'),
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
                            left: 12,
                            right: 12,
                            bottom: 10,
                            child: FilledButton(
                              onPressed: () => _openCheckoutSheet(activeMenus),
                              style: FilledButton.styleFrom(
                                backgroundColor: WarungTokens.ink,
                                foregroundColor: Colors.white,
                                padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                                shape: RoundedRectangleBorder(
                                  borderRadius: BorderRadius.circular(WarungTokens.radiusCard),
                                ),
                              ),
                              child: Row(
                                children: [
                                  Container(
                                    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                                    decoration: BoxDecoration(
                                      color: WarungTokens.accent,
                                      borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
                                    ),
                                    child: Text(
                                      '$totalItems',
                                      style: WarungTokens.moneySmallStyle(color: Colors.white, weight: FontWeight.w700),
                                    ),
                                  ),
                                  const SizedBox(width: 10),
                                  const Expanded(
                                    child: Text('Lihat Pesanan', style: TextStyle(fontWeight: FontWeight.w700)),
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
      '=== Warung Tiga Siti ===',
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
        title: const Text('Pembayaran Disimpan'),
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
                  const SnackBar(content: Text('Nota disalin.')),
                );
              }
            },
            icon: const Icon(Icons.copy_outlined, size: 18),
            label: const Text('Salin'),
          ),
          OutlinedButton.icon(
            onPressed: () => Share.share(text, subject: 'Nota ${receipt['invoice_number']}'),
            icon: const Icon(Icons.share_outlined, size: 18),
            label: const Text('Bagikan'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialogContext),
            child: const Text('Pembeli Berikutnya'),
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
          padding: const EdgeInsets.fromLTRB(12, 10, 12, 2),
          child: Column(
            children: [
              TextField(
                controller: searchController,
                onChanged: (_) => onSearchChanged(),
                decoration: const InputDecoration(
                  prefixIcon: Icon(Icons.search, size: 19, color: WarungTokens.muted),
                  hintText: 'Cari nama menu...',
                  isDense: true,
                ),
              ),
              SizedBox(
                height: 46,
                child: ListView(
                  scrollDirection: Axis.horizontal,
                  padding: const EdgeInsets.symmetric(vertical: 6),
                  children: [
                    _CategoryFilterChip(
                      label: 'Semua ($activeMenuCount)',
                      selected: selectedCategoryId == null,
                      onTap: () => onCategorySelected(null),
                    ),
                    for (final category in categories)
                      _CategoryFilterChip(
                        label: '${category['name']}',
                        selected: selectedCategoryId == '${category['id']}',
                        onTap: () => onCategorySelected('${category['id']}'),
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
              ? const EmptyNotice('Menu tidak ketemu. Coba cari nama atau jenis lain.', icon: Icons.restaurant_menu)
                : GridView.builder(
                  padding: EdgeInsets.fromLTRB(10, 10, 10, bottomPadding),
                  gridDelegate: const SliverGridDelegateWithMaxCrossAxisExtent(
                    maxCrossAxisExtent: 165,
                    crossAxisSpacing: 8,
                    mainAxisSpacing: 8,
                    childAspectRatio: 0.65,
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
                    final cardRadius = BorderRadius.circular(WarungTokens.radiusMedium);
                    return DecoratedBox(
                      decoration: BoxDecoration(
                        color: selected ? WarungTokens.accentSoft : WarungTokens.surface,
                        borderRadius: cardRadius,
                        border: Border.all(
                          color: selected ? WarungTokens.accent : WarungTokens.border,
                          width: selected ? 1.5 : 1,
                        ),
                      ),
                      child: Material(
                        color: Colors.transparent,
                        borderRadius: cardRadius,
                        clipBehavior: Clip.antiAlias,
                        child: InkWell(
                          onTap: () => controller.addToCart(menuId),
                          borderRadius: cardRadius,
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Stack(
                                children: [
                                  AspectRatio(
                                    aspectRatio: 16 / 9,
                                    child: Image.asset(photo, fit: BoxFit.cover),
                                  ),
                                  if (selected)
                                    Positioned(
                                      top: 6,
                                      right: 6,
                                      child: Container(
                                        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                                        decoration: BoxDecoration(
                                          color: WarungTokens.accent,
                                          borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
                                        ),
                                        child: Text(
                                          '${qty}x',
                                          style: WarungTokens.moneySmallStyle(color: Colors.white, weight: FontWeight.w700)
                                              .copyWith(fontSize: 11),
                                        ),
                                      ),
                                    ),
                                ],
                              ),
                              Expanded(
                                child: Padding(
                                  padding: const EdgeInsets.fromLTRB(8, 6, 8, 2),
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                    children: [
                                      Text(
                                        '${menu['name']}',
                                        maxLines: 2,
                                        overflow: TextOverflow.ellipsis,
                                        style: const TextStyle(
                                          fontWeight: FontWeight.w700,
                                          fontSize: 12,
                                          height: 1.2,
                                          color: WarungTokens.ink,
                                        ),
                                      ),
                                      if (selected)
                                        Column(
                                          crossAxisAlignment: CrossAxisAlignment.start,
                                          mainAxisSize: MainAxisSize.min,
                                          children: [
                                            Text(
                                              moneyFromRow(menu, 'price'),
                                              style: WarungTokens.moneySmallStyle(
                                                color: WarungTokens.accentDark,
                                                weight: FontWeight.w700,
                                              ).copyWith(fontSize: 11.5),
                                              maxLines: 1,
                                              overflow: TextOverflow.ellipsis,
                                            ),
                                            Row(
                                              mainAxisAlignment: MainAxisAlignment.end,
                                              children: [
                                                SizedBox(
                                                  width: 48,
                                                  height: 48,
                                                  child: InkWell(
                                                    onTap: () => controller.updateCartQuantity(menuId, -1),
                                                    borderRadius: BorderRadius.circular(8),
                                                    child: Center(
                                                      child: Container(
                                                        width: 28,
                                                        height: 28,
                                                        decoration: BoxDecoration(
                                                          color: WarungTokens.surface,
                                                          borderRadius: BorderRadius.circular(6),
                                                          border: Border.all(color: WarungTokens.borderStrong),
                                                        ),
                                                        alignment: Alignment.center,
                                                        child: const Icon(Icons.remove, size: 15, color: WarungTokens.ink),
                                                      ),
                                                    ),
                                                  ),
                                                ),
                                                SizedBox(
                                                  width: 48,
                                                  height: 48,
                                                  child: InkWell(
                                                    onTap: () => controller.addToCart(menuId),
                                                    borderRadius: BorderRadius.circular(8),
                                                    child: Center(
                                                      child: Container(
                                                        width: 28,
                                                        height: 28,
                                                        decoration: BoxDecoration(
                                                          color: WarungTokens.accent,
                                                          borderRadius: BorderRadius.circular(6),
                                                        ),
                                                        alignment: Alignment.center,
                                                        child: const Icon(Icons.add, size: 15, color: Colors.white),
                                                      ),
                                                    ),
                                                  ),
                                                ),
                                              ],
                                            ),
                                          ],
                                        )
                                      else
                                        Padding(
                                          padding: const EdgeInsets.only(bottom: 4),
                                          child: Row(
                                            children: [
                                              Expanded(
                                                child: Text(
                                                  moneyFromRow(menu, 'price'),
                                                  style: WarungTokens.moneySmallStyle(
                                                    color: WarungTokens.inkSecondary,
                                                    weight: FontWeight.w700,
                                                  ).copyWith(fontSize: 11.5),
                                                  maxLines: 1,
                                                  overflow: TextOverflow.ellipsis,
                                                ),
                                              ),
                                              Container(
                                                width: 26,
                                                height: 26,
                                                decoration: BoxDecoration(
                                                  color: WarungTokens.subtleBg,
                                                  borderRadius: BorderRadius.circular(6),
                                                  border: Border.all(color: WarungTokens.border),
                                                ),
                                                alignment: Alignment.center,
                                                child: const Icon(Icons.add, size: 14, color: WarungTokens.inkSecondary),
                                              ),
                                            ],
                                          ),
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

class _CategoryFilterChip extends StatelessWidget {
  const _CategoryFilterChip({
    required this.label,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(right: 6),
        child: ChoiceChip(
          label: Text(label),
          selected: selected,
          showCheckmark: false,
          backgroundColor: WarungTokens.subtleBg,
          selectedColor: WarungTokens.accent,
          side: BorderSide(color: selected ? WarungTokens.accent : WarungTokens.border),
          labelStyle: TextStyle(
            fontFamily: WarungTokens.uiFontFamily,
            fontSize: 12,
            fontWeight: FontWeight.w600,
            color: selected ? Colors.white : WarungTokens.inkSecondary,
          ),
          onSelected: (_) => onTap(),
        ),
      );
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
        ? const Validation.invalid('Potongan tidak boleh melebihi jumlah harga.')
        : FinancialEngine.validateSplitPayments(totals.net, amounts);

    final tendered = Money.from(_cashTendered.text.isEmpty ? '0' : _cashTendered.text);
    final change = (tendered - totals.net).max(Money.zero);

    return ListView(
      padding: const EdgeInsets.all(14),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text('Pesanan Pembeli', style: Theme.of(context).textTheme.headlineSmall),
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
                icon: const Icon(Icons.delete_outline, size: 17, color: WarungTokens.negative),
                label: const Text('Kosongkan', style: TextStyle(color: WarungTokens.negative)),
              ),
          ],
        ),
        const SizedBox(height: 8),
        if (lines.isEmpty)
          const EmptyNotice('Pilih menu di sebelah untuk mencatat pesanan.', icon: Icons.shopping_bag_outlined)
        else ...[
          WarungSubtleBox(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
            color: WarungTokens.subtleBg,
            child: Column(
              children: [
                for (var i = 0; i < lines.length; i++) ...[
                  Padding(
                    padding: const EdgeInsets.symmetric(vertical: 6),
                    child: Row(
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                '${lines[i].key['name']}',
                                style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                              ),
                              Text(
                                '${moneyFromRow(lines[i].key, 'price')} × ${lines[i].value}',
                                style: WarungTokens.moneySmallStyle(color: WarungTokens.muted),
                              ),
                            ],
                          ),
                        ),
                        IconButton(
                          tooltip: 'Kurangi',
                          onPressed: () => controller.updateCartQuantity('${lines[i].key['id']}', -1),
                          icon: const Icon(Icons.remove_circle_outline, size: 20),
                        ),
                        Text('${lines[i].value}', style: WarungTokens.moneySmallStyle(weight: FontWeight.w700)),
                        IconButton(
                          tooltip: 'Tambah',
                          onPressed: () => controller.updateCartQuantity('${lines[i].key['id']}', 1),
                          icon: const Icon(Icons.add_circle_outline, size: 20, color: WarungTokens.accent),
                        ),
                      ],
                    ),
                  ),
                  if (i < lines.length - 1) const Divider(),
                ],
              ],
            ),
          ),
          const SizedBox(height: 10),
          Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _discount,
                  keyboardType: TextInputType.number,
                  inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                  onChanged: (raw) => controller.setOrderDiscount(raw.isEmpty ? Money.zero : Money.rupiah(int.tryParse(raw) ?? 0)),
                  decoration: const InputDecoration(labelText: 'Potongan (Rp)', isDense: true),
                ),
              ),
              const SizedBox(width: 8),
              Expanded(
                child: TextField(
                  controller: _note,
                  onChanged: controller.setOrderNote,
                  decoration: const InputDecoration(labelText: 'Catatan', isDense: true),
                ),
              ),
            ],
          ),
          const SizedBox(height: 10),
          WarungSubtleBox(
            padding: const EdgeInsets.all(12),
            color: WarungTokens.subtleBg,
            child: Column(
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Text('Jumlah Harga', style: TextStyle(fontSize: 13, color: WarungTokens.inkSecondary)),
                    Text(formatRupiah(totals.gross), style: WarungTokens.moneySmallStyle()),
                  ],
                ),
                if (totals.totalDiscount > Money.zero) ...[
                  const SizedBox(height: 4),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      const Text('Potongan', style: TextStyle(fontSize: 13, color: WarungTokens.negative)),
                      Text('-${formatRupiah(totals.totalDiscount)}', style: WarungTokens.moneySmallStyle(color: WarungTokens.negative)),
                    ],
                  ),
                ],
                const Padding(
                  padding: EdgeInsets.symmetric(vertical: 8),
                  child: Divider(),
                ),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Text('Total Bayar', style: TextStyle(fontSize: 14.5, fontWeight: FontWeight.w700)),
                    Text(formatRupiah(totals.net), style: WarungTokens.moneyLargeStyle(color: WarungTokens.accent)),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 10),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Text('Bayar 2 Cara', style: TextStyle(fontWeight: FontWeight.w600, fontSize: 13)),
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
                    showCheckmark: false,
                    backgroundColor: WarungTokens.subtleBg,
                    selectedColor: WarungTokens.accent,
                    side: BorderSide(color: _singleMethod == method ? WarungTokens.accent : WarungTokens.border),
                    labelStyle: TextStyle(
                      fontFamily: WarungTokens.uiFontFamily,
                      fontSize: 12.5,
                      fontWeight: FontWeight.w600,
                      color: _singleMethod == method ? Colors.white : WarungTokens.inkSecondary,
                    ),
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
                decoration: const InputDecoration(labelText: 'Uang Diterima (Rp)', isDense: true),
              ),
              if (tendered >= totals.net && tendered > Money.zero)
                Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(
                    'Uang Kembali: ${formatRupiah(change)}',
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
              decoration: const InputDecoration(labelText: 'Jumlah Uang Cash (Rp)', isDense: true),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: _splitQris,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              onChanged: (_) => setState(() {}),
              decoration: const InputDecoration(labelText: 'Jumlah Qris (Rp)', isDense: true),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: _splitTransfer,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              onChanged: (_) => setState(() {}),
              decoration: const InputDecoration(labelText: 'Jumlah Transfer (Rp)', isDense: true),
            ),
          ],
          if (!validation.isValid) ...[
            const SizedBox(height: 8),
            Text(validation.error!, style: const TextStyle(fontSize: 12, color: WarungTokens.negative)),
          ],
          const SizedBox(height: 14),
          SizedBox(
            width: double.infinity,
            child: FilledButton.icon(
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
              style: FilledButton.styleFrom(
                backgroundColor: WarungTokens.accent,
                foregroundColor: Colors.white,
              ),
              icon: const Icon(Icons.check_circle_outline, size: 18),
              label: Text(state.isActionInFlight ? 'Menyimpan Pembayaran...' : 'Simpan Pembayaran'),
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
      return const EmptyNotice('Belum ada catatan jualan.', icon: Icons.receipt_long_outlined);
    }
    return ResponsiveContent(
      child: ListView.separated(
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        itemCount: sales.length,
        separatorBuilder: (_, __) => const SizedBox(height: 8),
        itemBuilder: (context, index) {
          final sale = sales[index];
          final voided = sale['status'] == 'voided';
          final payments = sale['payments'] is List ? (sale['payments'] as List) : const [];
          final methods = payments.map((item) => paymentMethodLabel('${item['payment_method']}')).toSet().join(' + ');
          return WarungCard(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
            borderColor: voided ? WarungTokens.negativeSoft : WarungTokens.border,
            child: Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Flexible(
                            child: Text(
                              rowTitle(sale, 'invoice_number'),
                              style: WarungTokens.codeMonoSmallStyle(color: WarungTokens.ink, weight: FontWeight.w700),
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                            ),
                          ),
                          const SizedBox(width: 6),
                          StatusTag(
                            label: saleStatusLabel('${sale['status']}'),
                            color: voided ? WarungTokens.negative : WarungTokens.positiveDark,
                            background: voided ? WarungTokens.negativeSoft : WarungTokens.positiveSoft,
                          ),
                        ],
                      ),
                      const SizedBox(height: 3),
                      Text(
                        '${displayTimestamp(sale['created_at']?.toString())} • ${methods.isEmpty ? '-' : methods}',
                        style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 8),
                Text(
                  moneyFromRow(sale, 'total'),
                  style: WarungTokens.moneySmallStyle(
                    color: voided ? WarungTokens.negative : WarungTokens.ink,
                    weight: FontWeight.w700,
                  ),
                ),
                if (!voided)
                  IconButton(
                    tooltip: 'Batalkan jualan',
                    onPressed: () async {
                      final reason = await askText(
                        context,
                        title: 'Batalkan ${rowTitle(sale, 'invoice_number')}',
                        label: 'Alasan batal (wajib diisi)',
                      );
                      if (reason != null && reason.trim().length >= 3) {
                        await controller.voidSale('${sale['id']}', reason);
                      }
                    },
                    icon: const Icon(Icons.cancel_outlined, color: WarungTokens.negative, size: 20),
                  ),
              ],
            ),
          );
        },
      ),
    );
  }
}
