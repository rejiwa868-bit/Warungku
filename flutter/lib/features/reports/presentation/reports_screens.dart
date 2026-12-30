import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:share_plus/share_plus.dart';

import '../../../core/design_system/widgets.dart';
import '../../../core/financial_engine.dart';
import '../../../core/values.dart';
import '../../../app/application/warung_controller.dart';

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
