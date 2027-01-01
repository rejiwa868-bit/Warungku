# ERD Modul Catering — Warung Tiga Siti (WarungKu)

Modul Catering memperluas skema inti Warung Makan (`0001` & `0002`) melalui migrasi tambahan `0003_catering_schema.sql` dan `0004_catering_rbac_rls_and_rpcs.sql` tanpa menghapus atau merusak data lama.

## Relasi Entitas Utama

```
business_units (warung | catering | shared)

customers 1───N catering_orders
catering_orders 1───N catering_order_items
catering_packages 1───N catering_package_items ───N─1 menus
menus 1───N recipes (berversi) 1───N recipe_items ───N─1 ingredients

catering_orders 1───N catering_quotations (revisi) 1───N catering_quotation_items
catering_orders 1───N catering_payments ───N─1 cash_accounts (→ cash_transactions)
catering_orders 1───N production_batches 1───N production_materials ───N─1 ingredients
catering_orders 1───N deliveries 1───N delivery_items ───N─1 catering_order_items
```

## Kolom Integrasi pada Tabel Warung Lama (Additive)

- `sales`: `customer_id`, `business_unit` (`warung`), `sales_channel` (`dine_in`)
- `purchases`: `business_unit`, `catering_order_id`, `production_batch_id`, `purchase_purpose`
- `expenses`: `business_unit`, `catering_order_id`, `production_batch_id`, `expense_scope` (`direct|shared|general`), `expense_type`
- `stock_movements.movement_type`: ditambah `production_issue`, `production_return`, `purchase_return`, `transfer`

## Prinsip Stok 3 Lapis & Ledger

1. **Stok Fisik** (`ingredients.current_stock`): hanya berubah lewat mutasi resmi (`purchase`, `sale_deduction`, `production_issue`, `production_return`, `waste`, `adjustment`).
2. **Stok Teralokasi**: `SUM(MAX(allocated_quantity - issued_quantity, 0))` dari batch aktif; tidak mengurangi stok fisik.
3. **Stok Tersedia**: `fisik - teralokasi`.
4. **Anti Double-Counting**: DP & pelunasan Catering menambah buku kas saat `paid` dan dicatat sebagai piutang/penerimaan kas; omzet laporan laba rugi diakui saat order `completed`.
