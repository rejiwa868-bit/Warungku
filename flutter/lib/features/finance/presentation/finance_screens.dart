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
        length: 4,
        child: Column(
          children: [
            const Material(
              color: WarungTokens.surface,
              child: TabBar(
                isScrollable: true,
                tabAlignment: TabAlignment.start,
                tabs: [
                  Tab(text: 'Saldo'),
                  Tab(text: 'Biaya & Modal'),
                  Tab(text: 'QRIS'),
                  Tab(text: 'Tutup Kas'),
                ],
              ),
            ),
            Expanded(
              child: TabBarView(
                children: [
                  _AccountsTab(state: state),
                  _ExpensesTab(state: state),
                  _QrisTab(state: state),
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
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          PosSection(
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Total Saldo Usaha',
                  style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary),
                ),
                const SizedBox(height: 4),
                Text(formatRupiah(total), style: WarungTokens.heroMoneyStyle()),
                const SizedBox(height: 4),
                const Text(
                  'Gabungan kas tunai laci, rekening bank & QRIS belum cair',
                  style: TextStyle(fontSize: 12, color: WarungTokens.muted),
                ),
                const SizedBox(height: 14),
                FilledButton.icon(
                  onPressed: () => _transferDialog(context, ref, accounts),
                  icon: const Icon(Icons.swap_horiz, size: 18),
                  label: const Text('Pindah Saldo'),
                ),
                const SizedBox(height: 18),
                const Divider(),
                for (var i = 0; i < accounts.length; i++) ...[
                  ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: Icon(
                      accounts[i]['account_type'] == 'cash'
                          ? Icons.payments_outlined
                          : accounts[i]['account_type'] == 'bank'
                              ? Icons.account_balance_outlined
                              : Icons.qr_code_2,
                      size: 20,
                      color: WarungTokens.inkSecondary,
                    ),
                    title: Text('${accounts[i]['name']}', style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                    subtitle: Text(
                      accountTypeLabel('${accounts[i]['account_type']}'),
                      style: TextStyle(
                        fontSize: 12,
                        color: accounts[i]['account_type'] == 'qris_clearing' &&
                                Money.from(accounts[i]['current_balance']) > Money.zero
                            ? WarungTokens.warning
                            : WarungTokens.muted,
                      ),
                    ),
                    trailing: Text(
                      moneyFromRow(accounts[i], 'current_balance'),
                      style: WarungTokens.moneySmallStyle(weight: FontWeight.w600),
                    ),
                  ),
                  if (i < accounts.length - 1) const Divider(indent: 36),
                ],
              ],
            ),
          ),
          const SizedBox(height: 12),
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Mutasi Kas Terbaru', subtitle: 'Uang masuk & keluar tiap akun'),
                if (transactions.isEmpty)
                  const EmptyNotice('Penjualan, biaya harian, belanja bahan, dan pencairan QRIS akan tercatat di sini.')
                else
                  for (var i = 0; i < transactions.length; i++) ...[
                    Builder(
                      builder: (context) {
                        final tx = transactions[i];
                        final amount = Money.from(tx['amount']);
                        final positive = amount >= Money.zero;
                        final label = transactionTypeLabel('${tx['transaction_type']}');
                        final note = '${tx['note'] ?? ''}'.trim();
                        return ListTile(
                          contentPadding: EdgeInsets.zero,
                          title: Text(note.isEmpty ? label : note, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                          subtitle: Text(
                            '${displayDate('${tx['transaction_date'] ?? ''}')} • $label',
                            style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                          ),
                          trailing: Text(
                            formatRupiah(amount),
                            style: WarungTokens.moneySmallStyle(
                              color: positive ? WarungTokens.positive : WarungTokens.negative,
                              weight: FontWeight.w600,
                            ),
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

  Future<void> _transferDialog(BuildContext context, WidgetRef ref, List<Map<String, dynamic>> accounts) async {
    if (accounts.length < 2) return;
    var from = '${accounts.first['account_id']}';
    var to = '${accounts[1]['account_id']}';
    final amount = TextEditingController();
    final note = TextEditingController();
    await showDialog<void>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setState) => AlertDialog(
          title: const Text('Pindah Saldo Antar Akun'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Text(
                'Pindah saldo tidak dihitung sebagai penjualan maupun biaya.',
                style: TextStyle(fontSize: 12, color: WarungTokens.muted),
              ),
              const SizedBox(height: 12),
              DropdownButtonFormField<String>(
                value: from,
                decoration: const InputDecoration(labelText: 'Dari Akun'),
                items: accounts.map((row) => DropdownMenuItem(value: '${row['account_id']}', child: Text('${row['name']}'))).toList(),
                onChanged: (value) => setState(() => from = value ?? from),
              ),
              const SizedBox(height: 8),
              DropdownButtonFormField<String>(
                value: to,
                decoration: const InputDecoration(labelText: 'Ke Akun'),
                items: accounts.map((row) => DropdownMenuItem(value: '${row['account_id']}', child: Text('${row['name']}'))).toList(),
                onChanged: (value) => setState(() => to = value ?? to),
              ),
              const SizedBox(height: 8),
              TextField(controller: amount, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Nominal (Rp)')),
              const SizedBox(height: 8),
              TextField(controller: note, decoration: const InputDecoration(labelText: 'Catatan')),
            ],
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(dialogContext), child: const Text('Batal')),
            FilledButton(
              onPressed: () async {
                await ref.read(warungControllerProvider.notifier).transferCash(from, to, Money.from(amount.text), note.text);
                if (dialogContext.mounted) Navigator.pop(dialogContext);
              },
              child: const Text('Pindahkan'),
            ),
          ],
        ),
      ),
    );
    amount.dispose();
    note.dispose();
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
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          PosSection(
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
            child: SectionHeading(
              'Biaya & Modal',
              subtitle: 'Pengeluaran harian, setoran modal, dan tarik dana pemilik.',
              trailing: FilledButton.icon(
                onPressed: () => _newExpense(context, ref, state),
                icon: const Icon(Icons.add, size: 18),
                label: const Text('Catat'),
              ),
            ),
          ),
          const SizedBox(height: 12),
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 8),
            child: expenses.isEmpty
                ? const EmptyNotice('Belum ada catatan biaya atau modal.', icon: Icons.receipt_long_outlined)
                : Column(
                    children: [
                      for (var i = 0; i < expenses.length; i++) ...[
                        Builder(
                          builder: (context) {
                            final expense = expenses[i];
                            final category = state.rows('expense_categories').where((row) => row['id'] == expense['expense_category_id']).firstOrNull;
                            final accType = '${category?['accounting_type'] ?? 'operating_expense'}';
                            final isEquityIn = accType == 'owner_equity';
                            return ListTile(
                              contentPadding: EdgeInsets.zero,
                              title: Text('${category?['name'] ?? 'Pengeluaran'}', style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                              subtitle: Text(
                                '${displayDate('${expense['expense_date']}')} • ${'${expense['note'] ?? ''}'.isNotEmpty ? expense['note'] : paymentMethodLabel('${expense['payment_method'] ?? 'cash'}')}\n'
                                '${accountingTypeLabel(accType)}',
                                style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                              ),
                              trailing: Text(
                                moneyFromRow(expense, 'amount'),
                                style: WarungTokens.moneySmallStyle(
                                  color: isEquityIn ? WarungTokens.positive : WarungTokens.negative,
                                  weight: FontWeight.w600,
                                ),
                              ),
                            );
                          },
                        ),
                        if (i < expenses.length - 1) const Divider(),
                      ],
                    ],
                  ),
          ),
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
            const ListTile(title: Text('Pilih Kategori', style: TextStyle(fontWeight: FontWeight.w700))),
            ...categories.map((row) => ListTile(
                  title: Text('${row['name']}'.replaceAll('Owner', 'Pemilik').replaceAll('Prive / ', '')),
                  subtitle: Text(accountingTypeLabel('${row['accounting_type']}')),
                  onTap: () => Navigator.pop(context, row),
                )),
          ],
        ),
      ),
    );
    if (category == null || !context.mounted) return;
    final amount = await askMoney(context, 'Nominal Transaksi (Rp)');
    if (amount == null || !context.mounted) return;
    final note = await askText(context, title: 'Keterangan', label: 'Catatan singkat');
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

class _QrisTab extends ConsumerWidget {
  const _QrisTab({required this.state});
  final WarungState state;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final accounts = state.rows('account_balances');
    final qris = accounts.where((row) => row['account_type'] == 'qris_clearing').firstOrNull;
    final settlements = state.rows('qris_settlements');
    return ResponsiveContent(
      child: ListView(
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          PosSection(
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Dana QRIS Belum Cair',
                  style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary),
                ),
                const SizedBox(height: 4),
                Text(
                  qris == null ? 'Rp0' : moneyFromRow(qris, 'current_balance'),
                  style: WarungTokens.heroMoneyStyle(),
                ),
                const SizedBox(height: 4),
                const Text(
                  'Terpisah dari kas tunai hingga dicairkan ke rekening bank.',
                  style: TextStyle(fontSize: 12, color: WarungTokens.muted),
                ),
                const SizedBox(height: 14),
                FilledButton.icon(
                  onPressed: qris == null ? null : () => _settle(context, ref, accounts, qris),
                  icon: const Icon(Icons.account_balance, size: 18),
                  label: const Text('Cairkan ke Rekening'),
                ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Riwayat Pencairan QRIS'),
                if (settlements.isEmpty)
                  const EmptyNotice('Belum ada riwayat pencairan QRIS.', icon: Icons.qr_code_2)
                else
                  for (var i = 0; i < settlements.length; i++) ...[
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: Text(displayDate('${settlements[i]['settlement_date']}'), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                      subtitle: Text(
                        'Total ${moneyFromRow(settlements[i], 'gross_amount')} • Admin ${moneyFromRow(settlements[i], 'fee_amount')}',
                        style: WarungTokens.moneySmallStyle(color: WarungTokens.muted),
                      ),
                      trailing: Text(
                        moneyFromRow(settlements[i], 'net_amount'),
                        style: WarungTokens.moneySmallStyle(color: WarungTokens.positive, weight: FontWeight.w600),
                      ),
                    ),
                    if (i < settlements.length - 1) const Divider(),
                  ],
              ],
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _settle(BuildContext context, WidgetRef ref, List<Map<String, dynamic>> accounts, Map<String, dynamic> qris) async {
    final destinations = accounts.where((row) => row['account_type'] != 'qris_clearing').toList();
    if (destinations.isEmpty) return;
    final gross = await askMoney(context, 'Total QRIS (Rp)', initial: '${Money.from(qris['current_balance']).wholeRupiah}');
    if (gross == null || !context.mounted) return;
    final fee = await askMoney(context, 'Biaya Admin / MDR (Rp)', initial: '0');
    if (fee == null || !context.mounted) return;
    final reference = await askText(context, title: 'Nomor Referensi Bank', label: 'Referensi (opsional)');
    if (reference == null) return;
    await ref.read(warungControllerProvider.notifier).settleQris(
          sourceId: '${qris['account_id']}',
          destinationId: '${destinations.first['account_id']}',
          gross: gross,
          fee: fee,
          reference: reference,
          note: '',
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
        padding: const EdgeInsets.only(bottom: 24),
        children: [
          PosSection(
            padding: const EdgeInsets.all(20),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('Tutup Kas Harian • ${displayDate(jakartaDate())}', style: Theme.of(context).textTheme.titleLarge),
                const SizedBox(height: 4),
                const Text(
                  'Hitung uang fisik di laci lalu cocokkan dengan saldo catatan aplikasi.',
                  style: TextStyle(fontSize: 12, color: WarungTokens.muted),
                ),
                if (cash != null) ...[
                  const SizedBox(height: 14),
                  const Text('Saldo Kas Sistem', style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: WarungTokens.inkSecondary)),
                  const SizedBox(height: 4),
                  Text(moneyFromRow(cash, 'current_balance'), style: WarungTokens.heroMoneyStyle()),
                  const SizedBox(height: 14),
                  FilledButton.icon(
                    onPressed: () async {
                      final actual = await askMoney(context, 'Uang Fisik di Laci (Rp)', initial: '${Money.from(cash['current_balance']).wholeRupiah}');
                      if (actual == null || !context.mounted) return;
                      final note = await askText(context, title: 'Catatan Tutup Kas', label: 'Alasan selisih (wajib bila ada selisih)');
                      if (note == null) return;
                      await ref.read(warungControllerProvider.notifier).closeCashDay(actual, note);
                    },
                    icon: const Icon(Icons.lock_outline, size: 18),
                    label: const Text('Simpan Tutup Kas'),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: 12),
          PosSection(
            showTopBorder: true,
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const SectionHeading('Riwayat Tutup Kas'),
                if (closings.isEmpty)
                  const EmptyNotice('Belum ada riwayat tutup kas.', icon: Icons.event_available_outlined)
                else
                  for (var i = 0; i < closings.length; i++) ...[
                    Builder(
                      builder: (context) {
                        final cl = closings[i];
                        final diff = Money.from(cl['difference']);
                        final hasDiff = diff != Money.zero;
                        return ListTile(
                          contentPadding: EdgeInsets.zero,
                          title: Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(displayDate('${cl['business_date']}'), style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14)),
                              StatusTag(
                                label: hasDiff ? 'Selisih ${formatRupiah(diff)}' : 'Cocok',
                                color: hasDiff ? WarungTokens.warning : WarungTokens.positive,
                                background: hasDiff ? WarungTokens.warningSoft : WarungTokens.positiveSoft,
                              ),
                            ],
                          ),
                          subtitle: Text(
                            'Sistem ${moneyFromRow(cl, 'expected_cash')} • Fisik ${moneyFromRow(cl, 'actual_cash')}',
                            style: WarungTokens.moneySmallStyle(color: WarungTokens.muted),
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
