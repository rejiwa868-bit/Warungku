-- 0005_catering_master_packages_seed.sql
-- Seed resmi 12 master paket catering dari price list Warung Tiga Siti
-- (dipisah per kemasan Bungkus & Kotak; harga ikan memakai batas bawah + rentang di deskripsi).
-- Aman dijalankan ulang (idempotent) dan menjaga referensi pesanan lama.

-- Nonaktifkan paket lama di luar daftar 12 kode resmi
UPDATE public.catering_packages
SET is_active = FALSE, updated_at = now()
WHERE package_code NOT IN (
    'PKT-001', 'PKT-002', 'PKT-003', 'PKT-004', 'PKT-005', 'PKT-006',
    'PKT-007', 'PKT-008', 'PKT-009', 'PKT-010', 'PKT-011', 'PKT-012'
);

-- Hapus paket lama yang belum pernah direferensikan item pesanan
DELETE FROM public.catering_packages cp
WHERE cp.package_code NOT IN (
    'PKT-001', 'PKT-002', 'PKT-003', 'PKT-004', 'PKT-005', 'PKT-006',
    'PKT-007', 'PKT-008', 'PKT-009', 'PKT-010', 'PKT-011', 'PKT-012'
)
AND NOT EXISTS (
    SELECT 1 FROM public.catering_order_items coi WHERE coi.package_id = cp.id
);

-- Upsert 12 paket resmi price list
INSERT INTO public.catering_packages (
    package_code,
    package_name,
    description,
    package_type,
    selling_price_per_portion,
    minimum_order,
    is_active
) VALUES
    ('PKT-001', 'Nasi + Sayur + Ayam (Bungkus)', 'Kemasan: Bungkus • Pilihan lauk: Tepung, Tepung Asam Manis, Karih', 'nasi_box_hemat', 15000.00, 10, TRUE),
    ('PKT-002', 'Nasi + Sayur + Ayam (Kotak)', 'Kemasan: Kotak • Pilihan lauk: Tepung, Tepung Asam Manis, Karih', 'nasi_box_reguler', 17000.00, 10, TRUE),
    ('PKT-003', 'Nasi + Sayur + Telur Dadar (Bungkus)', 'Kemasan: Bungkus • Nasi, sayur, dan telur dadar', 'nasi_box_hemat', 15000.00, 10, TRUE),
    ('PKT-004', 'Nasi + Sayur + Telur Dadar (Kotak)', 'Kemasan: Kotak • Nasi, sayur, dan telur dadar', 'nasi_box_reguler', 17000.00, 10, TRUE),
    ('PKT-005', 'Nasi + Sayur + Ayam Bakar (Bungkus)', 'Kemasan: Bungkus • Nasi, sayur, dan ayam bakar', 'nasi_box_hemat', 25000.00, 10, TRUE),
    ('PKT-006', 'Nasi + Sayur + Ayam Bakar (Kotak)', 'Kemasan: Kotak • Nasi, sayur, dan ayam bakar', 'nasi_box_reguler', 28000.00, 10, TRUE),
    ('PKT-007', 'Nasi + Sayur + Ikan Bakar (Bungkus)', 'Kemasan: Bungkus • Pilihan: Patin, Peda, Nila, Haruan • Rentang harga: Rp23.000 - Rp28.000/bungkus', 'nasi_box_hemat', 23000.00, 10, TRUE),
    ('PKT-008', 'Nasi + Sayur + Ikan Bakar (Kotak)', 'Kemasan: Kotak • Pilihan: Patin, Peda, Nila, Haruan • Rentang harga: Rp25.000 - Rp30.000/kotak', 'nasi_box_reguler', 25000.00, 10, TRUE),
    ('PKT-009', 'Nasi + Sayur + Pepes (Bungkus)', 'Kemasan: Bungkus • Pilihan: Patin, Peda, Seluang • Rentang harga: Rp23.000 - Rp28.000/bungkus', 'nasi_box_hemat', 23000.00, 10, TRUE),
    ('PKT-010', 'Nasi + Sayur + Pepes (Kotak)', 'Kemasan: Kotak • Pilihan: Patin, Peda, Seluang • Rentang harga: Rp25.000 - Rp30.000/kotak', 'nasi_box_reguler', 25000.00, 10, TRUE),
    ('PKT-011', 'Nasi + Sayur + Ikan Goreng (Bungkus)', 'Kemasan: Bungkus • Pilihan: Patin, Peda, Nila • Rentang harga: Rp23.000 - Rp25.000/bungkus', 'nasi_box_hemat', 23000.00, 10, TRUE),
    ('PKT-012', 'Nasi + Sayur + Ikan Goreng (Kotak)', 'Kemasan: Kotak • Pilihan: Patin, Peda, Nila • Rentang harga: Rp25.000 - Rp28.000/kotak', 'nasi_box_reguler', 25000.00, 10, TRUE)
ON CONFLICT (package_code) DO UPDATE SET
    package_name = EXCLUDED.package_name,
    description = EXCLUDED.description,
    package_type = EXCLUDED.package_type,
    selling_price_per_portion = EXCLUDED.selling_price_per_portion,
    is_active = TRUE,
    updated_at = now();
