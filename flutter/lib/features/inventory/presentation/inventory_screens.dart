import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../app/application/warung_controller.dart';
import '../../../core/design_system/warung_tokens.dart';
import '../../../core/design_system/widgets.dart';
import '../../../core/values.dart';

class InventoryScreen extends StatelessWidget {
  const InventoryScreen({required this.state, super.key});
  final WarungState state;

  @override
  Widget build(BuildContext context) => DefaultTabController(
        length: 4,
        child: Column(
          children: [
            const Material(
              color: WarungTokens.surface,
              child: TabBar(
                isScrollable: true,
                tabAlignment: TabAlignment.start,
                tabs: [
                  Tab(text: 'Stok'),
                  Tab(text: 'Belanja'),
                  Tab(text: 'Mutasi'),
                  Tab(text: 'Menu & Resep'),
                ],
              ),
            ),
            Expanded(
              child: TabBarView(
                children: [
                  _StockTab(state: state),
                  _PurchaseTab(state: state),
                  _MovementTab(state: state),
                  _MenuRecipeTab(state: state),
                ],
              ),
            ),
          ],
        ),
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
    final allIngredients = state.rows('ingredients');
    final lowCount = allIngredients.where((row) {
      return Quantity.from(row['current_stock']) <= Quantity.from(row['minimum_stock']);
    }).length;
    final ingredients = allIngredients.where((row) {
      final low = Quantity.from(row['current_stock']) <= Quantity.from(row['minimum_stock']);
      return '${row['name']}'.toLowerCase().contains(_search.text.toLowerCase()) && (!_lowOnly || low);
    }).toList();

    return ResponsiveContent(
      child: Column(
        children: [
          PosSection(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 12),
            child: Column(
              children: [
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _search,
                        onChanged: (_) => setState(() {}),
                        decoration: const InputDecoration(
                          prefixIcon: Icon(Icons.search, size: 20, color: WarungTokens.muted),
                          hintText: 'Cari bahan baku...',
                        ),
                      ),
                    ),
                    const SizedBox(width: 8),
                    FilledButton.icon(
                      onPressed: () => _editIngredient(context, state),
                      icon: const Icon(Icons.add, size: 18),
                      label: const Text('Bahan'),
                    ),
                  ],
                ),
                const SizedBox(height: 10),
                Row(
                  children: [
                    ChoiceChip(
                      label: Text('Semua (${allIngredients.length})'),
                      selected: !_lowOnly,
                      onSelected: (_) => setState(() => _lowOnly = false),
                    ),
                    const SizedBox(width: 8),
                    ChoiceChip(
                      label: Text('Menipis ($lowCount)'),
                      selected: _lowOnly,
                      onSelected: (value) => setState(() => _lowOnly = value),
                    ),
                  ],
                ),
              ],
            ),
          ),
          Expanded(
            child: ingredients.isEmpty
                ? const EmptyNotice('Tidak ada bahan yang cocok.', icon: Icons.inventory_2_outlined)
                : ColoredBox(
                    color: WarungTokens.surface,
                    child: ListView.separated(
                      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 6),
                      itemCount: ingredients.length,
                      separatorBuilder: (_, __) => const Divider(),
                      itemBuilder: (context, index) {
                        final item = ingredients[index];
                        final current = Quantity.from(item['current_stock']);
                        final minimum = Quantity.from(item['minimum_stock']);
                        final low = current <= minimum;
                        final ratio = minimum > Quantity.zero
                            ? (current.units / (minimum.units * 2)).clamp(0.0, 1.0)
                            : 1.0;
                        return Padding(
                          padding: const EdgeInsets.symmetric(vertical: 12),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Row(
                                children: [
                                  Expanded(
                                    child: Column(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      children: [
                                        Text('${item['name']}', style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                                        const SizedBox(height: 2),
                                        Text(
                                          'Modal rata-rata ${moneyFromRow(item, 'average_cost')} / ${item['base_unit']}',
                                          style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                                        ),
                                      ],
                                    ),
                                  ),
                                  Column(
                                    crossAxisAlignment: CrossAxisAlignment.end,
                                    children: [
                                      Text(
                                        formatQuantity(current, '${item['base_unit']}'),
                                        style: WarungTokens.moneySmallStyle(
                                          color: low ? WarungTokens.warning : WarungTokens.ink,
                                          weight: FontWeight.w600,
                                        ),
                                      ),
                                      Text(
                                        low
                                            ? 'Batas ${formatQuantity(minimum, '${item['base_unit']}')} • Perlu beli'
                                            : 'Batas ${formatQuantity(minimum, '${item['base_unit']}')}',
                                        style: TextStyle(fontSize: 11, color: low ? WarungTokens.warning : WarungTokens.muted),
                                      ),
                                    ],
                                  ),
                                ],
                              ),
                              const SizedBox(height: 8),
                              ClipRRect(
                                borderRadius: BorderRadius.circular(2),
                                child: LinearProgressIndicator(
                                  minHeight: 4,
                                  value: ratio,
                                  backgroundColor: WarungTokens.subtleBg,
                                  color: low ? WarungTokens.warning : WarungTokens.positive,
                                ),
                              ),
                              const SizedBox(height: 6),
                              Row(
                                mainAxisAlignment: MainAxisAlignment.end,
                                children: [
                                  IconButton(
                                    tooltip: 'Ubah ${item['name']}',
                                    onPressed: () => _editIngredient(context, state, item: item),
                                    icon: const Icon(Icons.edit_outlined, size: 18, color: WarungTokens.inkSecondary),
                                  ),
                                  OutlinedButton(
                                    onPressed: () => _adjustStock(context, controller, item),
                                    child: const Text('Sesuaikan'),
                                  ),
                                ],
                              ),
                            ],
                          ),
                        );
                      },
                    ),
                  ),
          ),
        ],
      ),
    );
  }

  Future<void> _editIngredient(BuildContext context, WarungState state, {Map<String, dynamic>? item}) async {
    final categories = state.rows('ingredient_categories');
    final initialCategory = '${item?['category_id'] ?? categories.firstOrNull?['id'] ?? ''}';
    final category = categories.where((row) => row['id'] == initialCategory).firstOrNull ?? categories.firstOrNull;
    if (category == null) return;
    final name = await askText(context, title: item == null ? 'Tambah Bahan Baku' : 'Ubah Bahan Baku', label: 'Nama bahan', initial: '${item?['name'] ?? ''}');
    if (name == null || !context.mounted) return;
    final unit = await askText(context, title: 'Satuan Dasar', label: 'Contoh: kg, liter, potong', initial: '${item?['base_unit'] ?? 'kg'}');
    if (unit == null || !context.mounted) return;
    final minimum = await askText(context, title: 'Batas Stok Minimum', label: 'Jumlah', initial: '${item?['minimum_stock'] ?? '0'}', keyboardType: TextInputType.number);
    if (minimum == null || !context.mounted) return;
    final cost = await askMoney(context, 'Modal Rata-Rata per Satuan', initial: '${Money.from(item?['average_cost']).wholeRupiah}');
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
      'opening': 'Stok Awal',
      'adjustment_in': 'Tambah Koreksi',
      'usage': 'Pemakaian Dapur',
      'waste': 'Rusak / Terbuang',
      'adjustment_out': 'Kurangi Koreksi',
    };
    var type = 'usage';
    final qty = TextEditingController();
    final note = TextEditingController();
    await showDialog<void>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          title: Text('Sesuaikan · ${item['name']}'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              DropdownButtonFormField<String>(
                value: type,
                decoration: const InputDecoration(labelText: 'Jenis Mutasi'),
                items: types.entries.map((entry) => DropdownMenuItem(value: entry.key, child: Text(entry.value))).toList(),
                onChanged: (value) => setDialogState(() => type = value ?? type),
              ),
              const SizedBox(height: 10),
              TextField(
                controller: qty,
                keyboardType: TextInputType.number,
                decoration: InputDecoration(labelText: 'Jumlah (${item['base_unit']})'),
              ),
              const SizedBox(height: 10),
              TextField(
                controller: note,
                decoration: const InputDecoration(labelText: 'Alasan Penyesuaian (Wajib)'),
              ),
            ],
          ),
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
        ),
      ),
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
    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          PosSection(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
            child: SectionHeading(
              'Belanja Bahan',
              subtitle: 'Pembelian masuk menambah stok dan memperbarui modal rata-rata.',
              trailing: FilledButton.icon(
                onPressed: () => _createPurchase(context, ref, state),
                icon: const Icon(Icons.add, size: 18),
                label: const Text('Catat Belanja'),
              ),
            ),
          ),
          const SizedBox(height: 12),
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
            child: purchases.isEmpty
                ? const EmptyNotice('Belum ada pembelian bahan.', icon: Icons.shopping_bag_outlined)
                : Column(
                    children: [
                      for (var i = 0; i < purchases.length; i++) ...[
                        ListTile(
                          contentPadding: const EdgeInsets.symmetric(vertical: 4),
                          title: Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Expanded(
                                child: Text(
                                  '${purchases[i]['supplier_name'] ?? 'Pemasok Umum'}',
                                  style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14),
                                ),
                              ),
                              StatusTag(
                                label: paymentStatusLabel('${purchases[i]['payment_status'] ?? 'paid'}'),
                                color: purchases[i]['payment_status'] == 'unpaid' ? WarungTokens.warning : WarungTokens.positive,
                                background: purchases[i]['payment_status'] == 'unpaid' ? WarungTokens.warningSoft : WarungTokens.positiveSoft,
                              ),
                            ],
                          ),
                          subtitle: Text(
                            '${purchases[i]['purchase_number']} • ${displayDate('${purchases[i]['purchase_date']}')}',
                            style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                          ),
                          trailing: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Text(moneyFromRow(purchases[i], 'total_amount'), style: WarungTokens.moneySmallStyle(weight: FontWeight.w600)),
                              if (purchases[i]['payment_status'] == 'unpaid')
                                TextButton(
                                  onPressed: () async {
                                    final account = state.rows('account_balances').firstOrNull;
                                    if (account != null) {
                                      await ref.read(warungControllerProvider.notifier).settlePurchasePayable(
                                            '${purchases[i]['id']}',
                                            '${account['account_id']}',
                                            'Pelunasan tempo belanja',
                                          );
                                    }
                                  },
                                  child: const Text('Lunasi', style: TextStyle(color: WarungTokens.accent)),
                                ),
                            ],
                          ),
                        ),
                        if (i < purchases.length - 1) const Divider(),
                      ],
                    ],
                  ),
          ),
        ],
      ),
    );
  }

  Future<void> _createPurchase(BuildContext context, WidgetRef ref, WarungState state) async {
    final ingredients = state.rows('ingredients');
    if (ingredients.isEmpty) return;
    final supplier = await askText(context, title: 'Catat Belanja Bahan', label: 'Nama pemasok / pasar');
    if (supplier == null || supplier.trim().isEmpty || !context.mounted) return;
    String ingredientId = '${ingredients.first['id']}';
    String paymentStatus = 'paid';
    final qty = TextEditingController(text: '1');
    final factor = TextEditingController(text: '1');
    final price = TextEditingController();
    final note = TextEditingController();
    final paidAccount = state.rows('account_balances').where((row) => row['account_type'] == 'cash').firstOrNull;
    await showDialog<void>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setState) => AlertDialog(
          title: Text('Belanja · $supplier'),
          content: SizedBox(
            width: 430,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  DropdownButtonFormField<String>(
                    value: ingredientId,
                    decoration: const InputDecoration(labelText: 'Bahan Baku'),
                    items: ingredients.map((row) => DropdownMenuItem(value: '${row['id']}', child: Text('${row['name']}'))).toList(),
                    onChanged: (value) => setState(() => ingredientId = value ?? ingredientId),
                  ),
                  const SizedBox(height: 8),
                  TextField(controller: qty, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Jumlah Beli')),
                  const SizedBox(height: 8),
                  TextField(controller: factor, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Konversi ke Satuan Dasar')),
                  const SizedBox(height: 8),
                  TextField(controller: price, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Harga per Satuan (Rp)')),
                  const SizedBox(height: 8),
                  DropdownButtonFormField<String>(
                    value: paymentStatus,
                    decoration: const InputDecoration(labelText: 'Pembayaran'),
                    items: const [
                      DropdownMenuItem(value: 'paid', child: Text('Lunas')),
                      DropdownMenuItem(value: 'unpaid', child: Text('Tempo / Utang')),
                    ],
                    onChanged: (value) => setState(() => paymentStatus = value ?? 'paid'),
                  ),
                  const SizedBox(height: 8),
                  TextField(controller: note, decoration: const InputDecoration(labelText: 'Catatan (opsional)')),
                ],
              ),
            ),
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
                        },
                      ],
                      note: note.text,
                    );
                if (dialogContext.mounted) Navigator.pop(dialogContext);
              },
              child: const Text('Simpan Belanja'),
            ),
          ],
        ),
      ),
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
    if (movements.isEmpty) {
      return const EmptyNotice('Belum ada catatan mutasi stok.', icon: Icons.history);
    }
    return ResponsiveContent(
      child: ColoredBox(
        color: WarungTokens.surface,
        child: ListView.separated(
          padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
          itemCount: movements.length,
          separatorBuilder: (_, __) => const Divider(),
          itemBuilder: (context, index) {
            final item = movements[index];
            final ingredient = ingredients['${item['ingredient_id']}'];
            final qty = Quantity.from(item['quantity']);
            final positive = qty > Quantity.zero;
            return ListTile(
              contentPadding: EdgeInsets.zero,
              title: Text('${ingredient?['name'] ?? 'Bahan'}', style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
              subtitle: Text(
                '${stockMovementLabel('${item['movement_type']}')} • ${displayTimestamp(item['created_at']?.toString())}'
                '${'${item['note'] ?? ''}'.isNotEmpty ? '\n${item['note']}' : ''}',
                style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
              ),
              trailing: Text(
                '${positive ? '+' : ''}${formatQuantity(qty, '${ingredient?['base_unit'] ?? ''}')}',
                style: WarungTokens.moneySmallStyle(
                  color: positive ? WarungTokens.positive : WarungTokens.negative,
                  weight: FontWeight.w600,
                ),
              ),
            );
          },
        ),
      ),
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
    final categories = {
      for (final cat in state.rows('menu_categories')) '${cat['id']}': '${cat['name']}',
    };
    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          PosSection(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
            child: SectionHeading(
              'Daftar Menu (${menus.length})',
              subtitle: 'Harga jual, modal resep, dan margin per porsi.',
              trailing: Wrap(
                spacing: 8,
                children: [
                  OutlinedButton(
                    onPressed: () async {
                      final name = await askText(context, title: 'Kategori Menu Baru', label: 'Nama kategori');
                      if (name != null) await ref.read(warungControllerProvider.notifier).createMenuCategory(name);
                    },
                    child: const Text('Kategori'),
                  ),
                  FilledButton.icon(
                    onPressed: () => _editMenu(context, ref, state),
                    icon: const Icon(Icons.add, size: 18),
                    label: const Text('Menu'),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 12),
          ColoredBox(
            color: WarungTokens.surface,
            child: Column(
              children: [
                for (var i = 0; i < menus.length; i++) ...[
                  Builder(
                    builder: (context) {
                      final menu = menus[i];
                      final recipe = recipes.where((row) => row['menu_id'] == menu['id']).toList();
                      final price = Money.from(menu['price']);
                      final cost = Money.from(menu['cost_estimate']);
                      final margin = price - cost;
                      final marginPct = price.wholeRupiah > 0 ? ((margin.wholeRupiah / price.wholeRupiah) * 100).round() : 0;
                      final photo = menuPhotoAsset(
                        categoryId: '${menu['category_id'] ?? ''}',
                        categoryName: categories['${menu['category_id']}'],
                        menuName: '${menu['name'] ?? ''}',
                      );
                      return ExpansionTile(
                        leading: ClipRRect(
                          borderRadius: BorderRadius.circular(8),
                          child: Image.asset(photo, width: 48, height: 48, fit: BoxFit.cover),
                        ),
                        title: Text('${menu['name']}', style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                        subtitle: Text(
                          'Jual ${formatRupiah(price)} • Margin ${formatRupiah(margin)} ($marginPct%) • ${recipe.length} bahan',
                          style: WarungTokens.moneySmallStyle(color: WarungTokens.inkSecondary),
                        ),
                        children: [
                          for (final item in recipe)
                            Builder(
                              builder: (context) {
                                final ingredient = state.rows('ingredients').where((row) => row['id'] == item['ingredient_id']).firstOrNull;
                                return ListTile(
                                  dense: true,
                                  title: Text('${ingredient?['name'] ?? 'Bahan dihapus'}'),
                                  subtitle: Text('${item['qty_required']} ${ingredient?['base_unit'] ?? ''}'),
                                  trailing: IconButton(
                                    tooltip: 'Hapus bahan resep',
                                    onPressed: () => ref.read(warungControllerProvider.notifier).deleteRecipe('${item['id']}'),
                                    icon: const Icon(Icons.delete_outline, size: 18),
                                  ),
                                );
                              },
                            ),
                          Padding(
                            padding: const EdgeInsets.only(bottom: 8),
                            child: Row(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                TextButton.icon(
                                  onPressed: () => _addRecipe(context, ref, state, menu),
                                  icon: const Icon(Icons.add, size: 18),
                                  label: const Text('Tambah Komposisi'),
                                ),
                                TextButton.icon(
                                  onPressed: () => _editMenu(context, ref, state, menu: menu),
                                  icon: const Icon(Icons.edit_outlined, size: 18),
                                  label: const Text('Ubah Menu'),
                                ),
                              ],
                            ),
                          ),
                        ],
                      );
                    },
                  ),
                  if (i < menus.length - 1) const Divider(),
                ],
              ],
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _editMenu(BuildContext context, WidgetRef ref, WarungState state, {Map<String, dynamic>? menu}) async {
    final categories = state.rows('menu_categories');
    if (categories.isEmpty) {
      final name = await askText(context, title: 'Kategori Pertama', label: 'Nama kategori');
      if (name != null && name.trim().isNotEmpty) {
        await ref.read(warungControllerProvider.notifier).createMenuCategory(name);
      }
      return;
    }
    final name = await askText(context, title: menu == null ? 'Tambah Menu Baru' : 'Ubah Menu', label: 'Nama menu', initial: '${menu?['name'] ?? ''}');
    if (name == null || !context.mounted) return;
    final price = await askMoney(context, 'Harga Jual (Rp)', initial: '${Money.from(menu?['price']).wholeRupiah}');
    if (price == null || !context.mounted) return;
    final cost = await askMoney(context, 'Perkiraan Modal per Porsi (Rp)', initial: '${Money.from(menu?['cost_estimate']).wholeRupiah}');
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
          children: ingredients
              .map((item) => ListTile(
                    title: Text('${item['name']}'),
                    subtitle: Text('${item['base_unit']} • Modal ${moneyFromRow(item, 'average_cost')}'),
                    onTap: () => Navigator.pop(context, '${item['id']}'),
                  ))
              .toList(),
        ),
      ),
    );
    if (selected == null || !context.mounted) return;
    final qty = await askText(context, title: 'Takaran Bahan per Porsi', label: 'Jumlah', keyboardType: TextInputType.number);
    if (qty != null) {
      await ref.read(warungControllerProvider.notifier).addRecipe('${menu['id']}', selected, Quantity.from(qty));
    }
  }
}
