import '../../core/values.dart';

class PreviewSeed {
  static Map<String, List<Map<String, dynamic>>> create() {
    final today = jakartaDate();
    final categories = [
      {'id': 'cat-food', 'name': 'Nasi & Paket', 'sort_order': 1, 'is_active': true},
      {'id': 'cat-side', 'name': 'Lauk', 'sort_order': 2, 'is_active': true},
      {'id': 'cat-drink', 'name': 'Minuman', 'sort_order': 3, 'is_active': true},
    ];
    final menus = [
      _menu('m1', 'cat-food', 'Nasi Putih', 5000, 2000),
      _menu('m2', 'cat-food', 'Nasi Uduk', 7000, 3000),
      _menu('m3', 'cat-food', 'Paket Nasi Ayam Goreng', 22000, 11500),
      _menu('m4', 'cat-side', 'Ayam Goreng Lengkuas', 15000, 8000),
      _menu('m5', 'cat-side', 'Ayam Bakar Kecap', 16000, 8500),
      _menu('m6', 'cat-side', 'Lele Goreng Sambal', 13000, 6800),
      _menu('m7', 'cat-side', 'Telur Balado', 7000, 3500),
      _menu('m8', 'cat-side', 'Tempe & Tahu Bacem', 5000, 2200),
      _menu('m9', 'cat-side', 'Sayur Asem Jakarta', 6000, 2500),
      _menu('m10', 'cat-side', 'Tumis Kangkung', 6000, 2500),
      _menu('m11', 'cat-side', 'Capcay Kuah', 8000, 3800),
      _menu('m12', 'cat-drink', 'Es Teh Manis', 4000, 1200),
      _menu('m13', 'cat-drink', 'Es Jeruk Peras', 6000, 2400),
      _menu('m14', 'cat-drink', 'Kopi Hitam Panas', 5000, 1600),
    ];
    final ingredients = [
      _ingredient('i1', 'Beras Pandan Wangi', 'kg', '25', '10', '15000'),
      _ingredient('i2', 'Ayam Potong Segar', 'potong', '12', '15', '7200'),
      _ingredient('i3', 'Ikan Lele Segar', 'ekor', '25', '10', '4500'),
      _ingredient('i4', 'Telur Ayam Negeri', 'butir', '60', '20', '2100'),
      _ingredient('i5', 'Tempe Papan', 'potong', '30', '10', '1200'),
      _ingredient('i6', 'Kangkung Segar', 'ikat', '12', '5', '3000'),
      _ingredient('i7', 'Minyak Goreng', 'liter', '3.5', '4', '17500'),
      _ingredient('i8', 'Bawang Merah & Putih', 'kg', '3', '1', '38000'),
      _ingredient('i9', 'Cabai Rawit Merah', 'kg', '0.6', '0.8', '52000'),
      _ingredient('i10', 'Kecap Manis', 'liter', '3', '1', '24000'),
      _ingredient('i11', 'Teh Celup Melati', 'pcs', '80', '25', '400'),
      _ingredient('i12', 'Gula Pasir', 'kg', '5', '2', '17500'),
      _ingredient('i13', 'Jeruk Peras', 'kg', '4', '1.5', '18000'),
    ];
    final sales = [
      _sale('sale1', 'INV-${today.replaceAll('-', '')}-0001', today, 52000, 'Tunai', 'completed'),
      _sale('sale2', 'INV-${today.replaceAll('-', '')}-0002', today, 30000, 'QRIS', 'completed'),
      _sale('sale3', 'INV-${today.replaceAll('-', '')}-0003', today, 50000, 'Tunai + QRIS', 'completed'),
    ];
    return {
      'business_settings': [
        {
          'id': 'biz-1',
          'business_name': 'Warung Makan Sederhana WarungKu',
          'business_address': 'Jl. Merdeka No. 18, Jakarta Selatan',
          'timezone': 'Asia/Jakarta',
          'currency': 'IDR',
          'auto_deduct_recipe_stock': false,
        }
      ],
      'staff_profiles': [
        _staff('u-owner', 'Pak Hendra (Owner)', 'owner'),
        _staff('u-kasir-1', 'Siti (Kasir 1)', 'cashier'),
        _staff('u-kasir-2', 'Budi (Kasir 2)', 'cashier'),
        _staff('u-stok', 'Rina (Stok & Dapur)', 'inventory'),
      ],
      'account_balances': [
        _account('acc-cash', 'Kas Tunai Laci', 'cash', 552000),
        _account('acc-qris', 'QRIS Clearing', 'qris_clearing', 30000),
        _account('acc-bank', 'Bank BCA Warung', 'bank', 2500000),
      ],
      'menu_categories': categories,
      'menus': menus,
      'menu_recipes': <Map<String, dynamic>>[],
      'ingredient_categories': [
        {'id': 'icat-main', 'name': 'Bahan Pokok', 'is_active': true},
        {'id': 'icat-protein', 'name': 'Protein & Lauk', 'is_active': true},
        {'id': 'icat-spice', 'name': 'Bumbu & Minyak', 'is_active': true},
      ],
      'ingredients': ingredients,
      'expense_categories': [
        {'id': 'exp-gas', 'name': 'Gas LPG & Bahan Bakar', 'accounting_type': 'operating_expense', 'is_active': true},
        {'id': 'exp-electric', 'name': 'Listrik & Air', 'accounting_type': 'operating_expense', 'is_active': true},
        {'id': 'exp-equity', 'name': 'Tambah Modal Owner', 'accounting_type': 'owner_equity', 'is_active': true},
        {'id': 'exp-draw', 'name': 'Prive / Tarik Dana Owner', 'accounting_type': 'owner_draw', 'is_active': true},
      ],
      'sales': sales,
      'stock_movements': <Map<String, dynamic>>[],
      'purchases': <Map<String, dynamic>>[],
      'expenses': <Map<String, dynamic>>[],
      'cash_transactions': [
        for (final sale in sales)
          for (final payment in sale['payments'] as List<Map<String, dynamic>>)
            {
              'id': 'tx-${sale['id']}-${payment['payment_method']}',
              'cash_account_id': switch ('${payment['payment_method']}') {
                'cash' => 'acc-cash',
                'qris' => 'acc-qris',
                _ => 'acc-bank',
              },
              'transaction_type': 'sale_in',
              'amount': payment['amount'],
              'reference_type': 'sales',
              'reference_id': sale['id'],
              'transaction_date': sale['business_date'],
              'note': 'Penjualan ${sale['invoice_number']}',
              'created_at': sale['created_at'],
            },
      ],
      'qris_settlements': <Map<String, dynamic>>[],
      'cash_closings': <Map<String, dynamic>>[],
      'audit_logs': <Map<String, dynamic>>[],
      'period_report': [
        {
          'start_date': today,
          'end_date': today,
          'gross_sales': 132000,
          'discounts': 0,
          'net_sales': 132000,
          'tx_count': 3,
          'void_count': 0,
          'cogs_total': 55000,
          'cogs_is_estimated': true,
          'cogs_source_label': 'Perkiraan',
          'gross_profit': 77000,
          'operating_expenses': 0,
          'operating_profit': 77000,
          'cash_in': 132000,
          'cash_out': 0,
          'net_cash_flow': 132000,
          'owner_equity_in': 0,
          'owner_draw_out': 0,
          'top_menus': <Map<String, dynamic>>[],
        }
      ],
    };
  }

  static Map<String, dynamic> _menu(String id, String categoryId, String name, int price, int cost) => {
        'id': id,
        'category_id': categoryId,
        'name': name,
        'price': price,
        'cost_estimate': cost,
        'is_active': true,
      };

  static Map<String, dynamic> _ingredient(
    String id,
    String name,
    String unit,
    String stock,
    String minimum,
    String cost,
  ) =>
      {
        'id': id,
        'category_id': 'icat-main',
        'name': name,
        'base_unit': unit,
        'current_stock': stock,
        'minimum_stock': minimum,
        'average_cost': cost,
        'is_active': true,
      };

  static Map<String, dynamic> _staff(String id, String name, String role) => {
        'id': id,
        'name': name,
        'email': '$id@warungku.id',
        'phone': '',
        'role': role,
        'is_active': true,
      };

  static Map<String, dynamic> _account(String id, String name, String type, int balance) => {
        'account_id': id,
        'name': name,
        'account_type': type,
        'opening_balance': balance,
        'ledger_delta': 0,
        'current_balance': balance,
      };

  static Map<String, dynamic> _sale(String id, String invoice, String date, int total, String method, String status) => {
        'id': id,
        'invoice_number': invoice,
        'user_id': 'u-kasir-1',
        'business_date': date,
        'subtotal': total,
        'discount': 0,
        'total': total,
        'cogs_total': (total * 0.42).round(),
        'cogs_source': 'estimate',
        'status': status,
        'note': '',
        'created_at': '${date}T12:00:00+07:00',
        'sale_items': <Map<String, dynamic>>[],
        'payments': method == 'Tunai + QRIS'
            ? [
                {'payment_method': 'cash', 'amount': total ~/ 2, 'status': 'paid', 'reference_number': ''},
                {'payment_method': 'qris', 'amount': total - total ~/ 2, 'status': 'paid', 'reference_number': ''},
              ]
            : [
                {
                  'payment_method': method.toLowerCase() == 'tunai' ? 'cash' : method.toLowerCase(),
                  'amount': total,
                  'status': 'paid',
                  'reference_number': '',
                }
              ],
      };
}
