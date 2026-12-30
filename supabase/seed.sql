-- WarungKu Seed Data: Master Data Warung Makan UMKM (Tanpa Transaksi Penjualan Palsu)
-- Jalankan setelah 0001_warungku_schema.sql dan 0002_warungku_rls_and_rpcs.sql

-- 1. Business Settings
INSERT INTO public.business_settings (business_name, business_address, timezone, currency, business_date_cutoff, auto_deduct_recipe_stock)
SELECT 'Warung Makan Sederhana WarungKu', 'Jl. Merdeka No. 18, Jakarta Selatan', 'Asia/Jakarta', 'IDR', '00:00:00', FALSE
WHERE NOT EXISTS (SELECT 1 FROM public.business_settings);

-- 2. Default Staff & Owner Profiles (PIN default: Owner=1234, Siti=1111, Budi=2222, Rina=3333)
INSERT INTO public.users (name, email, phone, role, pin_hash, is_active) VALUES
('Pak Hendra (Owner)', 'owner@warungku.id', '081234567890', 'owner', crypt('1234', gen_salt('bf')), TRUE),
('Siti (Kasir 1)', 'siti@warungku.id', '081234567891', 'cashier', crypt('1111', gen_salt('bf')), TRUE),
('Budi (Kasir 2)', 'budi@warungku.id', '081234567892', 'cashier', crypt('2222', gen_salt('bf')), TRUE),
('Rina (Stok & Dapur)', 'rina@warungku.id', '081234567893', 'inventory', crypt('3333', gen_salt('bf')), TRUE)
ON CONFLICT (email) DO NOTHING;

-- 3. Cash Accounts
INSERT INTO public.cash_accounts (name, account_type, opening_balance, is_active) VALUES
('Kas Tunai Laci', 'cash', 500000.00, TRUE),
('QRIS Clearing', 'qris_clearing', 0.00, TRUE),
('Bank BCA Warung', 'bank', 2500000.00, TRUE)
ON CONFLICT (name) DO NOTHING;

-- 4. Expense Categories (Proper accounting_type classification)
INSERT INTO public.expense_categories (name, accounting_type, is_active) VALUES
('Gas LPG & Bahan Bakar', 'operating_expense', TRUE),
('Listrik & Air', 'operating_expense', TRUE),
('Kemasan, Kertas Nasi & Plastik', 'operating_expense', TRUE),
('Gaji & Uang Makan Karyawan', 'operating_expense', TRUE),
('Kebersihan & Perlengkapan', 'operating_expense', TRUE),
('Biaya Admin MDR QRIS', 'operating_expense', TRUE),
('Tambah Modal Owner', 'owner_equity', TRUE),
('Prive / Tarik Dana Owner', 'owner_draw', TRUE),
('Pelunasan Utang Usaha', 'payable_settlement', TRUE)
ON CONFLICT (name) DO NOTHING;

-- 5. Menu Categories
INSERT INTO public.menu_categories (name, sort_order, is_active) VALUES
('Nasi', 1, TRUE),
('Lauk', 2, TRUE),
('Sayur', 3, TRUE),
('Minuman', 4, TRUE)
ON CONFLICT (name) DO NOTHING;

-- 6. Menu Items (14 Menu Warung Makan < 20)
WITH cats AS (
    SELECT id, name FROM public.menu_categories
)
INSERT INTO public.menus (category_id, name, price, cost_estimate, is_active)
SELECT cats.id, m.name, m.price, m.cost_estimate, TRUE
FROM (VALUES
    ('Nasi', 'Nasi Putih', 5000.00, 2000.00),
    ('Nasi', 'Nasi Uduk', 7000.00, 3000.00),
    ('Nasi', 'Paket Nasi Ayam Goreng', 22000.00, 11500.00),
    ('Lauk', 'Ayam Goreng Lengkuas', 15000.00, 8000.00),
    ('Lauk', 'Ayam Bakar Kecap', 16000.00, 8500.00),
    ('Lauk', 'Lele Goreng Sambal', 13000.00, 6800.00),
    ('Lauk', 'Telur Balado', 7000.00, 3500.00),
    ('Lauk', 'Tempe & Tahu Bacem', 5000.00, 2200.00),
    ('Sayur', 'Sayur Asem Jakarta', 6000.00, 2500.00),
    ('Sayur', 'Tumis Kangkung', 6000.00, 2500.00),
    ('Sayur', 'Capcay Kuah', 8000.00, 3800.00),
    ('Minuman', 'Es Teh Manis', 4000.00, 1200.00),
    ('Minuman', 'Es Jeruk Peras', 6000.00, 2400.00),
    ('Minuman', 'Kopi Hitam Panas', 5000.00, 1600.00)
) AS m(cat_name, name, price, cost_estimate)
JOIN cats ON cats.name = m.cat_name
WHERE NOT EXISTS (SELECT 1 FROM public.menus existing WHERE existing.name = m.name);

-- 7. Ingredient Categories
INSERT INTO public.ingredient_categories (name, is_active) VALUES
('Beras & Pokok', TRUE),
('Protein & Lauk', TRUE),
('Sayuran Segar', TRUE),
('Bumbu & Minyak', TRUE),
('Minuman & Gula', TRUE)
ON CONFLICT (name) DO NOTHING;

-- 8. Ingredients + Opening Stock Movements
WITH icats AS (
    SELECT id, name FROM public.ingredient_categories
)
INSERT INTO public.ingredients (category_id, name, base_unit, current_stock, minimum_stock, average_cost, is_active)
SELECT icats.id, i.name, i.base_unit, i.current_stock, i.minimum_stock, i.average_cost, TRUE
FROM (VALUES
    ('Beras & Pokok', 'Beras Pandan Wangi', 'kg', 25.0000, 10.0000, 15000.00),
    ('Protein & Lauk', 'Ayam Potong Segar', 'potong', 40.0000, 15.0000, 7200.00),
    ('Protein & Lauk', 'Ikan Lele Segar', 'ekor', 25.0000, 10.0000, 4500.00),
    ('Protein & Lauk', 'Telur Ayam Negeri', 'butir', 60.0000, 20.0000, 2100.00),
    ('Protein & Lauk', 'Tempe Papan', 'potong', 30.0000, 10.0000, 1200.00),
    ('Sayuran Segar', 'Kangkung Segar', 'ikat', 12.0000, 5.0000, 3000.00),
    ('Sayuran Segar', 'Paket Sayur Asem', 'porsi', 15.0000, 5.0000, 2200.00),
    ('Bumbu & Minyak', 'Minyak Goreng', 'liter', 10.0000, 4.0000, 17500.00),
    ('Bumbu & Minyak', 'Bawang Merah & Putih', 'kg', 3.0000, 1.0000, 38000.00),
    ('Bumbu & Minyak', 'Cabai Rawit Merah', 'kg', 2.0000, 0.8000, 52000.00),
    ('Bumbu & Minyak', 'Kecap Manis', 'liter', 3.0000, 1.0000, 24000.00),
    ('Minuman & Gula', 'Teh Celup Melati', 'pcs', 80.0000, 25.0000, 400.00),
    ('Minuman & Gula', 'Gula Pasir', 'kg', 5.0000, 2.0000, 17500.00),
    ('Minuman & Gula', 'Jeruk Peras', 'kg', 4.0000, 1.5000, 18000.00)
) AS i(cat_name, name, base_unit, current_stock, minimum_stock, average_cost)
JOIN icats ON icats.name = i.cat_name
ON CONFLICT (name) DO NOTHING;

-- Record initial opening stock movement for ingredients that have no movement history yet
INSERT INTO public.stock_movements (ingredient_id, user_id, movement_type, quantity, unit_cost, reference_type, note)
SELECT i.id, u.id, 'opening', i.current_stock, i.average_cost, 'seed', 'Stok awal warung'
FROM public.ingredients i
CROSS JOIN (SELECT id FROM public.users WHERE role = 'owner' LIMIT 1) u
WHERE i.current_stock > 0
  AND NOT EXISTS (SELECT 1 FROM public.stock_movements sm WHERE sm.ingredient_id = i.id);

-- 9. Sample Menu Recipes (BOM for Auto HPP)
INSERT INTO public.menu_recipes (menu_id, ingredient_id, qty_required)
SELECT m.id, i.id, r.qty
FROM (VALUES
    ('Nasi Putih', 'Beras Pandan Wangi', 0.1300),
    ('Paket Nasi Ayam Goreng', 'Beras Pandan Wangi', 0.1300),
    ('Paket Nasi Ayam Goreng', 'Ayam Potong Segar', 1.0000),
    ('Paket Nasi Ayam Goreng', 'Minyak Goreng', 0.0400),
    ('Ayam Goreng Lengkuas', 'Ayam Potong Segar', 1.0000),
    ('Ayam Goreng Lengkuas', 'Minyak Goreng', 0.0400),
    ('Lele Goreng Sambal', 'Ikan Lele Segar', 1.0000),
    ('Lele Goreng Sambal', 'Cabai Rawit Merah', 0.0250),
    ('Es Teh Manis', 'Teh Celup Melati', 1.0000),
    ('Es Teh Manis', 'Gula Pasir', 0.0250)
) AS r(menu_name, ing_name, qty)
JOIN public.menus m ON m.name = r.menu_name
JOIN public.ingredients i ON i.name = r.ing_name
ON CONFLICT (menu_id, ingredient_id) DO NOTHING;
