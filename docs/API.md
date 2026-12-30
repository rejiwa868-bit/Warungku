# Kontrak API, RPC & Panduan Operasional — WarungKu

## RPC Backend (PostgreSQL)
- `list_staff_profiles()` — Mengambil daftar staf aktif tanpa kolom `pin_hash`.
- `verify_staff_pin(p_user_id, p_pin)` — Verifikasi PIN 4-digit via `pgcrypto` + catat audit log.
- `complete_sale(...)` — Transaksi POS atomik + idempotensi + mutasi buku kas + pemotongan resep opsional.
- `void_sale(p_sale_id, p_actor_id, p_reason)` — Khusus Owner; membalik pembayaran, buku kas, dan stok tanpa menghapus faktur.
- `adjust_stock(...)` — Pemakaian, *waste*, opname masuk/keluar dengan pencegahan stok negatif.
- `post_purchase(...)` & `settle_purchase_payable(...)` — Pembelian multi-item + average cost + utang/lunas.
- `post_expense(...)`, `transfer_cash(...)`, `settle_qris(...)` — Pencatatan keuangan, transfer akun, dan pencairan QRIS.
- `get_account_balances()`, `close_cash_day(...)`, `get_financial_reports(...)` — Saldo kas otoritatif, tutup kas snapshot, dan laporan periode.

## Alur Singkat Pengguna
1. **Login Cloud**: Masuk dengan email & password Supabase Auth.
2. **Pilih Shift PIN**: Pilih profil (Owner / Kasir / Stok) dan masukkan PIN 4-digit.
3. **Operasional**: Kasir melayani transaksi & split payment; Staf Stok mencatat belanja & opname; Owner memantau Dashboard, Settlement QRIS, Tutup Kas, dan Ekspor CSV.
