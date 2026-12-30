import 'package:supabase_flutter/supabase_flutter.dart';
import 'package:uuid/uuid.dart';

class WarungRepository {
  WarungRepository(this.client);

  final SupabaseClient client;
  static const _uuid = Uuid();

  Future<void> signIn(String email, String password) async {
    await client.auth.signInWithPassword(email: email.trim(), password: password);
  }

  Future<List<Map<String, dynamic>>> staffProfiles() async =>
      _rows(await client.rpc('list_staff_profiles'));

  Future<Map<String, dynamic>> verifyPin(String staffId, String pin) async {
    final result = await client.rpc('verify_staff_pin', params: {
      'p_user_id': staffId,
      'p_pin': pin,
    });
    if (result is Map) return Map<String, dynamic>.from(result);
    if (result is List && result.isNotEmpty && result.first is Map) {
      return Map<String, dynamic>.from(result.first as Map);
    }
    throw const FormatException('Profil staf tidak ditemukan.');
  }

  Future<Map<String, List<Map<String, dynamic>>>> snapshot({
    required String startDate,
    required String endDate,
  }) async {
    final results = await Future.wait<Object>([
      client.from('business_settings').select().limit(1),
      client.rpc('get_account_balances'),
      client.from('menu_categories').select().order('sort_order').order('name'),
      client.from('menus').select().order('name'),
      client.from('menu_recipes').select(),
      client.from('ingredient_categories').select().order('name'),
      client.from('ingredients').select().order('name'),
      client.from('expense_categories').select().order('name'),
      client.from('sales').select('*,sale_items(*),payments(*)').order('created_at', ascending: false).limit(100),
      client.from('stock_movements').select().order('created_at', ascending: false).limit(100),
      client.from('purchases').select().order('purchase_date', ascending: false).order('created_at', ascending: false).limit(50),
      client.from('expenses').select().order('expense_date', ascending: false).order('created_at', ascending: false).limit(100),
      client.from('cash_transactions').select().order('created_at', ascending: false).limit(100),
      client.from('qris_settlements').select().order('settlement_date', ascending: false).order('created_at', ascending: false).limit(50),
      client.from('cash_closings').select().order('business_date', ascending: false).limit(30),
      client.from('audit_logs').select('id,action,entity_type,created_at,new_value').order('created_at', ascending: false).limit(50),
      client.rpc('get_financial_reports', params: {
        'p_start_date': startDate,
        'p_end_date': endDate,
      }),
    ]);
    const names = [
      'business_settings',
      'account_balances',
      'menu_categories',
      'menus',
      'menu_recipes',
      'ingredient_categories',
      'ingredients',
      'expense_categories',
      'sales',
      'stock_movements',
      'purchases',
      'expenses',
      'cash_transactions',
      'qris_settlements',
      'cash_closings',
      'audit_logs',
      'period_report',
    ];
    return {
      for (var index = 0; index < names.length; index++)
        names[index]: _rows(results[index]),
    };
  }

  Future<void> updateBusinessSettings({
    required String id,
    required String name,
    required String address,
    required bool autoDeduct,
  }) async {
    await client.from('business_settings').update({
        'business_name': name.trim(),
        'business_address': address.trim(),
        'auto_deduct_recipe_stock': autoDeduct,
      }).eq('id', id);
  }

  Future<void> saveMenu({
    String? id,
    required String categoryId,
    required String name,
    required String price,
    required String costEstimate,
    required bool isActive,
  }) async {
    final values = <String, dynamic>{
      'category_id': categoryId,
      'name': name.trim(),
      'price': price,
      'cost_estimate': costEstimate,
      'is_active': isActive,
    };
    if (id == null) {
      await client.from('menus').insert(values);
    } else {
      await client.from('menus').update(values).eq('id', id);
    }
  }

  Future<void> saveIngredient({
    String? id,
    required String categoryId,
    required String name,
    required String unit,
    required String minimumStock,
    required String averageCost,
  }) async {
    final values = <String, dynamic>{
      'category_id': categoryId,
      'name': name.trim(),
      'base_unit': unit,
      'minimum_stock': minimumStock,
      'average_cost': averageCost,
      'is_active': true,
    };
    if (id == null) {
      await client.from('ingredients').insert(values);
    } else {
      await client.from('ingredients').update(values).eq('id', id);
    }
  }

  Future<void> createMenuCategory(String name, int order) async {
    await client.from('menu_categories').insert({
        'name': name.trim(),
        'sort_order': order,
        'is_active': true,
      });
  }

  Future<void> addRecipe(String menuId, String ingredientId, String quantity) async {
    await client.from('menu_recipes').insert({
        'menu_id': menuId,
        'ingredient_id': ingredientId,
        'qty_required': quantity,
      });
  }

  Future<void> deleteRecipe(String id) async {
    await client.from('menu_recipes').delete().eq('id', id);
  }

  Future<Map<String, dynamic>> completeSale({
    required String userId,
    required String idempotencyKey,
    required List<Map<String, dynamic>> items,
    required String orderDiscount,
    required List<Map<String, dynamic>> payments,
    required String note,
  }) async =>
      _single(await client.rpc('complete_sale', params: {
        'p_user_id': userId,
        'p_idempotency_key': idempotencyKey,
        'p_items': items,
        'p_order_discount': orderDiscount,
        'p_payments': payments,
        'p_note': note,
      }));

  Future<void> voidSale(String saleId, String actorId, String reason) async {
    await client.rpc('void_sale', params: {
        'p_sale_id': saleId,
        'p_actor_id': actorId,
        'p_reason': reason.trim(),
      });
  }

  Future<void> adjustStock({
    required String ingredientId,
    required String userId,
    required String type,
    required String quantity,
    required String unitCost,
    required String note,
  }) async {
    await client.rpc('adjust_stock', params: {
        'p_ingredient_id': ingredientId,
        'p_user_id': userId,
        'p_movement_type': type,
        'p_quantity': quantity,
        'p_unit_cost': unitCost,
        'p_note': note.trim(),
      });
  }

  Future<void> postPurchase({
    required String userId,
    required String supplier,
    required String date,
    required String paymentStatus,
    required String? accountId,
    required List<Map<String, dynamic>> items,
    required String note,
  }) async {
    await client.rpc('post_purchase', params: {
        'p_user_id': userId,
        'p_supplier_name': supplier.trim(),
        'p_purchase_date': date,
        'p_payment_status': paymentStatus,
        'p_cash_account_id': accountId,
        'p_items': items,
        'p_note': note.trim(),
      });
  }

  Future<void> settlePurchasePayable(String purchaseId, String userId, String accountId, String note) async {
    await client.rpc('settle_purchase_payable', params: {
        'p_purchase_id': purchaseId,
        'p_user_id': userId,
        'p_cash_account_id': accountId,
        'p_note': note.trim(),
      });
  }

  Future<void> postExpense({
    required String userId,
    required String categoryId,
    required String amount,
    required String paymentMethod,
    required String? accountId,
    required String date,
    required String note,
  }) async {
    await client.rpc('post_expense', params: {
        'p_user_id': userId,
        'p_category_id': categoryId,
        'p_amount': amount,
        'p_payment_method': paymentMethod,
        'p_cash_account_id': accountId,
        'p_expense_date': date,
        'p_note': note.trim(),
        'p_receipt_url': null,
      });
  }

  Future<void> transferCash({
    required String userId,
    required String fromId,
    required String toId,
    required String amount,
    required String note,
  }) async {
    await client.rpc('transfer_cash', params: {
        'p_user_id': userId,
        'p_from_account_id': fromId,
        'p_to_account_id': toId,
        'p_amount': amount,
        'p_transfer_date': jakartaDate(),
        'p_note': note.trim(),
      });
  }

  Future<void> settleQris({
    required String userId,
    required String sourceId,
    required String destinationId,
    required String gross,
    required String fee,
    required String reference,
    required String note,
  }) async {
    await client.rpc('settle_qris', params: {
        'p_user_id': userId,
        'p_source_qris_account_id': sourceId,
        'p_dest_account_id': destinationId,
        'p_gross_amount': gross,
        'p_fee_amount': fee,
        'p_settlement_date': jakartaDate(),
        'p_reference_number': reference.trim(),
        'p_note': note.trim(),
      });
  }

  Future<void> closeCashDay({
    required String userId,
    required String date,
    required Map<String, String> actualBalances,
    required String note,
  }) async {
    await client.rpc('close_cash_day', params: {
        'p_user_id': userId,
        'p_business_date': date,
        'p_actual_balances': actualBalances,
        'p_note': note.trim(),
      });
  }

  static List<Map<String, dynamic>> _rows(Object? value) {
    if (value is List) {
      return value.whereType<Map>().map((row) => Map<String, dynamic>.from(row)).toList();
    }
    if (value is Map) return [Map<String, dynamic>.from(value)];
    return [];
  }

  static Map<String, dynamic> _single(Object? value) {
    final rows = _rows(value);
    return rows.isEmpty ? <String, dynamic>{} : rows.first;
  }
}
