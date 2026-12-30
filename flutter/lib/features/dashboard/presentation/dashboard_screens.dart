import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/design_system/widgets.dart';
import '../../../core/values.dart';
import '../../../app/application/warung_controller.dart';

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
