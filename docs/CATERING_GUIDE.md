# Panduan Operasional Modul Catering

Modul Catering tersedia pada tab **Catering** di navigasi utama **Warung Tiga Siti** dengan 5 bagian:

1. **Ringkasan**
   - KPI pesanan aktif, jumlah porsi mendatang, piutang belum lunas, omzet order selesai bulan ini, dan DP diterima.
   - **Kalender Acara** dengan filter **Hari Ini**, **7 Hari**, dan **Bulan Ini**.

2. **Pesanan**
   - Cari berdasarkan nomor order, nama acara, atau pelanggan.
   - Filter berdasarkan status (Draft s/d Selesai / Dibatalkan).
   - Buat order baru dari paket catering atau menu satuan warung.
   - Ketuk pesanan untuk membuka **Detail Order (10 bagian)**: Info, Item, Penawaran (PDF), Bayar (DP/Pelunasan/Refund + Kwitansi PDF), Bahan (BOM + waste + stok 3 lapis), Produksi, Kirim, Biaya Langsung, Profit, dan Riwayat Audit.

3. **Produksi**
   - Sinkronkan batch produksi otomatis dari kebutuhan resep aktif atau fallback resep menu warung.
   - Kelola alokasi stok (reservasi tanpa mengurangi fisik), keluar bahan (`production_issue`), retur sisa (`production_return`), dan waste (`waste`).

4. **Kirim**
   - Jadwalkan pengiriman, atur kurir & kendaraan, cek porsi terkirim per item, perbarui status, dan lampirkan foto bukti serah terima via **Android Photo Picker** (tanpa izin penyimpanan luas).

5. **Master**
   - **Pelanggan**: Perorangan & Instansi, soft delete (arsip), dan riwayat jumlah order.
   - **Paket Catering**: 8 tipe paket (Nasi Box Hemat/Reguler/Premium, Snack Box, Prasmanan, Rapat, Acara Keluarga, Custom) dengan estimasi HPP & margin otomatis.
   - **Resep BOM**: Resep berversi dengan `outputQuantity` dan `wasteTolerancePercent`.

## Penyimpanan Offline & Migrasi Supabase

- Di perangkat Android, semua data disimpan secara lokal dan atomik di DataStore (`LocalInteractiveWarungStore` + `LocalCateringStoreOps`) sehingga aplikasi langsung terbuka tanpa login.
- Untuk deployment cloud Supabase, jalankan berurutan:
  1. `supabase/migrations/0003_catering_schema.sql`
  2. `supabase/migrations/0004_catering_rbac_rls_and_rpcs.sql`
- Jika perlu membatalkan migrasi Catering, gunakan `supabase/migrations/0003_0004_catering_rollback.sql`.
