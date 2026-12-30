# Skema Database & Aturan Finansial — WarungKu

Lihat skrip sumber di `supabase/migrations/0001_warungku_schema.sql` dan `0002_warungku_rls_and_rpcs.sql`.

## Tabel Inti (21 Tabel)
- **Identitas & Pengaturan**: `users`, `business_settings`, `cash_accounts`, `audit_logs`
- **Menu, Resep & Penjualan**: `menu_categories`, `menus`, `menu_recipes`, `sales`, `sale_items`, `payments`
- **Stok & Pembelian**: `ingredient_categories`, `ingredients`, `stock_movements`, `purchases`, `purchase_items`
- **Keuangan, Settlement & Closing**: `expense_categories`, `expenses`, `cash_transactions`, `qris_settlements`, `cash_closings`, `closing_details`

## Rumus & Aturan Bisnis Kunci
- **Net Sales**: `Gross Sales - Item Discounts - Order Discount` (hanya status `completed`; `voided` dikecualikan melalui reversal).
- **Split Payment**: `SUM(payments.amount) == sales.total`.
- **Stok**: Mutasi wajib lewat `stock_movements`; saldo akhir `< 0` ditolak di backend.
- **Pembelian Bahan**: Menambah persediaan & memperbarui *weighted average cost*, bukan langsung menjadi biaya HPP penuh.
- **Modal, Prive & Transfer**: Dipisahkan lewat `accounting_type` (`owner_equity`, `owner_draw`, transfer antar akun) agar tidak mengotori omzet maupun biaya operasional.
- **Laba Rugi**: Memprioritaskan pemakaian bahan aktual/resep; jika masih mengandalkan estimasi menu, label `ESTIMASI` ditampilkan jelas.
