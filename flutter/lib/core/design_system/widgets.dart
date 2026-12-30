import 'package:flutter/material.dart';

import '../values.dart';
import 'warung_tokens.dart';

/// Maps a menu category or name to the bundled local food photography asset.
String menuPhotoAsset({String? categoryId, String? categoryName, String? menuName}) {
  final lowerName = (menuName ?? '').toLowerCase();
  final lowerCat = '${categoryId ?? ''} ${categoryName ?? ''}'.toLowerCase();

  if (lowerCat.contains('drink') ||
      lowerCat.contains('minum') ||
      lowerName.contains('es ') ||
      lowerName.contains('teh') ||
      lowerName.contains('jeruk') ||
      lowerName.contains('kopi')) {
    return 'assets/images/menu_minum.jpg';
  }
  if (lowerName.contains('sayur') ||
      lowerName.contains('kangkung') ||
      lowerName.contains('capcay') ||
      lowerName.contains('tumis') ||
      lowerCat.contains('sayur')) {
    return 'assets/images/menu_sayur.jpg';
  }
  if (lowerName.startsWith('nasi') ||
      lowerName.contains('paket') ||
      lowerCat.contains('food') ||
      lowerCat.contains('nasi')) {
    return 'assets/images/menu_nasi.jpg';
  }
  return 'assets/images/menu_lauk.jpg';
}

/// Constrains page content width on wide desktop browsers for comfortable scanning.
class ResponsiveContent extends StatelessWidget {
  const ResponsiveContent({
    required this.child,
    this.maxWidth = WarungTokens.contentMaxWidth,
    super.key,
  });

  final Widget child;
  final double maxWidth;

  @override
  Widget build(BuildContext context) => Align(
        alignment: Alignment.topCenter,
        child: ConstrainedBox(
          constraints: BoxConstraints(maxWidth: maxWidth),
          child: child,
        ),
      );
}

class PosSection extends StatelessWidget {
  const PosSection({
    required this.child,
    this.padding = const EdgeInsets.all(WarungTokens.space4),
    this.showTopBorder = false,
    this.showBottomBorder = true,
    super.key,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final bool showTopBorder;
  final bool showBottomBorder;

  @override
  Widget build(BuildContext context) => Container(
        width: double.infinity,
        decoration: BoxDecoration(
          color: WarungTokens.surface,
          border: Border(
            top: showTopBorder ? const BorderSide(color: WarungTokens.border) : BorderSide.none,
            bottom: showBottomBorder ? const BorderSide(color: WarungTokens.border) : BorderSide.none,
          ),
        ),
        padding: padding,
        child: child,
      );
}

class SectionHeading extends StatelessWidget {
  const SectionHeading(this.title, {this.subtitle, this.trailing, super.key});

  final String title;
  final String? subtitle;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(bottom: WarungTokens.space2),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.center,
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(title, style: Theme.of(context).textTheme.titleLarge),
                  if (subtitle != null) ...[
                    const SizedBox(height: 2),
                    Text(subtitle!, style: Theme.of(context).textTheme.bodySmall),
                  ],
                ],
              ),
            ),
            if (trailing != null) trailing!,
          ],
        ),
      );
}

class StatusTag extends StatelessWidget {
  const StatusTag({
    required this.label,
    this.color = WarungTokens.inkSecondary,
    this.background = WarungTokens.subtleBg,
    super.key,
  });

  final String label;
  final Color color;
  final Color background;

  @override
  Widget build(BuildContext context) => Container(
        padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
        decoration: BoxDecoration(
          color: background,
          borderRadius: BorderRadius.circular(6),
        ),
        child: Text(
          label,
          style: TextStyle(
            fontFamily: WarungTokens.uiFontFamily,
            fontSize: 11,
            fontWeight: FontWeight.w600,
            color: color,
          ),
        ),
      );
}

class MetricCard extends StatelessWidget {
  const MetricCard({
    required this.title,
    required this.value,
    required this.icon,
    this.caption,
    this.accent = false,
    super.key,
  });

  final String title;
  final String value;
  final IconData icon;
  final String? caption;
  final bool accent;

  @override
  Widget build(BuildContext context) {
    final valueColor = accent ? WarungTokens.accent : WarungTokens.ink;
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(WarungTokens.space4),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    title,
                    style: const TextStyle(
                      fontSize: 12,
                      fontWeight: FontWeight.w600,
                      color: WarungTokens.inkSecondary,
                    ),
                  ),
                ),
                Icon(icon, size: 18, color: WarungTokens.muted),
              ],
            ),
            const SizedBox(height: WarungTokens.space2),
            FittedBox(
              fit: BoxFit.scaleDown,
              alignment: Alignment.centerLeft,
              child: Text(value, style: WarungTokens.moneyLargeStyle(color: valueColor)),
            ),
            if (caption != null) ...[
              const SizedBox(height: 4),
              Text(caption!, style: const TextStyle(fontSize: 12, color: WarungTokens.muted)),
            ],
          ],
        ),
      ),
    );
  }
}

class SurfaceCard extends StatelessWidget {
  const SurfaceCard({required this.child, this.padding = const EdgeInsets.all(16), super.key});

  final Widget child;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) => Card(
        child: Padding(padding: padding, child: child),
      );
}

class EmptyNotice extends StatelessWidget {
  const EmptyNotice(this.message, {this.icon = Icons.inbox_outlined, super.key});
  final String message;
  final IconData icon;

  @override
  Widget build(BuildContext context) => Center(
        child: Padding(
          padding: const EdgeInsets.all(WarungTokens.space6),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(icon, size: 32, color: WarungTokens.muted),
              const SizedBox(height: 8),
              Text(
                message,
                textAlign: TextAlign.center,
                style: const TextStyle(fontSize: 13, color: WarungTokens.muted),
              ),
            ],
          ),
        ),
      );
}

Future<String?> askText(
  BuildContext context, {
  required String title,
  required String label,
  String initial = '',
  String? helper,
  TextInputType keyboardType = TextInputType.text,
}) async {
  final controller = TextEditingController(text: initial);
  final value = await showDialog<String>(
    context: context,
    builder: (context) => AlertDialog(
      title: Text(title),
      content: TextField(
        controller: controller,
        autofocus: true,
        keyboardType: keyboardType,
        decoration: InputDecoration(labelText: label, helperText: helper),
        onSubmitted: (text) => Navigator.pop(context, text),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('Batal')),
        FilledButton(onPressed: () => Navigator.pop(context, controller.text), child: const Text('Simpan')),
      ],
    ),
  );
  controller.dispose();
  return value;
}

Future<Money?> askMoney(BuildContext context, String title, {String initial = ''}) async {
  final value = await askText(
    context,
    title: title,
    label: 'Nominal (Rp)',
    initial: initial,
    keyboardType: TextInputType.number,
  );
  if (value == null) return null;
  final whole = int.tryParse(value.replaceAll(RegExp(r'[^0-9-]'), ''));
  if (whole == null) return Money.zero;
  return Money.rupiah(whole);
}

String rowTitle(Map<String, dynamic> row, String key) => '${row[key] ?? '-'}';

String moneyFromRow(Map<String, dynamic> row, String key) => formatRupiah(Money.from(row[key]));

String roleLabel(String role) => switch (role.toLowerCase()) {
      'owner' => 'Pemilik',
      'cashier' => 'Kasir',
      _ => 'Stok & Dapur',
    };

String accountTypeLabel(String type) => switch (type.toLowerCase()) {
      'cash' => 'Kas Tunai',
      'bank' => 'Rekening Bank',
      'qris_clearing' => 'QRIS Belum Cair',
      _ => type,
    };

String accountingTypeLabel(String type) => switch (type.toLowerCase()) {
      'operating_expense' => 'Biaya Operasional',
      'owner_equity' => 'Modal Pemilik',
      'owner_draw' => 'Tarik Dana Pemilik',
      'inventory_purchase' => 'Belanja Bahan',
      'payable_settlement' => 'Pelunasan Tempo',
      _ => 'Lainnya',
    };

String paymentMethodLabel(String method) => switch (method.toLowerCase()) {
      'cash' => 'Tunai',
      'qris' => 'QRIS',
      'transfer' => 'Transfer Bank',
      'payable' => 'Tempo',
      _ => method,
    };

String paymentStatusLabel(String status) => switch (status.toLowerCase()) {
      'paid' => 'Lunas',
      'unpaid' => 'Tempo',
      _ => status,
    };

String saleStatusLabel(String status) => switch (status.toLowerCase()) {
      'voided' => 'Dibatalkan',
      'completed' => 'Selesai',
      _ => status,
    };

String transactionTypeLabel(String rawType) => switch (rawType.toLowerCase()) {
      'sale' || 'sale_in' => 'Penjualan Kasir',
      'sale_void_reversal' => 'Pengembalian Batal',
      'purchase' => 'Belanja Bahan',
      'purchase_payable_settlement' => 'Pelunasan Tempo',
      'expense' || 'operating_expense' => 'Biaya Operasional',
      'owner_equity' => 'Setoran Modal',
      'owner_draw' => 'Tarik Dana Pemilik',
      'transfer_out' => 'Transfer Keluar',
      'transfer_in' => 'Transfer Masuk',
      'qris_settlement_out' => 'Pencairan QRIS (Keluar)',
      'qris_settlement_in' => 'Pencairan QRIS (Masuk)',
      _ => rawType.replaceAll('_', ' '),
    };

String stockMovementLabel(String rawType) => switch (rawType.toLowerCase()) {
      'opening' => 'Stok Awal',
      'purchase' => 'Belanja Masuk',
      'adjustment_in' => 'Tambah Koreksi',
      'usage' => 'Pemakaian Dapur',
      'waste' => 'Rusak / Terbuang',
      'adjustment_out' => 'Kurangi Koreksi',
      'sale_deduction' => 'Terpakai Penjualan',
      'sale_reversal' => 'Kembali dari Batal',
      _ => rawType.replaceAll('_', ' '),
    };

String auditActionLabel(String rawAction) => switch (rawAction.toUpperCase()) {
      'VOID_SALE' => 'Pembatalan Transaksi',
      'CLOSE_CASH_DAY' => 'Tutup Kas Harian',
      'UPDATE_SETTINGS' => 'Perbarui Profil Usaha',
      'ADJUST_STOCK' => 'Penyesuaian Stok',
      'POST_EXPENSE' => 'Pencatatan Biaya',
      'SETTLE_QRIS' => 'Pencairan QRIS',
      'TRANSFER_CASH' => 'Pindah Saldo Kas',
      _ => rawAction.replaceAll('_', ' '),
    };

String auditEntityLabel(String rawEntity) => switch (rawEntity.toLowerCase()) {
      'sale' || 'sales' => 'Transaksi',
      'cash_closing' || 'cash_closings' => 'Kas Harian',
      'business_settings' || 'settings' => 'Pengaturan',
      'ingredient' || 'ingredients' || 'stock_movements' => 'Stok Bahan',
      'expense' || 'expenses' => 'Keuangan',
      'purchase' || 'purchases' => 'Belanja',
      _ => rawEntity.replaceAll('_', ' '),
    };
