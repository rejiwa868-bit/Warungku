# Arsitektur Sistem WarungKu

## Aplikasi Flutter

Flutter adalah jalur pengembangan Android aktif. `lib/main.dart` hanya melakukan bootstrap platform dan membaca konfigurasi, `lib/app/` menjadi composition root untuk theme, dependency Riverpod, shell navigasi, dan controller aplikasi, sedangkan `lib/core/` menyimpan value object presisi, financial engine, formatter, dan design system Material 3.

Fitur UI dipisahkan berdasarkan area bisnis di `lib/features/<fitur>/presentation/`:

- `auth`: login cloud dan pemilihan PIN shift.
- `dashboard`: ringkasan operasional.
- `pos`: keranjang, pembayaran, dan struk.
- `inventory`: stok, pembelian, mutasi, menu, dan resep.
- `finance`: saldo, biaya, settlement QRIS, dan tutup kas.
- `reports`: laporan, audit, dan ekspor.

`WarungTokens` dan `WarungTheme` menyediakan warna, jarak, radius, dan komponen bersama. Layout shell memakai `NavigationBar` pada ponsel dan `NavigationRail` pada lebar tablet. Material 3, Bahasa Indonesia, kontras yang jelas, dan layout adaptif menjadi standar tampilan.

## Batas lapisan dan migrasi

- **Presentation**: layar per fitur bergantung pada state/controller aplikasi dan widget design system.
- **Application/state (transisi)**: `app/application/warung_controller.dart` masih menjadi controller bersama untuk alur legacy lintas fitur. Pemisahan controller/provider dan use case per fitur adalah tahap migrasi berikutnya; jangan menambah business rule baru ke file ini.
- **Data (transisi)**: `data/supabase/warung_repository.dart` menjadi adapter Supabase gabungan dan `data/local/preview_seed.dart` memasok data preview lokal. `app/dependencies.dart` memasang client dan repository melalui Riverpod.
- **Domain/core**: `Money`, `Quantity`, dan `FinancialEngine` menjaga presisi uang/kuantitas dan aturan finansial tanpa floating point.

Arah target dependensi adalah presentation → application → domain, serta data adapter → kontrak domain. Supabase dan Flutter tidak boleh menjadi dependensi aturan bisnis. Refactor dilakukan bertahap supaya alur POS, stok, keuangan, role, preview lokal, dan backend yang sudah ada tetap bekerja selama controller dan repository dipisahkan.

## Kontrak backend dan kompatibilitas

- Jangan mengubah skema Supabase, nama RPC, parameter, atau struktur payload dalam refactor aplikasi.
- `WarungRepository` tetap menjadi adapter untuk Supabase Auth, query, dan RPC sampai adapter per fitur dipindahkan dengan tes parity.
- Preview lokal tetap tersedia tanpa konfigurasi backend.
- Source Kotlin + Jetpack Compose dipertahankan sebagai referensi. Jangan hapus atau alihkan rilis produksi dari Kotlin sebelum parity, tes, dan build Flutter terverifikasi.

## Verifikasi yang dibutuhkan

Jalankan dari direktori `flutter/` saat Flutter SDK tersedia:

```sh
flutter analyze
flutter test
flutter build apk --release
```

Tes harus meliputi split payment, stok negatif, weighted average cost, void/reversal, settlement QRIS, tutup kas, validasi PIN/role, serta ekspor CSV. Lingkungan yang tidak memiliki Flutter/Dart SDK tidak dapat dianggap telah lulus analisis atau build.
