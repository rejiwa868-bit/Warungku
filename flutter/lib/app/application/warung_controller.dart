import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:uuid/uuid.dart';

import '../dependencies.dart';
import '../../core/financial_engine.dart';
import '../../core/values.dart';
import '../../data/local/preview_seed.dart';
import '../../data/supabase/warung_repository.dart';

const previewDataKey = 'warungku_preview_snapshot_v1';
const sessionModeKey = 'warungku_app_mode';
const activeStaffKey = 'warungku_active_staff';
const _uuid = Uuid();

final warungControllerProvider = StateNotifierProvider<WarungController, WarungState>((ref) {
  final controller = WarungController(
    ref.watch(sharedPreferencesProvider),
    ref.watch(warungRepositoryProvider),
  );
  controller.bootstrap();
  return controller;
});

enum ReportPeriod { today, week, month }

class WarungState {
  const WarungState({
    this.isBootstrapping = true,
    this.isPreviewMode = true,
    this.isCloudConfigured = false,
    this.cloudEmail = '',
    this.activeStaff,
    this.staffProfiles = const [],
    this.data = const {},
    this.isLoading = false,
    this.isActionInFlight = false,
    this.error,
    this.message,
    this.selectedPeriod = ReportPeriod.today,
    this.cart = const {},
    this.orderDiscount = Money.zero,
    this.orderNote = '',
    this.idempotencyKey = '',
    this.lastReceipt,
  });

  final bool isBootstrapping;
  final bool isPreviewMode;
  final bool isCloudConfigured;
  final String cloudEmail;
  final Map<String, dynamic>? activeStaff;
  final List<Map<String, dynamic>> staffProfiles;
  final Map<String, List<Map<String, dynamic>>> data;
  final bool isLoading;
  final bool isActionInFlight;
  final String? error;
  final String? message;
  final ReportPeriod selectedPeriod;
  final Map<String, int> cart;
  final Money orderDiscount;
  final String orderNote;
  final String idempotencyKey;
  final Map<String, dynamic>? lastReceipt;

  bool get isOwner => true;
  bool get canSell => true;
  bool get canManageInventory => true;
  String get userId => '${activeStaff?['id'] ?? 'u-warung'}';
  String get staffName => '${activeStaff?['name'] ?? 'Warung Tiga Siti'}';

  List<Map<String, dynamic>> rows(String key) => data[key] ?? const [];

  WarungState copyWith({
    bool? isBootstrapping,
    bool? isPreviewMode,
    bool? isCloudConfigured,
    String? cloudEmail,
    Map<String, dynamic>? activeStaff,
    bool clearActiveStaff = false,
    List<Map<String, dynamic>>? staffProfiles,
    Map<String, List<Map<String, dynamic>>>? data,
    bool? isLoading,
    bool? isActionInFlight,
    String? error,
    bool clearError = false,
    String? message,
    bool clearMessage = false,
    ReportPeriod? selectedPeriod,
    Map<String, int>? cart,
    Money? orderDiscount,
    String? orderNote,
    String? idempotencyKey,
    Map<String, dynamic>? lastReceipt,
    bool clearLastReceipt = false,
  }) =>
      WarungState(
        isBootstrapping: isBootstrapping ?? this.isBootstrapping,
        isPreviewMode: isPreviewMode ?? this.isPreviewMode,
        isCloudConfigured: isCloudConfigured ?? this.isCloudConfigured,
        cloudEmail: cloudEmail ?? this.cloudEmail,
        activeStaff: clearActiveStaff ? null : activeStaff ?? this.activeStaff,
        staffProfiles: staffProfiles ?? this.staffProfiles,
        data: data ?? this.data,
        isLoading: isLoading ?? this.isLoading,
        isActionInFlight: isActionInFlight ?? this.isActionInFlight,
        error: clearError ? null : error ?? this.error,
        message: clearMessage ? null : message ?? this.message,
        selectedPeriod: selectedPeriod ?? this.selectedPeriod,
        cart: cart ?? this.cart,
        orderDiscount: orderDiscount ?? this.orderDiscount,
        orderNote: orderNote ?? this.orderNote,
        idempotencyKey: idempotencyKey ?? this.idempotencyKey,
        lastReceipt: clearLastReceipt ? null : lastReceipt ?? this.lastReceipt,
      );
}

class WarungController extends StateNotifier<WarungState> {
  WarungController(this._preferences, this._repository) : super(const WarungState());

  final SharedPreferences _preferences;
  final WarungRepository? _repository;
  int _failedPinAttempts = 0;

  Future<void> bootstrap() async {
    try {
      final saved = _preferences.getString(previewDataKey);
      var data = PreviewSeed.create();
      if (saved != null) {
        final decoded = jsonDecode(saved);
        if (decoded is Map<String, dynamic>) {
          data = decoded.map((key, value) => MapEntry(
                key,
                (value as List).whereType<Map>().map((row) => Map<String, dynamic>.from(row)).toList(),
              ));
        }
      }
      var migrated = false;
      final settings = data['business_settings'];
      if (settings != null && settings.isNotEmpty) {
        final name = '${settings.first['business_name'] ?? ''}';
        if (name.isEmpty || name == 'Warung Makan Sederhana WarungKu' || name == 'WarungKu') {
          settings[0]['business_name'] = 'Warung Tiga Siti';
          migrated = true;
        }
      }
      final accounts = data['account_balances'];
      if (accounts != null) {
        for (final acc in accounts) {
          final type = '${acc['account_type'] ?? ''}';
          final name = '${acc['name'] ?? ''}';
          if (type == 'cash' && (name == 'Kas Tunai Laci' || name == 'Kas Tunai')) {
            acc['name'] = 'Uang Cash';
            migrated = true;
          } else if (type == 'qris_clearing' && (name == 'QRIS Clearing' || name == 'QRIS Belum Cair')) {
            acc['name'] = 'Qris';
            migrated = true;
          } else if (type == 'bank' && (name == 'Bank BCA Warung' || name == 'Rekening Bank')) {
            acc['name'] = 'Transfer';
            migrated = true;
          }
        }
      }
      final expenseCats = data['expense_categories'];
      if (expenseCats != null) {
        for (final cat in expenseCats) {
          final name = '${cat['name'] ?? ''}';
          if (name == 'Biaya Admin Qris') {
            cat['name'] = 'Potongan Qris';
            migrated = true;
          } else if (name == 'Tambah Modal Owner' || name == 'Tambah Modal Usaha') {
            cat['name'] = 'Tambah Modal';
            migrated = true;
          } else if (name == 'Prive / Tarik Dana Owner' || name == 'Tarik Dana Pemilik' || name == 'Tarik Dana Usaha') {
            cat['name'] = 'Ambil Uang';
            migrated = true;
          }
        }
      }
      final singleProfile = <String, dynamic>{
        'id': 'u-warung',
        'name': 'Warung Tiga Siti',
        'email': '',
        'phone': '',
        'role': 'owner',
        'is_active': true,
      };
      data['staff_profiles'] = [singleProfile];
      if (saved == null || migrated) {
        await _persistSnapshot(data);
      }
      _updatePreviewReport(data);

      await _preferences.setString(sessionModeKey, 'preview');
      await _preferences.setString(activeStaffKey, jsonEncode(singleProfile));
      state = state.copyWith(
        isBootstrapping: false,
        isPreviewMode: true,
        isCloudConfigured: false,
        data: data,
        activeStaff: singleProfile,
        cloudEmail: '',
        staffProfiles: [singleProfile],
      );
    } catch (error) {
      state = state.copyWith(
        isBootstrapping: false,
        error: 'Gagal menyiapkan data aplikasi: $error',
      );
    }
  }

  Future<void> _persistSnapshot(Map<String, List<Map<String, dynamic>>> data) async {
    await _preferences.setString(previewDataKey, jsonEncode(data));
  }

  Future<void> _savePreviewData(Map<String, List<Map<String, dynamic>>> data, {String? message}) async {
    _updatePreviewReport(data);
    state = state.copyWith(data: data, message: message, clearError: true);
    await _persistSnapshot(data);
  }

  void _updatePreviewReport(
    Map<String, List<Map<String, dynamic>>> data, {
    ReportPeriod? period,
  }) {
    final today = jakartaDate();
    final selected = period ?? state.selectedPeriod;
    final start = switch (selected) {
      ReportPeriod.today => today,
      ReportPeriod.week => jakartaDate(jakartaNow().subtract(const Duration(days: 6))),
      ReportPeriod.month => '${today.substring(0, 7)}-01',
    };
    bool inRange(Object? value) => value != null && '$value'.compareTo(start) >= 0 && '$value'.compareTo(today) <= 0;
    final sales = data['sales']!.where((row) => inRange(row['business_date']) && row['status'] != 'voided').toList();
    final gross = sales.fold(Money.zero, (sum, row) => sum + Money.from(row['subtotal']));
    final discounts = sales.fold(Money.zero, (sum, row) => sum + Money.from(row['discount']));
    final net = sales.fold(Money.zero, (sum, row) => sum + Money.from(row['total']));
    final salesCogs = sales.fold(Money.zero, (sum, row) => sum + Money.from(row['cogs_total']));
    final usageCogs = data['stock_movements']!
        .where((row) =>
            inRange((row['created_at'] ?? '').toString().length >= 10
                ? '${row['created_at']}'.substring(0, 10)
                : row['created_at']) &&
            const {'usage', 'waste'}.contains(row['movement_type']))
        .fold(Money.zero, (sum, row) {
      final units = Quantity.from(row['quantity']).units.abs();
      return sum + Money.from(row['unit_cost']).multiplyQuantity(Quantity.fromUnits(units));
    });
    final cogs = usageCogs > Money.zero ? usageCogs : salesCogs;
    final expenseCategories = {for (final row in data['expense_categories']!) '${row['id']}': row};
    final expenses = data['expenses']!.where((row) {
      final category = expenseCategories['${row['expense_category_id']}'];
      return inRange(row['expense_date']) && category?['accounting_type'] == 'operating_expense';
    }).fold(Money.zero, (sum, row) => sum + Money.from(row['amount']));
    final cashTransactions = data['cash_transactions']!.where((row) => inRange(row['transaction_date']));
    final cashIn = cashTransactions
        .where((row) => !const {'transfer_in', 'qris_settlement_in'}.contains(row['transaction_type']))
        .map((row) => Money.from(row['amount']))
        .where((amount) => amount > Money.zero)
        .fold(Money.zero, (sum, amount) => sum + amount);
    final cashOut = cashTransactions
        .where((row) => !const {'transfer_out', 'qris_settlement_out'}.contains(row['transaction_type']))
        .map((row) => Money.from(row['amount']))
        .where((amount) => amount < Money.zero)
        .fold(Money.zero, (sum, amount) => sum - amount);
    final ownerEquity = cashTransactions
        .where((row) => row['transaction_type'] == 'owner_equity_in')
        .fold(Money.zero, (sum, row) => sum + Money.from(row['amount']));
    final ownerDraw = cashTransactions
        .where((row) => row['transaction_type'] == 'owner_draw_out')
        .fold(Money.zero, (sum, row) => sum - Money.from(row['amount']));
    final topMenus = <String, ({String name, int qty, Money revenue})>{};
    for (final sale in sales) {
      for (final item in (sale['sale_items'] as List? ?? const [])) {
        final id = '${item['menu_id'] ?? item['menu_name_snapshot'] ?? item['name']}';
        final current = topMenus[id];
        topMenus[id] = (
          name: '${item['menu_name_snapshot'] ?? item['name'] ?? 'Menu'}',
          qty: (current?.qty ?? 0) + (int.tryParse('${item['qty']}') ?? 0),
          revenue: (current?.revenue ?? Money.zero) + Money.from(item['line_total']),
        );
      }
    }
    final topMenuRows = topMenus.values
        .map((item) => {'name': item.name, 'qty_sold': item.qty, 'revenue': item.revenue.apiValue})
        .toList()
      ..sort((a, b) => (b['qty_sold'] as int).compareTo(a['qty_sold'] as int));
    data['period_report'] = [
      {
        'start_date': start,
        'end_date': today,
        'gross_sales': gross.apiValue,
        'discounts': discounts.apiValue,
        'net_sales': net.apiValue,
        'tx_count': sales.length,
        'void_count': data['sales']!.where((row) => inRange(row['business_date']) && row['status'] == 'voided').length,
        'cogs_total': cogs.apiValue,
        'cogs_is_estimated': usageCogs <= Money.zero && (sales.isEmpty || sales.any((row) => row['cogs_source'] != 'recipe')),
        'cogs_source_label': usageCogs > Money.zero
            ? 'Hitungan Bahan Terpakai'
            : sales.isNotEmpty && sales.every((row) => row['cogs_source'] == 'recipe')
                ? 'Hitungan Resep'
                : 'Perkiraan Menu',
        'gross_profit': (net - cogs).apiValue,
        'operating_expenses': expenses.apiValue,
        'operating_profit': (net - cogs - expenses).apiValue,
        'cash_in': cashIn.apiValue,
        'cash_out': cashOut.apiValue,
        'net_cash_flow': (cashIn - cashOut).apiValue,
        'owner_equity_in': ownerEquity.apiValue,
        'owner_draw_out': ownerDraw.apiValue,
        'top_menus': topMenuRows.take(5).toList(),
      }
    ];
  }

  Map<String, List<Map<String, dynamic>>> _copyData() => {
        for (final entry in state.data.entries)
          entry.key: entry.value.map((row) => Map<String, dynamic>.from(row)).toList(),
      };

  Future<void> _action(Future<void> Function() action, String success) async {
    if (state.isActionInFlight) return;
    state = state.copyWith(isActionInFlight: true, clearError: true, clearMessage: true);
    try {
      await action();
      if (state.isPreviewMode) await _persistSnapshot(state.data);
      state = state.copyWith(isActionInFlight: false, message: success);
    } catch (error) {
      state = state.copyWith(isActionInFlight: false, error: 'Gagal: $error');
    }
  }

  List<String> _periodRange([ReportPeriod? period]) {
    final selected = period ?? state.selectedPeriod;
    final today = jakartaNow();
    final start = switch (selected) {
      ReportPeriod.today => today,
      ReportPeriod.week => today.subtract(const Duration(days: 6)),
      ReportPeriod.month => DateTime(today.year, today.month),
    };
    return [jakartaDate(start), jakartaDate(today)];
  }

  Future<void> refreshAllData() async {
    if (state.isPreviewMode || _repository == null) return;
    state = state.copyWith(isLoading: true, clearError: true);
    try {
      final range = _periodRange();
      final snapshot = await _repository.snapshot(startDate: range[0], endDate: range[1]);
      state = state.copyWith(data: snapshot, isLoading: false);
    } catch (error) {
      state = state.copyWith(isLoading: false, error: 'Gagal memuat data: $error');
    }
  }

  Future<void> loadStaffProfiles() async {
    if (_repository == null) return;
    state = state.copyWith(isLoading: true, clearError: true);
    try {
      final profiles = await _repository.staffProfiles();
      state = state.copyWith(staffProfiles: profiles, isLoading: false);
    } catch (error) {
      state = state.copyWith(isLoading: false, error: 'Gagal memuat daftar staf: $error');
    }
  }

  Future<void> signInCloud(String email, String password) async {
    final repo = _repository;
    if (repo == null) {
      state = state.copyWith(error: 'Mode Cloud belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_ANON_KEY saat build.');
      return;
    }
    if (!email.contains('@') || password.length < 6) {
      state = state.copyWith(error: 'Masukkan email valid dan kata sandi minimal 6 karakter.');
      return;
    }
    state = state.copyWith(isLoading: true, clearError: true);
    try {
      await repo.signIn(email, password);
      await _preferences.setString(sessionModeKey, 'cloud');
      state = state.copyWith(
        isPreviewMode: false,
        cloudEmail: email.trim(),
        clearActiveStaff: true,
        isLoading: false,
      );
      await loadStaffProfiles();
    } catch (error) {
      state = state.copyWith(isLoading: false, error: 'Gagal masuk ke Supabase: $error');
    }
  }

  Future<void> verifyStaffPin(String staffId, String pin) async {
    if (pin.length != 4 || int.tryParse(pin) == null) {
      state = state.copyWith(error: 'PIN harus terdiri dari 4 digit angka.');
      return;
    }
    if (_failedPinAttempts >= 5) {
      state = state.copyWith(error: 'Terlalu banyak percobaan PIN gagal. Silakan login ulang.');
      return;
    }
    if (_repository == null) return;
    state = state.copyWith(isLoading: true, clearError: true);
    try {
      final staff = await _repository.verifyPin(staffId, pin);
      _failedPinAttempts = 0;
      await _preferences.setString(activeStaffKey, jsonEncode(staff));
      state = state.copyWith(activeStaff: staff, isLoading: false, message: 'Shift ${staff['name']} dimulai.');
      await refreshAllData();
    } catch (_) {
      _failedPinAttempts++;
      state = state.copyWith(
        isLoading: false,
        error: 'Verifikasi PIN gagal. Percobaan $_failedPinAttempts dari 5. Periksa koneksi atau PIN.',
      );
    }
  }

  Future<void> switchPreviewRole(Map<String, dynamic> staff) async {
    if (!state.isPreviewMode) return;
    state = state.copyWith(activeStaff: staff, message: 'Peran beralih ke ${staff['name']}.');
    await _preferences.setString(activeStaffKey, jsonEncode(staff));
  }

  Future<void> enableCloudMode() async {
    if (_repository == null) {
      state = state.copyWith(error: 'Mode Cloud belum dikonfigurasi. Isi SUPABASE_URL dan SUPABASE_ANON_KEY saat build.');
      return;
    }
    await _preferences.setString(sessionModeKey, 'cloud');
    final user = _repository!.client.auth.currentUser;
    state = state.copyWith(
      isPreviewMode: false,
      cloudEmail: user?.email ?? '',
      clearActiveStaff: true,
    );
    if (user != null) await loadStaffProfiles();
  }

  Future<void> enablePreviewMode() async {
    await _preferences.setString(sessionModeKey, 'preview');
    final staff = state.staffProfiles.firstWhere(
      (row) => row['role'] == 'owner',
      orElse: () => PreviewSeed.create()['staff_profiles']!.first,
    );
    state = state.copyWith(isPreviewMode: true, activeStaff: staff);
    await _preferences.setString(activeStaffKey, jsonEncode(staff));
  }

  Future<void> signOutCloud() async {
    try {
      await _repository?.client.auth.signOut();
    } finally {
      await _preferences.remove(activeStaffKey);
      await _preferences.setString(sessionModeKey, 'cloud');
      state = state.copyWith(clearActiveStaff: true, cloudEmail: '');
    }
  }

  Future<void> resetPreviewData() async {
    if (!state.isPreviewMode) return;
    final fresh = PreviewSeed.create();
    await _persistSnapshot(fresh);
    final staff = fresh['staff_profiles']!.first;
    state = state.copyWith(
      data: fresh,
      activeStaff: staff,
      staffProfiles: fresh['staff_profiles']!,
      cart: const {},
      orderDiscount: Money.zero,
      orderNote: '',
      clearLastReceipt: true,
      message: 'Catatan awal Warung Tiga Siti berhasil dikembalikan.',
    );
  }

  void setReportPeriod(ReportPeriod period) {
    if (state.isPreviewMode) {
      final data = _copyData();
      _updatePreviewReport(data, period: period);
      state = state.copyWith(selectedPeriod: period, data: data);
    } else {
      state = state.copyWith(selectedPeriod: period);
      refreshAllData();
    }
  }

  void selectMenuCategory(String? id) {
    state = state.copyWith(message: id ?? 'Semua jenis menu');
  }

  void addToCart(String menuId) {
    final menu = state.rows('menus').where((row) => row['id'] == menuId).firstOrNull;
    if (menu == null || menu['is_active'] == false) return;
    final cart = Map<String, int>.from(state.cart);
    cart[menuId] = (cart[menuId] ?? 0) + 1;
    state = state.copyWith(cart: cart);
  }

  void updateCartQuantity(String menuId, int delta) {
    final cart = Map<String, int>.from(state.cart);
    final quantity = (cart[menuId] ?? 0) + delta;
    if (quantity <= 0) {
      cart.remove(menuId);
    } else {
      cart[menuId] = quantity;
    }
    state = state.copyWith(cart: cart);
  }

  void setOrderDiscount(Money discount) => state = state.copyWith(orderDiscount: discount.max(Money.zero));
  void setOrderNote(String note) => state = state.copyWith(orderNote: note);
  void clearCart() => state = state.copyWith(cart: const {}, orderDiscount: Money.zero, orderNote: '');

  List<CartLine> _cartLines() => state.cart.entries.map((entry) {
        final menu = state.rows('menus').firstWhere((row) => row['id'] == entry.key);
        return CartLine(price: Money.from(menu['price']), quantity: entry.value);
      }).toList();

  CartTotals get cartTotals => FinancialEngine.cartTotals(_cartLines(), state.orderDiscount);

  Future<void> completeSale(List<PaymentAmount> payments) async {
    final lines = _cartLines();
    if (lines.isEmpty) {
      state = state.copyWith(error: 'Tambahkan menu ke pesanan dulu.');
      return;
    }
    if (state.orderDiscount > cartTotals.gross) {
      state = state.copyWith(error: 'Potongan tidak boleh melebihi jumlah harga.');
      return;
    }
    final validation = FinancialEngine.validateSplitPayments(cartTotals.net, payments);
    if (!validation.isValid) {
      state = state.copyWith(error: validation.error);
      return;
    }
    await _action(() async {
      final invoice = 'INV-${jakartaDate().replaceAll('-', '')}-${(state.rows('sales').length + 1).toString().padLeft(4, '0')}';
      final items = state.cart.entries.map((entry) {
        final menu = state.rows('menus').firstWhere((row) => row['id'] == entry.key);
        return {
          'menu_id': entry.key,
          'qty': entry.value,
          'discount': '0.00',
          'name': menu['name'],
          'price': Money.from(menu['price']).apiValue,
          'cost': Money.from(menu['cost_estimate']).apiValue,
        };
      }).toList();
      var cogsSource = 'recipe';
      final saleCogs = items.fold(Money.zero, (sum, item) {
        final recipe = state.rows('menu_recipes').where((row) => row['menu_id'] == item['menu_id']).toList();
        if (recipe.isEmpty) {
          cogsSource = 'estimate';
          return sum + Money.from(item['cost']).multiply(item['qty'] as int);
        }
        final unitCost = recipe.fold(Money.zero, (recipeCost, entry) {
          final ingredient = state.rows('ingredients').firstWhere((row) => row['id'] == entry['ingredient_id']);
          return recipeCost + Money.from(ingredient['average_cost'])
              .multiplyQuantity(Quantity.from(entry['qty_required']));
        });
        return sum + unitCost.multiply(item['qty'] as int);
      });
      final date = jakartaDate();
      Map<String, dynamic> receipt;
      if (!state.isPreviewMode) {
        final key = state.idempotencyKey.isEmpty ? _uuid.v4() : state.idempotencyKey;
        state = state.copyWith(idempotencyKey: key);
        receipt = await _repository!.completeSale(
          userId: state.userId,
          idempotencyKey: key,
          items: items.map((item) => {
            'menu_id': item['menu_id'],
            'qty': item['qty'],
            'discount': item['discount'],
          }).toList(),
          orderDiscount: state.orderDiscount.apiValue,
          payments: payments.map((payment) => {
            'payment_method': payment.method,
            'amount': payment.amount.apiValue,
            'reference_number': '',
          }).toList(),
          note: state.orderNote,
        );
        receipt = {
          ...receipt,
          'business_date': receipt['business_date'] ?? date,
          'sale_items': items.map((item) => {
            'menu_id': item['menu_id'],
            'menu_name_snapshot': item['name'],
            'qty': item['qty'],
            'price_snapshot': item['price'],
            'line_total': Money.from(item['price']).multiply(item['qty'] as int).apiValue,
          }).toList(),
          'payments': payments.map((payment) => {
            'payment_method': payment.method,
            'amount': payment.amount.apiValue,
          }).toList(),
        };
      } else {
        final saleId = _uuid.v4();
        receipt = {
          'id': saleId,
          'invoice_number': invoice,
          'business_date': date,
          'total': cartTotals.net.apiValue,
          'sale_items': items.map((item) => {
            'menu_id': item['menu_id'],
            'menu_name_snapshot': item['name'],
            'qty': item['qty'],
            'price_snapshot': item['price'],
            'line_total': Money.from(item['price']).multiply(item['qty'] as int).apiValue,
          }).toList(),
          'payments': payments.map((payment) => {
            'payment_method': payment.method,
            'amount': payment.amount.apiValue,
          }).toList(),
        };
        final data = _copyData();
        if (data['business_settings']!.first['auto_deduct_recipe_stock'] == true) {
          for (final item in items) {
            final recipe = data['menu_recipes']!.where((row) => row['menu_id'] == item['menu_id']);
            for (final entry in recipe) {
              final ingredient = data['ingredients']!.firstWhere((row) => row['id'] == entry['ingredient_id']);
              final portionQty = Quantity.from(entry['qty_required']);
              final used = Quantity.fromUnits(portionQty.units * (item['qty'] as int));
              final stock = Quantity.from(ingredient['current_stock']);
              if (stock < used) throw StateError('Bahan ${ingredient['name']} kurang untuk pesanan ini.');
              ingredient['current_stock'] = (stock - used).apiValue;
              data['stock_movements']!.insert(0, {
                'id': _uuid.v4(),
                'ingredient_id': ingredient['id'],
                'user_id': state.userId,
                'movement_type': 'sale_deduction',
                'quantity': Quantity.fromUnits(-used.units).apiValue,
                'unit_cost': ingredient['average_cost'],
                'reference_type': 'sales',
                'reference_id': saleId,
                'note': invoice,
                'created_at': DateTime.now().toIso8601String(),
              });
            }
          }
        }
        data['sales'] = [
          {
            'id': saleId,
            'invoice_number': invoice,
            'user_id': state.userId,
            'business_date': date,
            'subtotal': cartTotals.gross.apiValue,
            'discount': cartTotals.totalDiscount.apiValue,
            'total': cartTotals.net.apiValue,
            'cogs_total': saleCogs.apiValue,
            'cogs_source': cogsSource,
            'status': 'completed',
            'note': state.orderNote,
            'created_at': DateTime.now().toIso8601String(),
            'sale_items': receipt['sale_items'],
            'payments': receipt['payments'],
          },
          ...data['sales']!,
        ];
        for (final payment in payments) {
          final type = switch (payment.method) {
            'cash' => 'cash',
            'qris' => 'qris_clearing',
            _ => 'bank',
          };
          final account = data['account_balances']!.firstWhere((row) => row['account_type'] == type);
          final balance = Money.from(account['current_balance']) + payment.amount;
          account['current_balance'] = balance.apiValue;
          account['ledger_delta'] = (Money.from(account['ledger_delta']) + payment.amount).apiValue;
          data['cash_transactions']!.insert(0, {
            'id': _uuid.v4(),
            'cash_account_id': account['account_id'],
            'transaction_type': 'sale_in',
            'amount': payment.amount.apiValue,
            'reference_type': 'sales',
            'reference_id': saleId,
            'transaction_date': date,
            'note': 'Jualan $invoice (${switch (payment.method) { 'cash' => 'Uang Cash', 'qris' => 'Qris', _ => 'Transfer' }})',
            'created_at': DateTime.now().toIso8601String(),
          });
        }
        await _savePreviewData(data);
      }
      state = state.copyWith(
        cart: const {},
        orderDiscount: Money.zero,
        orderNote: '',
        idempotencyKey: _uuid.v4(),
        lastReceipt: receipt,
      );
      if (!state.isPreviewMode) await refreshAllData();
    }, 'Pembayaran berhasil disimpan.');
  }

  Future<void> dismissReceipt() async => state = state.copyWith(clearLastReceipt: true);

  Future<void> voidSale(String saleId, String reason) => _action(() async {
        if (reason.trim().length < 3) throw StateError('Alasan batal wajib diisi minimal 3 huruf.');
        if (!state.isPreviewMode) {
          await _repository!.voidSale(saleId, state.userId, reason);
          await refreshAllData();
        } else {
          final data = _copyData();
          final sale = data['sales']!.where((row) => row['id'] == saleId).firstOrNull;
          if (sale == null) throw StateError('Catatan jualan tidak ketemu.');
          if (sale['status'] != 'completed') throw StateError('Hanya jualan selesai yang bisa dibatalkan.');
          data['sales'] = data['sales']!.map((sale) => sale['id'] == saleId
              ? {...sale, 'status': 'voided', 'void_reason': reason.trim(), 'voided_at': DateTime.now().toIso8601String()}
              : sale).toList();
          for (final payment in (sale['payments'] as List? ?? const [])) {
            final type = switch ('${payment['payment_method']}') {
              'cash' => 'cash',
              'qris' => 'qris_clearing',
              _ => 'bank',
            };
            final account = data['account_balances']!.where((row) => row['account_type'] == type).firstOrNull;
            if (account != null) {
              final amount = Money.from(payment['amount']);
              account['current_balance'] = (Money.from(account['current_balance']) - amount).apiValue;
              account['ledger_delta'] = (Money.from(account['ledger_delta']) - amount).apiValue;
              data['cash_transactions']!.insert(0, {
                'id': _uuid.v4(),
                'cash_account_id': account['account_id'],
                'transaction_type': 'sale_reversal',
                'amount': (-amount).apiValue,
                'reference_type': 'sales',
                'reference_id': saleId,
                'transaction_date': jakartaDate(),
                'note': 'Batal jualan ${sale['invoice_number']}: ${reason.trim()}',
                'created_at': DateTime.now().toIso8601String(),
              });
            }
          }
          final deductions = data['stock_movements']!.where((row) =>
              row['reference_id'] == saleId && row['movement_type'] == 'sale_deduction').toList();
          for (final movement in deductions) {
            final ingredient = data['ingredients']!.firstWhere((row) => row['id'] == movement['ingredient_id']);
            final qty = Quantity.fromUnits(Quantity.from(movement['quantity']).units.abs());
            ingredient['current_stock'] = (Quantity.from(ingredient['current_stock']) + qty).apiValue;
            data['stock_movements']!.insert(0, {
              ...movement,
              'id': _uuid.v4(),
              'movement_type': 'sale_reversal',
              'quantity': qty.apiValue,
              'reference_type': 'sales',
              'note': 'Kembali bahan batal ${sale['invoice_number']}',
              'created_at': DateTime.now().toIso8601String(),
            });
          }
          await _savePreviewData(data);
        }
      }, 'Jualan berhasil dibatalkan.');

  Future<void> adjustStock(String id, String type, Quantity quantity, String note) => _action(() async {
        final ingredient = state.rows('ingredients').firstWhere((row) => row['id'] == id);
        final current = Quantity.from(ingredient['current_stock']);
        final incoming = const {'opening', 'adjustment_in'}.contains(type);
        final result = FinancialEngine.validateStockAdjustment(
          current: current,
          quantity: quantity,
          incoming: incoming,
          note: note,
        );
        if (!result.isValid) throw StateError(result.error!);
        if (!state.isPreviewMode) {
          await _repository!.adjustStock(
            ingredientId: id,
            userId: state.userId,
            type: type,
            quantity: quantity.apiValue,
            unitCost: Money.from(ingredient['average_cost']).apiValue,
            note: note,
          );
          await refreshAllData();
        } else {
          final data = _copyData();
          final target = data['ingredients']!.firstWhere((row) => row['id'] == id);
          final delta = incoming ? quantity : Quantity.fromUnits(-quantity.units);
          target['current_stock'] = (current + delta).apiValue;
          data['stock_movements']!.insert(0, {
            'id': _uuid.v4(),
            'ingredient_id': id,
            'user_id': state.userId,
            'movement_type': type,
            'quantity': delta.apiValue,
            'unit_cost': ingredient['average_cost'],
            'reference_type': 'manual',
            'note': note,
            'created_at': DateTime.now().toIso8601String(),
          });
          await _savePreviewData(data);
        }
      }, 'Perubahan bahan berhasil dicatat.');

  Future<void> saveIngredient({
    String? id,
    required String categoryId,
    required String name,
    required String unit,
    required Quantity minimum,
    required Money averageCost,
  }) =>
      _action(() async {
        if (name.trim().isEmpty || unit.trim().isEmpty) throw StateError('Nama bahan dan satuan wajib diisi.');
        if (!state.isPreviewMode) {
          await _repository!.saveIngredient(
            id: id,
            categoryId: categoryId,
            name: name,
            unit: unit,
            minimumStock: minimum.apiValue,
            averageCost: averageCost.apiValue,
          );
          await refreshAllData();
        } else {
          final data = _copyData();
          if (id == null) {
            data['ingredients']!.add({
              'id': _uuid.v4(),
              'category_id': categoryId,
              'name': name.trim(),
              'base_unit': unit,
              'current_stock': '0',
              'minimum_stock': minimum.apiValue,
              'average_cost': averageCost.apiValue,
              'is_active': true,
            });
          } else {
            final item = data['ingredients']!.firstWhere((row) => row['id'] == id);
            item.addAll({
              'category_id': categoryId,
              'name': name.trim(),
              'base_unit': unit,
              'minimum_stock': minimum.apiValue,
              'average_cost': averageCost.apiValue,
            });
          }
          await _savePreviewData(data);
        }
      }, 'Data bahan berhasil disimpan.');

  Future<void> saveMenu({
    String? id,
    required String categoryId,
    required String name,
    required Money price,
    required Money cost,
    required bool active,
  }) =>
      _action(() async {
        if (name.trim().isEmpty || price < Money.zero) throw StateError('Nama menu dan harga wajib diisi.');
        if (!state.isPreviewMode) {
          await _repository!.saveMenu(
            id: id,
            categoryId: categoryId,
            name: name,
            price: price.apiValue,
            costEstimate: cost.apiValue,
            isActive: active,
          );
          await refreshAllData();
        } else {
          final data = _copyData();
          final row = {
            'id': id ?? _uuid.v4(),
            'category_id': categoryId,
            'name': name.trim(),
            'price': price.apiValue,
            'cost_estimate': cost.apiValue,
            'is_active': active,
          };
          if (id == null) {
            data['menus']!.add(row);
          } else {
            final index = data['menus']!.indexWhere((item) => item['id'] == id);
            if (index >= 0) data['menus']![index] = row;
          }
          await _savePreviewData(data);
        }
      }, 'Menu berhasil disimpan.');

  Future<void> createMenuCategory(String name) => _action(() async {
        if (name.trim().isEmpty) throw StateError('Nama jenis menu wajib diisi.');
        if (!state.isPreviewMode) {
          await _repository!.createMenuCategory(name, state.rows('menu_categories').length + 1);
          await refreshAllData();
        } else {
          final data = _copyData();
          if (data['menu_categories']!.any((row) => '${row['name']}'.toLowerCase() == name.trim().toLowerCase())) {
            throw StateError('Jenis menu sudah ada.');
          }
          data['menu_categories']!.add({
            'id': _uuid.v4(),
            'name': name.trim(),
            'sort_order': data['menu_categories']!.length + 1,
            'is_active': true,
          });
          await _savePreviewData(data);
        }
      }, 'Jenis menu ditambahkan.');

  Future<void> addRecipe(String menuId, String ingredientId, Quantity quantity) => _action(() async {
        if (quantity <= Quantity.zero) throw StateError('Jumlah takaran harus lebih dari 0.');
        if (!state.isPreviewMode) {
          await _repository!.addRecipe(menuId, ingredientId, quantity.apiValue);
          await refreshAllData();
        } else {
          final data = _copyData();
          data['menu_recipes']!.add({
            'id': _uuid.v4(),
            'menu_id': menuId,
            'ingredient_id': ingredientId,
            'qty_required': quantity.apiValue,
          });
          await _savePreviewData(data);
        }
      }, 'Takaran bahan ditambahkan.');

  Future<void> deleteRecipe(String recipeId) => _action(() async {
        if (!state.isPreviewMode) {
          await _repository!.deleteRecipe(recipeId);
          await refreshAllData();
        } else {
          final data = _copyData();
          data['menu_recipes']!.removeWhere((row) => row['id'] == recipeId);
          await _savePreviewData(data);
        }
      }, 'Takaran bahan dihapus.');

  Future<void> updateBusinessSettings(String name, String address, bool autoDeduct) => _action(() async {
        if (name.trim().isEmpty) throw StateError('Nama warung wajib diisi.');
        if (!state.isPreviewMode) {
          final id = '${state.rows('business_settings').first['id']}';
          await _repository!.updateBusinessSettings(id: id, name: name, address: address, autoDeduct: autoDeduct);
          await refreshAllData();
        } else {
          final data = _copyData();
          data['business_settings']![0].addAll({
            'business_name': name.trim(),
            'business_address': address.trim(),
            'auto_deduct_recipe_stock': autoDeduct,
          });
          await _savePreviewData(data);
        }
      }, 'Info warung diperbarui.');

  Future<void> postExpense({
    required String categoryId,
    required Money amount,
    required String method,
    required String? accountId,
    required String note,
  }) =>
      _action(() async {
        if (amount <= Money.zero) throw StateError('Jumlah harus lebih dari Rp0.');
        if (method != 'payable' && accountId == null) throw StateError('Pilih tempat uang untuk bayar.');
        if (!state.isPreviewMode) {
          await _repository!.postExpense(
            userId: state.userId,
            categoryId: categoryId,
            amount: amount.apiValue,
            paymentMethod: method,
            accountId: accountId,
            date: jakartaDate(),
            note: note,
          );
          await refreshAllData();
        } else {
          final data = _copyData();
          data['expenses']!.insert(0, {
            'id': _uuid.v4(),
            'expense_category_id': categoryId,
            'amount': amount.apiValue,
            'payment_method': method,
            'payment_status': method == 'payable' ? 'unpaid' : 'paid',
            'cash_account_id': accountId,
            'expense_date': jakartaDate(),
            'note': note,
            'created_at': DateTime.now().toIso8601String(),
          });
          final category = data['expense_categories']!.where((row) => row['id'] == categoryId).firstOrNull;
          final isEquity = category?['accounting_type'] == 'owner_equity';
          final isDraw = category?['accounting_type'] == 'owner_draw';
          final isPayable = method == 'payable';
          final account = data['account_balances']!.where((row) => row['account_id'] == accountId).firstOrNull;
          if (account != null && !isPayable) {
            final change = isEquity ? amount : -amount;
            account['current_balance'] = (Money.from(account['current_balance']) + change).apiValue;
            account['ledger_delta'] = (Money.from(account['ledger_delta']) + change).apiValue;
            data['cash_transactions']!.insert(0, {
              'id': _uuid.v4(),
              'cash_account_id': accountId,
              'transaction_type': isEquity ? 'owner_equity_in' : isDraw ? 'owner_draw_out' : 'expense_out',
              'amount': isEquity ? amount.apiValue : (-amount).apiValue,
              'reference_type': 'expense',
              'transaction_date': jakartaDate(),
              'note': note,
              'created_at': DateTime.now().toIso8601String(),
            });
          }
          await _savePreviewData(data);
        }
      }, 'Pengeluaran berhasil dicatat.');

  Future<void> postPurchase({
    required String supplier,
    required String paymentStatus,
    required String? accountId,
    required List<Map<String, dynamic>> items,
    required String note,
  }) =>
      _action(() async {
        if (items.isEmpty) throw StateError('Tambahkan minimal satu bahan belanja.');
        if (supplier.trim().isEmpty) throw StateError('Nama pasar atau toko wajib diisi.');
        if (paymentStatus == 'paid' && accountId == null) throw StateError('Pilih uang yang dipakai bayar.');
        for (final item in items) {
          if (Quantity.from(item['qty']) <= Quantity.zero ||
              Quantity.from(item['conversion_factor']) <= Quantity.zero ||
              Money.from(item['unit_price']) < Money.zero) {
            throw StateError('Jumlah, takaran, atau harga bahan tidak pas.');
          }
        }
        if (!state.isPreviewMode) {
          await _repository!.postPurchase(
            userId: state.userId,
            supplier: supplier,
            date: jakartaDate(),
            paymentStatus: paymentStatus,
            accountId: accountId,
            items: items,
            note: note,
          );
          await refreshAllData();
        } else {
          final data = _copyData();
          final total = items.fold(
            Money.zero,
            (sum, item) => sum + Money.from(item['unit_price']).multiplyQuantity(Quantity.from(item['qty'])),
          );
          data['purchases']!.insert(0, {
            'id': _uuid.v4(),
            'purchase_number': 'PO-${jakartaDate().replaceAll('-', '')}-${data['purchases']!.length + 1}',
            'purchase_date': jakartaDate(),
            'supplier_name': supplier,
            'total_amount': total.apiValue,
            'payment_status': paymentStatus,
            'note': note,
            'created_at': DateTime.now().toIso8601String(),
          });
          for (final item in items) {
            final ingredient = data['ingredients']!.firstWhere((row) => row['id'] == item['ingredient_id']);
            final qty = Quantity.from(item['qty']);
            final factor = Quantity.from(item['conversion_factor']);
            final baseQty = Quantity.fromUnits(qty.units * factor.units ~/ Quantity.scale);
            final oldStock = Quantity.from(ingredient['current_stock']);
            ingredient['current_stock'] = (oldStock + baseQty).apiValue;
            ingredient['average_cost'] = FinancialEngine.weightedAverageCost(
              currentStock: oldStock,
              currentCost: Money.from(ingredient['average_cost']),
              addedStock: baseQty,
              addedSubtotal: Money.from(item['unit_price']).multiplyQuantity(qty),
            ).apiValue;
            final baseUnitCost = Money.fromCents(
              (Money.from(item['unit_price']).cents * BigInt.from(Quantity.scale) +
                      BigInt.from(factor.units ~/ 2)) ~/
                  BigInt.from(factor.units),
            );
            data['stock_movements']!.insert(0, {
              'id': _uuid.v4(),
              'ingredient_id': ingredient['id'],
              'user_id': state.userId,
              'movement_type': 'purchase',
              'quantity': baseQty.apiValue,
              'unit_cost': baseUnitCost.apiValue,
              'reference_type': 'purchases',
              'reference_id': data['purchases']!.first['id'],
              'note': 'Belanja ${data['purchases']!.first['purchase_number']}',
              'created_at': DateTime.now().toIso8601String(),
            });
          }
          if (paymentStatus == 'paid' && accountId != null) {
            final account = data['account_balances']!.firstWhere((row) => row['account_id'] == accountId);
            account['current_balance'] = (Money.from(account['current_balance']) - total).apiValue;
            account['ledger_delta'] = (Money.from(account['ledger_delta']) - total).apiValue;
            data['cash_transactions']!.insert(0, {
              'id': _uuid.v4(),
              'cash_account_id': accountId,
              'transaction_type': 'purchase_out',
              'amount': (-total).apiValue,
              'reference_type': 'purchases',
              'reference_id': data['purchases']!.first['id'],
              'transaction_date': jakartaDate(),
              'note': 'Belanja ${data['purchases']!.first['purchase_number']}',
              'created_at': DateTime.now().toIso8601String(),
            });
          }
          await _savePreviewData(data);
        }
      }, 'Belanja bahan berhasil dicatat.');

  Future<void> settlePurchasePayable(String purchaseId, String accountId, String note) => _action(() async {
        if (!state.isPreviewMode) {
          await _repository!.settlePurchasePayable(purchaseId, state.userId, accountId, note);
          await refreshAllData();
        } else {
          final data = _copyData();
          final row = data['purchases']!.firstWhere((purchase) => purchase['id'] == purchaseId);
          if (row['payment_status'] != 'unpaid') throw StateError('Belanja ini sudah dibayar.');
          final amount = Money.from(row['total_amount']);
          final account = data['account_balances']!.firstWhere((item) => item['account_id'] == accountId);
          if (Money.from(account['current_balance']) < amount) throw StateError('Uang yang dipilih tidak cukup.');
          account['current_balance'] = (Money.from(account['current_balance']) - amount).apiValue;
          account['ledger_delta'] = (Money.from(account['ledger_delta']) - amount).apiValue;
          row['payment_status'] = 'paid';
          data['cash_transactions']!.insert(0, {
            'id': _uuid.v4(),
            'cash_account_id': accountId,
            'transaction_type': 'payable_settlement',
            'amount': (-amount).apiValue,
            'reference_type': 'purchases',
            'reference_id': purchaseId,
            'transaction_date': jakartaDate(),
            'note': note,
            'created_at': DateTime.now().toIso8601String(),
          });
          await _savePreviewData(data);
        }
      }, 'Bon belanja berhasil dibayar.');

  Future<void> transferCash(String fromId, String toId, Money amount, String note) => _action(() async {
        if (amount <= Money.zero || fromId == toId) throw StateError('Pilih tempat uang yang beda dan jumlah lebih dari Rp0.');
        if (!state.isPreviewMode) {
          await _repository!.transferCash(userId: state.userId, fromId: fromId, toId: toId, amount: amount.apiValue, note: note);
          await refreshAllData();
        } else {
          final data = _copyData();
          final source = data['account_balances']!.firstWhere((row) => row['account_id'] == fromId);
          final destination = data['account_balances']!.firstWhere((row) => row['account_id'] == toId);
          if (Money.from(source['current_balance']) < amount) throw StateError('Uang asal tidak cukup.');
          source['current_balance'] = (Money.from(source['current_balance']) - amount).apiValue;
          destination['current_balance'] = (Money.from(destination['current_balance']) + amount).apiValue;
          source['ledger_delta'] = (Money.from(source['ledger_delta']) - amount).apiValue;
          destination['ledger_delta'] = (Money.from(destination['ledger_delta']) + amount).apiValue;
          for (final entry in [(fromId, 'transfer_out', -amount), (toId, 'transfer_in', amount)]) {
            data['cash_transactions']!.insert(0, {
              'id': _uuid.v4(),
              'cash_account_id': entry.$1,
              'transaction_type': entry.$2,
              'amount': entry.$3.apiValue,
              'reference_type': 'transfer',
              'transaction_date': jakartaDate(),
              'note': note,
              'created_at': DateTime.now().toIso8601String(),
            });
          }
          await _savePreviewData(data);
        }
      }, 'Pindah uang berhasil dicatat.');

  Future<void> settleQris({
    required String sourceId,
    required String destinationId,
    required Money gross,
    required Money fee,
    required String reference,
    required String note,
  }) =>
      _action(() async {
        if (gross <= Money.zero || fee < Money.zero || fee >= gross || sourceId == destinationId) {
          throw StateError('Jumlah Qris, potongan, atau tujuan tidak pas.');
        }
        if (!state.isPreviewMode) {
          await _repository!.settleQris(
            userId: state.userId,
            sourceId: sourceId,
            destinationId: destinationId,
            gross: gross.apiValue,
            fee: fee.apiValue,
            reference: reference,
            note: note,
          );
          await refreshAllData();
        } else {
          final data = _copyData();
          final source = data['account_balances']!.firstWhere((row) => row['account_id'] == sourceId);
          final destination = data['account_balances']!.firstWhere((row) => row['account_id'] == destinationId);
          if (Money.from(source['current_balance']) < gross) throw StateError('Uang Qris tidak cukup.');
          source['current_balance'] = (Money.from(source['current_balance']) - gross).apiValue;
          destination['current_balance'] = (Money.from(destination['current_balance']) + gross - fee).apiValue;
          source['ledger_delta'] = (Money.from(source['ledger_delta']) - gross).apiValue;
          destination['ledger_delta'] = (Money.from(destination['ledger_delta']) + gross - fee).apiValue;
          data['qris_settlements']!.insert(0, {
            'id': _uuid.v4(),
            'source_account_id': sourceId,
            'destination_account_id': destinationId,
            'gross_amount': gross.apiValue,
            'fee_amount': fee.apiValue,
            'net_amount': (gross - fee).apiValue,
            'settlement_date': jakartaDate(),
            'reference_number': reference,
            'note': note,
          });
          final settlementId = data['qris_settlements']!.first['id'];
          for (final entry in [
            (sourceId, 'qris_settlement_out', -gross),
            (destinationId, 'qris_settlement_in', gross - fee),
          ]) {
            data['cash_transactions']!.insert(0, {
              'id': _uuid.v4(),
              'cash_account_id': entry.$1,
              'transaction_type': entry.$2,
              'amount': entry.$3.apiValue,
              'reference_type': 'qris_settlements',
              'reference_id': settlementId,
              'transaction_date': jakartaDate(),
              'note': note,
              'created_at': DateTime.now().toIso8601String(),
            });
          }
          await _savePreviewData(data);
        }
      }, 'Pindah uang Qris berhasil dicatat.');

  Future<void> closeCashDay(Money actualCash, String note) => _action(() async {
        if (actualCash < Money.zero) throw StateError('Uang Cash asli tidak boleh minus.');
        if (!state.isPreviewMode) {
          final balances = <String, String>{};
          for (final account in state.rows('account_balances')) {
            final id = '${account['account_id']}';
            balances[id] = account['account_type'] == 'cash' ? actualCash.apiValue : '${account['current_balance']}';
          }
          await _repository!.closeCashDay(userId: state.userId, date: jakartaDate(), actualBalances: balances, note: note);
          await refreshAllData();
        } else {
          final currentCash = state.rows('account_balances').where((row) => row['account_type'] == 'cash').firstOrNull;
          if (currentCash == null) throw StateError('Uang Cash tidak ditemukan.');
          final expected = Money.from(currentCash['current_balance']);
          final difference = actualCash - expected;
          if (difference != Money.zero && note.trim().isEmpty) {
            throw StateError('Alasan beda uang Cash wajib diisi.');
          }
          final data = _copyData();
          final cash = data['account_balances']!.firstWhere((row) => row['account_type'] == 'cash');
          cash['current_balance'] = actualCash.apiValue;
          cash['ledger_delta'] = (Money.from(cash['ledger_delta']) + difference).apiValue;
          data['cash_closings']!.insert(0, {
            'id': _uuid.v4(),
            'business_date': jakartaDate(),
            'opening_cash': cash['opening_balance'],
            'expected_cash': expected.apiValue,
            'actual_cash': actualCash.apiValue,
            'difference': difference.apiValue,
            'note': note,
            'closed_at': DateTime.now().toIso8601String(),
          });
          await _savePreviewData(data);
        }
      }, 'Hitung laci harian berhasil disimpan.');

  Future<void> exportSalesCsv() async {
    final csv = FinancialEngine.salesCsv(state.rows('sales'));
    state = state.copyWith(message: csv);
  }
}
