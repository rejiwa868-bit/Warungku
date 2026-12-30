import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/design_system/widgets.dart';
import '../../../core/values.dart';
import '../../../app/application/warung_controller.dart';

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
