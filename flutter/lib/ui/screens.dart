import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';

import '../core/financial_engine.dart';
import '../core/values.dart';
import '../state/warung_controller.dart';
import 'shared_widgets.dart';

class DashboardScreen extends ConsumerWidget {
  const DashboardScreen({required this.state, super.key});
  final WarungState state;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final controller = ref.read(warungControllerProvider.notifier);
    final report = state.rows('period_report').firstOrNull ?? const <String, dynamic>{};
    final balances = state.rows('account_balances');
    final total = balances.fold(Money.zero, (sum, row) => sum + Money.from(row['current_balance']));
    final lowStock = state.rows('ingredients').where((row) {
      return Quantity.from(row['current_stock']) <= Quantity.from(row['minimum_stock']);
    }).toList();
    final sales = state.rows('sales');
    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 10, 16, 28),
      children: [
        Text('Ringkasan usaha', style: Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.w700)),
        const SizedBox(height: 4),
        Text(
          '${state.rows('business_settings').firstOrNull?['business_name'] ?? 'WarungKu'} · ${displayDate(jakartaDate())}',
          style: Theme.of(context).textTheme.bodySmall?.copyWith(color: Colors.black54),
        ),
        const SizedBox(height: 18),
        LayoutBuilder(builder: (context, constraints) {
          final columns = constraints.maxWidth > 800 ? 4 : 2;
          final width = (constraints.maxWidth - 12 * (columns - 1)) / columns;
          return Wrap(
            spacing: 12,
            runSpacing: 12,
            children: [
              SizedBox(width: width, child: MetricCard(title: 'Kas & bank', value: formatRupiah(total), icon: Icons.account_balance_wallet_outlined, accent: true)),
              SizedBox(width: width, child: MetricCard(title: 'Omzet hari ini', value: moneyFromRow(report, 'net_sales'), icon: Icons.trending_up, caption: '${report['tx_count'] ?? 0} transaksi')),
              SizedBox(width: width, child: MetricCard(title: 'Laba operasional', value: moneyFromRow(report, 'operating_profit'), icon: Icons.show_chart, caption: report['cogs_is_estimated'] == true ? 'HPP perkiraan' : 'HPP terukur')),
              SizedBox(width: width, child: MetricCard(title: 'Stok menipis', value: '${lowStock.length} bahan', icon: Icons.warning_amber_outlined, caption: lowStock.isEmpty ? 'Semua stok aman' : 'Perlu diperiksa')),
            ],
          );
        }),
        const SizedBox(height: 20),
        const SectionHeading('Saldo per akun', subtitle: 'Posisi kas, rekening bank, dan QRIS belum cair'),
        LayoutBuilder(builder: (context, constraints) {
          final columns = constraints.maxWidth > 720 ? 3 : 1;
          final width = columns == 1 ? constraints.maxWidth : (constraints.maxWidth - 12 * (columns - 1)) / columns;
          return Wrap(
            spacing: 12,
            runSpacing: 12,
            children: balances.map((account) {
              final type = '${account['account_type']}';
              final icon = switch (type) {
                'cash' => Icons.payments_outlined,
                'bank' => Icons.account_balance_outlined,
                _ => Icons.qr_code_2,
              };
              return SizedBox(
                width: width,
                child: SurfaceCard(
                  child: Row(children: [
                    CircleAvatar(backgroundColor: const Color(0xFFFBEEE7), child: Icon(icon, color: const Color(0xFFC65B34))),
                    const SizedBox(width: 12),
                    Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Text(rowTitle(account, 'name'), style: const TextStyle(fontWeight: FontWeight.w600)),
                      const SizedBox(height: 4),
                      Text(moneyFromRow(account, 'current_balance'), style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w700)),
                    ])),
                  ]),
                ),
              );
            }).toList(),
          );
        }),
        const SizedBox(height: 20),
        SectionHeading('Stok perlu perhatian', subtitle: '${lowStock.length} bahan berada di bawah batas minimum'),
        if (lowStock.isEmpty)
          const SurfaceCard(child: ListTile(leading: Icon(Icons.check_circle_outline, color: Color(0xFF15803D)), title: Text('Semua stok dalam batas aman')))
        else
          ...lowStock.take(5).map((item) => Card(
                child: ListTile(
                  leading: const Icon(Icons.inventory_2_outlined, color: Color(0xFFC65B34)),
                  title: Text(rowTitle(item, 'name')),
                  subtitle: Text('Minimum ${formatQuantity(Quantity.from(item['minimum_stock']), '${item['base_unit']}')}'),
                  trailing: Text(formatQuantity(Quantity.from(item['current_stock']), '${item['base_unit']}')),
                ),
              )),
        const SizedBox(height: 20),
        SectionHeading('Transaksi terbaru', subtitle: 'Penjualan yang tercatat'),
        if (sales.isEmpty)
          const EmptyNotice('Belum ada transaksi.')
        else
          ...sales.take(5).map((sale) => Card(
                child: ListTile(
                  leading: const Icon(Icons.receipt_long_outlined),
                  title: Text(rowTitle(sale, 'invoice_number')),
                  subtitle: Text('${displayDate(rowTitle(sale, 'business_date'))} · ${rowTitle(sale, 'status')}'),
                  trailing: Text(moneyFromRow(sale, 'total'), style: const TextStyle(fontWeight: FontWeight.w700)),
                ),
              )),
        if (state.isPreviewMode)
          TextButton.icon(
            onPressed: () async {
              final confirm = await showDialog<bool>(
                context: context,
                builder: (context) => AlertDialog(
                  title: const Text('Reset data preview?'),
                  content: const Text('Semua transaksi dan perubahan lokal akan dikembalikan ke data contoh.'),
                  actions: [
                    TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Batal')),
                    FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Reset data')),
                  ],
                ),
              );
              if (confirm == true) await controller.resetPreviewData();
            },
            icon: const Icon(Icons.restart_alt),
            label: const Text('Reset data preview'),
          ),
      ],
    );
  }
}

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

class InventoryScreen extends StatelessWidget {
  const InventoryScreen({required this.state, super.key});
  final WarungState state;

  @override
  Widget build(BuildContext context) => DefaultTabController(
        length: 4,
        child: Column(children: [
          const TabBar(
            isScrollable: true,
            tabs: [
              Tab(text: 'Stok bahan'),
              Tab(text: 'Belanja'),
              Tab(text: 'Mutasi'),
              Tab(text: 'Menu & resep'),
            ],
          ),
          Expanded(
            child: TabBarView(children: [
              _StockTab(state: state),
              _PurchaseTab(state: state),
              _MovementTab(state: state),
              _MenuRecipeTab(state: state),
            ]),
          ),
        ]),
      );
}

                    class _StockTab extends ConsumerStatefulWidget {
                      const _StockTab({required this.state});
                      final WarungState state;

                      @override
                      ConsumerState<_StockTab> createState() => _StockTabState();
                    }

                    class _StockTabState extends ConsumerState<_StockTab> {
                      final _search = TextEditingController();
                      bool _lowOnly = false;

                      @override
                      void dispose() {
                        _search.dispose();
                        super.dispose();
                      }

                      @override
                      Widget build(BuildContext context) {
                        final state = widget.state;
                        final controller = ref.read(warungControllerProvider.notifier);
                        final ingredients = state.rows('ingredients').where((row) {
                          final low = Quantity.from(row['current_stock']) <= Quantity.from(row['minimum_stock']);
                          return '${row['name']}'.toLowerCase().contains(_search.text.toLowerCase()) && (!_lowOnly || low);
                        }).toList();
                        final lowCount = state.rows('ingredients').where((row) =>
                            Quantity.from(row['current_stock']) <= Quantity.from(row['minimum_stock'])).length;
                        return Column(children: [
                          Padding(
                            padding: const EdgeInsets.fromLTRB(16, 14, 16, 8),
                            child: Row(children: [
                              Expanded(child: MetricCard(title: 'Jenis bahan', value: '${state.rows('ingredients').length}', icon: Icons.inventory_2_outlined, caption: 'Bahan terdaftar')),
                              const SizedBox(width: 10),
                              Expanded(child: MetricCard(title: 'Stok menipis', value: '$lowCount', icon: Icons.warning_amber_outlined, caption: 'Perlu diperiksa')),
                            ]),
                          ),
                          Padding(
                            padding: const EdgeInsets.fromLTRB(16, 4, 16, 12),
                            child: Row(children: [
                              Expanded(
                                child: TextField(
                                  controller: _search,
                                  onChanged: (_) => setState(() {}),
                                  decoration: const InputDecoration(prefixIcon: Icon(Icons.search), hintText: 'Cari bahan...'),
                                ),
                              ),
                              const SizedBox(width: 8),
                              FilterChip(label: const Text('Menipis'), selected: _lowOnly, onSelected: (value) => setState(() => _lowOnly = value)),
                              const SizedBox(width: 6),
                              IconButton.filledTonal(
                                tooltip: 'Tambah bahan',
                                onPressed: () => _editIngredient(context, state),
                                icon: const Icon(Icons.add),
                              ),
                            ]),
                          ),
                          Expanded(
                            child: ingredients.isEmpty
                                ? const EmptyNotice('Tidak ada bahan yang cocok.')
                                : ListView.builder(
                                    padding: const EdgeInsets.fromLTRB(16, 0, 16, 20),
                                    itemCount: ingredients.length,
                                    itemBuilder: (context, index) {
                                      final item = ingredients[index];
                                      final low = Quantity.from(item['current_stock']) <= Quantity.from(item['minimum_stock']);
                                      return Card(
                                        child: ListTile(
                                          leading: CircleAvatar(
                                            backgroundColor: low ? const Color(0xFFFEECEC) : const Color(0xFFF4F3EF),
                                            child: Icon(low ? Icons.warning_amber_outlined : Icons.inventory_2_outlined, color: low ? const Color(0xFFDC2626) : const Color(0xFF535B55)),
                                          ),
                                          title: Text('${item['name']}', style: const TextStyle(fontWeight: FontWeight.w600)),
                                          subtitle: Text('Minimum ${formatQuantity(Quantity.from(item['minimum_stock']), '${item['base_unit']}')} · ${moneyFromRow(item, 'average_cost')}/${item['base_unit']}'),
                                          trailing: Row(mainAxisSize: MainAxisSize.min, children: [
                                            Text(formatQuantity(Quantity.from(item['current_stock']), '${item['base_unit']}'), style: TextStyle(fontWeight: FontWeight.w700, color: low ? const Color(0xFFB42318) : null)),
                                            PopupMenuButton<String>(
                                              onSelected: (action) async {
                                                if (action == 'edit') {
                                                  await _editIngredient(context, state, item: item);
                                                } else {
                                                  await _adjustStock(context, controller, item);
                                                }
                                              },
                                              itemBuilder: (_) => const [
                                                PopupMenuItem(value: 'adjust', child: Text('Catat pergerakan')),
                                                PopupMenuItem(value: 'edit', child: Text('Ubah bahan')),
                                              ],
                                            ),
                                          ]),
                                        ),
                                      );
                                    },
                                  ),
                          ),
                        ]);
                      }

                      Future<void> _editIngredient(BuildContext context, WarungState state, {Map<String, dynamic>? item}) async {
                        final categories = state.rows('ingredient_categories');
                        final initialCategory = '${item?['category_id'] ?? categories.firstOrNull?['id'] ?? ''}';
                        final category = categories.where((row) => row['id'] == initialCategory).firstOrNull ?? categories.firstOrNull;
                        if (category == null) return;
                        final name = await askText(context, title: item == null ? 'Tambah bahan' : 'Ubah bahan', label: 'Nama bahan', initial: '${item?['name'] ?? ''}');
                        if (name == null) return;
                        final unit = await askText(context, title: 'Satuan stok', label: 'Contoh: kg, liter, butir', initial: '${item?['base_unit'] ?? 'kg'}');
                        if (unit == null) return;
                        final minimum = await askText(context, title: 'Batas stok minimum', label: 'Jumlah', initial: '${item?['minimum_stock'] ?? '0'}', keyboardType: TextInputType.number);
                        if (minimum == null) return;
                        final cost = await askMoney(context, 'HPP rata-rata per satuan', initial: '${Money.from(item?['average_cost']).wholeRupiah}');
                        if (cost == null) return;
                        await ref.read(warungControllerProvider.notifier).saveIngredient(
                              id: item == null ? null : '${item['id']}',
                              categoryId: '${category['id']}',
                              name: name,
                              unit: unit,
                              minimum: Quantity.from(minimum),
                              averageCost: cost,
                            );
                      }

                      Future<void> _adjustStock(BuildContext context, WarungController controller, Map<String, dynamic> item) async {
                        final types = <String, String>{
                          'opening': 'Saldo awal',
                          'adjustment_in': 'Tambah koreksi',
                          'usage': 'Pemakaian dapur',
                          'waste': 'Rusak / terbuang',
                          'adjustment_out': 'Kurangi koreksi',
                        };
                        var type = 'opening';
                        final qty = TextEditingController();
                        final note = TextEditingController();
                        await showDialog<void>(
                          context: context,
                          builder: (dialogContext) => StatefulBuilder(builder: (context, setDialogState) => AlertDialog(
                            title: Text('Pergerakan · ${item['name']}'),
                            content: Column(mainAxisSize: MainAxisSize.min, children: [
                              DropdownButtonFormField<String>(
                                value: type,
                                decoration: const InputDecoration(labelText: 'Jenis'),
                                items: types.entries.map((entry) => DropdownMenuItem(value: entry.key, child: Text(entry.value))).toList(),
                                onChanged: (value) => setDialogState(() => type = value ?? type),
                              ),
                              const SizedBox(height: 10),
                              TextField(controller: qty, keyboardType: TextInputType.number, decoration: InputDecoration(labelText: 'Jumlah (${item['base_unit']})')),
                              const SizedBox(height: 10),
                              TextField(controller: note, decoration: const InputDecoration(labelText: 'Catatan wajib')),
                            ]),
                            actions: [
                              TextButton(onPressed: () => Navigator.pop(dialogContext), child: const Text('Batal')),
                              FilledButton(
                                onPressed: () async {
                                  await controller.adjustStock('${item['id']}', type, Quantity.from(qty.text), note.text);
                                  if (dialogContext.mounted) Navigator.pop(dialogContext);
                                },
                                child: const Text('Simpan'),
                              ),
                            ],
                          )),
                        );
                        qty.dispose();
                        note.dispose();
                      }
                    }

                    class _PurchaseTab extends ConsumerWidget {
                      const _PurchaseTab({required this.state});
                      final WarungState state;

                      @override
                      Widget build(BuildContext context, WidgetRef ref) {
                        final purchases = state.rows('purchases');
                        return ListView(
                          padding: const EdgeInsets.all(16),
                          children: [
                            Row(children: [
                              const Expanded(child: SectionHeading('Belanja bahan', subtitle: 'Pembelian masuk menambah stok dan memperbarui HPP rata-rata.')),
                              FilledButton.icon(onPressed: () => _createPurchase(context, ref, state), icon: const Icon(Icons.add), label: const Text('Catat belanja')),
                            ]),
                            if (purchases.isEmpty)
                              const EmptyNotice('Belum ada pembelian bahan.')
                            else
                              ...purchases.map((purchase) => Card(
                                    child: ListTile(
                                      leading: const Icon(Icons.shopping_bag_outlined),
                                      title: Text('${purchase['supplier_name'] ?? 'Pemasok'} · ${moneyFromRow(purchase, 'total_amount')}'),
                                      subtitle: Text('${purchase['purchase_number']} · ${displayDate('${purchase['purchase_date']}')} · ${purchase['payment_status']}'),
                                      trailing: purchase['payment_status'] == 'unpaid'
                                          ? IconButton(
                                              tooltip: 'Lunasi utang',
                                              onPressed: () async {
                                                final account = state.rows('account_balances').firstOrNull;
                                                if (account != null) {
                                                  await ref.read(warungControllerProvider.notifier).settlePurchasePayable(
                                                        '${purchase['id']}', '${account['account_id']}', 'Pelunasan utang pembelian',
                                                      );
                                                }
                                              },
                                              icon: const Icon(Icons.check_circle_outline),
                                            )
                                          : const Icon(Icons.check, color: Color(0xFF15803D)),
                                    ),
                                  )),
                          ],
                        );
                      }

                      Future<void> _createPurchase(BuildContext context, WidgetRef ref, WarungState state) async {
                        final ingredients = state.rows('ingredients');
                        if (ingredients.isEmpty) return;
                        final supplier = await askText(context, title: 'Pembelian bahan', label: 'Nama pemasok');
                        if (supplier == null || supplier.trim().isEmpty) return;
                        String ingredientId = '${ingredients.first['id']}';
                        String paymentStatus = 'paid';
                        final qty = TextEditingController(text: '1');
                        final factor = TextEditingController(text: '1');
                        final price = TextEditingController();
                        final note = TextEditingController();
                        final paidAccount = state.rows('account_balances').where((row) => row['account_type'] == 'cash').firstOrNull;
                        await showDialog<void>(
                          context: context,
                          builder: (dialogContext) => StatefulBuilder(builder: (context, setState) => AlertDialog(
                            title: Text('Belanja · $supplier'),
                            content: SizedBox(
                              width: 430,
                              child: SingleChildScrollView(child: Column(mainAxisSize: MainAxisSize.min, children: [
                                DropdownButtonFormField<String>(
                                  value: ingredientId,
                                  decoration: const InputDecoration(labelText: 'Bahan'),
                                  items: ingredients.map((row) => DropdownMenuItem(value: '${row['id']}', child: Text('${row['name']}'))).toList(),
                                  onChanged: (value) => setState(() => ingredientId = value ?? ingredientId),
                                ),
                                const SizedBox(height: 8),
                                TextField(controller: qty, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Jumlah yang dibeli')),
                                const SizedBox(height: 8),
                                TextField(controller: factor, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Konversi ke satuan dasar')),
                                const SizedBox(height: 8),
                                TextField(controller: price, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Harga per satuan beli (Rp)')),
                                const SizedBox(height: 8),
                                DropdownButtonFormField<String>(
                                  value: paymentStatus,
                                  decoration: const InputDecoration(labelText: 'Pembayaran'),
                                  items: const [
                                    DropdownMenuItem(value: 'paid', child: Text('Lunas')),
                                    DropdownMenuItem(value: 'unpaid', child: Text('Utang / tempo')),
                                  ],
                                  onChanged: (value) => setState(() => paymentStatus = value ?? 'paid'),
                                ),
                                const SizedBox(height: 8),
                                TextField(controller: note, decoration: const InputDecoration(labelText: 'Catatan (opsional)')),
                              ])),
                            ),
                            actions: [
                              TextButton(onPressed: () => Navigator.pop(dialogContext), child: const Text('Batal')),
                              FilledButton(
                                onPressed: () async {
                                  final quantity = Quantity.from(qty.text);
                                  final conversion = Quantity.from(factor.text);
                                  final amount = int.tryParse(price.text) ?? 0;
                                  if (quantity <= Quantity.zero || conversion <= Quantity.zero || amount <= 0) return;
                                  await ref.read(warungControllerProvider.notifier).postPurchase(
                                        supplier: supplier,
                                        paymentStatus: paymentStatus,
                                        accountId: paymentStatus == 'paid' ? paidAccount?['account_id']?.toString() : null,
                                        items: [
                                          {
                                            'ingredient_id': ingredientId,
                                            'qty': quantity.apiValue,
                                            'unit': '${ingredients.firstWhere((row) => row['id'] == ingredientId)['base_unit']}',
                                            'conversion_factor': conversion.apiValue,
                                            'unit_price': Money.rupiah(amount).apiValue,
                                          }
                                        ],
                                        note: note.text,
                                      );
                                  if (dialogContext.mounted) Navigator.pop(dialogContext);
                                },
                                child: const Text('Simpan pembelian'),
                              ),
                            ],
                          )),
                        );
                        qty.dispose();
                        factor.dispose();
                        price.dispose();
                        note.dispose();
                      }
                    }

                    class _MovementTab extends StatelessWidget {
                      const _MovementTab({required this.state});
                      final WarungState state;

                      @override
                      Widget build(BuildContext context) {
                        final movements = state.rows('stock_movements');
                        final ingredients = {for (final item in state.rows('ingredients')) '${item['id']}': item};
                        if (movements.isEmpty) return const EmptyNotice('Belum ada catatan mutasi stok.');
                        return ListView.builder(
                          padding: const EdgeInsets.all(16),
                          itemCount: movements.length,
                          itemBuilder: (context, index) {
                            final item = movements[index];
                            final ingredient = ingredients['${item['ingredient_id']}'];
                            return Card(
                              child: ListTile(
                                leading: const Icon(Icons.swap_vert),
                                title: Text('${ingredient?['name'] ?? 'Bahan'} · ${item['movement_type']}'),
                                subtitle: Text('${item['note'] ?? ''} · ${displayDate('${item['created_at'] ?? ''}')}'),
                                trailing: Text(formatQuantity(Quantity.from(item['quantity']), '${ingredient?['base_unit'] ?? ''}')),
                              ),
                            );
                          },
                        );
                      }
                    }

                    class _MenuRecipeTab extends ConsumerWidget {
                      const _MenuRecipeTab({required this.state});
                      final WarungState state;

                      @override
                      Widget build(BuildContext context, WidgetRef ref) {
                        final menus = state.rows('menus');
                        final recipes = state.rows('menu_recipes');
                        return ListView(
                          padding: const EdgeInsets.all(16),
                          children: [
                            Row(children: [
                              const Expanded(child: SectionHeading('Menu & resep', subtitle: 'Atur harga jual, kategori, dan pemakaian bahan per porsi.')),
                              IconButton.filledTonal(
                                tooltip: 'Tambah kategori',
                                onPressed: () async {
                                  final name = await askText(context, title: 'Kategori menu', label: 'Nama kategori');
                                  if (name != null) await ref.read(warungControllerProvider.notifier).createMenuCategory(name);
                                },
                                icon: const Icon(Icons.create_new_folder_outlined),
                              ),
                              const SizedBox(width: 6),
                              FilledButton.icon(onPressed: () => _editMenu(context, ref, state), icon: const Icon(Icons.add), label: const Text('Menu')),
                            ]),
                            ...menus.map((menu) {
                              final recipe = recipes.where((row) => row['menu_id'] == menu['id']).toList();
                              return Card(
                                child: ExpansionTile(
                                  leading: const Icon(Icons.restaurant_menu),
                                  title: Text('${menu['name']}'),
                                  subtitle: Text('${moneyFromRow(menu, 'price')} · HPP ${moneyFromRow(menu, 'cost_estimate')} · ${recipe.length} bahan resep'),
                                  children: [
                                    ...recipe.map((item) {
                                      final ingredient = state.rows('ingredients').where((row) => row['id'] == item['ingredient_id']).firstOrNull;
                                      return ListTile(
                                        dense: true,
                                        title: Text('${ingredient?['name'] ?? 'Bahan dihapus'}'),
                                        subtitle: Text('${item['qty_required']} ${ingredient?['base_unit'] ?? ''}'),
                                        trailing: IconButton(
                                          tooltip: 'Hapus bahan resep',
                                          onPressed: () => ref.read(warungControllerProvider.notifier).deleteRecipe('${item['id']}'),
                                          icon: const Icon(Icons.delete_outline),
                                        ),
                                      );
                                    }),
                                    TextButton.icon(
                                      onPressed: () => _addRecipe(context, ref, state, menu),
                                      icon: const Icon(Icons.add),
                                      label: const Text('Tambah bahan resep'),
                                    ),
                                  ],
                                ),
                              );
                            }),
                          ],
                        );
                      }

                      Future<void> _editMenu(BuildContext context, WidgetRef ref, WarungState state, {Map<String, dynamic>? menu}) async {
                        final categories = state.rows('menu_categories');
                        if (categories.isEmpty) {
                          final name = await askText(context, title: 'Kategori pertama', label: 'Nama kategori');
                          if (name != null && name.trim().isNotEmpty) await ref.read(warungControllerProvider.notifier).createMenuCategory(name);
                          return;
                        }
                        final name = await askText(context, title: menu == null ? 'Tambah menu' : 'Ubah menu', label: 'Nama menu', initial: '${menu?['name'] ?? ''}');
                        if (name == null) return;
                        final price = await askMoney(context, 'Harga jual (Rp)', initial: '${Money.from(menu?['price']).wholeRupiah}');
                        if (price == null) return;
                        final cost = await askMoney(context, 'Estimasi HPP (Rp)', initial: '${Money.from(menu?['cost_estimate']).wholeRupiah}');
                        if (cost == null) return;
                        await ref.read(warungControllerProvider.notifier).saveMenu(
                              id: menu == null ? null : '${menu['id']}',
                              categoryId: '${menu?['category_id'] ?? categories.first['id']}',
                              name: name,
                              price: price,
                              cost: cost,
                              active: true,
                            );
                      }

                      Future<void> _addRecipe(BuildContext context, WidgetRef ref, WarungState state, Map<String, dynamic> menu) async {
                        final ingredients = state.rows('ingredients');
                        if (ingredients.isEmpty) return;
                        final selected = await showModalBottomSheet<String>(
                          context: context,
                          builder: (context) => SafeArea(
                            child: ListView(
                              shrinkWrap: true,
                              children: ingredients.map((item) => ListTile(
                                    title: Text('${item['name']}'),
                                    subtitle: Text('${item['base_unit']} · HPP ${moneyFromRow(item, 'average_cost')}'),
                                    onTap: () => Navigator.pop(context, '${item['id']}'),
                                  )).toList(),
                            ),
                          ),
                        );
                        if (selected == null) return;
                        final qty = await askText(context, title: 'Jumlah bahan per porsi', label: 'Jumlah', keyboardType: TextInputType.number);
                        if (qty != null) {
                          await ref.read(warungControllerProvider.notifier).addRecipe('${menu['id']}', selected, Quantity.from(qty));
                        }
                      }
                    }

                      class FinanceScreen extends StatelessWidget {
                        const FinanceScreen({required this.state, super.key});
                        final WarungState state;

                        @override
                        Widget build(BuildContext context) => DefaultTabController(
                              length: 4,
                              child: Column(children: [
                                const TabBar(
                                  isScrollable: true,
                                  tabs: [
                                    Tab(text: 'Saldo & mutasi'),
                                    Tab(text: 'Biaya & modal'),
                                    Tab(text: 'Settlement QRIS'),
                                    Tab(text: 'Tutup kas'),
                                  ],
                                ),
                                Expanded(
                                  child: TabBarView(children: [
                                    _AccountsTab(state: state),
                                    _ExpensesTab(state: state),
                                    _QrisTab(state: state),
                                    _CashClosingTab(state: state),
                                  ]),
                                ),
                              ]),
                            );
                      }

                      class _AccountsTab extends ConsumerWidget {
                        const _AccountsTab({required this.state});
                        final WarungState state;

                        @override
                        Widget build(BuildContext context, WidgetRef ref) {
                          final accounts = state.rows('account_balances');
                          final total = accounts.fold(Money.zero, (sum, account) => sum + Money.from(account['current_balance']));
                          final transactions = state.rows('cash_transactions');
                          return ListView(
                            padding: const EdgeInsets.all(16),
                            children: [
                              SurfaceCard(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                                const Text('TOTAL SALDO USAHA', style: TextStyle(color: Color(0xFF707870), fontSize: 12, fontWeight: FontWeight.w600)),
                                const SizedBox(height: 4),
                                Text(formatRupiah(total), style: Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.w700)),
                                const SizedBox(height: 12),
                                FilledButton.icon(
                                  onPressed: () => _transferDialog(context, ref, accounts),
                                  icon: const Icon(Icons.swap_horiz),
                                  label: const Text('Pindah saldo'),
                                ),
                              ])),
                              const SizedBox(height: 16),
                              const SectionHeading('Akun kas & bank'),
                              ...accounts.map((account) => Card(
                                    child: ListTile(
                                      leading: CircleAvatar(
                                        backgroundColor: const Color(0xFFFBEEE7),
                                        child: Icon(
                                          account['account_type'] == 'cash' ? Icons.payments_outlined : account['account_type'] == 'bank' ? Icons.account_balance_outlined : Icons.qr_code_2,
                                          color: const Color(0xFFC65B34),
                                        ),
                                      ),
                                      title: Text('${account['name']} · ${account['account_type']}'),
                                      subtitle: Text('Saldo awal ${moneyFromRow(account, 'opening_balance')}'),
                                      trailing: Text(moneyFromRow(account, 'current_balance'), style: const TextStyle(fontWeight: FontWeight.w700)),
                                    ),
                                  )),
                              const SizedBox(height: 16),
                              const SectionHeading('Catatan mutasi'),
                              if (transactions.isEmpty)
                                const EmptyNotice('Penjualan, biaya harian, pembelian, dan settlement akan tercatat di sini.')
                              else
                                ...transactions.map((transaction) => Card(
                                      child: ListTile(
                                        leading: const Icon(Icons.swap_vert),
                                        title: Text('${transaction['transaction_type']} · ${moneyFromRow(transaction, 'amount')}'),
                                        subtitle: Text('${transaction['note'] ?? ''} · ${displayDate('${transaction['transaction_date'] ?? ''}')}'),
                                      ),
                                    )),
                            ],
                          );
                        }

                        Future<void> _transferDialog(BuildContext context, WidgetRef ref, List<Map<String, dynamic>> accounts) async {
                          if (accounts.length < 2) return;
                          var from = '${accounts.first['account_id']}';
                          var to = '${accounts[1]['account_id']}';
                          final amount = TextEditingController();
                          final note = TextEditingController();
                          await showDialog<void>(
                            context: context,
                            builder: (context) => StatefulBuilder(builder: (context, setState) => AlertDialog(
                              title: const Text('Pindah saldo antar akun'),
                              content: Column(mainAxisSize: MainAxisSize.min, children: [
                                DropdownButtonFormField<String>(
                                  value: from,
                                  decoration: const InputDecoration(labelText: 'Dari akun'),
                                  items: accounts.map((row) => DropdownMenuItem(value: '${row['account_id']}', child: Text('${row['name']}'))).toList(),
                                  onChanged: (value) => setState(() => from = value ?? from),
                                ),
                                const SizedBox(height: 8),
                                DropdownButtonFormField<String>(
                                  value: to,
                                  decoration: const InputDecoration(labelText: 'Ke akun'),
                                  items: accounts.map((row) => DropdownMenuItem(value: '${row['account_id']}', child: Text('${row['name']}'))).toList(),
                                  onChanged: (value) => setState(() => to = value ?? to),
                                ),
                                const SizedBox(height: 8),
                                TextField(controller: amount, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Nominal (Rp)')),
                                const SizedBox(height: 8),
                                TextField(controller: note, decoration: const InputDecoration(labelText: 'Catatan')),
                              ]),
                              actions: [
                                TextButton(onPressed: () => Navigator.pop(context), child: const Text('Batal')),
                                FilledButton(
                                  onPressed: () async {
                                    await ref.read(warungControllerProvider.notifier).transferCash(from, to, Money.from(amount.text), note.text);
                                    if (context.mounted) Navigator.pop(context);
                                  },
                                  child: const Text('Simpan transfer'),
                                ),
                              ],
                            )),
                          );
                          amount.dispose();
                          note.dispose();
                        }
                      }

                      class _ExpensesTab extends ConsumerWidget {
                        const _ExpensesTab({required this.state});
                        final WarungState state;

                        @override
                        Widget build(BuildContext context, WidgetRef ref) {
                          final expenses = state.rows('expenses');
                          return ListView(
                            padding: const EdgeInsets.all(16),
                            children: [
                              Row(children: [
                                const Expanded(child: SectionHeading('Biaya & modal', subtitle: 'Pengeluaran operasional, tambahan modal, dan prive owner.')),
                                FilledButton.icon(onPressed: () => _newExpense(context, ref, state), icon: const Icon(Icons.add), label: const Text('Catat')),
                              ]),
                              if (expenses.isEmpty)
                                const EmptyNotice('Belum ada catatan biaya atau modal.')
                              else
                                ...expenses.map((expense) {
                                  final category = state.rows('expense_categories').where((row) => row['id'] == expense['expense_category_id']).firstOrNull;
                                  return Card(
                                    child: ListTile(
                                      leading: const Icon(Icons.receipt_long_outlined),
                                      title: Text('${category?['name'] ?? 'Pengeluaran'} · ${moneyFromRow(expense, 'amount')}'),
                                      subtitle: Text('${displayDate('${expense['expense_date']}')} · ${expense['note'] ?? ''}'),
                                      trailing: Text('${expense['payment_status'] ?? 'paid'}'),
                                    ),
                                  );
                                }),
                            ],
                          );
                        }

                        Future<void> _newExpense(BuildContext context, WidgetRef ref, WarungState state) async {
                          final categories = state.rows('expense_categories').where((row) => row['is_active'] != false).toList();
                          if (categories.isEmpty) return;
                          final category = await showModalBottomSheet<Map<String, dynamic>>(
                            context: context,
                            builder: (context) => SafeArea(
                              child: ListView(
                                shrinkWrap: true,
                                children: [
                                  const ListTile(title: Text('Pilih kategori biaya')),
                                  ...categories.map((row) => ListTile(
                                        title: Text('${row['name']}'),
                                        subtitle: Text('${row['accounting_type']}'),
                                        onTap: () => Navigator.pop(context, row),
                                      )),
                                ],
                              ),
                            ),
                          );
                          if (category == null) return;
                          final amount = await askMoney(context, 'Nominal transaksi (Rp)');
                          if (amount == null) return;
                          final note = await askText(context, title: 'Catatan transaksi', label: 'Keterangan');
                          if (note == null) return;
                          final account = state.rows('account_balances').where((row) => row['account_type'] == 'cash').firstOrNull;
                          await ref.read(warungControllerProvider.notifier).postExpense(
                                categoryId: '${category['id']}',
                                amount: amount,
                                method: 'cash',
                                accountId: account == null ? null : '${account['account_id']}',
                                note: note,
                              );
                        }
                      }

                      class _QrisTab extends ConsumerWidget {
                        const _QrisTab({required this.state});
                        final WarungState state;

                        @override
                        Widget build(BuildContext context, WidgetRef ref) {
                          final accounts = state.rows('account_balances');
                          final qris = accounts.where((row) => row['account_type'] == 'qris_clearing').firstOrNull;
                          final settlements = state.rows('qris_settlements');
                          return ListView(
                            padding: const EdgeInsets.all(16),
                            children: [
                              if (qris != null)
                                MetricCard(
                                  title: 'QRIS belum cair',
                                  value: moneyFromRow(qris, 'current_balance'),
                                  icon: Icons.qr_code_2,
                                  caption: 'Saldo menunggu settlement',
                                ),
                              const SizedBox(height: 12),
                              FilledButton.icon(
                                onPressed: qris == null ? null : () => _settle(context, ref, accounts, qris),
                                icon: const Icon(Icons.account_balance),
                                label: const Text('Cairkan ke rekening'),
                              ),
                              const SizedBox(height: 20),
                              const SectionHeading('Riwayat settlement'),
                              if (settlements.isEmpty)
                                const EmptyNotice('Belum ada settlement QRIS.')
                              else
                                ...settlements.map((item) => Card(
                                      child: ListTile(
                                        leading: const Icon(Icons.payments_outlined),
                                        title: Text('${moneyFromRow(item, 'gross_amount')} · biaya ${moneyFromRow(item, 'fee_amount')}'),
                                        subtitle: Text('${displayDate('${item['settlement_date']}')} · ${item['reference_number'] ?? ''}'),
                                        trailing: Text(moneyFromRow(item, 'net_amount'), style: const TextStyle(fontWeight: FontWeight.w700)),
                                      ),
                                    )),
                            ],
                          );
                        }

                        Future<void> _settle(BuildContext context, WidgetRef ref, List<Map<String, dynamic>> accounts, Map<String, dynamic> qris) async {
                          final destinations = accounts.where((row) => row['account_type'] != 'qris_clearing').toList();
                          if (destinations.isEmpty) return;
                          final gross = await askMoney(context, 'Nominal bruto QRIS (Rp)', initial: '${Money.from(qris['current_balance']).wholeRupiah}');
                          if (gross == null) return;
                          final fee = await askMoney(context, 'Potongan MDR (Rp)', initial: '0');
                          if (fee == null) return;
                          final reference = await askText(context, title: 'Referensi settlement', label: 'Nomor referensi (opsional)');
                          if (reference == null) return;
                          await ref.read(warungControllerProvider.notifier).settleQris(
                                sourceId: '${qris['account_id']}',
                                destinationId: '${destinations.first['account_id']}',
                                gross: gross,
                                fee: fee,
                                reference: reference,
                                note: '',
                              );
                        }
                      }

                      class _CashClosingTab extends ConsumerWidget {
                        const _CashClosingTab({required this.state});
                        final WarungState state;

                        @override
                        Widget build(BuildContext context, WidgetRef ref) {
                          final closings = state.rows('cash_closings');
                          final cash = state.rows('account_balances').where((row) => row['account_type'] == 'cash').firstOrNull;
                          return ListView(
                            padding: const EdgeInsets.all(16),
                            children: [
                              const SectionHeading('Tutup kas harian', subtitle: 'Hitung uang fisik dan catat selisih untuk audit.'),
                              if (cash != null) ...[
                                MetricCard(title: 'Saldo kas tercatat', value: moneyFromRow(cash, 'current_balance'), icon: Icons.point_of_sale_outlined),
                                const SizedBox(height: 12),
                                FilledButton.icon(
                                  onPressed: () async {
                                    final actual = await askMoney(context, 'Kas aktual di laci (Rp)', initial: '${Money.from(cash['current_balance']).wholeRupiah}');
                                    if (actual == null) return;
                                    final note = await askText(context, title: 'Catatan tutup kas', label: 'Alasan selisih (jika ada)');
                                    if (note == null) return;
                                    await ref.read(warungControllerProvider.notifier).closeCashDay(actual, note);
                                  },
                                  icon: const Icon(Icons.lock_clock),
                                  label: const Text('Simpan tutup kas'),
                                ),
                              ],
                              const SizedBox(height: 20),
                              const SectionHeading('Riwayat tutup kas'),
                              if (closings.isEmpty)
                                const EmptyNotice('Belum ada tutup kas.')
                              else
                                ...closings.map((item) => Card(
                                      child: ListTile(
                                        leading: const Icon(Icons.event_available_outlined),
                                        title: Text(displayDate('${item['business_date']}')),
                                        subtitle: Text('Ekspektasi ${moneyFromRow(item, 'expected_cash')} · Aktual ${moneyFromRow(item, 'actual_cash')}'),
                                        trailing: Text(moneyFromRow(item, 'difference'), style: const TextStyle(fontWeight: FontWeight.w700)),
                                      ),
                                    )),
                            ],
                          );
                        }
                      }

                      class ReportsScreen extends ConsumerWidget {
                        const ReportsScreen({required this.state, super.key});
                        final WarungState state;

                        @override
                        Widget build(BuildContext context, WidgetRef ref) {
                          final report = state.rows('period_report').firstOrNull ?? const <String, dynamic>{};
                          final controller = ref.read(warungControllerProvider.notifier);
                          final topMenus = report['top_menus'] is List ? report['top_menus'] as List : const [];
                          final bars = [
                            ('Penjualan', Money.from(report['net_sales'])),
                            ('Modal bahan', Money.from(report['cogs_total'])),
                            ('Biaya', Money.from(report['operating_expenses'])),
                            ('Laba', Money.from(report['operating_profit'])),
                          ];
                          final maxAmount = bars.map((item) => item.$2.wholeRupiah.abs()).fold<int>(1, (a, b) => a > b ? a : b);
                          return ListView(
                            padding: const EdgeInsets.all(16),
                            children: [
                              Row(children: [
                                const Expanded(child: SectionHeading('Laporan usaha', subtitle: 'Laba rugi, arus kas, audit, dan ekspor data.')),
                                IconButton(
                                  tooltip: 'Pengaturan usaha',
                                  onPressed: () => _editSettings(context, ref, state),
                                  icon: const Icon(Icons.settings_outlined),
                                ),
                                PopupMenuButton<String>(
                                  tooltip: 'Ekspor',
                                  onSelected: (value) async {
                                    final csv = value == 'sales'
                                        ? FinancialEngine.salesCsv(state.rows('sales'))
                                        : _summaryCsv(report);
                                    await Share.share(csv, subject: 'Laporan WarungKu CSV');
                                  },
                                  itemBuilder: (_) => const [
                                    PopupMenuItem(value: 'sales', child: Text('Ekspor transaksi CSV')),
                                    PopupMenuItem(value: 'summary', child: Text('Ekspor ringkasan CSV')),
                                  ],
                                ),
                              ]),
                              SegmentedButton<ReportPeriod>(
                                segments: const [
                                  ButtonSegment(value: ReportPeriod.today, label: Text('Hari ini')),
                                  ButtonSegment(value: ReportPeriod.week, label: Text('7 hari')),
                                  ButtonSegment(value: ReportPeriod.month, label: Text('Bulan ini')),
                                ],
                                selected: {state.selectedPeriod},
                                onSelectionChanged: (selection) => controller.setReportPeriod(selection.first),
                              ),
                              const SizedBox(height: 14),
                              Card(
                                color: const Color(0xFFC65B34),
                                child: Padding(
                                  padding: const EdgeInsets.all(18),
                                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                                    Text(
                                      report['cogs_is_estimated'] == true ? 'PERKIRAAN LABA BERSIH' : 'LABA BERSIH USAHA',
                                      style: const TextStyle(color: Colors.white70, fontWeight: FontWeight.w600, fontSize: 12),
                                    ),
                                    const SizedBox(height: 5),
                                    Text(moneyFromRow(report, 'operating_profit'), style: const TextStyle(color: Colors.white, fontSize: 28, fontWeight: FontWeight.w700)),
                                    const SizedBox(height: 4),
                                    Text('${displayDate('${report['start_date'] ?? ''}')} — ${displayDate('${report['end_date'] ?? ''}')}', style: const TextStyle(color: Colors.white70)),
                                    const SizedBox(height: 12),
                                    Text('${report['cogs_source_label'] ?? 'HPP perkiraan'} · ${report['tx_count'] ?? 0} transaksi · ${report['void_count'] ?? 0} void', style: const TextStyle(color: Colors.white)),
                                  ]),
                                ),
                              ),
                              const SizedBox(height: 16),
                              const SectionHeading('Penjualan & biaya'),
                              SurfaceCard(
                                child: Column(children: bars.map((bar) {
                                  final ratio = bar.$2.wholeRupiah.abs() / maxAmount;
                                  return Padding(
                                    padding: const EdgeInsets.symmetric(vertical: 8),
                                    child: Row(children: [
                                      SizedBox(width: 92, child: Text(bar.$1, style: const TextStyle(fontSize: 12))),
                                      Expanded(
                                        child: ClipRRect(
                                          borderRadius: BorderRadius.circular(4),
                                          child: LinearProgressIndicator(
                                            minHeight: 12,
                                            value: ratio,
                                            backgroundColor: const Color(0xFFF1F0EC),
                                            color: bar.$1 == 'Laba' ? const Color(0xFF15803D) : const Color(0xFFC65B34),
                                          ),
                                        ),
                                      ),
                                      const SizedBox(width: 10),
                                      SizedBox(width: 112, child: Text(formatRupiah(bar.$2), textAlign: TextAlign.end, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 12))),
                                    ]),
                                  );
                                }).toList()),
                              ),
                              const SizedBox(height: 16),
                              const SectionHeading('Ringkasan kas'),
                              LayoutBuilder(builder: (context, constraints) {
                                final columns = constraints.maxWidth > 650 ? 2 : 1;
                                final width = (constraints.maxWidth - 10 * (columns - 1)) / columns;
                                final metrics = [
                                  ('Kas masuk', 'cash_in', Icons.south_west),
                                  ('Kas keluar', 'cash_out', Icons.north_east),
                                  ('Arus kas bersih', 'net_cash_flow', Icons.account_balance_wallet_outlined),
                                  ('Tambah modal owner', 'owner_equity_in', Icons.add_circle_outline),
                                  ('Prive owner', 'owner_draw_out', Icons.remove_circle_outline),
                                ];
                                return Wrap(
                                  spacing: 10,
                                  runSpacing: 10,
                                  children: metrics.map((item) => SizedBox(
                                    width: width,
                                    child: MetricCard(title: item.$1, value: moneyFromRow(report, item.$2), icon: item.$3),
                                  )).toList(),
                                );
                              }),
                              const SizedBox(height: 16),
                              const SectionHeading('Menu terlaris'),
                              if (topMenus.isEmpty)
                                const EmptyNotice('Belum ada data menu terlaris untuk periode ini.')
                              else
                                ...topMenus.map((row) => Card(
                                      child: ListTile(
                                        leading: const Icon(Icons.restaurant_menu),
                                        title: Text('${row['name']}'),
                                        subtitle: Text('${row['qty_sold'] ?? 0} terjual'),
                                        trailing: Text(formatRupiah(Money.from(row['revenue']))),
                                      ),
                                    )),
                              const SizedBox(height: 16),
                              const SectionHeading('Aktivitas audit'),
                              ...state.rows('audit_logs').take(12).map((log) => Card(
                                    child: ListTile(
                                      dense: true,
                                      leading: const Icon(Icons.history),
                                      title: Text('${log['action']} · ${log['entity_type']}'),
                                      subtitle: Text('${log['new_value'] ?? ''} · ${displayDate('${log['created_at'] ?? ''}')}'),
                                    ),
                                  )),
                            ],
                          );
                        }

                        String _summaryCsv(Map<String, dynamic> report) {
                          final rows = <List<Object?>>[
                            ['Section', 'Metric', 'Value', 'Note'],
                            ['Laba Rugi', 'Periode', '${report['start_date']} s/d ${report['end_date']}', ''],
                            ['Laba Rugi', 'Omzet Kotor', report['gross_sales'], ''],
                            ['Laba Rugi', 'Diskon', report['discounts'], ''],
                            ['Laba Rugi', 'Omzet Bersih', report['net_sales'], '${report['tx_count']} transaksi'],
                            ['Laba Rugi', 'HPP', report['cogs_total'], report['cogs_source_label']],
                            ['Laba Rugi', 'Laba Operasional', report['operating_profit'], ''],
                            ['Arus Kas', 'Kas Masuk', report['cash_in'], ''],
                            ['Arus Kas', 'Kas Keluar', report['cash_out'], ''],
                          ];
                          return '${rows.map((row) => row.map(csvCell).join(',')).join('\n')}\n';
                        }

                        Future<void> _editSettings(BuildContext context, WidgetRef ref, WarungState state) async {
                          final settings = state.rows('business_settings').firstOrNull;
                          if (settings == null) return;
                          final name = await askText(context, title: 'Nama usaha', label: 'Nama warung', initial: '${settings['business_name']}');
                          if (name == null) return;
                          final address = await askText(context, title: 'Alamat usaha', label: 'Alamat', initial: '${settings['business_address'] ?? ''}');
                          if (address == null) return;
                          final autoDeduct = await showDialog<bool>(
                            context: context,
                            builder: (context) => AlertDialog(
                              title: const Text('Pemakaian stok otomatis'),
                              content: const Text('Aktifkan pemotongan bahan resep secara otomatis setiap penjualan?'),
                              actions: [
                                TextButton(onPressed: () => Navigator.pop(context, null), child: const Text('Batal')),
                                TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Nonaktif')),
                                FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Aktif')),
                              ],
                            ),
                          );
                          if (autoDeduct == null) return;
                          await ref.read(warungControllerProvider.notifier).updateBusinessSettings(name, address, autoDeduct);
                        }
                      }
