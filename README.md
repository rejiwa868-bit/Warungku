# WarungKu — Aplikasi Kasir & Manajemen Warung Makan UMKM

WarungKu adalah aplikasi Android native (Kotlin + Jetpack Compose) yang terhubung ke **Supabase** (PostgreSQL, Supabase Auth, Row Level Security, dan Atomic RPC) untuk mengelola operasional warung makan UMKM secara lengkap dalam Bahasa Indonesia dan mata uang Rupiah (IDR, `Asia/Jakarta`).

## Fitur Utama

- **Mode Preview Interaktif Lokal (Default)**: Langsung membuka **Dashboard Owner** tanpa login atau konfigurasi Supabase agar UI/UX dan seluruh fitur dapat dievaluasi secara instan, dilengkapi pergantian peran sekali ketuk (*Owner / Kasir / Stok*) dan tombol **Reset Data Preview**.
- **Siap Mode Cloud Supabase**: Kapan saja Anda siap terhubung ke database produksi, aktifkan **Mode Cloud Supabase** di tab **Laporan** untuk menggunakan autentikasi perangkat dan perpindahan shift PIN 4-digit ter-hash (`bcrypt` via `pgcrypto`).
- **Kasir POS & Split Payment**: Pembuatan faktur unik (`INV-YYYYMMDD-XXXX`), proteksi *double-tap* (`idempotency_key`), diskon per item & per pesanan, *split payment* (kombinasi Tunai + QRIS + Transfer), cetak/bagikan struk, serta **Void Transaksi** khusus Owner dengan jurnal pembalik penuh.
- **Stok Bahan Baku, Pembelian & Resep (BOM)**: Pencarian bahan, peringatan stok menipis, pemakaian dapur, *waste*, opname dengan pencegahan stok negatif, pencatatan pembelian multi-item (*Lunas* / *Utang*), pembaruan otomatis *weighted average cost*, dan penyusun **Resep / BOM** untuk kalkulasi HPP otomatis.
- **Keuangan, Settlement QRIS & Tutup Kas**: Buku besar akun kas (`Kas Tunai`, `QRIS Clearing`, `Bank`), pengeluaran operasional, tambah modal owner, prive, transfer antar akun, pencairan **Settlement QRIS** (dengan potongan MDR opsional), dan **Tutup Kas Harian** dengan pencatatan selisih & snapshot permanen.
- **Dashboard Owner, Laporan & Ekspor CSV**: Ringkasan omzet, jumlah transaksi, pengeluaran, estimasi laba dengan label sumber HPP yang jelas, laporan Laba Rugi & Arus Kas, audit log, dan ekspor CSV via Storage Access Framework.

## Cara Setup & Menjalankan

1. **Mode Preview UI/UX (Tanpa Login)**:
   Cukup jalankan aplikasi — WarungKu otomatis membuka **Dashboard Owner** dengan dataset contoh realistis. Gunakan tombol peran di bilah atas untuk mencoba tampilan *Kasir* maupun *Stok & Dapur*, atau reset data preview melalui tab **Laporan**.
2. **Mengaktifkan Mode Cloud Supabase (Opsional saat Produksi)**:
   Masukkan nilai berikut pada panel **Secrets** di AI Studio (mengacu pada `.env.example`):
   - `SUPABASE_URL`: URL proyek Supabase Anda (`https://xxxx.supabase.co`)
   - `SUPABASE_ANON_KEY`: Anon / Publishable key proyek Supabase Anda
2. **Jalankan Migrasi & Seed Database**:
   Buka **SQL Editor** di dashboard Supabase Anda dan jalankan secara berurutan:
   1. `supabase/migrations/0001_warungku_schema.sql`
   2. `supabase/migrations/0002_warungku_rls_and_rpcs.sql`
   3. `supabase/seed.sql`
3. **Buat Akun Auth Perangkat**:
   Di **Supabase Authentication > Users**, buat minimal 1 akun email/password untuk menghubungkan perangkat Android warung ke proyek Supabase.
4. **Login & PIN Shift Default (dari `seed.sql`)**:
   - **Owner (`Pak Hendra`)**: PIN `1234`
   - **Kasir 1 (`Siti`)**: PIN `1111`
   - **Kasir 2 (`Budi`)**: PIN `2222`
   - **Stok & Dapur (`Rina`)**: PIN `3333`
   *(Segera ubah PIN default setelah setup awal pada database produksi).*

## Dokumentasi Lengkap

Lihat folder `docs/` untuk detail PRD, arsitektur, skema database, kontrak RPC/API, aturan bisnis finansial, panduan pengguna, dan laporan pengujian.
