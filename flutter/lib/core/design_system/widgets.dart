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

class WarungCard extends StatelessWidget {
  const WarungCard({
    required this.child,
    this.padding = const EdgeInsets.all(14),
    this.margin = EdgeInsets.zero,
    this.color = WarungTokens.surface,
    this.borderColor = WarungTokens.border,
    this.borderWidth = 1.0,
    this.borderRadius = WarungTokens.radiusCard,
    this.onTap,
    super.key,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final EdgeInsetsGeometry margin;
  final Color color;
  final Color borderColor;
  final double borderWidth;
  final double borderRadius;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final radius = BorderRadius.circular(borderRadius);
    return Padding(
      padding: margin,
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: color,
          borderRadius: radius,
          border: Border.all(color: borderColor, width: borderWidth),
        ),
        child: Material(
          color: Colors.transparent,
          borderRadius: radius,
          clipBehavior: Clip.antiAlias,
          child: onTap != null
              ? InkWell(
                  onTap: onTap,
                  borderRadius: radius,
                  child: Padding(padding: padding, child: child),
                )
              : Padding(padding: padding, child: child),
        ),
      ),
    );
  }
}

class WarungSubtleBox extends StatelessWidget {
  const WarungSubtleBox({
    required this.child,
    this.padding = const EdgeInsets.all(10),
    this.color = WarungTokens.subtleBg,
    this.borderColor,
    this.borderRadius = WarungTokens.radiusChip,
    this.onTap,
    super.key,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final Color color;
  final Color? borderColor;
  final double borderRadius;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final radius = BorderRadius.circular(borderRadius);
    return DecoratedBox(
      decoration: BoxDecoration(
        color: color,
        borderRadius: radius,
        border: borderColor != null ? Border.all(color: borderColor!) : null,
      ),
      child: Material(
        color: Colors.transparent,
        borderRadius: radius,
        clipBehavior: Clip.antiAlias,
        child: onTap != null
            ? InkWell(
                onTap: onTap,
                borderRadius: radius,
                child: Padding(padding: padding, child: child),
              )
            : Padding(padding: padding, child: child),
      ),
    );
  }
}

class HeroBannerCard extends StatelessWidget {
  const HeroBannerCard({
    required this.child,
    this.padding = const EdgeInsets.all(16),
    this.margin = EdgeInsets.zero,
    super.key,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final EdgeInsetsGeometry margin;

  @override
  Widget build(BuildContext context) {
    final radius = BorderRadius.circular(WarungTokens.radiusLarge);
    return Padding(
      padding: margin,
      child: DecoratedBox(
        decoration: BoxDecoration(
          color: WarungTokens.surface,
          borderRadius: radius,
          border: Border.all(color: WarungTokens.borderStrong),
        ),
        child: ClipRRect(
          borderRadius: radius,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Container(height: 3, color: WarungTokens.accent),
              Padding(padding: padding, child: child),
            ],
          ),
        ),
      ),
    );
  }
}

class IconBadge extends StatelessWidget {
  const IconBadge({
    required this.icon,
    this.size = 36,
    this.iconSize = 18,
    this.background = WarungTokens.accentSoft,
    this.iconColor = WarungTokens.accent,
    this.borderRadius = WarungTokens.radiusChip,
    super.key,
  });

  final IconData icon;
  final double size;
  final double iconSize;
  final Color background;
  final Color iconColor;
  final double borderRadius;

  @override
  Widget build(BuildContext context) => Container(
        width: size,
        height: size,
        decoration: BoxDecoration(
          color: background,
          borderRadius: BorderRadius.circular(borderRadius),
        ),
        alignment: Alignment.center,
        child: Icon(icon, size: iconSize, color: iconColor),
      );
}

class KpiCompactCard extends StatelessWidget {
  const KpiCompactCard({
    required this.title,
    required this.value,
    required this.icon,
    this.caption,
    this.iconBackground = WarungTokens.subtleBg,
    this.iconColor = WarungTokens.inkSecondary,
    this.valueColor = WarungTokens.ink,
    this.subtle = false,
    this.onTap,
    super.key,
  });

  final String title;
  final String value;
  final IconData icon;
  final String? caption;
  final Color iconBackground;
  final Color iconColor;
  final Color valueColor;
  final bool subtle;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final content = Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Row(
          children: [
            Icon(icon, size: 16, color: iconColor),
            const SizedBox(width: 6),
            Expanded(
              child: Text(
                title,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: const TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  color: WarungTokens.inkSecondary,
                ),
              ),
            ),
          ],
        ),
        const SizedBox(height: 8),
        FittedBox(
          fit: BoxFit.scaleDown,
          alignment: Alignment.centerLeft,
          child: Text(value, style: WarungTokens.moneyMediumStyle(color: valueColor)),
        ),
        if (caption != null) ...[
          const SizedBox(height: 2),
          Text(
            caption!,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: const TextStyle(fontSize: 11, color: WarungTokens.muted),
          ),
        ],
      ],
    );

    if (subtle) {
      return WarungSubtleBox(
        padding: const EdgeInsets.all(12),
        onTap: onTap,
        child: content,
      );
    }
    return WarungCard(
      padding: const EdgeInsets.all(12),
      onTap: onTap,
      child: content,
    );
  }
}

class PosSection extends StatelessWidget {
  const PosSection({
    required this.child,
    this.padding = const EdgeInsets.all(WarungTokens.space4),
    this.margin = const EdgeInsets.symmetric(horizontal: 12),
    this.showTopBorder = false,
    this.showBottomBorder = true,
    super.key,
  });

  final Widget child;
  final EdgeInsetsGeometry padding;
  final EdgeInsetsGeometry margin;
  final bool showTopBorder;
  final bool showBottomBorder;

  @override
  Widget build(BuildContext context) => Padding(
        padding: margin,
        child: Container(
          width: double.infinity,
          decoration: BoxDecoration(
            color: WarungTokens.surface,
            borderRadius: BorderRadius.circular(WarungTokens.radiusCard),
            border: Border.all(color: WarungTokens.border),
          ),
          padding: padding,
          child: child,
        ),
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
          borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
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
    return KpiCompactCard(
      title: title,
      value: value,
      icon: icon,
      caption: caption,
      iconBackground: accent ? WarungTokens.accentSoft : WarungTokens.subtleBg,
      iconColor: accent ? WarungTokens.accent : WarungTokens.inkSecondary,
      valueColor: valueColor,
    );
  }
}

class SurfaceCard extends StatelessWidget {
  const SurfaceCard({required this.child, this.padding = const EdgeInsets.all(14), super.key});

  final Widget child;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) => WarungCard(padding: padding, child: child);
}

class EmptyNotice extends StatelessWidget {
  const EmptyNotice(this.message, {this.icon = Icons.inbox_outlined, super.key});
  final String message;
  final IconData icon;

  @override
  Widget build(BuildContext context) => Center(
        child: Padding(
          padding: const EdgeInsets.all(WarungTokens.space5),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              IconBadge(
                icon: icon,
                size: 48,
                iconSize: 24,
                background: WarungTokens.subtleBg,
                iconColor: WarungTokens.muted,
                borderRadius: WarungTokens.radiusMedium,
              ),
              const SizedBox(height: 10),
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
    label: 'Jumlah (Rp)',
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

String roleLabel(String role) => 'Warung Tiga Siti';

String accountTypeLabel(String type) => switch (type.toLowerCase()) {
      'cash' => 'Uang Cash',
      'bank' => 'Transfer',
      'qris_clearing' => 'Qris',
      _ => type,
    };

String accountingTypeLabel(String type) => switch (type.toLowerCase()) {
      'operating_expense' => 'Pengeluaran Warung',
      'owner_equity' => 'Tambah Modal',
      'owner_draw' => 'Ambil Uang',
      'inventory_purchase' => 'Belanja Bahan',
      'payable_settlement' => 'Bayar Bon',
      _ => 'Lainnya',
    };

String paymentMethodLabel(String method) => switch (method.toLowerCase()) {
      'cash' => 'Uang Cash',
      'qris' => 'Qris',
      'transfer' => 'Transfer',
      'payable' => 'Bon',
      _ => method,
    };

String paymentStatusLabel(String status) => switch (status.toLowerCase()) {
      'paid' => 'Sudah Bayar',
      'unpaid' => 'Bon',
      _ => status,
    };

String saleStatusLabel(String status) => switch (status.toLowerCase()) {
      'voided' => 'Dibatalkan',
      'completed' => 'Selesai',
      _ => status,
    };

String transactionTypeLabel(String rawType) => switch (rawType.toLowerCase()) {
      'sale' || 'sale_in' => 'Jualan Kasir',
      'sale_void_reversal' || 'sale_reversal' => 'Uang Kembali (Batal)',
      'purchase' || 'purchase_out' => 'Belanja Bahan',
      'purchase_payable_settlement' || 'payable_settlement' => 'Bayar Bon',
      'expense' || 'operating_expense' || 'expense_out' => 'Pengeluaran Warung',
      'owner_equity' || 'owner_equity_in' => 'Tambah Modal',
      'owner_draw' || 'owner_draw_out' => 'Ambil Uang',
      'transfer_out' => 'Catatan Uang (Keluar)',
      'transfer_in' => 'Catatan Uang (Masuk)',
      'qris_settlement_out' => 'Catatan Qris (Keluar)',
      'qris_settlement_in' => 'Catatan Qris (Masuk)',
      _ => rawType.replaceAll('_', ' '),
    };

String stockMovementLabel(String rawType) => switch (rawType.toLowerCase()) {
      'opening' => 'Stok Awal',
      'purchase' => 'Belanja Masuk (+)',
      'adjustment_in' => 'Tambah Catatan (+)',
      'usage' => 'Dipakai Masak (-)',
      'waste' => 'Rusak / Terbuang (-)',
      'adjustment_out' => 'Kurangi Catatan (-)',
      'sale_deduction' => 'Terpakai Jualan (-)',
      'sale_reversal' => 'Kembali Batal (+)',
      _ => rawType.replaceAll('_', ' '),
    };

String auditActionLabel(String rawAction) => switch (rawAction.toUpperCase()) {
      'VOID_SALE' => 'Batalkan Jualan',
      'CLOSE_CASH_DAY' => 'Hitung Laci',
      'UPDATE_SETTINGS' => 'Ubah Info Warung',
      'ADJUST_STOCK' => 'Ubah Jumlah Bahan',
      'POST_EXPENSE' => 'Catat Pengeluaran',
      'SETTLE_QRIS' => 'Catatan Qris',
      'TRANSFER_CASH' => 'Catatan Uang',
      _ => rawAction.replaceAll('_', ' '),
    };

String auditEntityLabel(String rawEntity) => switch (rawEntity.toLowerCase()) {
      'sale' || 'sales' => 'Jualan',
      'cash_closing' || 'cash_closings' => 'Hitung Laci',
      'business_settings' || 'settings' => 'Info Warung',
      'ingredient' || 'ingredients' || 'stock_movements' => 'Bahan',
      'expense' || 'expenses' => 'Uang Warung',
      'purchase' || 'purchases' => 'Belanja',
      _ => rawEntity.replaceAll('_', ' '),
    };
