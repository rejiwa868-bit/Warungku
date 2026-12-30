import 'package:flutter/material.dart';

import '../../../core/design_system/warung_tokens.dart';
import '../../../core/design_system/widgets.dart';

class CloudLoginScreen extends StatefulWidget {
  const CloudLoginScreen({
    required this.onLogin,
    this.onBackToPreview,
    this.error,
    super.key,
  });

  final Future<void> Function(String email, String password) onLogin;
  final VoidCallback? onBackToPreview;
  final String? error;

  @override
  State<CloudLoginScreen> createState() => _CloudLoginScreenState();
}

class _CloudLoginScreenState extends State<CloudLoginScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _busy = false;
  bool _obscure = true;

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    setState(() => _busy = true);
    await widget.onLogin(_email.text, _password.text);
    if (mounted) setState(() => _busy = false);
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        backgroundColor: WarungTokens.surface,
        body: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 440),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  ClipRRect(
                    borderRadius: BorderRadius.circular(WarungTokens.radiusMedium),
                    child: AspectRatio(
                      aspectRatio: 16 / 9,
                      child: Image.asset(
                        'assets/images/warung_hero.jpg',
                        fit: BoxFit.cover,
                      ),
                    ),
                  ),
                  const SizedBox(height: 20),
                  Text('WarungKu', style: Theme.of(context).textTheme.displaySmall),
                  const SizedBox(height: 4),
                  const Text(
                    'Kasir, stok bahan & keuangan usaha dalam satu aplikasi web dan Android.',
                    style: TextStyle(fontSize: 14, color: WarungTokens.muted),
                  ),
                  const SizedBox(height: 22),
                  Text('Masuk Akun Cloud', style: Theme.of(context).textTheme.titleLarge),
                  const SizedBox(height: 12),
                  TextField(
                    controller: _email,
                    keyboardType: TextInputType.emailAddress,
                    textInputAction: TextInputAction.next,
                    decoration: const InputDecoration(
                      labelText: 'Email Akun',
                      prefixIcon: Icon(Icons.email_outlined, size: 18),
                    ),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _password,
                    obscureText: _obscure,
                    onSubmitted: (_) => _submit(),
                    decoration: InputDecoration(
                      labelText: 'Kata Sandi',
                      prefixIcon: const Icon(Icons.lock_outline, size: 18),
                      suffixIcon: IconButton(
                        tooltip: _obscure ? 'Tampilkan sandi' : 'Sembunyikan sandi',
                        onPressed: () => setState(() => _obscure = !_obscure),
                        icon: Icon(_obscure ? Icons.visibility_outlined : Icons.visibility_off_outlined, size: 18),
                      ),
                    ),
                  ),
                  if (widget.error != null) ...[
                    const SizedBox(height: 10),
                    Container(
                      padding: const EdgeInsets.all(10),
                      decoration: BoxDecoration(
                        color: WarungTokens.negativeSoft,
                        borderRadius: BorderRadius.circular(WarungTokens.radiusSmall),
                      ),
                      child: Text(widget.error!, style: const TextStyle(fontSize: 12, color: WarungTokens.negative)),
                    ),
                  ],
                  const SizedBox(height: 16),
                  FilledButton(
                    onPressed: _busy ? null : _submit,
                    child: _busy
                        ? const SizedBox.square(
                            dimension: 18,
                            child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white),
                          )
                        : const Text('Masuk ke WarungKu'),
                  ),
                  if (widget.onBackToPreview != null) ...[
                    const SizedBox(height: 8),
                    OutlinedButton(
                      onPressed: _busy ? null : widget.onBackToPreview,
                      child: const Text('Lanjut Mode Simulasi'),
                    ),
                  ],
                ],
              ),
            ),
          ),
        ),
      );
}

class StaffPinScreen extends StatefulWidget {
  const StaffPinScreen({
    required this.staff,
    required this.loading,
    required this.onRefresh,
    required this.onVerify,
    required this.onBack,
    super.key,
  });

  final List<Map<String, dynamic>> staff;
  final bool loading;
  final VoidCallback onRefresh;
  final Future<void> Function(String id, String pin) onVerify;
  final VoidCallback onBack;

  @override
  State<StaffPinScreen> createState() => _StaffPinScreenState();
}

class _StaffPinScreenState extends State<StaffPinScreen> {
  final _pin = TextEditingController();
  String? _staffId;

  @override
  void dispose() {
    _pin.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final staff = widget.staff.where((item) => item['is_active'] != false).toList();
    return Scaffold(
      appBar: AppBar(
        leading: IconButton(
          tooltip: 'Kembali',
          onPressed: widget.onBack,
          icon: const Icon(Icons.arrow_back),
        ),
        title: const Text('Pilih Staf & PIN'),
        actions: [
          IconButton(
            tooltip: 'Muat ulang staf',
            onPressed: widget.onRefresh,
            icon: const Icon(Icons.refresh),
          ),
        ],
      ),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 480),
          child: ListView(
            padding: const EdgeInsets.all(20),
            children: [
              const SectionHeading(
                'Pilih profil staf',
                subtitle: 'Masukkan PIN 4 digit untuk mulai bertugas.',
              ),
              if (staff.isEmpty)
                const EmptyNotice('Daftar staf belum tersedia.')
              else
                Container(
                  decoration: BoxDecoration(
                    color: WarungTokens.surface,
                    border: Border.all(color: WarungTokens.border),
                    borderRadius: BorderRadius.circular(WarungTokens.radiusMedium),
                  ),
                  child: Column(
                    children: [
                      for (var i = 0; i < staff.length; i++) ...[
                        ListTile(
                          selected: _staffId == '${staff[i]['id']}',
                          selectedTileColor: WarungTokens.subtleBg,
                          onTap: () => setState(() {
                            _staffId = '${staff[i]['id']}';
                            _pin.clear();
                          }),
                          title: Text(
                            '${staff[i]['name']}'.replaceAll('(Owner)', '(Pemilik)'),
                            style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 14),
                          ),
                          subtitle: Text(
                            roleLabel('${staff[i]['role']}'),
                            style: const TextStyle(fontSize: 12, color: WarungTokens.muted),
                          ),
                          trailing: _staffId == '${staff[i]['id']}'
                              ? const Icon(Icons.check_circle, color: WarungTokens.accent, size: 20)
                              : const Icon(Icons.chevron_right, color: WarungTokens.muted, size: 20),
                        ),
                        if (i < staff.length - 1) const Divider(height: 1),
                      ],
                    ],
                  ),
                ),
              if (_staffId != null) ...[
                const SizedBox(height: 18),
                TextField(
                  controller: _pin,
                  autofocus: true,
                  keyboardType: TextInputType.number,
                  maxLength: 4,
                  obscureText: true,
                  textAlign: TextAlign.center,
                  style: const TextStyle(
                    fontFamily: WarungTokens.monoFontFamily,
                    letterSpacing: 12,
                    fontSize: 24,
                    fontWeight: FontWeight.w700,
                  ),
                  decoration: const InputDecoration(
                    labelText: 'PIN 4 digit',
                    counterText: '',
                  ),
                  onSubmitted: (_) => widget.onVerify(_staffId!, _pin.text),
                ),
                const SizedBox(height: 12),
                FilledButton(
                  onPressed: widget.loading ? null : () => widget.onVerify(_staffId!, _pin.text),
                  child: Text(widget.loading ? 'Memverifikasi…' : 'Masuk Shift'),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
