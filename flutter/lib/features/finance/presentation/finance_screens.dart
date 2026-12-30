import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/design_system/widgets.dart';
import '../../../core/values.dart';
import '../../../app/application/warung_controller.dart';

class FinanceScreen extends StatelessWidget {
  const FinanceScreen({required this.state, super.key});
  final WarungState state;

  @override
  Widget build(BuildContext context) => DefaultTabController(
        length: 4,
        child: Column(children: [
          const TabBar(
            isScrollable: true,
            tabs: [
              Tab(text: 'Saldo & mutasi'),
              Tab(text: 'Biaya & modal'),
              Tab(text: 'Settlement QRIS'),
              Tab(text: 'Tutup kas'),
            ],
          ),
          Expanded(
            child: TabBarView(children: [
              _AccountsTab(state: state),
              _ExpensesTab(state: state),
              _QrisTab(state: state),
              _CashClosingTab(state: state),
            ]),
          ),
        ]),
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
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        SurfaceCard(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          const Text('TOTAL SALDO USAHA', style: TextStyle(color: Color(0xFF707870), fontSize: 12, fontWeight: FontWeight.w600)),
          const SizedBox(height: 4),
          Text(formatRupiah(total), style: Theme.of(context).textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.w700)),
          const SizedBox(height: 12),
          FilledButton.icon(
            onPressed: () => _transferDialog(context, ref, accounts),
            icon: const Icon(Icons.swap_horiz),
            label: const Text('Pindah saldo'),
          ),
        ])),
        const SizedBox(height: 16),
        const SectionHeading('Akun kas & bank'),
        ...accounts.map((account) => Card(
              child: ListTile(
                leading: CircleAvatar(
                  backgroundColor: const Color(0xFFFBEEE7),
                  child: Icon(
                    account['account_type'] == 'cash' ? Icons.payments_outlined : account['account_type'] == 'bank' ? Icons.account_balance_outlined : Icons.qr_code_2,
                    color: const Color(0xFFC65B34),
                  ),
                ),
                title: Text('${account['name']} · ${account['account_type']}'),
                subtitle: Text('Saldo awal ${moneyFromRow(account, 'opening_balance')}'),
                trailing: Text(moneyFromRow(account, 'current_balance'), style: const TextStyle(fontWeight: FontWeight.w700)),
              ),
            )),
        const SizedBox(height: 16),
        const SectionHeading('Catatan mutasi'),
        if (transactions.isEmpty)
          const EmptyNotice('Penjualan, biaya harian, pembelian, dan settlement akan tercatat di sini.')
        else
          ...transactions.map((transaction) => Card(
                child: ListTile(
                  leading: const Icon(Icons.swap_vert),
                  title: Text('${transaction['transaction_type']} · ${moneyFromRow(transaction, 'amount')}'),
                  subtitle: Text('${transaction['note'] ?? ''} · ${displayDate('${transaction['transaction_date'] ?? ''}')}'),
                ),
              )),
      ],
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
      builder: (context) => StatefulBuilder(builder: (context, setState) => AlertDialog(
        title: const Text('Pindah saldo antar akun'),
        content: Column(mainAxisSize: MainAxisSize.min, children: [
          DropdownButtonFormField<String>(
            value: from,
            decoration: const InputDecoration(labelText: 'Dari akun'),
            items: accounts.map((row) => DropdownMenuItem(value: '${row['account_id']}', child: Text('${row['name']}'))).toList(),
            onChanged: (value) => setState(() => from = value ?? from),
          ),
          const SizedBox(height: 8),
          DropdownButtonFormField<String>(
            value: to,
            decoration: const InputDecoration(labelText: 'Ke akun'),
            items: accounts.map((row) => DropdownMenuItem(value: '${row['account_id']}', child: Text('${row['name']}'))).toList(),
            onChanged: (value) => setState(() => to = value ?? to),
          ),
          const SizedBox(height: 8),
          TextField(controller: amount, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Nominal (Rp)')),
          const SizedBox(height: 8),
          TextField(controller: note, decoration: const InputDecoration(labelText: 'Catatan')),
        ]),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context), child: const Text('Batal')),
          FilledButton(
            onPressed: () async {
              await ref.read(warungControllerProvider.notifier).transferCash(from, to, Money.from(amount.text), note.text);
              if (context.mounted) Navigator.pop(context);
            },
            child: const Text('Simpan transfer'),
          ),
        ],
      )),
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
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        Row(children: [
          const Expanded(child: SectionHeading('Biaya & modal', subtitle: 'Pengeluaran operasional, tambahan modal, dan prive owner.')),
          FilledButton.icon(onPressed: () => _newExpense(context, ref, state), icon: const Icon(Icons.add), label: const Text('Catat')),
        ]),
        if (expenses.isEmpty)
          const EmptyNotice('Belum ada catatan biaya atau modal.')
        else
          ...expenses.map((expense) {
            final category = state.rows('expense_categories').where((row) => row['id'] == expense['expense_category_id']).firstOrNull;
            return Card(
              child: ListTile(
                leading: const Icon(Icons.receipt_long_outlined),
                title: Text('${category?['name'] ?? 'Pengeluaran'} · ${moneyFromRow(expense, 'amount')}'),
                subtitle: Text('${displayDate('${expense['expense_date']}')} · ${expense['note'] ?? ''}'),
                trailing: Text('${expense['payment_status'] ?? 'paid'}'),
              ),
            );
          }),
      ],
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
            const ListTile(title: Text('Pilih kategori biaya')),
            ...categories.map((row) => ListTile(
                  title: Text('${row['name']}'),
                  subtitle: Text('${row['accounting_type']}'),
                  onTap: () => Navigator.pop(context, row),
                )),
          ],
        ),
      ),
    );
    if (category == null) return;
    final amount = await askMoney(context, 'Nominal transaksi (Rp)');
    if (amount == null) return;
    final note = await askText(context, title: 'Catatan transaksi', label: 'Keterangan');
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
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        if (qris != null)
          MetricCard(
            title: 'QRIS belum cair',
            value: moneyFromRow(qris, 'current_balance'),
            icon: Icons.qr_code_2,
            caption: 'Saldo menunggu settlement',
          ),
        const SizedBox(height: 12),
        FilledButton.icon(
          onPressed: qris == null ? null : () => _settle(context, ref, accounts, qris),
          icon: const Icon(Icons.account_balance),
          label: const Text('Cairkan ke rekening'),
        ),
        const SizedBox(height: 20),
        const SectionHeading('Riwayat settlement'),
        if (settlements.isEmpty)
          const EmptyNotice('Belum ada settlement QRIS.')
        else
          ...settlements.map((item) => Card(
                child: ListTile(
                  leading: const Icon(Icons.payments_outlined),
                  title: Text('${moneyFromRow(item, 'gross_amount')} · biaya ${moneyFromRow(item, 'fee_amount')}'),
                  subtitle: Text('${displayDate('${item['settlement_date']}')} · ${item['reference_number'] ?? ''}'),
                  trailing: Text(moneyFromRow(item, 'net_amount'), style: const TextStyle(fontWeight: FontWeight.w700)),
                ),
              )),
      ],
    );
  }

  Future<void> _settle(BuildContext context, WidgetRef ref, List<Map<String, dynamic>> accounts, Map<String, dynamic> qris) async {
    final destinations = accounts.where((row) => row['account_type'] != 'qris_clearing').toList();
    if (destinations.isEmpty) return;
    final gross = await askMoney(context, 'Nominal bruto QRIS (Rp)', initial: '${Money.from(qris['current_balance']).wholeRupiah}');
    if (gross == null) return;
    final fee = await askMoney(context, 'Potongan MDR (Rp)', initial: '0');
    if (fee == null) return;
    final reference = await askText(context, title: 'Referensi settlement', label: 'Nomor referensi (opsional)');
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
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        const SectionHeading('Tutup kas harian', subtitle: 'Hitung uang fisik dan catat selisih untuk audit.'),
        if (cash != null) ...[
          MetricCard(title: 'Saldo kas tercatat', value: moneyFromRow(cash, 'current_balance'), icon: Icons.point_of_sale_outlined),
          const SizedBox(height: 12),
          FilledButton.icon(
            onPressed: () async {
              final actual = await askMoney(context, 'Kas aktual di laci (Rp)', initial: '${Money.from(cash['current_balance']).wholeRupiah}');
              if (actual == null) return;
              final note = await askText(context, title: 'Catatan tutup kas', label: 'Alasan selisih (jika ada)');
              if (note == null) return;
              await ref.read(warungControllerProvider.notifier).closeCashDay(actual, note);
            },
            icon: const Icon(Icons.lock_clock),
            label: const Text('Simpan tutup kas'),
          ),
        ],
        const SizedBox(height: 20),
        const SectionHeading('Riwayat tutup kas'),
        if (closings.isEmpty)
          const EmptyNotice('Belum ada tutup kas.')
        else
          ...closings.map((item) => Card(
                child: ListTile(
                  leading: const Icon(Icons.event_available_outlined),
                  title: Text(displayDate('${item['business_date']}')),
                  subtitle: Text('Ekspektasi ${moneyFromRow(item, 'expected_cash')} · Aktual ${moneyFromRow(item, 'actual_cash')}'),
                  trailing: Text(moneyFromRow(item, 'difference'), style: const TextStyle(fontWeight: FontWeight.w700)),
                ),
              )),
      ],
    );
  }
}
