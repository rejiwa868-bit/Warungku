import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';

import '../../../core/design_system/widgets.dart';
import '../../../core/financial_engine.dart';
import '../../../core/values.dart';
import '../../../app/application/warung_controller.dart';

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
    final controller = ref.read(warungControllerProvider.notifier);
    final activeMenus = state.rows('menus').where((row) => row['is_active'] != false).toList();
    final categories = state.rows('menu_categories').where((row) => row['is_active'] != false).toList();
    final filtered = activeMenus.where((menu) {
      final matchesText = '${menu['name']}'.toLowerCase().contains(_search.text.toLowerCase());
      final matchesCategory = _categoryId == null || menu['category_id'] == _categoryId;
      return matchesText && matchesCategory;
    }).toList();
    final cartLines = state.cart.entries.map((entry) {
      final menu = activeMenus.firstWhere((row) => row['id'] == entry.key);
      return MapEntry(menu, entry.value);
    }).toList();
    final totalItems = state.cart.values.fold<int>(0, (sum, qty) => sum + qty);
    final total = controller.cartTotals.net;

    return Column(children: [
      Padding(
        padding: const EdgeInsets.fromLTRB(16, 6, 16, 12),
        child: Row(children: [
          Expanded(
            child: SegmentedButton<bool>(
              segments: const [
                ButtonSegment(value: false, label: Text('Kasir POS'), icon: Icon(Icons.point_of_sale)),
                ButtonSegment(value: true, label: Text('Riwayat'), icon: Icon(Icons.receipt_long)),
              ],
              selected: {_history},
              onSelectionChanged: (value) => setState(() => _history = value.first),
            ),
          ),
        ]),
      ),
      if (_history)
        Expanded(child: _salesHistory(context, ref, state))
      else
        Expanded(
          child: Column(children: [
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: TextField(
                controller: _search,
                onChanged: (_) => setState(() {}),
                decoration: const InputDecoration(prefixIcon: Icon(Icons.search), hintText: 'Cari menu...'),
              ),
            ),
            SizedBox(
              height: 56,
              child: ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                children: [
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 4),
                    child: ChoiceChip(label: const Text('Semua'), selected: _categoryId == null, onSelected: (_) => setState(() => _categoryId = null)),
                  ),
                  ...categories.map((category) => Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 4),
                        child: ChoiceChip(
                          label: Text('${category['name']}'),
                          selected: _categoryId == category['id'],
                          onSelected: (_) => setState(() => _categoryId = '${category['id']}'),
                        ),
                      )),
                ],
              ),
            ),
            Expanded(
              child: LayoutBuilder(builder: (context, constraints) {
                final columns = constraints.maxWidth > 950 ? 4 : constraints.maxWidth > 580 ? 3 : 2;
                if (filtered.isEmpty) return const EmptyNotice('Menu tidak ditemukan.');
                return GridView.builder(
                  padding: const EdgeInsets.fromLTRB(16, 4, 16, 20),
                  gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                    crossAxisCount: columns,
                    crossAxisSpacing: 12,
                    mainAxisSpacing: 12,
                    childAspectRatio: 1.18,
                  ),
                  itemCount: filtered.length,
                  itemBuilder: (context, index) {
                    final menu = filtered[index];
                    final qty = state.cart['${menu['id']}'] ?? 0;
                    return Card(
                      clipBehavior: Clip.antiAlias,
                      child: InkWell(
                        onTap: () => controller.addToCart('${menu['id']}'),
                        child: Padding(
                          padding: const EdgeInsets.all(14),
                          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                            Row(children: [
                              const Icon(Icons.restaurant_menu, color: Color(0xFFC65B34), size: 20),
                              const Spacer(),
                              if (qty > 0) CircleAvatar(radius: 13, child: Text('$qty')),
                            ]),
                            const Spacer(),
                            Text('${menu['name']}', maxLines: 2, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w600)),
                            const SizedBox(height: 5),
                            Text(moneyFromRow(menu, 'price'), style: const TextStyle(fontWeight: FontWeight.w700, color: Color(0xFFC65B34))),
                          ]),
                        ),
                      ),
                    );
                  },
                );
              }),
            ),
            if (totalItems > 0)
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
                child: SizedBox(
                  width: double.infinity,
                  child: FilledButton(
                    onPressed: () => _openCart(context, ref, cartLines),
                    child: Padding(
                      padding: const EdgeInsets.symmetric(vertical: 14),
                      child: Row(children: [
                        const Icon(Icons.shopping_bag_outlined),
                        const SizedBox(width: 10),
                        Expanded(child: Text('$totalItems item · ${formatRupiah(total)}', style: const TextStyle(fontWeight: FontWeight.w700))),
                        const Text('Lanjut bayar'),
                        const SizedBox(width: 6),
                        const Icon(Icons.arrow_forward, size: 18),
                      ]),
                    ),
                  ),
                ),
              ),
          ]),
        ),
    ]);
  }

  Widget _salesHistory(BuildContext context, WidgetRef ref, WarungState state) {
    final controller = ref.read(warungControllerProvider.notifier);
    final sales = state.rows('sales');
    if (sales.isEmpty) return const EmptyNotice('Belum ada transaksi.');
    return ListView.builder(
      padding: const EdgeInsets.all(16),
      itemCount: sales.length,
      itemBuilder: (context, index) {
        final sale = sales[index];
        final voided = sale['status'] == 'voided';
        final payments = sale['payments'] is List ? (sale['payments'] as List) : const [];
        final methods = payments.map((item) => '${item['payment_method']}').toSet().join(' + ');
        return Card(
          child: ListTile(
            leading: Icon(voided ? Icons.cancel_outlined : Icons.receipt_long_outlined, color: voided ? Colors.red : null),
            title: Text(rowTitle(sale, 'invoice_number')),
            subtitle: Text('${displayDate(rowTitle(sale, 'business_date'))} · ${methods.isEmpty ? rowTitle(sale, 'status') : methods}'),
            trailing: Row(mainAxisSize: MainAxisSize.min, children: [
              Text(moneyFromRow(sale, 'total'), style: const TextStyle(fontWeight: FontWeight.w600)),
              if (state.isOwner && !voided)
                IconButton(
                  tooltip: 'Batalkan transaksi',
                  onPressed: () async {
                    final reason = await askText(context, title: 'Pembatalan transaksi', label: 'Alasan pembatalan');
                    if (reason != null && reason.trim().isNotEmpty) {
                      await controller.voidSale('${sale['id']}', reason);
                    }
                  },
                  icon: const Icon(Icons.undo),
                ),
            ]),
          ),
        );
      },
    );
  }

  Future<void> _openCart(
    BuildContext context,
    WidgetRef ref,
    List<MapEntry<Map<String, dynamic>, int>> lines,
  ) async {
    final controller = ref.read(warungControllerProvider.notifier);
    final state = ref.read(warungControllerProvider);
    final discount = await askMoney(
      context,
      'Diskon seluruh pesanan',
      initial: state.orderDiscount.wholeRupiah == 0 ? '' : '${state.orderDiscount.wholeRupiah}',
    );
    if (discount != null) controller.setOrderDiscount(discount);
    if (!context.mounted) return;

    final initialTotal = controller.cartTotals.net;
    final cash = TextEditingController(text: '${initialTotal.wholeRupiah}');
    final qris = TextEditingController(text: '0');
    final transfer = TextEditingController(text: '0');
    var previousTotal = initialTotal;
    await showDialog<void>(
      context: context,
      builder: (dialogContext) => Consumer(
        builder: (context, ref, _) {
          final cartState = ref.watch(warungControllerProvider);
          final currentTotal = ref.read(warungControllerProvider.notifier).cartTotals.net;
          if (currentTotal != previousTotal &&
              qris.text == '0' &&
              transfer.text == '0' &&
              cash.text == '${previousTotal.wholeRupiah}') {
            cash.text = '${currentTotal.wholeRupiah}';
          }
          previousTotal = currentTotal;
          return StatefulBuilder(
            builder: (context, setDialogState) {
              final amounts = [
                PaymentAmount('cash', Money.from(cash.text.isEmpty ? '0' : cash.text)),
                PaymentAmount('qris', Money.from(qris.text.isEmpty ? '0' : qris.text)),
                PaymentAmount('transfer', Money.from(transfer.text.isEmpty ? '0' : transfer.text)),
              ].where((payment) => payment.amount > Money.zero).toList();
              final validation = cartState.orderDiscount > ref.read(warungControllerProvider.notifier).cartTotals.gross
                  ? const Validation.invalid('Diskon tidak boleh melebihi subtotal pesanan.')
                  : FinancialEngine.validateSplitPayments(currentTotal, amounts);
              return AlertDialog(
                title: const Text('Keranjang & pembayaran'),
                content: SizedBox(
                  width: 440,
                  child: SingleChildScrollView(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        ...lines.map((line) {
                          final quantity = cartState.cart['${line.key['id']}'] ?? 0;
                          return ListTile(
                            contentPadding: EdgeInsets.zero,
                            title: Text('${line.key['name']}'),
                            subtitle: Text('$quantity × ${moneyFromRow(line.key, 'price')}'),
                            trailing: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                IconButton(
                                  onPressed: () => ref.read(warungControllerProvider.notifier).updateCartQuantity('${line.key['id']}', -1),
                                  icon: const Icon(Icons.remove_circle_outline),
                                ),
                                Text('$quantity'),
                                IconButton(
                                  onPressed: () => ref.read(warungControllerProvider.notifier).updateCartQuantity('${line.key['id']}', 1),
                                  icon: const Icon(Icons.add_circle_outline),
                                ),
                              ],
                            ),
                          );
                        }),
                        const Divider(),
                        Text(
                          'Tagihan ${formatRupiah(currentTotal)}',
                          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
                        ),
                        const SizedBox(height: 12),
                        TextField(
                          controller: cash,
                          keyboardType: TextInputType.number,
                          onChanged: (_) => setDialogState(() {}),
                          decoration: const InputDecoration(labelText: 'Tunai (Rp)'),
                        ),
                        const SizedBox(height: 8),
                        TextField(
                          controller: qris,
                          keyboardType: TextInputType.number,
                          onChanged: (_) => setDialogState(() {}),
                          decoration: const InputDecoration(labelText: 'QRIS (Rp)'),
                        ),
                        const SizedBox(height: 8),
                        TextField(
                          controller: transfer,
                          keyboardType: TextInputType.number,
                          onChanged: (_) => setDialogState(() {}),
                          decoration: const InputDecoration(labelText: 'Transfer bank (Rp)'),
                        ),
                        const SizedBox(height: 8),
                        TextField(
                          onChanged: ref.read(warungControllerProvider.notifier).setOrderNote,
                          decoration: const InputDecoration(labelText: 'Catatan pesanan (opsional)'),
                        ),
                        if (!validation.isValid)
                          Padding(
                            padding: const EdgeInsets.only(top: 8),
                            child: Text(validation.error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
                          ),
                      ],
                    ),
                  ),
                ),
                actions: [
                  TextButton(onPressed: () => Navigator.pop(context), child: const Text('Kembali')),
                  FilledButton(
                    onPressed: validation.isValid && !cartState.isActionInFlight
                        ? () async {
                            await ref.read(warungControllerProvider.notifier).completeSale(amounts);
                            final receipt = ref.read(warungControllerProvider).lastReceipt;
                            if (receipt != null && dialogContext.mounted) {
                              Navigator.pop(dialogContext);
                              await _showReceipt(receipt);
                            }
                          }
                        : null,
                    child: const Text('Selesaikan transaksi'),
                  ),
                ],
              );
            },
          );
        },
      ),
    );
    cash.dispose();
    qris.dispose();
    transfer.dispose();
  }

  Future<void> _showReceipt(Map<String, dynamic> receipt) async {
    final total = Money.from(receipt['total']);
    final items = (receipt['sale_items'] as List? ?? const []).map((item) {
      return '${item['qty']} × ${item['menu_name_snapshot'] ?? item['name']}  ${formatRupiah(Money.from(item['line_total']))}';
    }).join('\n');
    final text = 'WarungKu\n${receipt['invoice_number']}\n${displayDate('${receipt['business_date']}')}\n\n$items\n\nTOTAL ${formatRupiah(total)}';
    await showDialog<void>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Transaksi berhasil'),
        content: SelectableText(text),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context), child: const Text('Tutup')),
          FilledButton.icon(
            onPressed: () => Share.share(text),
            icon: const Icon(Icons.share_outlined),
            label: const Text('Bagikan struk'),
          ),
        ],
      ),
    );
    if (mounted) {
      ref.read(warungControllerProvider.notifier).dismissReceipt();
    }
  }
}
