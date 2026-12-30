import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../app/application/warung_controller.dart';
import '../../../core/design_system/warung_tokens.dart';
import '../../../core/design_system/widgets.dart';
import '../../../core/values.dart';

class DashboardScreen extends ConsumerWidget {
  const DashboardScreen({
    required this.state,
    this.onOpenPos,
    this.onOpenInventory,
    this.onOpenFinance,
    super.key,
  });

  final WarungState state;
  final VoidCallback? onOpenPos;
  final VoidCallback? onOpenInventory;
  final VoidCallback? onOpenFinance;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final report = state.rows('period_report').firstOrNull ?? const <String, dynamic>{};
    final balances = state.rows('account_balances');
    final totalLiquidity = balances.fold(Money.zero, (sum, row) => sum + Money.from(row['current_balance']));
    final lowStock = state.rows('ingredients').where((row) {
      return Quantity.from(row['current_stock']) <= Quantity.from(row['minimum_stock']);
    }).toList();
    final sales = state.rows('sales');
    final txCount = int.tryParse('${report['tx_count'] ?? 0}') ?? 0;
    final operatingProfit = Money.from(report['operating_profit']);
    final opExpenses = Money.from(report['operating_expenses']);
    final cogsTotal = Money.from(report['cogs_total']);
    final businessName = '${state.rows('business_settings').firstOrNull?['business_name'] ?? 'WarungKu'}';

    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.only(bottom: 28),
        children: [
          // 1. Single Hero Metric Section (flat white, hairline dividers)
          PosSection(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Text(
                        '$businessName • ${displayDate(jakartaDate())}',
                        style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                    if (state.isPreviewMode) ...[
                      const SizedBox(width: 8),
                      const StatusTag(
                        label: 'Simulasi',
                        color: WarungTokens.accent,
                        background: WarungTokens.accentSoft,
                      ),
                    ],
                  ],
                ),
                const SizedBox(height: 16),
                const Text(
                  'Omzet Bersih Hari Ini',
                  style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary),
                ),
                const SizedBox(height: 4),
                Text(
                  moneyFromRow(report, 'net_sales'),
                  style: WarungTokens.heroMoneyStyle(),
                ),
                const SizedBox(height: 4),
                Text(
                  txCount > 0
                      ? '$txCount transaksi selesai • ${report['cogs_source_label'] ?? 'Estimasi modal bahan'}'
                      : 'Belum ada transaksi hari ini',
                  style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                ),
                const SizedBox(height: 18),
                Wrap(
                  spacing: 10,
                  runSpacing: 10,
                  children: [
                    if (onOpenPos != null)
                      FilledButton.icon(
                        onPressed: onOpenPos,
                        icon: const Icon(Icons.point_of_sale_outlined, size: 18),
                        label: const Text('Buka Kasir'),
                      ),
                    if (onOpenFinance != null)
                      OutlinedButton(
                        onPressed: onOpenFinance,
                        child: const Text('Tutup Kas'),
                      ),
                  ],
                ),
                const SizedBox(height: 18),
                const Divider(),
                const SizedBox(height: 14),
                IntrinsicHeight(
                  child: Row(
                    children: [
                      Expanded(
                        child: _StatColumn(
                          label: report['cogs_is_estimated'] == true ? 'Estimasi Laba' : 'Laba Bersih',
                          value: formatRupiah(operatingProfit),
                          color: operatingProfit >= Money.zero ? WarungTokens.positive : WarungTokens.negative,
                        ),
                      ),
                      const VerticalDivider(width: 24),
                      Expanded(
                        child: _StatColumn(
                          label: 'Biaya',
                          value: formatRupiah(opExpenses),
                          color: opExpenses > Money.zero ? WarungTokens.negative : WarungTokens.ink,
                        ),
                      ),
                      const VerticalDivider(width: 24),
                      Expanded(
                        child: _StatColumn(
                          label: 'Modal Bahan',
                          value: formatRupiah(cogsTotal),
                          color: WarungTokens.ink,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),

          const SizedBox(height: 12),

          // 2. Cash Position Ledger Rows
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 6),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SectionHeading(
                  'Posisi Kas',
                  subtitle: 'Total likuiditas ${formatRupiah(totalLiquidity)}',
                  trailing: onOpenFinance == null
                      ? null
                      : TextButton(
                          onPressed: onOpenFinance,
                          child: const Text('Kelola ›'),
                        ),
                ),
                for (var i = 0; i < balances.length; i++) ...[
                  _CashRow(
                    type: '${balances[i]['account_type']}',
                    title: rowTitle(balances[i], 'name'),
                    amount: moneyFromRow(balances[i], 'current_balance'),
                    isPendingQris: balances[i]['account_type'] == 'qris_clearing' &&
                        Money.from(balances[i]['current_balance']) > Money.zero,
                    onTap: onOpenFinance,
                  ),
                  if (i < balances.length - 1) const Divider(indent: 36),
                ],
              ],
            ),
          ),

          if (lowStock.isNotEmpty) ...[
            const SizedBox(height: 12),
            PosSection(
              showTopBorder: true,
              padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  SectionHeading(
                    'Stok Perlu Diisi',
                    subtitle: '${lowStock.length} bahan di bawah batas minimum',
                    trailing: onOpenInventory == null
                        ? null
                        : TextButton(
                            onPressed: onOpenInventory,
                            child: const Text('Stok ›', style: TextStyle(color: WarungTokens.accent)),
                          ),
                  ),
                  for (var i = 0; i < lowStock.take(5).length; i++) ...[
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      onTap: onOpenInventory,
                      title: Text(rowTitle(lowStock[i], 'name'), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                      subtitle: Text(
                        'Batas ${formatQuantity(Quantity.from(lowStock[i]['minimum_stock']), '${lowStock[i]['base_unit']}')}',
                        style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                      ),
                      trailing: Text(
                        formatQuantity(Quantity.from(lowStock[i]['current_stock']), '${lowStock[i]['base_unit']}'),
                        style: WarungTokens.moneySmallStyle(color: WarungTokens.warning, weight: FontWeight.w600),
                      ),
                    ),
                    if (i < lowStock.take(5).length - 1) const Divider(),
                  ],
                ],
              ),
            ),
          ],

          const SizedBox(height: 12),

          // 3. Recent Transactions
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Transaksi Terbaru', subtitle: 'Penjualan terbaru di kasir'),
                if (sales.isEmpty)
                  const EmptyNotice('Belum ada transaksi hari ini.', icon: Icons.receipt_long_outlined)
                else
                  for (var i = 0; i < sales.take(6).length; i++) ...[
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: Text(
                        rowTitle(sales[i], 'invoice_number'),
                        style: WarungTokens.moneySmallStyle(weight: FontWeight.w600),
                      ),
                      subtitle: Text(
                        '${displayDate(rowTitle(sales[i], 'business_date'))} • ${saleStatusLabel(rowTitle(sales[i], 'status'))}',
                        style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                      ),
                      trailing: Text(
                        moneyFromRow(sales[i], 'total'),
                        style: WarungTokens.moneySmallStyle(
                          color: sales[i]['status'] == 'voided' ? WarungTokens.negative : WarungTokens.ink,
                          weight: FontWeight.w600,
                        ),
                      ),
                    ),
                    if (i < sales.take(6).length - 1) const Divider(),
                  ],
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _StatColumn extends StatelessWidget {
  const _StatColumn({
    required this.label,
    required this.value,
    required this.color,
  });

  final String label;
  final String value;
  final Color color;

  @override
  Widget build(BuildContext context) => Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            label,
            style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: WarungTokens.muted),
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
          const SizedBox(height: 4),
          FittedBox(
            fit: BoxFit.scaleDown,
            alignment: Alignment.centerLeft,
            child: Text(value, style: WarungTokens.moneySmallStyle(color: color, weight: FontWeight.w600)),
          ),
        ],
      );
}

class _CashRow extends StatelessWidget {
  const _CashRow({
    required this.type,
    required this.title,
    required this.amount,
    required this.isPendingQris,
    this.onTap,
  });

  final String type;
  final String title;
  final String amount;
  final bool isPendingQris;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final icon = switch (type) {
      'cash' => Icons.payments_outlined,
      'bank' => Icons.account_balance_outlined,
      _ => Icons.qr_code_2,
    };
    final subtitle = switch (type) {
      'cash' => 'Siap digunakan di kasir',
      'bank' => 'Saldo operasional & transfer',
      _ => isPendingQris ? 'Menunggu pencairan ke bank' : 'Semua saldo sudah cair',
    };
    return ListTile(
      contentPadding: EdgeInsets.zero,
      onTap: onTap,
      leading: Icon(icon, size: 20, color: WarungTokens.inkSecondary),
      title: Text(title, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
      subtitle: Text(subtitle, style: const TextStyle(fontSize: 12, color: WarungTokens.muted)),
      trailing: Text(
        amount,
        style: WarungTokens.moneySmallStyle(
          color: isPendingQris ? WarungTokens.warning : WarungTokens.ink,
          weight: FontWeight.w600,
        ),
      ),
    );
  }
}
