# Matriks Hak Akses (RBAC) & RLS Supabase — Modul Catering

Aplikasi Android **Warung Tiga Siti** berjalan langsung tanpa layar login/PIN untuk penggunaan harian pemilik di perangkat tunggal. Ketika diintegrasikan ke **Supabase**, seluruh aturan peran ditegakkan di sisi server melalui `public.current_warung_role()`, kebijakan **Row Level Security (RLS)**, dan fungsi **RPC atomik** pada `0004_catering_rbac_rls_and_rpcs.sql`.

| Modul / Aksi | `owner` | `catering_admin` | `cashier` | `kitchen` | `warehouse` / `inventory` | `delivery` |
|---|---|---|---|---|---|---|
| Business Units (Lihat / Kelola) | Lihat & Kelola | Lihat | Lihat | Lihat | Lihat | Lihat |
| Pelanggan (CRUD / Arsip) | Penuh | Penuh | Lihat | - | - | Lihat |
| Paket Catering (CRUD) | Penuh | Penuh | Lihat | Lihat | Lihat | Lihat |
| Resep / BOM Berversi | Penuh | Penuh | - | Penuh | Lihat | - |
| Order Catering & Status | Penuh | Penuh | Lihat | Lihat | Lihat | Lihat |
| Penawaran Harga (Quotation) | Penuh | Penuh | - | - | - | - |
| Pembayaran Catering (Catat) | Ya (RPC) | Ya (RPC) | Lihat | - | - | - |
| Refund / Reversal Pembayaran | **Ya (Khusus Owner)** | Tidak | Tidak | Tidak | Tidak | Tidak |
| Batch Produksi | Penuh | Penuh | - | Penuh | Lihat | - |
| Alokasi / Keluar / Retur Bahan | Penuh (RPC) | Lihat | - | Penuh (RPC) | Penuh (RPC) | - |
| Pengiriman & Bukti Terima | Penuh | Penuh | - | Lihat | - | Penuh |
| Pembatalan Order (`cancel_catering_order`) | Ya (RPC) | Ya (RPC) | Tidak | Tidak | Tidak | Tidak |
