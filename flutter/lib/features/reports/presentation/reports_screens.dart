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
      ('Penjualan Bersih', Money.from(report['net_sales']), WarungTokens.ink),
      ('Modal Bahan', Money.from(report['cogs_total']), WarungTokens.inkSecondary),
      ('Biaya Operasional', Money.from(report['operating_expenses']), WarungTokens.warning),
      ('Laba Usaha', operatingProfit, operatingProfit >= Money.zero ? WarungTokens.positive : WarungTokens.negative),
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
        'sales' => 'warungku_penjualan_$today.csv',
        'inventory' => 'warungku_stok_$today.csv',
        _ => 'warungku_keuangan_$today.csv',
      };
      final downloaded = await exportCsvFile(filename: filename, content: csv);
      if (context.mounted) {
        ScaffoldMessenger.of(context)
          ..hideCurrentSnackBar()
          ..showSnackBar(
            SnackBar(content: Text(downloaded ? 'File $filename berhasil diunduh.' : 'Laporan siap dibagikan.')),
          );
      }
    }

    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.only(bottom: 28),
        children: [
          // Period Filter Bar
          PosSection(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
            child: Wrap(
              spacing: 12,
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
                  label: const Text('Profil Warung'),
                ),
              ],
            ),
          ),

          const SizedBox(height: 12),

          // Hero Profit Summary (flat white surface)
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      isEstimated ? 'Perkiraan Laba Bersih' : 'Laba Bersih Usaha',
                      style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary),
                    ),
                    StatusTag(
                      label: isEstimated ? 'Estimasi' : 'Aktual',
                      color: isEstimated ? WarungTokens.warning : WarungTokens.positive,
                      background: isEstimated ? WarungTokens.warningSoft : WarungTokens.positiveSoft,
                    ),
                  ],
                ),
                const SizedBox(height: 6),
                Text(
                  formatRupiah(operatingProfit),
                  style: WarungTokens.heroMoneyStyle(
                    color: operatingProfit >= Money.zero ? WarungTokens.positive : WarungTokens.negative,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  '${displayDate('${report['start_date'] ?? ''}')} – ${displayDate('${report['end_date'] ?? ''}')} • ${report['tx_count'] ?? 0} transaksi • ${report['void_count'] ?? 0} batal',
                  style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                ),
                const SizedBox(height: 18),
                const Divider(),
                const SizedBox(height: 14),
                for (final bar in bars)
                  Padding(
                    padding: const EdgeInsets.symmetric(vertical: 6),
                    child: Row(
                      children: [
                        SizedBox(
                          width: 124,
                          child: Text(bar.$1, style: const TextStyle(fontSize: 12, color: WarungTokens.inkSecondary)),
                        ),
                        Expanded(
                          child: ClipRRect(
                            borderRadius: BorderRadius.circular(3),
                            child: LinearProgressIndicator(
                              minHeight: 8,
                              value: bar.$2.wholeRupiah.abs() / maxAmount,
                              backgroundColor: WarungTokens.subtleBg,
                              color: bar.$3,
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),
                        SizedBox(
                          width: 112,
                          child: Text(
                            formatRupiah(bar.$2),
                            textAlign: TextAlign.end,
                            style: WarungTokens.moneySmallStyle(color: bar.$3, weight: FontWeight.w600),
                          ),
                        ),
                      ],
                    ),
                  ),
              ],
            ),
          ),

          const SizedBox(height: 12),

          // Profit & Loss Ledger
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Rincian Laba & Rugi'),
                _LedgerRow('Penjualan Kotor', moneyFromRow(report, 'gross_sales')),
                const Divider(),
                _LedgerRow('Total Diskon', '-${moneyFromRow(report, 'discounts')}', color: WarungTokens.negative),
                const Divider(),
                _LedgerRow('Penjualan Bersih', moneyFromRow(report, 'net_sales'), bold: true),
                const Divider(),
                _LedgerRow(
                  'Modal Bahan (${report['cogs_source_label'] ?? 'Estimasi'})',
                  '-${moneyFromRow(report, 'cogs_total')}',
                  color: WarungTokens.negative,
                ),
                const Divider(),
                _LedgerRow('Laba Kotor', moneyFromRow(report, 'gross_profit'), bold: true),
                const Divider(),
                _LedgerRow('Biaya Operasional', '-${moneyFromRow(report, 'operating_expenses')}', color: WarungTokens.negative),
                const Divider(),
                _LedgerRow(
                  isEstimated ? 'Perkiraan Laba Bersih' : 'Laba Bersih Usaha',
                  formatRupiah(operatingProfit),
                  bold: true,
                  color: operatingProfit >= Money.zero ? WarungTokens.positive : WarungTokens.negative,
                ),
              ],
            ),
          ),

          const SizedBox(height: 12),

          // Cash Flow Ledger
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Arus Kas', subtitle: 'Dipisahkan dari hitungan laba usaha'),
                _LedgerRow('Total Kas Masuk', moneyFromRow(report, 'cash_in'), color: WarungTokens.positive),
                const Divider(),
                _LedgerRow('Total Kas Keluar', '-${moneyFromRow(report, 'cash_out')}', color: WarungTokens.negative),
                const Divider(),
                _LedgerRow(
                  'Selisih Kas Bersih',
                  formatRupiah(netCashFlow),
                  bold: true,
                  color: netCashFlow >= Money.zero ? WarungTokens.positive : WarungTokens.negative,
                ),
                const Divider(),
                _LedgerRow('Setoran Modal Pemilik', moneyFromRow(report, 'owner_equity_in')),
                const Divider(),
                _LedgerRow('Penarikan Dana Pemilik', moneyFromRow(report, 'owner_draw_out')),
              ],
            ),
          ),

          const SizedBox(height: 12),

          // CSV Downloads
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Unduh Laporan CSV', subtitle: 'Siap dibuka langsung di Excel atau Google Sheets'),
                ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: const Icon(Icons.download_outlined, size: 20),
                  title: const Text('Laporan Penjualan (CSV)', style: TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                  onTap: () => downloadCsv('sales'),
                ),
                const Divider(indent: 36),
                ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: const Icon(Icons.download_outlined, size: 20),
                  title: const Text('Laporan Stok Bahan (CSV)', style: TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                  onTap: () => downloadCsv('inventory'),
                ),
                const Divider(indent: 36),
                ListTile(
                  contentPadding: EdgeInsets.zero,
                  leading: const Icon(Icons.download_outlined, size: 20),
                  title: const Text('Laba Rugi & Tutup Kas (CSV)', style: TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                  onTap: () => downloadCsv('summary'),
                ),
              ],
            ),
          ),

          const SizedBox(height: 12),

          // Top Menus
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Menu Terlaris'),
                if (topMenus.isEmpty)
                  const EmptyNotice('Belum ada data menu terlaris untuk periode ini.', icon: Icons.restaurant_menu)
                else
                  for (var i = 0; i < topMenus.length; i++) ...[
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      leading: SizedBox(
                        width: 24,
                        child: Text(
                          '${i + 1}',
                          style: WarungTokens.moneySmallStyle(
                            color: i == 0 ? WarungTokens.accent : WarungTokens.muted,
                            weight: FontWeight.w700,
                          ),
                        ),
                      ),
                      title: Text('${topMenus[i]['name']}', style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                      subtitle: Text('${topMenus[i]['qty_sold'] ?? 0} porsi', style: const TextStyle(fontSize: 12, color: WarungTokens.muted)),
                      trailing: Text(formatRupiah(Money.from(topMenus[i]['revenue'])), style: WarungTokens.moneySmallStyle(weight: FontWeight.w600)),
                    ),
                    if (i < topMenus.length - 1) const Divider(indent: 36),
                  ],
              ],
            ),
          ),

          const SizedBox(height: 12),

          // App Mode Controls
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text('Mode Data Aplikasi', style: Theme.of(context).textTheme.titleLarge),
                    StatusTag(
                      label: state.isPreviewMode ? 'Mode Simulasi' : 'Cloud Supabase',
                      color: state.isPreviewMode ? WarungTokens.accent : WarungTokens.positive,
                      background: state.isPreviewMode ? WarungTokens.accentSoft : WarungTokens.positiveSoft,
                    ),
                  ],
                ),
                const SizedBox(height: 6),
                Text(
                  state.isPreviewMode
                      ? 'Data tersimpan di penyimpanan browser ini untuk mencoba seluruh fitur tanpa masuk akun.'
                      : 'Terhubung ke akun cloud (${state.cloudEmail}).',
                  style: const TextStyle(fontSize: 13, color: WarungTokens.muted),
                ),
                if (state.isPreviewMode) ...[
                  const SizedBox(height: 14),
                  Wrap(
                    spacing: 10,
                    runSpacing: 10,
                    children: [
                      OutlinedButton.icon(
                        onPressed: () async {
                          final confirm = await showDialog<bool>(
                            context: context,
                            builder: (context) => AlertDialog(
                              title: const Text('Atur Ulang Data Simulasi?'),
                              content: const Text('Semua transaksi percobaan akan dihapus dan data dikembalikan ke contoh awal.'),
                              actions: [
                                TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Batal')),
                                FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Atur Ulang')),
                              ],
                            ),
                          );
                          if (confirm == true) await controller.resetPreviewData();
                        },
                        icon: const Icon(Icons.restart_alt, size: 18),
                        label: const Text('Atur Ulang Data Simulasi'),
                      ),
                      if (state.isCloudConfigured && onEnableCloud != null)
                        FilledButton.icon(
                          onPressed: onEnableCloud,
                          icon: const Icon(Icons.cloud_outlined, size: 18),
                          label: const Text('Hubungkan ke Cloud'),
                        ),
                    ],
                  ),
                ],
              ],
            ),
          ),

          const SizedBox(height: 12),

          // Audit Log
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SectionHeading('Audit Log Aktivitas Sensitif (${state.rows('audit_logs').length})'),
                if (state.rows('audit_logs').isEmpty)
                  const EmptyNotice('Belum ada aktivitas sensitif tercatat.', icon: Icons.history)
                else
                  for (final log in state.rows('audit_logs').take(16)) ...[
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: Text(
                        '${auditActionLabel('${log['action'] ?? ''}')} • ${auditEntityLabel('${log['entity_type'] ?? ''}')}',
                        style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
                      ),
                      subtitle: Text(
                        '${log['new_value'] ?? ''}',
                        style: const TextStyle(fontSize: 12, color: WarungTokens.inkSecondary),
                      ),
                      trailing: Text(
                        displayTimestamp(log['created_at']?.toString()),
                        style: const TextStyle(fontSize: 11, color: WarungTokens.muted),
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
      ['Bahan', 'Stok', 'Batas Minimum', 'Satuan', 'HPP Rata-Rata'],
      for (final ing in ingredients)
        [ing['name'], ing['current_stock'], ing['minimum_stock'], ing['base_unit'], ing['average_cost']],
    ];
    return '${rows.map((row) => row.map(csvCell).join(',')).join('\n')}\n';
  }

  String _summaryCsv(Map<String, dynamic> report) {
    final rows = <List<Object?>>[
      ['Bagian', 'Metrik', 'Nilai', 'Catatan'],
      ['Laba Rugi', 'Periode', '${report['start_date']} s/d ${report['end_date']}', ''],
      ['Laba Rugi', 'Penjualan Kotor', report['gross_sales'], ''],
      ['Laba Rugi', 'Diskon', report['discounts'], ''],
      ['Laba Rugi', 'Penjualan Bersih', report['net_sales'], '${report['tx_count']} transaksi'],
      ['Laba Rugi', 'Modal Bahan (HPP)', report['cogs_total'], report['cogs_source_label']],
      ['Laba Rugi', 'Biaya Operasional', report['operating_expenses'], ''],
      ['Laba Rugi', 'Laba Bersih Usaha', report['operating_profit'], ''],
      ['Arus Kas', 'Kas Masuk', report['cash_in'], ''],
      ['Arus Kas', 'Kas Keluar', report['cash_out'], ''],
      ['Arus Kas', 'Selisih Kas Bersih', report['net_cash_flow'], ''],
    ];
    return '${rows.map((row) => row.map(csvCell).join(',')).join('\n')}\n';
  }

  Future<void> _editSettings(BuildContext context, WidgetRef ref, WarungState state) async {
    final settings = state.rows('business_settings').firstOrNull;
    if (settings == null) return;
    final name = await askText(context, title: 'Nama Warung', label: 'Nama usaha', initial: '${settings['business_name']}');
    if (name == null || !context.mounted) return;
    final address = await askText(context, title: 'Alamat Warung', label: 'Alamat', initial: '${settings['business_address'] ?? ''}');
    if (address == null || !context.mounted) return;
    final autoDeduct = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Potong Stok Otomatis'),
        content: const Text('Kurangi stok bahan sesuai resep secara otomatis setiap transaksi kasir selesai?'),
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
