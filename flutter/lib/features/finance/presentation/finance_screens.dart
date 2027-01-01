import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../app/application/warung_controller.dart';
import '../../../core/design_system/warung_tokens.dart';
import '../../../core/design_system/widgets.dart';
import '../../../core/values.dart';

class FinanceScreen extends StatelessWidget {
  const FinanceScreen({required this.state, super.key});
  final WarungState state;

  @override
  Widget build(BuildContext context) => DefaultTabController(
        length: 3,
        child: Column(
          children: [
            const Material(
              color: WarungTokens.surface,
              child: TabBar(
                isScrollable: true,
                tabAlignment: TabAlignment.start,
                tabs: [
                  Tab(text: 'Uang Warung'),
                  Tab(text: 'Keluar & Modal'),
                  Tab(text: 'Hitung Laci'),
                ],
              ),
            ),
            Expanded(
              child: TabBarView(
                children: [
                  _AccountsTab(state: state),
                  _ExpensesTab(state: state),
                  _CashClosingTab(state: state),
                ],
              ),
            ),
          ],
        ),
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
    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        children: [
          HeroBannerCard(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                      children: const [
                        Icon(Icons.account_balance_wallet_outlined, size: 20, color: WarungTokens.accent),
                        SizedBox(width: 8),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text('Semua Uang di Warung', style: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w700, color: WarungTokens.ink)),
                              Text('Catatan gabungan Uang Cash, Qris & Transfer', style: TextStyle(fontSize: 11.5, color: WarungTokens.muted)),
                            ],
                          ),
                        ),
                      ],
                    ),
                const SizedBox(height: 12),
                FittedBox(
                  fit: BoxFit.scaleDown,
                  alignment: Alignment.centerLeft,
                  child: Text(formatRupiah(total), style: WarungTokens.heroMoneyStyle()),
                ),
                const SizedBox(height: 14),
                const Divider(),
                for (var i = 0; i < accounts.length; i++) ...[
                  Builder(
                    builder: (context) {
                      final type = '${accounts[i]['account_type']}';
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
                      return Padding(
                        padding: const EdgeInsets.symmetric(vertical: 10),
                        child: Row(
                          children: [
                            Icon(
                              icon,
                              size: 19,
                              color: type == 'qris_clearing' ? WarungTokens.accent : WarungTokens.inkSecondary,
                            ),
                            const SizedBox(width: 10),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text('${accounts[i]['name']}', style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13)),
                                  Text(
                                    subtitle,
                                    style: const TextStyle(
                                      fontSize: 11.5,
                                      color: WarungTokens.muted,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                            Text(
                              moneyFromRow(accounts[i], 'current_balance'),
                              style: WarungTokens.moneySmallStyle(
                                color: WarungTokens.ink,
                                weight: FontWeight.w700,
                              ),
                            ),
                          ],
                        ),
                      );
                    },
                  ),
                  if (i < accounts.length - 1) const Divider(),
                ],
              ],
            ),
          ),
          const SizedBox(height: 10),
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Catatan Uang Masuk & Keluar', subtitle: 'Semua uang masuk & keluar di warung'),
                if (transactions.isEmpty)
                  const EmptyNotice('Jualan, pengeluaran harian, belanja pasar, dan uang Qris akan tercatat di sini.')
                else
                  for (var i = 0; i < transactions.length; i++) ...[
                    Builder(
                      builder: (context) {
                        final tx = transactions[i];
                        final amount = Money.from(tx['amount']);
                        final positive = amount >= Money.zero;
                        final label = transactionTypeLabel('${tx['transaction_type']}');
                        final note = '${tx['note'] ?? ''}'.trim();
                        return Padding(
                          padding: const EdgeInsets.symmetric(vertical: 8),
                          child: Row(
                            children: [
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      note.isEmpty ? label : note,
                                      style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                    ),
                                    Text(
                                      '${displayDate('${tx['transaction_date'] ?? ''}')} • $label',
                                      style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(width: 8),
                              Text(
                                formatRupiah(amount),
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
                    if (i < transactions.length - 1) const Divider(),
                  ],
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _ExpensesTab extends ConsumerWidget {
  const _ExpensesTab({required this.state});
  final WarungState state;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final expenses = state.rows('expenses');
    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        children: [
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: SectionHeading(
              'Uang Keluar & Modal',
              subtitle: 'Pengeluaran harian warung, tambah modal, dan ambil uang.',
              trailing: FilledButton.icon(
                onPressed: () => _newExpense(context, ref, state),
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
          if (expenses.isEmpty)
            const WarungCard(
              child: EmptyNotice('Belum ada catatan uang keluar atau modal.', icon: Icons.receipt_long_outlined),
            )
          else
            for (var i = 0; i < expenses.length; i++) ...[
              Builder(
                builder: (context) {
                  final expense = expenses[i];
                  final category = state.rows('expense_categories').where((row) => row['id'] == expense['expense_category_id']).firstOrNull;
                  final accType = '${category?['accounting_type'] ?? 'operating_expense'}';
                  final isEquityIn = accType == 'owner_equity';
                  return WarungCard(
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
                                      '${category?['name'] ?? 'Pengeluaran'}',
                                      style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 13.5),
                                      maxLines: 1,
                                      overflow: TextOverflow.ellipsis,
                                    ),
                                  ),
                                  const SizedBox(width: 6),
                                  StatusTag(
                                    label: accountingTypeLabel(accType),
                                    color: isEquityIn ? WarungTokens.positiveDark : WarungTokens.inkSecondary,
                                    background: isEquityIn ? WarungTokens.positiveSoft : WarungTokens.subtleBg,
                                  ),
                                ],
                              ),
                              const SizedBox(height: 3),
                              Text(
                                '${displayDate('${expense['expense_date']}')} • ${'${expense['note'] ?? ''}'.isNotEmpty ? expense['note'] : paymentMethodLabel('${expense['payment_method'] ?? 'cash'}')}',
                                style: const TextStyle(fontSize: 11.5, color: WarungTokens.muted),
                              ),
                            ],
                          ),
                        ),
                        const SizedBox(width: 8),
                        Text(
                          moneyFromRow(expense, 'amount'),
                          style: WarungTokens.moneySmallStyle(
                            color: isEquityIn ? WarungTokens.positiveDark : WarungTokens.negative,
                            weight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                  );
                },
              ),
              if (i < expenses.length - 1) const SizedBox(height: 8),
            ],
        ],
      ),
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
            const ListTile(title: Text('Pilih Jenis', style: TextStyle(fontWeight: FontWeight.w700))),
            ...categories.map((row) => ListTile(
                  title: Text('${row['name']}'),
                  subtitle: Text(accountingTypeLabel('${row['accounting_type']}')),
                  onTap: () => Navigator.pop(context, row),
                )),
          ],
        ),
      ),
    );
    if (category == null || !context.mounted) return;
    final amount = await askMoney(context, 'Jumlah Uang (Rp)');
    if (amount == null || !context.mounted) return;
    final note = await askText(context, title: 'Catatan', label: 'Catatan singkat');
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

class _CashClosingTab extends ConsumerWidget {
  const _CashClosingTab({required this.state});
  final WarungState state;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final closings = state.rows('cash_closings');
    final cash = state.rows('account_balances').where((row) => row['account_type'] == 'cash').firstOrNull;
    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.fromLTRB(12, 12, 12, 24),
        children: [
          HeroBannerCard(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    const Icon(Icons.lock_outline, size: 20, color: WarungTokens.accent),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('Hitung Laci Kas • ${displayDate(jakartaDate())}', style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 14)),
                          const Text('Cocokkan uang asli di laci dengan catatan di aplikasi.', style: TextStyle(fontSize: 11.5, color: WarungTokens.muted)),
                        ],
                      ),
                    ),
                  ],
                ),
                if (cash != null) ...[
                  const SizedBox(height: 12),
                  const Text('Uang Cash di Catatan', style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary)),
                  const SizedBox(height: 2),
                  FittedBox(
                    fit: BoxFit.scaleDown,
                    alignment: Alignment.centerLeft,
                    child: Text(moneyFromRow(cash, 'current_balance'), style: WarungTokens.heroMoneyStyle()),
                  ),
                  const SizedBox(height: 14),
                  FilledButton.icon(
                    onPressed: () async {
                      final actual = await askMoney(context, 'Uang Asli di Laci (Rp)', initial: '${Money.from(cash['current_balance']).wholeRupiah}');
                      if (actual == null || !context.mounted) return;
                      final note = await askText(context, title: 'Catatan Hitung Laci', label: 'Alasan beda (wajib bila tidak pas)');
                      if (note == null) return;
                      await ref.read(warungControllerProvider.notifier).closeCashDay(actual, note);
                    },
                    style: FilledButton.styleFrom(
                      backgroundColor: WarungTokens.accent,
                      foregroundColor: Colors.white,
                    ),
                    icon: const Icon(Icons.lock_outline, size: 18),
                    label: const Text('Simpan Hitung Laci'),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: 10),
          WarungCard(
            padding: const EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Catatan Hitung Laci'),
                if (closings.isEmpty)
                  const EmptyNotice('Belum ada catatan hitung laci.', icon: Icons.event_available_outlined)
                else
                  for (var i = 0; i < closings.length; i++) ...[
                    Builder(
                      builder: (context) {
                        final cl = closings[i];
                        final diff = Money.from(cl['difference']);
                        final hasDiff = diff != Money.zero;
                        return Padding(
                          padding: const EdgeInsets.symmetric(vertical: 8),
                          child: Row(
                            children: [
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(displayDate('${cl['business_date']}'), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13.5)),
                                    Text(
                                      'Catatan ${moneyFromRow(cl, 'expected_cash')} • Uang Asli ${moneyFromRow(cl, 'actual_cash')}',
                                      style: WarungTokens.moneySmallStyle(color: WarungTokens.muted).copyWith(fontSize: 11.5),
                                    ),
                                  ],
                                ),
                              ),
                              StatusTag(
                                label: hasDiff ? 'Beda ${formatRupiah(diff)}' : 'Pas',
                                color: hasDiff ? WarungTokens.warningDark : WarungTokens.positiveDark,
                                background: hasDiff ? WarungTokens.warningSoft : WarungTokens.positiveSoft,
                              ),
                            ],
                          ),
                        );
                      },
                    ),
                    if (i < closings.length - 1) const Divider(),
                  ],
              ],
            ),
          ),
        ],
      ),
    );
  }
}
