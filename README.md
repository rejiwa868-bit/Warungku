# WarungKu — Aplikasi Kasir & Manajemen Warung Makan UMKM

WarungKu menyediakan aplikasi Android Flutter di direktori `flutter/`, memakai Supabase (PostgreSQL, Supabase Auth, Row Level Security, dan RPC) sebagai backend. Kode Kotlin + Jetpack Compose yang ada tetap dipertahankan sebagai referensi selama migrasi Flutter divalidasi.

Flutter menjalankan mode Preview lokal secara default dan dapat memakai konfigurasi Supabase lewat `--dart-define`. Skema dan kontrak RPC yang ada tidak diubah oleh aplikasi Flutter.

## Fitur Utama

- **Mode Preview Interaktif Lokal (Default)**: Langsung membuka **Dashboard Owner** tanpa login atau konfigurasi Supabase agar UI/UX dan seluruh fitur dapat dievaluasi secara instan, dilengkapi pergantian peran sekali ketuk (*Owner / Kasir / Stok*) dan tombol **Reset Data Preview**.
- **Siap Mode Cloud Supabase**: Kapan saja Anda siap terhubung ke database produksi, aktifkan **Mode Cloud Supabase** di tab **Laporan** untuk menggunakan autentikasi perangkat dan perpindahan shift PIN 4-digit ter-hash (`bcrypt` via `pgcrypto`).
- **Kasir POS & Split Payment**: Pembuatan faktur unik (`INV-YYYYMMDD-XXXX`), proteksi *double-tap* (`idempotency_key`), diskon per item & per pesanan, *split payment* (kombinasi Tunai + QRIS + Transfer), cetak/bagikan struk, serta **Void Transaksi** khusus Owner dengan jurnal pembalik penuh.
- **Stok Bahan Baku, Pembelian & Resep (BOM)**: Pencarian bahan, peringatan stok menipis, pemakaian dapur, *waste*, opname dengan pencegahan stok negatif, pencatatan pembelian multi-item (*Lunas* / *Utang*), pembaruan otomatis *weighted average cost*, dan penyusun **Resep / BOM** untuk kalkulasi HPP otomatis.
- **Keuangan, Settlement QRIS & Tutup Kas**: Buku besar akun kas (`Kas Tunai`, `QRIS Clearing`, `Bank`), pengeluaran operasional, tambah modal owner, prive, transfer antar akun, pencairan **Settlement QRIS** (dengan potongan MDR opsional), dan **Tutup Kas Harian** dengan pencatatan selisih & snapshot permanen.
- **Dashboard Owner, Laporan & Ekspor CSV**: Ringkasan omzet, jumlah transaksi, pengeluaran, estimasi laba dengan label sumber HPP yang jelas, laporan Laba Rugi & Arus Kas, audit log, dan ekspor CSV via Storage Access Framework.

## Menjalankan Aplikasi Flutter

Pastikan Flutter SDK, Android SDK, dan JDK 17 tersedia. Dari direktori repository:

```sh
cd flutter
flutter pub get
flutter run
```

Tanpa konfigurasi tambahan, aplikasi membuka Preview lokal. Untuk menghubungkan Supabase, jalankan dengan URL proyek dan anon/publishable key:

```sh
flutter run \
  --dart-define=SUPABASE_URL=https://xxxx.supabase.co \
  --dart-define=SUPABASE_ANON_KEY=your-anon-key
```

Build APK release dengan parameter `--dart-define` yang sama:

```sh
flutter build apk --release \
  --dart-define=SUPABASE_URL=https://xxxx.supabase.co \
  --dart-define=SUPABASE_ANON_KEY=your-anon-key
```

Jangan masukkan service-role key ke dalam aplikasi Android.

## Struktur Flutter

Bootstrap, dependency Riverpod, shell, dan controller aplikasi berada di `flutter/lib/app/`; adapter Supabase/preview berada di `flutter/lib/data/`; komponen tampilan bersama di `flutter/lib/core/design_system/`; dan layar dikelompokkan per area bisnis di `flutter/lib/features/`. Controller lintas fitur dan repository Supabase masih dipertahankan sebagai batas migrasi agar perilaku preview serta kontrak backend tidak berubah; detail dan tahapan berikutnya ada di [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Setup Supabase

1. **Jalankan Migrasi & Seed Database**:
   Buka **SQL Editor** di dashboard Supabase Anda dan jalankan secara berurutan:
   1. `supabase/migrations/0001_warungku_schema.sql`
   2. `supabase/migrations/0002_warungku_rls_and_rpcs.sql`
   3. `supabase/seed.sql`
2. **Buat Akun Auth Perangkat**:
   Di **Supabase Authentication > Users**, buat minimal 1 akun email/password untuk menghubungkan perangkat Android warung ke proyek Supabase.
3. **Login & PIN Shift Default (dari `seed.sql`)**:
   - **Owner (`Pak Hendra`)**: PIN `1234`
   - **Kasir 1 (`Siti`)**: PIN `1111`
   - **Kasir 2 (`Budi`)**: PIN `2222`
   - **Stok & Dapur (`Rina`)**: PIN `3333`
   *(Segera ubah PIN default setelah setup awal pada database produksi).*

Flutter dan Kotlin memakai konfigurasi build yang berbeda: panduan parameter `--dart-define` di atas berlaku untuk Flutter. Aplikasi Kotlin lama tetap dikonfigurasi sesuai dokumentasi Android sebelumnya.

## Menjalankan & Deploy Versi Website (Flutter Web)

Versi website berada pada basis kode yang sama di folder `flutter/` (dilengkapi `flutter/web/`, PWA manifest, font multi-ketebalan lokal, unduh CSV langsung di browser, dan tata letak Kasir dua panel untuk layar lebar).

Menjalankan secara lokal di browser Chrome:

```sh
cd flutter
flutter pub get
flutter run -d chrome
```

Build produksi statis (opsional tambahkan `--dart-define` Supabase jika ingin terhubung ke cloud):

```sh
cd flutter
flutter build web --release \
  --dart-define=SUPABASE_URL=https://xxxx.supabase.co \
  --dart-define=SUPABASE_ANON_KEY=your-anon-key
```

Hasil build siap diunggah ke GitHub Pages, Cloudflare Pages, Vercel, atau Netlify dari folder `flutter/build/web`. Repositori ini juga sudah menyertakan alur otomatis di `.github/workflows/flutter-web.yml`:

1. Push repositori ke branch `main` di GitHub.
2. Buka **Settings → Pages → Source**, lalu pilih **GitHub Actions**.
3. *(Opsional Mode Cloud)* Tambahkan `SUPABASE_URL` dan `SUPABASE_ANON_KEY` di **Settings → Secrets and variables → Actions**, lalu tambahkan URL GitHub Pages Anda ke **Site URL / Redirect URLs** di dashboard Supabase. Tanpa secret, website otomatis berjalan dalam **Mode Simulasi** di browser.

## Dokumentasi Lengkap

Lihat folder `docs/` untuk detail PRD, arsitektur, skema database, kontrak RPC/API, aturan bisnis finansial, panduan pengguna, dan laporan pengujian.
