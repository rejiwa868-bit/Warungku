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
                  Tab(text: 'Sisa Bahan'),
                  Tab(text: 'Belanja Pasar'),
                  Tab(text: 'Keluar Masuk'),
                  Tab(text: 'Menu'),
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
          Container(
            width: double.infinity,
            decoration: const BoxDecoration(
              color: WarungTokens.surface,
              border: Border(bottom: BorderSide(color: WarungTokens.border)),
            ),
            padding: const EdgeInsets.fromLTRB(12, 10, 12, 10),
            child: Column(
              children: [
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _search,
                        onChanged: (_) => setState(() {}),
                        decoration: const InputDecoration(
                          prefixIcon: Icon(Icons.search, size: 19, color: WarungTokens.muted),
                          hintText: 'Cari nama bahan...',
                          isDense: true,
                        ),
                      ),
                    ),
                    const SizedBox(width: 8),
                    FilledButton.icon(
                      onPressed: () => _editIngredient(context, state),
                      style: FilledButton.styleFrom(
                        backgroundColor: WarungTokens.accent,
                        foregroundColor: Colors.white,
                      ),
                      icon: const Icon(Icons.add, size: 18),
                      label: const Text('Bahan'),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  children: [
                    ChoiceChip(
                      label: Text('Semua (${allIngredients.length})'),
                      selected: !_lowOnly,
                      showCheckmark: false,
                      backgroundColor: WarungTokens.subtleBg,
                      selectedColor: WarungTokens.accent,
                      side: BorderSide(color: !_lowOnly ? WarungTokens.accent : WarungTokens.border),
                      labelStyle: TextStyle(
                        fontFamily: WarungTokens.uiFontFamily,
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                        color: !_lowOnly ? Colors.white : WarungTokens.inkSecondary,
                      ),
                      onSelected: (_) => setState(() => _lowOnly = false),
                    ),
                    const SizedBox(width: 8),
                    ChoiceChip(
                      label: Text('Hampir Habis ($lowCount)'),
                      selected: _lowOnly,
                      showCheckmark: false,
                      backgroundColor: WarungTokens.subtleBg,
                      selectedColor: WarungTokens.accent,
                      side: BorderSide(color: _lowOnly ? WarungTokens.accent : WarungTokens.border),
                      labelStyle: TextStyle(
                        fontFamily: WarungTokens.uiFontFamily,
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                        color: _lowOnly ? Colors.white : WarungTokens.inkSecondary,
                      ),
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
                : ListView.separated(
                    padding: const EdgeInsets.fromLTRB(12, 10, 12, 24),
                    itemCount: ingredients.length,
                    separatorBuilder: (_, __) => const SizedBox(height: 8),
                    itemBuilder: (context, index) {
                      final item = ingredients[index];
                      final current = Quantity.from(item['current_stock']);
                      final minimum = Quantity.from(item['minimum_stock']);
                      final low = current <= minimum;
                      final ratio = minimum > Quantity.zero
                          ? (current.units / (minimum.units * 2)).clamp(0.0, 1.0)
                          : 1.0;
                      return WarungCard(
                        padding: const EdgeInsets.all(12),
                        borderColor: low ? const Color(0xFFF3D9B1) : WarungTokens.border,
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              children: [
                                Expanded(
                                  child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Text(
                                        '${item['name']}',
                                        style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5, color: WarungTokens.ink),
                                        maxLines: 1,
                                        overflow: TextOverflow.ellipsis,
                                      ),
                                        Text(
                                          'Harga beli ${moneyFromRow(item, 'average_cost')} / ${item['base_unit']}',
                                          style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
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
                                          color: low ? WarungTokens.warningDark : WarungTokens.ink,
                                          weight: FontWeight.w700,
                                        ),
                                      ),
                                      Text(
                                        low
                                            ? 'Min ${formatQuantity(minimum, '${item['base_unit']}')} • Hampir habis'
                                            : 'Min ${formatQuantity(minimum, '${item['base_unit']}')}',
                                        style: TextStyle(fontSize: 11, color: low ? WarungTokens.warningDark : WarungTokens.muted),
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
                                    style: OutlinedButton.styleFrom(
                                      minimumSize: const Size(48, 48),
                                      padding: const EdgeInsets.symmetric(horizontal: 14),
                                    ),
                                    child: const Text('Ubah Jumlah', style: TextStyle(fontSize: 12.5)),
                                  ),
                                ],
                              ),
                          ],
                        ),
                      );
                    },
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
    final name = await askText(context, title: item == null ? 'Tambah Bahan Baru' : 'Ubah Bahan', label: 'Nama bahan', initial: '${item?['name'] ?? ''}');
    if (name == null || !context.mounted) return;
    final unit = await askText(context, title: 'Satuan Pakai', label: 'Contoh: kg, liter, potong', initial: '${item?['base_unit'] ?? 'kg'}');
    if (unit == null || !context.mounted) return;
    final minimum = await askText(context, title: 'Batas Hampir Habis', label: 'Jumlah', initial: '${item?['minimum_stock'] ?? '0'}', keyboardType: TextInputType.number);
    if (minimum == null || !context.mounted) return;
    final cost = await askMoney(context, 'Harga Beli Rata-Rata per Satuan', initial: '${Money.from(item?['average_cost']).wholeRupiah}');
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
      'adjustment_in': 'Tambah Catatan (+)',
      'usage': 'Dipakai Masak (-)',
      'waste': 'Rusak / Terbuang (-)',
      'adjustment_out': 'Kurangi Catatan (-)',
    };
    var type = 'usage';
    final qty = TextEditingController();
    final note = TextEditingController();
    await showDialog<void>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          title: Text('Ubah Jumlah · ${item['name']}'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              DropdownButtonFormField<String>(
                value: type,
                decoration: const InputDecoration(labelText: 'Jenis Perubahan'),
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
                decoration: const InputDecoration(labelText: 'Alasan Diubah (Wajib)'),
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
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        children: [
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: SectionHeading(
              'Belanja Pasar',
              subtitle: 'Belanja bahan menambah sisa bahan dan memperbarui harga beli rata-rata.',
              trailing: FilledButton.icon(
                onPressed: () => _createPurchase(context, ref, state),
                style: FilledButton.styleFrom(
                  backgroundColor: WarungTokens.accent,
                  foregroundColor: Colors.white,
                ),
                icon: const Icon(Icons.add, size: 18),
                label: const Text('Catat'),
              ),
            ),
          ),
          const SizedBox(height: 10),
          if (purchases.isEmpty)
            const WarungCard(
              child: EmptyNotice('Belum ada catatan belanja.', icon: Icons.shopping_bag_outlined),
            )
          else
            for (var i = 0; i < purchases.length; i++) ...[
              WarungCard(
                padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
                child: Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            children: [
                              Expanded(
                                child: Text(
                                  '${purchases[i]['supplier_name'] ?? 'Pasar / Toko Umum'}',
                                  style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5, color: WarungTokens.ink),
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                ),
                              ),
                              const SizedBox(width: 6),
                              StatusTag(
                                label: paymentStatusLabel('${purchases[i]['payment_status'] ?? 'paid'}'),
                                color: purchases[i]['payment_status'] == 'unpaid' ? WarungTokens.warningDark : WarungTokens.positiveDark,
                                background: purchases[i]['payment_status'] == 'unpaid' ? WarungTokens.warningSoft : WarungTokens.positiveSoft,
                              ),
                            ],
                          ),
                          const SizedBox(height: 3),
                          Row(
                            children: [
                              Text(
                                '${purchases[i]['purchase_number']}',
                                style: WarungTokens.codeMonoSmallStyle(color: WarungTokens.muted),
                              ),
                              Text(
                                ' • ${displayDate('${purchases[i]['purchase_date']}')}',
                                style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 8),
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.end,
                      children: [
                        Text(moneyFromRow(purchases[i], 'total_amount'), style: WarungTokens.moneySmallStyle(weight: FontWeight.w700)),
                        if (purchases[i]['payment_status'] == 'unpaid')
                          TextButton(
                            onPressed: () async {
                              final account = state.rows('account_balances').firstOrNull;
                              if (account != null) {
                                await ref.read(warungControllerProvider.notifier).settlePurchasePayable(
                                      '${purchases[i]['id']}',
                                      '${account['account_id']}',
                                      'Bayar bon belanja',
                                    );
                              }
                            },
                            style: TextButton.styleFrom(
                              minimumSize: const Size(48, 48),
                              padding: const EdgeInsets.symmetric(horizontal: 8),
                            ),
                            child: const Text('Bayar Bon', style: TextStyle(color: WarungTokens.accentDark, fontSize: 12)),
                          ),
                      ],
                    ),
                  ],
                ),
              ),
              if (i < purchases.length - 1) const SizedBox(height: 8),
            ],
        ],
      ),
    );
  }

  Future<void> _createPurchase(BuildContext context, WidgetRef ref, WarungState state) async {
    final ingredients = state.rows('ingredients');
    if (ingredients.isEmpty) return;
    final supplier = await askText(context, title: 'Catat Belanja Pasar', label: 'Nama pasar / toko');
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
                    decoration: const InputDecoration(labelText: 'Bahan Masakan'),
                    items: ingredients.map((row) => DropdownMenuItem(value: '${row['id']}', child: Text('${row['name']}'))).toList(),
                    onChanged: (value) => setState(() => ingredientId = value ?? ingredientId),
                  ),
                  const SizedBox(height: 8),
                  TextField(controller: qty, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Jumlah Beli')),
                  const SizedBox(height: 8),
                  TextField(controller: factor, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Isi per Kemasan (ke satuan pakai)')),
                  const SizedBox(height: 8),
                  TextField(controller: price, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Harga Beli (Rp)')),
                  const SizedBox(height: 8),
                  DropdownButtonFormField<String>(
                    value: paymentStatus,
                    decoration: const InputDecoration(labelText: 'Cara Bayar'),
                    items: const [
                      DropdownMenuItem(value: 'paid', child: Text('Sudah Bayar')),
                      DropdownMenuItem(value: 'unpaid', child: Text('Bon (Bayar Nanti)')),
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
      return const EmptyNotice('Belum ada catatan bahan keluar masuk.', icon: Icons.history);
    }
    return ResponsiveContent(
      child: ListView.separated(
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        itemCount: movements.length,
        separatorBuilder: (_, __) => const SizedBox(height: 8),
        itemBuilder: (context, index) {
          final item = movements[index];
          final ingredient = ingredients['${item['ingredient_id']}'];
          final qty = Quantity.from(item['quantity']);
          final positive = qty > Quantity.zero;
          return WarungCard(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
            child: Row(
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        '${ingredient?['name'] ?? 'Bahan'}',
                        style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5, color: WarungTokens.ink),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        '${stockMovementLabel('${item['movement_type']}')} • ${displayTimestamp(item['created_at']?.toString())}'
                        '${'${item['note'] ?? ''}'.isNotEmpty ? '\n${item['note']}' : ''}',
                        style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 8),
                Text(
                  '${positive ? '+' : ''}${formatQuantity(qty, '${ingredient?['base_unit'] ?? ''}')}',
                  style: WarungTokens.moneySmallStyle(
                    color: positive ? WarungTokens.positiveDark : WarungTokens.negative,
                    weight: FontWeight.w700,
                  ),
                ),
              ],
            ),
          );
        },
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
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        children: [
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: SectionHeading(
              'Daftar Menu (${menus.length})',
              subtitle: 'Harga jual, modal masak, dan untung per porsi.',
              trailing: Wrap(
                spacing: 8,
                children: [
                  OutlinedButton(
                    onPressed: () async {
                      final name = await askText(context, title: 'Jenis Menu Baru', label: 'Nama jenis menu');
                      if (name != null) await ref.read(warungControllerProvider.notifier).createMenuCategory(name);
                    },
                    child: const Text('Jenis'),
                  ),
                  FilledButton.icon(
                    onPressed: () => _editMenu(context, ref, state),
                    style: FilledButton.styleFrom(
                      backgroundColor: WarungTokens.accent,
                      foregroundColor: Colors.white,
                    ),
                    icon: const Icon(Icons.add, size: 18),
                    label: const Text('Menu'),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 10),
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
                return WarungCard(
                  padding: EdgeInsets.zero,
                  child: ExpansionTile(
                    shape: const Border(),
                    collapsedShape: const Border(),
                    leading: ClipRRect(
                      borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
                      child: Image.asset(photo, width: 46, height: 46, fit: BoxFit.cover),
                    ),
                    title: Text(
                      '${menu['name']}',
                      style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5, color: WarungTokens.ink),
                    ),
                    subtitle: Text(
                      'Jual ${formatRupiah(price)} • Untung ${formatRupiah(margin)} ($marginPct%) • ${recipe.length} bahan',
                      style: WarungTokens.moneySmallStyle(color: WarungTokens.inkSecondary).copyWith(fontSize: 11.5),
                    ),
                    children: [
                      const Divider(),
                      for (final item in recipe)
                        Builder(
                          builder: (context) {
                            final ingredient = state.rows('ingredients').where((row) => row['id'] == item['ingredient_id']).firstOrNull;
                            return ListTile(
                              dense: true,
                              title: Text('${ingredient?['name'] ?? 'Bahan dihapus'}'),
                              subtitle: Text('${item['qty_required']} ${ingredient?['base_unit'] ?? ''}'),
                              trailing: IconButton(
                                tooltip: 'Hapus takaran',
                                onPressed: () => ref.read(warungControllerProvider.notifier).deleteRecipe('${item['id']}'),
                                icon: const Icon(Icons.delete_outline, size: 18, color: WarungTokens.negative),
                              ),
                            );
                          },
                        ),
                      Padding(
                        padding: const EdgeInsets.only(bottom: 10),
                        child: Row(
                          mainAxisAlignment: MainAxisAlignment.center,
                          children: [
                            TextButton.icon(
                              onPressed: () => _addRecipe(context, ref, state, menu),
                              icon: const Icon(Icons.add, size: 18),
                              label: const Text('Tambah Takaran'),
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
                  ),
                );
              },
            ),
            if (i < menus.length - 1) const SizedBox(height: 8),
          ],
        ],
      ),
    );
  }

  Future<void> _editMenu(BuildContext context, WidgetRef ref, WarungState state, {Map<String, dynamic>? menu}) async {
    final categories = state.rows('menu_categories');
    if (categories.isEmpty) {
      final name = await askText(context, title: 'Jenis Menu Pertama', label: 'Nama jenis menu');
      if (name != null && name.trim().isNotEmpty) {
        await ref.read(warungControllerProvider.notifier).createMenuCategory(name);
      }
      return;
    }
    final name = await askText(context, title: menu == null ? 'Tambah Menu Baru' : 'Ubah Menu', label: 'Nama menu', initial: '${menu?['name'] ?? ''}');
    if (name == null || !context.mounted) return;
    final price = await askMoney(context, 'Harga Jual (Rp)', initial: '${Money.from(menu?['price']).wholeRupiah}');
    if (price == null || !context.mounted) return;
    final cost = await askMoney(context, 'Perkiraan Modal Masak per Porsi (Rp)', initial: '${Money.from(menu?['cost_estimate']).wholeRupiah}');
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
                    subtitle: Text('${item['base_unit']} • Harga beli ${moneyFromRow(item, 'average_cost')}'),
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
