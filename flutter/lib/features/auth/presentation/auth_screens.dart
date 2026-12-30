import 'package:flutter/material.dart';

import '../../../core/design_system/widgets.dart';

class CloudLoginScreen extends StatefulWidget {
  const CloudLoginScreen({required this.onLogin, this.error, super.key});

  final Future<void> Function(String email, String password) onLogin;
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
        body: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Container(
                    width: 58,
                    height: 58,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(color: Theme.of(context).colorScheme.primary, borderRadius: BorderRadius.circular(16)),
                    child: const Text('W', style: TextStyle(color: Colors.white, fontWeight: FontWeight.w800, fontSize: 26)),
                  ),
                  const SizedBox(height: 22),
                  Text('Masuk ke WarungKu', style: Theme.of(context).textTheme.headlineMedium?.copyWith(fontWeight: FontWeight.w700)),
                  const SizedBox(height: 6),
                  const Text('Hubungkan perangkat kasir ke akun Supabase warung Anda.'),
                  const SizedBox(height: 24),
                  TextField(
                    controller: _email,
                    keyboardType: TextInputType.emailAddress,
                    textInputAction: TextInputAction.next,
                    decoration: const InputDecoration(labelText: 'Email'),
                  ),
                  const SizedBox(height: 12),
                  TextField(
                    controller: _password,
                    obscureText: _obscure,
                    onSubmitted: (_) => _submit(),
                    decoration: InputDecoration(
                      labelText: 'Kata sandi',
                      suffixIcon: IconButton(
                        onPressed: () => setState(() => _obscure = !_obscure),
                        icon: Icon(_obscure ? Icons.visibility_outlined : Icons.visibility_off_outlined),
                      ),
                    ),
                  ),
                  if (widget.error != null) ...[
                    const SizedBox(height: 12),
                    Text(widget.error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
                  ],
                  const SizedBox(height: 20),
                  FilledButton(
                    onPressed: _busy ? null : _submit,
                    child: Padding(
                      padding: const EdgeInsets.symmetric(vertical: 12),
                      child: _busy
                          ? const SizedBox.square(dimension: 20, child: CircularProgressIndicator(strokeWidth: 2))
                          : const Text('Masuk'),
                    ),
                  ),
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
        leading: IconButton(onPressed: widget.onBack, icon: const Icon(Icons.arrow_back)),
        title: const Text('Pilih shift'),
        actions: [IconButton(onPressed: widget.onRefresh, icon: const Icon(Icons.refresh))],
      ),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 520),
          child: ListView(
            padding: const EdgeInsets.all(20),
            children: [
              const SectionHeading('Pilih profil staf', subtitle: 'Masukkan PIN shift 4 digit untuk mulai bertugas.'),
              if (staff.isEmpty)
                const EmptyNotice('Belum ada profil staf aktif.')
              else
                ...staff.map((item) {
                  final selected = _staffId == item['id'];
                  return Card(
                    color: selected ? const Color(0xFFFBEEE7) : Colors.white,
                    child: ListTile(
                      onTap: () => setState(() {
                        _staffId = '${item['id']}';
                        _pin.clear();
                      }),
                      leading: CircleAvatar(
                        backgroundColor: selected ? const Color(0xFFC65B34) : const Color(0xFFF4F3EF),
                        foregroundColor: selected ? Colors.white : const Color(0xFF202521),
                        child: Text('${item['name']}'.trim().isEmpty ? '?' : '${item['name']}'.trim()[0].toUpperCase()),
                      ),
                      title: Text('${item['name']}'),
                      subtitle: Text(roleLabel('${item['role']}')),
                      trailing: selected ? const Icon(Icons.check_circle, color: Color(0xFFC65B34)) : null,
                    ),
                  );
                }),
              if (_staffId != null) ...[
                const SizedBox(height: 16),
                TextField(
                  controller: _pin,
                  autofocus: true,
                  keyboardType: TextInputType.number,
                  maxLength: 4,
                  obscureText: true,
                  textAlign: TextAlign.center,
                  style: const TextStyle(letterSpacing: 12, fontSize: 22, fontWeight: FontWeight.w700),
                  decoration: const InputDecoration(labelText: 'PIN shift', counterText: ''),
                  onSubmitted: (_) => widget.onVerify(_staffId!, _pin.text),
                ),
                const SizedBox(height: 12),
                FilledButton(
                  onPressed: widget.loading ? null : () => widget.onVerify(_staffId!, _pin.text),
                  child: Text(widget.loading ? 'Memverifikasi…' : 'Mulai shift'),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
