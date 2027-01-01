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
    final businessName = '${state.rows('business_settings').firstOrNull?['business_name'] ?? 'Warung Tiga Siti'}';

    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        children: [
          // 1. Warm Culinary Hero Summary Card
          HeroBannerCard(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Icon(Icons.storefront_outlined, size: 20, color: WarungTokens.accent),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            businessName,
                            style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700, color: WarungTokens.ink),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                          Text(
                            displayDate(jakartaDate()),
                            style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                        ],
                      ),
                    ),
                    StatusTag(
                      label: txCount > 0 ? '$txCount laku' : 'Buka',
                      color: WarungTokens.positiveDark,
                      background: WarungTokens.positiveSoft,
                    ),
                  ],
                ),
                const SizedBox(height: 14),
                const Text(
                  'Penjualan Hari Ini',
                  style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary),
                ),
                const SizedBox(height: 2),
                FittedBox(
                  fit: BoxFit.scaleDown,
                  alignment: Alignment.centerLeft,
                  child: Text(
                    moneyFromRow(report, 'net_sales'),
                    style: WarungTokens.heroMoneyStyle(),
                  ),
                ),
                const SizedBox(height: 3),
                Text(
                  txCount > 0
                      ? '$txCount jualan selesai • ${report['cogs_source_label'] ?? 'Perkiraan modal masak'}'
                      : 'Belum ada jualan hari ini',
                  style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                ),
                const SizedBox(height: 14),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    if (onOpenPos != null)
                      FilledButton.icon(
                        onPressed: onOpenPos,
                        style: FilledButton.styleFrom(
                          backgroundColor: WarungTokens.accent,
                          foregroundColor: Colors.white,
                        ),
                        icon: const Icon(Icons.point_of_sale_outlined, size: 18),
                        label: const Text('Buka Kasir'),
                      ),
                    if (onOpenFinance != null)
                      OutlinedButton.icon(
                        onPressed: onOpenFinance,
                        icon: const Icon(Icons.lock_outline, size: 17),
                        label: const Text('Hitung Laci'),
                      ),
                  ],
                ),
                const SizedBox(height: 14),
                const Divider(),
                Padding(
                  padding: const EdgeInsets.only(top: 12),
                  child: IntrinsicHeight(
                    child: Row(
                      children: [
                        Expanded(
                          child: _StatColumn(
                            label: report['cogs_is_estimated'] == true ? 'Perkiraan Untung' : 'Untung Bersih',
                            value: formatRupiah(operatingProfit),
                            color: operatingProfit >= Money.zero ? WarungTokens.positiveDark : WarungTokens.negative,
                          ),
                        ),
                        const VerticalDivider(width: 20),
                        Expanded(
                          child: _StatColumn(
                            label: 'Pengeluaran',
                            value: formatRupiah(opExpenses),
                            color: opExpenses > Money.zero ? WarungTokens.negative : WarungTokens.ink,
                          ),
                        ),
                        const VerticalDivider(width: 20),
                        Expanded(
                          child: _StatColumn(
                            label: 'Modal Masak',
                            value: formatRupiah(cogsTotal),
                            color: WarungTokens.ink,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ),
          ),

          const SizedBox(height: 16),

          // 2. Responsive Cash Position Section (directly on canvas)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 2),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SectionHeading(
                  'Uang di Warung',
                  subtitle: 'Total semua uang ${formatRupiah(totalLiquidity)}',
                  trailing: onOpenFinance == null
                      ? null
                      : TextButton(
                          onPressed: onOpenFinance,
                          child: const Text('Atur ›'),
                        ),
                ),
                LayoutBuilder(
                  builder: (context, constraints) {
                    if (balances.length >= 3 && constraints.maxWidth >= 520) {
                      return Row(
                        children: [
                          for (var i = 0; i < balances.length; i++) ...[
                            Expanded(
                              child: _CashKpiTile(
                                row: balances[i],
                                onTap: onOpenFinance,
                              ),
                            ),
                            if (i < balances.length - 1) const SizedBox(width: 8),
                          ],
                        ],
                      );
                    }
                    final cash = balances.where((b) => b['account_type'] == 'cash').firstOrNull;
                    final bank = balances.where((b) => b['account_type'] == 'bank').firstOrNull;
                    final qris = balances.where((b) => b['account_type'] == 'qris_clearing').firstOrNull;
                    if (cash != null && bank != null && qris != null) {
                      return Column(
                        children: [
                          Row(
                            children: [
                              Expanded(child: _CashKpiTile(row: cash, onTap: onOpenFinance)),
                              const SizedBox(width: 8),
                              Expanded(child: _CashKpiTile(row: bank, onTap: onOpenFinance)),
                            ],
                          ),
                          const SizedBox(height: 8),
                          _CashCompactRow(row: qris, onTap: onOpenFinance),
                        ],
                      );
                    }
                    return Column(
                      children: [
                        for (var i = 0; i < balances.length; i++) ...[
                          _CashCompactRow(row: balances[i], onTap: onOpenFinance),
                          if (i < balances.length - 1) const SizedBox(height: 8),
                        ],
                      ],
                    );
                  },
                ),
              ],
            ),
          ),

          if (lowStock.isNotEmpty) ...[
            const SizedBox(height: 12),
            WarungCard(
              padding: const EdgeInsets.all(14),
              borderColor: WarungTokens.accentBorder,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      const Icon(Icons.warning_amber_rounded, size: 20, color: WarungTokens.warningDark),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text('Bahan Hampir Habis', style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: WarungTokens.ink)),
                            Text('${lowStock.length} bahan hampir habis, perlu belanja', style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted)),
                          ],
                        ),
                      ),
                      if (onOpenInventory != null)
                        TextButton(
                          onPressed: onOpenInventory,
                          child: const Text('Bahan ›'),
                        ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  for (var i = 0; i < lowStock.take(5).length; i++) ...[
                    Builder(
                      builder: (context) {
                        final item = lowStock[i];
                        final current = Quantity.from(item['current_stock']);
                        final minimum = Quantity.from(item['minimum_stock']);
                        final ratio = minimum > Quantity.zero
                            ? (current.units / (minimum.units * 2)).clamp(0.0, 1.0)
                            : 0.0;
                        return InkWell(
                          onTap: onOpenInventory,
                          borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
                          child: ConstrainedBox(
                            constraints: const BoxConstraints(minHeight: 48),
                            child: Padding(
                              padding: const EdgeInsets.symmetric(vertical: 8),
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  Row(
                                    children: [
                                      Expanded(
                                        child: Text(
                                          rowTitle(item, 'name'),
                                          style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5, color: WarungTokens.ink),
                                          maxLines: 1,
                                          overflow: TextOverflow.ellipsis,
                                        ),
                                      ),
                                      Text(
                                        formatQuantity(current, '${item['base_unit']}'),
                                        style: WarungTokens.moneySmallStyle(color: WarungTokens.warningDark, weight: FontWeight.w700),
                                      ),
                                    ],
                                  ),
                                  const SizedBox(height: 5),
                                  Row(
                                    children: [
                                      Expanded(
                                        child: ClipRRect(
                                          borderRadius: BorderRadius.circular(2),
                                          child: LinearProgressIndicator(
                                            minHeight: 4,
                                            value: ratio,
                                            backgroundColor: WarungTokens.subtleBg,
                                            color: WarungTokens.warning,
                                          ),
                                        ),
                                      ),
                                      const SizedBox(width: 8),
                                      Text(
                                        'Min ${formatQuantity(minimum, '${item['base_unit']}')}',
                                        style: const TextStyle(fontSize: 11, color: WarungTokens.muted),
                                      ),
                                    ],
                                  ),
                                ],
                              ),
                            ),
                          ),
                        );
                      },
                    ),
                    if (i < lowStock.take(5).length - 1) const Divider(),
                  ],
                ],
              ),
            ),
          ],

          const SizedBox(height: 12),

          // 3. Recent Transactions Card
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                SectionHeading(
                  'Catatan Jualan Terbaru',
                  subtitle: 'Jualan terbaru di kasir',
                  trailing: onOpenPos == null
                      ? null
                      : TextButton(
                          onPressed: onOpenPos,
                          child: const Text('Kasir ›'),
                        ),
                ),
                if (sales.isEmpty)
                  const EmptyNotice('Belum ada jualan hari ini.', icon: Icons.receipt_long_outlined)
                else
                  for (var i = 0; i < sales.take(6).length; i++) ...[
                    Builder(
                      builder: (context) {
                        final sale = sales[i];
                        final voided = sale['status'] == 'voided';
                        return Padding(
                          padding: const EdgeInsets.symmetric(vertical: 8),
                          child: Row(
                            children: [
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Row(
                                      children: [
                                        Flexible(
                                          child: Text(
                                            rowTitle(sale, 'invoice_number'),
                                            style: WarungTokens.codeMonoSmallStyle(color: WarungTokens.ink, weight: FontWeight.w700),
                                            maxLines: 1,
                                            overflow: TextOverflow.ellipsis,
                                          ),
                                        ),
                                        const SizedBox(width: 6),
                                        StatusTag(
                                          label: saleStatusLabel(rowTitle(sale, 'status')),
                                          color: voided ? WarungTokens.negative : WarungTokens.positiveDark,
                                          background: voided ? WarungTokens.negativeSoft : WarungTokens.positiveSoft,
                                        ),
                                      ],
                                    ),
                                    const SizedBox(height: 2),
                                    Text(
                                      displayDate(rowTitle(sales[i], 'business_date')),
                                      style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(width: 8),
                              Text(
                                moneyFromRow(sale, 'total'),
                                style: WarungTokens.moneySmallStyle(
                                  color: voided ? WarungTokens.negative : WarungTokens.ink,
                                  weight: FontWeight.w700,
                                ),
                              ),
                            ],
                          ),
                        );
                      },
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
          const SizedBox(height: 3),
          FittedBox(
            fit: BoxFit.scaleDown,
            alignment: Alignment.centerLeft,
            child: Text(value, style: WarungTokens.moneySmallStyle(color: color, weight: FontWeight.w700)),
          ),
        ],
      );
}

class _CashKpiTile extends StatelessWidget {
  const _CashKpiTile({required this.row, this.onTap});

  final Map<String, dynamic> row;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final type = '${row['account_type']}';
    final icon = switch (type) {
      'cash' => Icons.payments_outlined,
      'bank' => Icons.account_balance_outlined,
      _ => Icons.qr_code_2,
    };
    final bg = switch (type) {
      'cash' => WarungTokens.positiveSoft,
      'bank' => WarungTokens.infoSoft,
      _ => WarungTokens.accentSoft,
    };
    final fg = switch (type) {
      'cash' => WarungTokens.positive,
      'bank' => WarungTokens.info,
      _ => WarungTokens.accent,
    };
    return KpiCompactCard(
      title: rowTitle(row, 'name'),
      value: moneyFromRow(row, 'current_balance'),
      icon: icon,
      iconBackground: bg,
      iconColor: fg,
      valueColor: WarungTokens.ink,
      caption: accountTypeLabel(type),
      subtle: false,
      onTap: onTap,
    );
  }
}

class _CashCompactRow extends StatelessWidget {
  const _CashCompactRow({required this.row, this.onTap});

  final Map<String, dynamic> row;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final type = '${row['account_type']}';
    final icon = switch (type) {
      'cash' => Icons.payments_outlined,
      'bank' => Icons.account_balance_outlined,
      _ => Icons.qr_code_2,
    };
    final subtitle = switch (type) {
      'cash' => 'Catatan uang di laci',
      'bank' => 'Catatan uang Transfer',
      _ => 'Catatan uang Qris',
    };
    return WarungCard(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
      color: WarungTokens.surface,
      borderColor: WarungTokens.border,
      onTap: onTap,
      child: Row(
        children: [
          Icon(
            icon,
            size: 20,
            color: type == 'qris_clearing' ? WarungTokens.accent : WarungTokens.inkSecondary,
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(rowTitle(row, 'name'), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13, color: WarungTokens.ink)),
                Text(
                  subtitle,
                  style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                ),
              ],
            ),
          ),
          const SizedBox(width: 8),
          Text(
            moneyFromRow(row, 'current_balance'),
            style: WarungTokens.moneySmallStyle(
              color: WarungTokens.ink,
              weight: FontWeight.w700,
            ),
          ),
        ],
      ),
    );
  }
}
