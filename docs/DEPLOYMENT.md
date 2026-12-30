# Test Plan, Deployment & Changelog — WarungKu

## Pengujian Terverifikasi
- **Unit Tests (`FinancialEngineTest.kt`)**:
  - Penjualan Tunai & Split Payment (`Cash + QRIS == Total`)
  - Perhitungan diskon tanpa hitung ganda
  - Pencegahan stok negatif & validasi alasan *waste*
  - Pembaruan *Weighted Average Cost* saat pembelian
  - Kalkulasi HPP otomatis dari Resep (BOM)
  - Validasi selisih Tutup Kas & kewajiban catatan alasan
  - Format Rupiah IDR & generator CSV
- **Local Interactive Store Tests (`LocalInteractiveWarungStoreTest.kt`, `@Config(sdk = [36])`)**:
  - Konsistensi dataset seed (14 menu, 14 bahan dengan status menipis, saldo awal akun)
  - Penjualan Split Payment, idempotency key, potong stok resep otomatis, dan Void dengan reversal
  - Settlement QRIS + potongan MDR, pelunasan utang PO, guard stok negatif, dan Reset Data Preview
- **UI Robolectric Tests (`WarungRobolectricTest.kt`, `@Config(sdk = [36])`)**:
  - Verifikasi `app_name` = `WarungKu`
  - Peluncuran langsung ke Owner Dashboard tanpa login + ganti peran 1-ketuk + toggle Cloud/Preview Mode
  - Alur Login Cloud & tampilan panduan konfigurasi Secrets
  - Alur pilih profil staf & input keypad PIN 4-digit

## Deployment & Backup
- Secara default aplikasi berjalan pada **Mode Preview Lokal** tanpa perlu konfigurasi server terlebih dahulu.
- Untuk produksi multi-perangkat, konfigurasikan `SUPABASE_URL` dan `SUPABASE_ANON_KEY` di panel **Secrets** AI Studio lalu aktifkan **Mode Cloud Supabase** di menu Laporan.
- Aktifkan Point-in-Time Recovery / Automated Daily Backup pada proyek Supabase.
- Changelog v1.1.0: Penambahan Mode Preview UI/UX Interaktif Lokal tanpa login, Ganti Peran Sekali Ketuk, dan Reset Data Preview.
