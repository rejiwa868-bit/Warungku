import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../app/application/warung_controller.dart';
import '../../../core/design_system/warung_tokens.dart';
import '../../../core/design_system/widgets.dart';
import '../../../core/financial_engine.dart';
import '../../../core/platform/csv_export.dart';
import '../../../core/values.dart';

class ReportsScreen extends ConsumerWidget {
  const ReportsScreen({
    required this.state,
    this.onEnableCloud,
    super.key,
  });

  final WarungState state;
  final VoidCallback? onEnableCloud;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final report = state.rows('period_report').firstOrNull ?? const <String, dynamic>{};
    final controller = ref.read(warungControllerProvider.notifier);
    final topMenus = report['top_menus'] is List ? report['top_menus'] as List : const [];
    final isEstimated = report['cogs_is_estimated'] == true;
    final operatingProfit = Money.from(report['operating_profit']);
    final netCashFlow = Money.from(report['net_cash_flow']);
    final bars = [
      ('Jualan Bersih', Money.from(report['net_sales']), WarungTokens.ink),
      ('Modal Masak', Money.from(report['cogs_total']), WarungTokens.inkSecondary),
      ('Pengeluaran', Money.from(report['operating_expenses']), WarungTokens.warning),
      ('Untung Warung', operatingProfit, operatingProfit >= Money.zero ? WarungTokens.positive : WarungTokens.negative),
    ];
    final maxAmount = bars.map((item) => item.$2.wholeRupiah.abs()).fold<int>(1, (a, b) => a > b ? a : b);

    Future<void> downloadCsv(String kind) async {
      final today = jakartaDate();
      final csv = switch (kind) {
        'sales' => FinancialEngine.salesCsv(state.rows('sales')),
        'inventory' => _inventoryCsv(state.rows('ingredients')),
        _ => _summaryCsv(report),
      };
      final filename = switch (kind) {
        'sales' => 'warung_tiga_siti_jualan_$today.csv',
        'inventory' => 'warung_tiga_siti_bahan_$today.csv',
        _ => 'warung_tiga_siti_uang_$today.csv',
      };
      final downloaded = await exportCsvFile(filename: filename, content: csv);
      if (context.mounted) {
        ScaffoldMessenger.of(context)
          ..hideCurrentSnackBar()
          ..showSnackBar(
            SnackBar(content: Text(downloaded ? 'File $filename berhasil disimpan.' : 'Catatan siap dibagikan.')),
          );
      }
    }

    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        children: [
          // Period Filter Card
          WarungCard(
            padding: const EdgeInsets.all(12),
            child: Wrap(
              spacing: 10,
              runSpacing: 10,
              alignment: WrapAlignment.spaceBetween,
              crossAxisAlignment: WrapCrossAlignment.center,
              children: [
                SegmentedButton<ReportPeriod>(
                  segments: const [
                    ButtonSegment(value: ReportPeriod.today, label: Text('Hari ini')),
                    ButtonSegment(value: ReportPeriod.week, label: Text('7 hari')),
                    ButtonSegment(value: ReportPeriod.month, label: Text('Bulan ini')),
                  ],
                  selected: {state.selectedPeriod},
                  onSelectionChanged: (selection) => controller.setReportPeriod(selection.first),
                ),
                OutlinedButton.icon(
                  onPressed: () => _editSettings(context, ref, state),
                  icon: const Icon(Icons.settings_outlined, size: 18),
                  label: const Text('Info Warung'),
                ),
              ],
            ),
          ),

          const SizedBox(height: 10),

          // Hero Profit Summary Card
          HeroBannerCard(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      isEstimated ? 'Perkiraan Untung Bersih' : 'Untung Bersih Warung',
                      style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w700, color: WarungTokens.inkSecondary),
                    ),
                    StatusTag(
                      label: isEstimated ? 'Perkiraan' : 'Hitungan Pasti',
                      color: isEstimated ? WarungTokens.warningDark : WarungTokens.positiveDark,
                      background: isEstimated ? WarungTokens.warningSoft : WarungTokens.positiveSoft,
                    ),
                  ],
                ),
                const SizedBox(height: 4),
                FittedBox(
                  fit: BoxFit.scaleDown,
                  alignment: Alignment.centerLeft,
                  child: Text(
                    formatRupiah(operatingProfit),
                    style: WarungTokens.heroMoneyStyle(
                      color: operatingProfit >= Money.zero ? WarungTokens.positiveDark : WarungTokens.negative,
                    ),
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  '${displayDate('${report['start_date'] ?? ''}')} – ${displayDate('${report['end_date'] ?? ''}')} • ${report['tx_count'] ?? 0} jualan • ${report['void_count'] ?? 0} batal',
                  style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                ),
                const SizedBox(height: 14),
                const Divider(),
                Padding(
                  padding: const EdgeInsets.only(top: 10),
                  child: Column(
                    children: [
                      for (final bar in bars)
                        Padding(
                          padding: const EdgeInsets.symmetric(vertical: 5),
                          child: Row(
                            children: [
                              SizedBox(
                                width: 116,
                                child: Text(bar.$1, style: const TextStyle(fontSize: 12, color: WarungTokens.inkSecondary)),
                              ),
                              Expanded(
                                child: ClipRRect(
                                  borderRadius: BorderRadius.circular(3),
                                  child: LinearProgressIndicator(
                                    minHeight: 7,
                                    value: bar.$2.wholeRupiah.abs() / maxAmount,
                                    backgroundColor: WarungTokens.subtleBg,
                                    color: bar.$3,
                                  ),
                                ),
                              ),
                              const SizedBox(width: 10),
                              SizedBox(
                                width: 104,
                                child: Text(
                                  formatRupiah(bar.$2),
                                  textAlign: TextAlign.end,
                                  style: WarungTokens.moneySmallStyle(color: bar.$3, weight: FontWeight.w700).copyWith(fontSize: 12),
                                ),
                              ),
                            ],
                          ),
                        ),
                    ],
                  ),
                ),
              ],
            ),
          ),

          const SizedBox(height: 10),

          // Profit & Loss Ledger Card
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Catatan Untung & Rugi'),
                _LedgerRow('Semua Jualan', moneyFromRow(report, 'gross_sales')),
                const Divider(),
                _LedgerRow('Total Potongan', '-${moneyFromRow(report, 'discounts')}', color: WarungTokens.negative),
                const Divider(),
                _LedgerRow('Jualan Bersih', moneyFromRow(report, 'net_sales'), bold: true),
                const Divider(),
                _LedgerRow(
                  'Modal Masak (${report['cogs_source_label'] ?? 'Perkiraan'})',
                  '-${moneyFromRow(report, 'cogs_total')}',
                  color: WarungTokens.negative,
                ),
                const Divider(),
                _LedgerRow('Untung Awal', moneyFromRow(report, 'gross_profit'), bold: true),
                const Divider(),
                _LedgerRow('Pengeluaran Warung', '-${moneyFromRow(report, 'operating_expenses')}', color: WarungTokens.negative),
                const SizedBox(height: 8),
                WarungSubtleBox(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
                  color: operatingProfit >= Money.zero ? WarungTokens.positiveSoft : WarungTokens.negativeSoft,
                  child: _LedgerRow(
                    isEstimated ? 'Perkiraan Untung Bersih' : 'Untung Bersih Warung',
                    formatRupiah(operatingProfit),
                    bold: true,
                    color: operatingProfit >= Money.zero ? WarungTokens.positiveDark : WarungTokens.negative,
                  ),
                ),
              ],
            ),
          ),

          const SizedBox(height: 10),

          // Cash Flow Ledger Card
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Uang Masuk & Keluar', subtitle: 'Semua uang keluar masuk di warung'),
                _LedgerRow('Uang Masuk', moneyFromRow(report, 'cash_in'), color: WarungTokens.positiveDark),
                const Divider(),
                _LedgerRow('Uang Keluar', '-${moneyFromRow(report, 'cash_out')}', color: WarungTokens.negative),
                const Divider(),
                _LedgerRow(
                  'Sisa Uang',
                  formatRupiah(netCashFlow),
                  bold: true,
                  color: netCashFlow >= Money.zero ? WarungTokens.positiveDark : WarungTokens.negative,
                ),
                const Divider(),
                _LedgerRow('Tambah Modal', moneyFromRow(report, 'owner_equity_in')),
                const Divider(),
                _LedgerRow('Ambil Uang', moneyFromRow(report, 'owner_draw_out')),
              ],
            ),
          ),

          const SizedBox(height: 10),

          // CSV Downloads Card
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Simpan Catatan (CSV)', subtitle: 'Bisa dibuka di Excel atau Google Sheets'),
                _CsvTile(label: 'Catatan Jualan (CSV)', onTap: () => downloadCsv('sales')),
                const Divider(),
                _CsvTile(label: 'Catatan Sisa Bahan (CSV)', onTap: () => downloadCsv('inventory')),
                const Divider(),
                _CsvTile(label: 'Catatan Untung & Hitung Laci (CSV)', onTap: () => downloadCsv('summary')),
              ],
            ),
          ),

          const SizedBox(height: 10),

          // Top Menus Card
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Menu Paling Laku'),
                if (topMenus.isEmpty)
                  const EmptyNotice('Belum ada menu laku untuk waktu ini.', icon: Icons.restaurant_menu)
                else
                  for (var i = 0; i < topMenus.length; i++) ...[
                    Padding(
                      padding: const EdgeInsets.symmetric(vertical: 6),
                      child: Row(
                        children: [
                          Container(
                            width: 26,
                            height: 26,
                            decoration: BoxDecoration(
                              color: i == 0 ? WarungTokens.accentSoft : WarungTokens.subtleBg,
                              borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
                            ),
                            alignment: Alignment.center,
                            child: Text(
                              '${i + 1}',
                              style: WarungTokens.moneySmallStyle(
                                color: i == 0 ? WarungTokens.accent : WarungTokens.muted,
                                weight: FontWeight.w700,
                              ),
                            ),
                          ),
                          const SizedBox(width: 10),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text('${topMenus[i]['name']}', style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5)),
                                Text('${topMenus[i]['qty_sold'] ?? 0} porsi', style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted)),
                              ],
                            ),
                          ),
                          Text(formatRupiah(Money.from(topMenus[i]['revenue'])), style: WarungTokens.moneySmallStyle(weight: FontWeight.w700)),
                        ],
                      ),
                    ),
                    if (i < topMenus.length - 1) const Divider(),
                  ],
              ],
            ),
          ),

          const SizedBox(height: 10),

          // Data Usaha Controls Card
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text('Catatan Warung', style: Theme.of(context).textTheme.titleLarge),
                    const StatusTag(
                      label: 'Tersimpan di Perangkat',
                      color: WarungTokens.positive,
                      background: WarungTokens.positiveSoft,
                    ),
                  ],
                ),
                const SizedBox(height: 6),
                const Text(
                  'Catatan Warung Tiga Siti tersimpan di perangkat ini dan bisa langsung dipakai tanpa login.',
                  style: TextStyle(fontSize: 12.5, color: WarungTokens.muted),
                ),
                const SizedBox(height: 12),
                OutlinedButton.icon(
                  onPressed: () async {
                    final confirm = await showDialog<bool>(
                      context: context,
                      builder: (context) => AlertDialog(
                        title: const Text('Kembalikan Catatan Awal?'),
                        content: const Text('Semua catatan akan dihapus dan dikembalikan ke contoh awal Warung Tiga Siti.'),
                        actions: [
                          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Batal')),
                          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Kembalikan')),
                        ],
                      ),
                    );
                    if (confirm == true) await controller.resetPreviewData();
                  },
                  icon: const Icon(Icons.restart_alt, size: 18),
                  label: const Text('Kembalikan Catatan Awal'),
                ),
              ],
            ),
          ),

          const SizedBox(height: 10),

          // Audit Log Card
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SectionHeading('Catatan Perubahan Penting (${state.rows('audit_logs').length})'),
                if (state.rows('audit_logs').isEmpty)
                  const EmptyNotice('Belum ada perubahan penting tercatat.', icon: Icons.history)
                else
                  for (final log in state.rows('audit_logs').take(16)) ...[
                    Padding(
                      padding: const EdgeInsets.symmetric(vertical: 6),
                      child: Row(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  '${auditActionLabel('${log['action'] ?? ''}')} • ${auditEntityLabel('${log['entity_type'] ?? ''}')}',
                                  style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
                                ),
                                if ('${log['new_value'] ?? ''}'.isNotEmpty)
                                  Text(
                                    '${log['new_value'] ?? ''}',
                                    style: const TextStyle(fontSize: 11.5, color: WarungTokens.inkSecondary),
                                  ),
                              ],
                            ),
                          ),
                          const SizedBox(width: 8),
                          Text(
                            displayTimestamp(log['created_at']?.toString()),
                            style: const TextStyle(fontSize: 11, color: WarungTokens.muted),
                          ),
                        ],
                      ),
                    ),
                    const Divider(),
                  ],
              ],
            ),
          ),
        ],
      ),
    );
  }

  String _inventoryCsv(List<Map<String, dynamic>> ingredients) {
    final rows = <List<Object?>>[
      ['Bahan', 'Sisa', 'Batas Minimum', 'Satuan', 'Harga Beli Rata-Rata'],
      for (final ing in ingredients)
        [ing['name'], ing['current_stock'], ing['minimum_stock'], ing['base_unit'], ing['average_cost']],
    ];
    return '${rows.map((row) => row.map(csvCell).join(',')).join('\n')}\n';
  }

  String _summaryCsv(Map<String, dynamic> report) {
    final rows = <List<Object?>>[
      ['Bagian', 'Catatan', 'Jumlah', 'Keterangan'],
      ['Untung Rugi', 'Tanggal', '${report['start_date']} s/d ${report['end_date']}', ''],
      ['Untung Rugi', 'Semua Jualan', report['gross_sales'], ''],
      ['Untung Rugi', 'Potongan', report['discounts'], ''],
      ['Untung Rugi', 'Jualan Bersih', report['net_sales'], '${report['tx_count']} jualan'],
      ['Untung Rugi', 'Modal Masak', report['cogs_total'], report['cogs_source_label']],
      ['Untung Rugi', 'Pengeluaran Warung', report['operating_expenses'], ''],
      ['Untung Rugi', 'Untung Bersih Warung', report['operating_profit'], ''],
      ['Uang Masuk Keluar', 'Uang Masuk', report['cash_in'], ''],
      ['Uang Masuk Keluar', 'Uang Keluar', report['cash_out'], ''],
      ['Uang Masuk Keluar', 'Sisa Uang', report['net_cash_flow'], ''],
    ];
    return '${rows.map((row) => row.map(csvCell).join(',')).join('\n')}\n';
  }

  Future<void> _editSettings(BuildContext context, WidgetRef ref, WarungState state) async {
    final settings = state.rows('business_settings').firstOrNull;
    if (settings == null) return;
    final name = await askText(context, title: 'Nama Warung', label: 'Nama warung', initial: '${settings['business_name']}');
    if (name == null || !context.mounted) return;
    final address = await askText(context, title: 'Alamat Warung', label: 'Alamat', initial: '${settings['business_address'] ?? ''}');
    if (address == null || !context.mounted) return;
    final autoDeduct = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Kurangi Bahan Otomatis'),
        content: const Text('Kurangi sisa bahan sesuai takaran setiap jualan kasir selesai?'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, null), child: const Text('Batal')),
          TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Tidak Aktif')),
          FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Aktif')),
        ],
      ),
    );
    if (autoDeduct == null) return;
    await ref.read(warungControllerProvider.notifier).updateBusinessSettings(name, address, autoDeduct);
  }
}

class _LedgerRow extends StatelessWidget {
  const _LedgerRow(
    this.label,
    this.value, {
    this.bold = false,
    this.color = WarungTokens.ink,
  });

  final String label;
  final String value;
  final bool bold;
  final Color color;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 10),
        child: Row(
          children: [
            Expanded(
              child: Text(
                label,
                style: TextStyle(
                  fontSize: 14,
                  fontWeight: bold ? FontWeight.w600 : FontWeight.w400,
                  color: bold ? WarungTokens.ink : WarungTokens.inkSecondary,
                ),
              ),
            ),
            const SizedBox(width: 12),
            Text(
              value,
              style: WarungTokens.moneySmallStyle(
                color: color,
                weight: bold ? FontWeight.w700 : FontWeight.w500,
              ),
            ),
          ],
        ),
      );
}

class _CsvTile extends StatelessWidget {
  const _CsvTile({required this.label, required this.onTap});

  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: 52),
          child: Padding(
            padding: const EdgeInsets.symmetric(vertical: 10),
            child: Row(
              children: [
                const Icon(Icons.download_outlined, size: 19, color: WarungTokens.accentDark),
                const SizedBox(width: 10),
                Expanded(
                  child: Text(
                    label,
                    style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5, color: WarungTokens.ink),
                  ),
                ),
                const Icon(Icons.chevron_right, size: 18, color: WarungTokens.muted),
              ],
            ),
          ),
        ),
      );
}
