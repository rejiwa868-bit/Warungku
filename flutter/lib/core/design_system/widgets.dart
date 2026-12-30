import 'package:flutter/material.dart';

import '../values.dart';
import 'warung_tokens.dart';

class SectionHeading extends StatelessWidget {
  const SectionHeading(this.title, {this.subtitle, super.key});

  final String title;
  final String? subtitle;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(bottom: WarungTokens.space3),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(title, style: Theme.of(context).textTheme.titleLarge?.copyWith(fontWeight: FontWeight.w700)),
            if (subtitle != null) ...[
              const SizedBox(height: WarungTokens.space1),
              Text(subtitle!, style: Theme.of(context).textTheme.bodySmall?.copyWith(color: WarungTokens.muted)),
            ],
          ],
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
    final foreground = accent ? Colors.white : WarungTokens.ink;
    final background = accent ? WarungTokens.accent : WarungTokens.surface;
    return Card(
      color: background,
      child: Padding(
        padding: const EdgeInsets.all(WarungTokens.space4),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(child: Text(title, style: TextStyle(color: foreground.withOpacity(.78)))),
                Icon(icon, size: 19, color: accent ? Colors.white : WarungTokens.accent),
              ],
            ),
            const SizedBox(height: WarungTokens.space3),
            FittedBox(
              fit: BoxFit.scaleDown,
              alignment: Alignment.centerLeft,
              child: Text(value, style: TextStyle(fontSize: 24, fontWeight: FontWeight.w700, color: foreground)),
            ),
            if (caption != null) ...[
              const SizedBox(height: 5),
              Text(caption!, style: TextStyle(fontSize: 12, color: foreground.withOpacity(.75))),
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
  const EmptyNotice(this.message, {super.key});
  final String message;

  @override
  Widget build(BuildContext context) => Center(
        child: Padding(
          padding: const EdgeInsets.all(WarungTokens.space6),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.inbox_outlined, size: 38, color: WarungTokens.muted),
              const SizedBox(height: 8),
              Text(message, textAlign: TextAlign.center, style: const TextStyle(color: WarungTokens.muted)),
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

String roleLabel(String role) => switch (role) {
      'owner' => 'Owner',
      'cashier' => 'Kasir',
      _ => 'Stok & Dapur',
    };
