-- WarungKu Migration 0002: Row Level Security & Atomic Business RPCs

-- Enable RLS across every business table
ALTER TABLE public.business_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cash_accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.menu_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.menus ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ingredient_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ingredients ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.menu_recipes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sales ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sale_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.stock_movements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.purchases ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.purchase_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.expense_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.expenses ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cash_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.qris_settlements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.cash_closings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.closing_details ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_logs ENABLE ROW LEVEL SECURITY;

-- Policies: Require authenticated Supabase session for operational reads;
-- Critical financial writes and PIN checks go through SECURITY DEFINER RPCs.
DO $$
DECLARE
    tbl TEXT;
    read_tables TEXT[] := ARRAY[
        'business_settings', 'cash_accounts', 'menu_categories', 'menus',
        'ingredient_categories', 'ingredients', 'menu_recipes',
        'sales', 'sale_items', 'payments', 'stock_movements',
        'purchases', 'purchase_items', 'expense_categories', 'expenses',
        'cash_transactions', 'qris_settlements', 'cash_closings',
        'closing_details', 'audit_logs'
    ];
    master_tables TEXT[] := ARRAY[
        'business_settings', 'cash_accounts', 'menu_categories', 'menus',
        'ingredient_categories', 'ingredients', 'menu_recipes', 'expense_categories'
    ];
BEGIN
    FOREACH tbl IN ARRAY read_tables LOOP
        EXECUTE format('DROP POLICY IF EXISTS "auth_read_%s" ON public.%I;', tbl, tbl);
        EXECUTE format('CREATE POLICY "auth_read_%s" ON public.%I FOR SELECT TO authenticated USING (true);', tbl, tbl);
    END LOOP;

    FOREACH tbl IN ARRAY master_tables LOOP
        EXECUTE format('DROP POLICY IF EXISTS "auth_write_%s" ON public.%I;', tbl, tbl);
        EXECUTE format('CREATE POLICY "auth_write_%s" ON public.%I FOR INSERT TO authenticated WITH CHECK (true);', tbl, tbl);
        EXECUTE format('DROP POLICY IF EXISTS "auth_update_%s" ON public.%I;', tbl, tbl);
        EXECUTE format('CREATE POLICY "auth_update_%s" ON public.%I FOR UPDATE TO authenticated USING (true) WITH CHECK (true);', tbl, tbl);
    END LOOP;
END $$;

-- Helper: Current business date in Asia/Jakarta
CREATE OR REPLACE FUNCTION public.current_business_date()
RETURNS DATE
LANGUAGE plpgsql
STABLE
AS $$
DECLARE
    v_tz TEXT;
BEGIN
    SELECT COALESCE(timezone, 'Asia/Jakarta') INTO v_tz FROM public.business_settings LIMIT 1;
    RETURN (now() AT TIME ZONE COALESCE(v_tz, 'Asia/Jakarta'))::DATE;
END;
$$;

-- 1. List active staff profiles WITHOUT exposing pin_hash
CREATE OR REPLACE FUNCTION public.list_staff_profiles()
RETURNS TABLE (
    id UUID,
    name TEXT,
    email TEXT,
    phone TEXT,
    role TEXT,
    is_active BOOLEAN
)
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT u.id, u.name, u.email, u.phone, u.role, u.is_active
    FROM public.users u
    WHERE u.is_active = TRUE
    ORDER BY CASE u.role WHEN 'owner' THEN 1 WHEN 'cashier' THEN 2 ELSE 3 END, u.name;
$$;

-- 2. Verify staff 4-digit PIN
CREATE OR REPLACE FUNCTION public.verify_staff_pin(p_user_id UUID, p_pin TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_user public.users%ROWTYPE;
BEGIN
    SELECT * INTO v_user FROM public.users WHERE id = p_user_id AND is_active = TRUE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Profil staf tidak ditemukan atau nonaktif';
    END IF;

    IF v_user.pin_hash <> crypt(p_pin, v_user.pin_hash) THEN
        RAISE EXCEPTION 'PIN salah. Silakan coba lagi.';
    END IF;

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (v_user.id, 'staff_pin_switch', 'users', v_user.id, jsonb_build_object('role', v_user.role, 'name', v_user.name));

    RETURN jsonb_build_object(
        'id', v_user.id,
        'name', v_user.name,
        'email', v_user.email,
        'phone', v_user.phone,
        'role', v_user.role,
        'is_active', v_user.is_active
    );
END;
$$;

-- 3. Atomic Complete Sale (Supports Split Payment, Idempotency, Optional Recipe Stock Deduction)
CREATE OR REPLACE FUNCTION public.complete_sale(
    p_user_id UUID,
    p_idempotency_key UUID,
    p_items JSONB,
    p_order_discount NUMERIC,
    p_payments JSONB,
    p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_existing public.sales%ROWTYPE;
    v_user public.users%ROWTYPE;
    v_business_date DATE;
    v_auto_deduct BOOLEAN;
    v_sale_id UUID := gen_random_uuid();
    v_invoice TEXT;
    v_subtotal NUMERIC(14,2) := 0;
    v_item_discounts NUMERIC(14,2) := 0;
    v_order_discount NUMERIC(14,2) := COALESCE(p_order_discount, 0);
    v_total NUMERIC(14,2) := 0;
    v_paid_total NUMERIC(14,2) := 0;
    v_cogs_total NUMERIC(14,2) := 0;
    v_has_recipe BOOLEAN := FALSE;
    v_has_estimate BOOLEAN := FALSE;
    v_cogs_source TEXT := 'estimate';
    v_item JSONB;
    v_menu public.menus%ROWTYPE;
    v_qty INT;
    v_item_disc NUMERIC(14,2);
    v_line_gross NUMERIC(14,2);
    v_line_total NUMERIC(14,2);
    v_unit_cost NUMERIC(14,2);
    v_recipe RECORD;
    v_pay JSONB;
    v_pay_method TEXT;
    v_pay_amount NUMERIC(14,2);
    v_account_id UUID;
    v_seq INT;
BEGIN
    -- Idempotency check (prevents double-tap duplicate invoices)
    SELECT * INTO v_existing FROM public.sales WHERE idempotency_key = p_idempotency_key;
    IF FOUND THEN
        RETURN jsonb_build_object(
            'id', v_existing.id,
            'invoice_number', v_existing.invoice_number,
            'total', v_existing.total,
            'business_date', v_existing.business_date,
            'status', v_existing.status,
            'duplicate', TRUE
        );
    END IF;

    -- Validate user & role
    SELECT * INTO v_user FROM public.users WHERE id = p_user_id AND is_active = TRUE;
    IF NOT FOUND OR v_user.role NOT IN ('owner', 'cashier') THEN
        RAISE EXCEPTION 'Pengguna tidak memiliki hak akses kasir';
    END IF;

    IF p_items IS NULL OR jsonb_array_length(p_items) = 0 THEN
        RAISE EXCEPTION 'Keranjang transaksi kosong';
    END IF;

    IF v_order_discount < 0 THEN
        RAISE EXCEPTION 'Diskon transaksi tidak boleh negatif';
    END IF;

    v_business_date := public.current_business_date();
    SELECT COALESCE(auto_deduct_recipe_stock, FALSE) INTO v_auto_deduct FROM public.business_settings LIMIT 1;

    -- Compute subtotal & validate each menu item from authoritative DB prices
    FOR v_item IN SELECT * FROM jsonb_array_elements(p_items) LOOP
        SELECT * INTO v_menu FROM public.menus WHERE id = (v_item->>'menu_id')::UUID AND is_active = TRUE;
        IF NOT FOUND THEN
            RAISE EXCEPTION 'Menu tidak ditemukan atau sudah diarsipkan';
        END IF;

        v_qty := (v_item->>'qty')::INT;
        v_item_disc := COALESCE((v_item->>'discount')::NUMERIC, 0);
        IF v_qty <= 0 OR v_item_disc < 0 THEN
            RAISE EXCEPTION 'Jumlah atau diskon item tidak valid';
        END IF;

        v_line_gross := v_menu.price * v_qty;
        IF v_item_disc > v_line_gross THEN
            RAISE EXCEPTION 'Diskon item melebihi subtotal item';
        END IF;

        v_subtotal := v_subtotal + v_line_gross;
        v_item_discounts := v_item_discounts + v_item_disc;
    END LOOP;

    v_total := v_subtotal - v_item_discounts - v_order_discount;
    IF v_total < 0 THEN
        RAISE EXCEPTION 'Total diskon melebihi subtotal transaksi';
    END IF;

    -- Validate payments equal total
    IF p_payments IS NULL OR jsonb_array_length(p_payments) = 0 THEN
        RAISE EXCEPTION 'Metode pembayaran wajib diisi';
    END IF;

    FOR v_pay IN SELECT * FROM jsonb_array_elements(p_payments) LOOP
        v_pay_amount := (v_pay->>'amount')::NUMERIC;
        IF v_pay_amount <= 0 THEN
            RAISE EXCEPTION 'Nominal pembayaran harus lebih dari nol';
        END IF;
        v_paid_total := v_paid_total + v_pay_amount;
    END LOOP;

    IF v_paid_total <> v_total THEN
        RAISE EXCEPTION 'Total pembayaran (%) harus sama dengan total tagihan (%)', v_paid_total, v_total;
    END IF;

    -- Generate sequential unique invoice number per business_date
    SELECT COUNT(*) + 1 INTO v_seq FROM public.sales WHERE business_date = v_business_date;
    v_invoice := 'INV-' || to_char(v_business_date, 'YYYYMMDD') || '-' || lpad(v_seq::TEXT, 4, '0');
    WHILE EXISTS (SELECT 1 FROM public.sales WHERE invoice_number = v_invoice) LOOP
        v_seq := v_seq + 1;
        v_invoice := 'INV-' || to_char(v_business_date, 'YYYYMMDD') || '-' || lpad(v_seq::TEXT, 4, '0');
    END LOOP;

    -- Insert sale header
    INSERT INTO public.sales (
        id, invoice_number, idempotency_key, user_id, business_date,
        subtotal, discount, total, status, note, completed_at
    ) VALUES (
        v_sale_id, v_invoice, p_idempotency_key, p_user_id, v_business_date,
        v_subtotal, v_item_discounts + v_order_discount, v_total, 'completed', COALESCE(p_note, ''), now()
    );

    -- Insert sale items, compute COGS, and optionally deduct recipe stock
    FOR v_item IN SELECT * FROM jsonb_array_elements(p_items) LOOP
        SELECT * INTO v_menu FROM public.menus WHERE id = (v_item->>'menu_id')::UUID;
        v_qty := (v_item->>'qty')::INT;
        v_item_disc := COALESCE((v_item->>'discount')::NUMERIC, 0);
        v_line_total := (v_menu.price * v_qty) - v_item_disc;

        -- Compute unit cost from recipe if configured, otherwise fallback to cost_estimate
        SELECT COALESCE(SUM(mr.qty_required * i.average_cost), 0), COUNT(*) > 0
        INTO v_unit_cost, v_has_recipe
        FROM public.menu_recipes mr
        JOIN public.ingredients i ON i.id = mr.ingredient_id
        WHERE mr.menu_id = v_menu.id;

        IF NOT v_has_recipe THEN
            v_unit_cost := v_menu.cost_estimate;
            v_has_estimate := TRUE;
        END IF;

        v_cogs_total := v_cogs_total + (v_unit_cost * v_qty);

        INSERT INTO public.sale_items (
            sale_id, menu_id, menu_name_snapshot, qty, price_snapshot, discount, cost_snapshot, line_total
        ) VALUES (
            v_sale_id, v_menu.id, v_menu.name, v_qty, v_menu.price, v_item_disc, v_unit_cost, v_line_total
        );

        IF v_auto_deduct AND v_has_recipe THEN
            FOR v_recipe IN
                SELECT mr.ingredient_id, mr.qty_required, i.current_stock, i.average_cost, i.name
                FROM public.menu_recipes mr
                JOIN public.ingredients i ON i.id = mr.ingredient_id
                WHERE mr.menu_id = v_menu.id
            LOOP
                IF v_recipe.current_stock < (v_recipe.qty_required * v_qty) THEN
                    RAISE EXCEPTION 'Stok bahan % tidak mencukupi untuk resep menu %', v_recipe.name, v_menu.name;
                END IF;

                UPDATE public.ingredients
                SET current_stock = current_stock - (v_recipe.qty_required * v_qty), updated_at = now()
                WHERE id = v_recipe.ingredient_id;

                INSERT INTO public.stock_movements (
                    ingredient_id, user_id, movement_type, quantity, unit_cost, reference_type, reference_id, note
                ) VALUES (
                    v_recipe.ingredient_id, p_user_id, 'sale_deduction', -(v_recipe.qty_required * v_qty),
                    v_recipe.average_cost, 'sales', v_sale_id, 'Pemakaian resep ' || v_invoice
                );
            END LOOP;
        END IF;
    END LOOP;

    IF v_has_estimate AND NOT v_has_recipe THEN
        v_cogs_source := 'estimate';
    ELSIF NOT v_has_estimate THEN
        v_cogs_source := 'recipe';
    ELSE
        v_cogs_source := 'estimate';
    END IF;

    UPDATE public.sales SET cogs_total = v_cogs_total, cogs_source = v_cogs_source WHERE id = v_sale_id;

    -- Insert payments & post cash ledger transactions
    FOR v_pay IN SELECT * FROM jsonb_array_elements(p_payments) LOOP
        v_pay_method := v_pay->>'payment_method';
        v_pay_amount := (v_pay->>'amount')::NUMERIC;

        INSERT INTO public.payments (sale_id, payment_method, amount, status, reference_number)
        VALUES (v_sale_id, v_pay_method, v_pay_amount, 'paid', COALESCE(v_pay->>'reference_number', ''));

        SELECT id INTO v_account_id FROM public.cash_accounts
        WHERE account_type = CASE v_pay_method
            WHEN 'cash' THEN 'cash'
            WHEN 'qris' THEN 'qris_clearing'
            WHEN 'transfer' THEN 'bank'
        END
        AND is_active = TRUE
        LIMIT 1;

        IF v_account_id IS NULL THEN
            RAISE EXCEPTION 'Akun kas untuk metode % tidak ditemukan', v_pay_method;
        END IF;

        INSERT INTO public.cash_transactions (
            cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note
        ) VALUES (
            v_account_id, 'sale_in', v_pay_amount, 'sales', v_sale_id, v_business_date,
            'Penjualan ' || v_invoice || ' (' || upper(v_pay_method) || ')'
        )
        ON CONFLICT (cash_account_id, transaction_type, reference_type, reference_id) WHERE reference_id IS NOT NULL
        DO UPDATE SET amount = public.cash_transactions.amount + EXCLUDED.amount;
    END LOOP;

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (p_user_id, 'complete_sale', 'sales', v_sale_id, jsonb_build_object('invoice_number', v_invoice, 'total', v_total));

    RETURN jsonb_build_object(
        'id', v_sale_id,
        'invoice_number', v_invoice,
        'total', v_total,
        'business_date', v_business_date,
        'status', 'completed',
        'duplicate', FALSE
    );
END;
$$;

-- 4. Atomic Void Sale (Full Payment, Cash Ledger & Stock Reversal)
CREATE OR REPLACE FUNCTION public.void_sale(
    p_sale_id UUID,
    p_actor_id UUID,
    p_reason TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_sale public.sales%ROWTYPE;
    v_actor public.users%ROWTYPE;
    v_tx RECORD;
    v_sm RECORD;
BEGIN
    SELECT * INTO v_actor FROM public.users WHERE id = p_actor_id AND is_active = TRUE;
    IF NOT FOUND OR v_actor.role <> 'owner' THEN
        RAISE EXCEPTION 'Hanya Owner yang dapat membatalkan (void) transaksi';
    END IF;

    IF length(trim(COALESCE(p_reason, ''))) < 3 THEN
        RAISE EXCEPTION 'Alasan pembatalan wajib diisi minimal 3 karakter';
    END IF;

    SELECT * INTO v_sale FROM public.sales WHERE id = p_sale_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Transaksi tidak ditemukan';
    END IF;
    IF v_sale.status <> 'completed' THEN
        RAISE EXCEPTION 'Hanya transaksi completed yang dapat di-void';
    END IF;

    UPDATE public.sales
    SET status = 'voided', voided_at = now(), void_reason = trim(p_reason), voided_by = p_actor_id
    WHERE id = p_sale_id;

    UPDATE public.payments SET status = 'reversed' WHERE sale_id = p_sale_id AND status = 'paid';

    FOR v_tx IN
        SELECT * FROM public.cash_transactions
        WHERE reference_type = 'sales' AND reference_id = p_sale_id AND transaction_type = 'sale_in'
    LOOP
        INSERT INTO public.cash_transactions (
            cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note
        ) VALUES (
            v_tx.cash_account_id, 'sale_reversal', -v_tx.amount, 'sales', p_sale_id,
            public.current_business_date(), 'Reversal void ' || v_sale.invoice_number || ': ' || trim(p_reason)
        );
    END LOOP;

    FOR v_sm IN
        SELECT * FROM public.stock_movements
        WHERE reference_type = 'sales' AND reference_id = p_sale_id AND movement_type = 'sale_deduction'
    LOOP
        UPDATE public.ingredients
        SET current_stock = current_stock + ABS(v_sm.quantity), updated_at = now()
        WHERE id = v_sm.ingredient_id;

        INSERT INTO public.stock_movements (
            ingredient_id, user_id, movement_type, quantity, unit_cost, reference_type, reference_id, note
        ) VALUES (
            v_sm.ingredient_id, p_actor_id, 'sale_reversal', ABS(v_sm.quantity),
            v_sm.unit_cost, 'sales', p_sale_id, 'Reversal stok void ' || v_sale.invoice_number
        );
    END LOOP;

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, old_value, new_value)
    VALUES (
        p_actor_id, 'void_sale', 'sales', p_sale_id,
        jsonb_build_object('status', 'completed', 'total', v_sale.total),
        jsonb_build_object('status', 'voided', 'reason', trim(p_reason))
    );

    RETURN jsonb_build_object('id', p_sale_id, 'status', 'voided');
END;
$$;

-- 5. Atomic Stock Movement (Usage, Waste, Adjustment In/Out, Opname)
CREATE OR REPLACE FUNCTION public.adjust_stock(
    p_ingredient_id UUID,
    p_user_id UUID,
    p_movement_type TEXT,
    p_quantity NUMERIC,
    p_unit_cost NUMERIC DEFAULT 0,
    p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_ing public.ingredients%ROWTYPE;
    v_delta NUMERIC(14,4);
    v_new_stock NUMERIC(14,4);
BEGIN
    IF p_movement_type NOT IN ('opening', 'usage', 'waste', 'adjustment_in', 'adjustment_out') THEN
        RAISE EXCEPTION 'Tipe pergerakan stok tidak valid';
    END IF;
    IF p_quantity <= 0 THEN
        RAISE EXCEPTION 'Jumlah stok harus lebih dari 0';
    END IF;
    IF length(trim(COALESCE(p_note, ''))) = 0 THEN
        RAISE EXCEPTION 'Catatan alasan pergerakan stok wajib diisi';
    END IF;

    SELECT * INTO v_ing FROM public.ingredients WHERE id = p_ingredient_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Bahan baku tidak ditemukan';
    END IF;

    v_delta := CASE
        WHEN p_movement_type IN ('opening', 'adjustment_in') THEN p_quantity
        ELSE -p_quantity
    END;
    v_new_stock := v_ing.current_stock + v_delta;

    IF v_new_stock < 0 THEN
        RAISE EXCEPTION 'Stok % tidak boleh negatif (sisa saat ini: % %)', v_ing.name, v_ing.current_stock, v_ing.base_unit;
    END IF;

    UPDATE public.ingredients SET current_stock = v_new_stock, updated_at = now() WHERE id = p_ingredient_id;

    INSERT INTO public.stock_movements (
        ingredient_id, user_id, movement_type, quantity, unit_cost, reference_type, reference_id, note
    ) VALUES (
        p_ingredient_id, p_user_id, p_movement_type, v_delta,
        COALESCE(NULLIF(p_unit_cost, 0), v_ing.average_cost), 'manual', NULL, trim(p_note)
    );

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, old_value, new_value)
    VALUES (
        p_user_id, 'adjust_stock', 'ingredients', p_ingredient_id,
        jsonb_build_object('current_stock', v_ing.current_stock),
        jsonb_build_object('current_stock', v_new_stock, 'movement_type', p_movement_type, 'delta', v_delta)
    );

    RETURN jsonb_build_object('ingredient_id', p_ingredient_id, 'current_stock', v_new_stock);
END;
$$;

-- 6. Atomic Purchase Posting (Stock In + Weighted Average Cost + Paid/Unpaid Cash Ledger)
CREATE OR REPLACE FUNCTION public.post_purchase(
    p_user_id UUID,
    p_supplier_name TEXT,
    p_purchase_date DATE,
    p_payment_status TEXT,
    p_cash_account_id UUID,
    p_items JSONB,
    p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_purchase_id UUID := gen_random_uuid();
    v_purchase_number TEXT;
    v_seq INT;
    v_total NUMERIC(14,2) := 0;
    v_item JSONB;
    v_ing public.ingredients%ROWTYPE;
    v_qty NUMERIC(14,4);
    v_conv NUMERIC(14,4);
    v_base_qty NUMERIC(14,4);
    v_unit_price NUMERIC(14,2);
    v_sub NUMERIC(14,2);
    v_new_avg NUMERIC(14,2);
    v_unit_cost_base NUMERIC(14,2);
BEGIN
    IF p_payment_status NOT IN ('paid', 'unpaid') THEN
        RAISE EXCEPTION 'Status pembayaran pembelian tidak valid';
    END IF;
    IF p_payment_status = 'paid' AND p_cash_account_id IS NULL THEN
        RAISE EXCEPTION 'Akun kas pembayaran wajib dipilih untuk pembelian lunas';
    END IF;
    IF p_items IS NULL OR jsonb_array_length(p_items) = 0 THEN
        RAISE EXCEPTION 'Daftar item pembelian kosong';
    END IF;

    SELECT COUNT(*) + 1 INTO v_seq FROM public.purchases WHERE purchase_date = p_purchase_date;
    v_purchase_number := 'PO-' || to_char(p_purchase_date, 'YYYYMMDD') || '-' || lpad(v_seq::TEXT, 4, '0');
    WHILE EXISTS (SELECT 1 FROM public.purchases WHERE purchase_number = v_purchase_number) LOOP
        v_seq := v_seq + 1;
        v_purchase_number := 'PO-' || to_char(p_purchase_date, 'YYYYMMDD') || '-' || lpad(v_seq::TEXT, 4, '0');
    END LOOP;

    INSERT INTO public.purchases (
        id, purchase_number, user_id, purchase_date, supplier_name, total_amount,
        payment_status, cash_account_id, paid_at, note
    ) VALUES (
        v_purchase_id, v_purchase_number, p_user_id, p_purchase_date, COALESCE(p_supplier_name, ''),
        0, p_payment_status, CASE WHEN p_payment_status = 'paid' THEN p_cash_account_id ELSE NULL END,
        CASE WHEN p_payment_status = 'paid' THEN now() ELSE NULL END, COALESCE(p_note, '')
    );

    FOR v_item IN SELECT * FROM jsonb_array_elements(p_items) LOOP
        SELECT * INTO v_ing FROM public.ingredients WHERE id = (v_item->>'ingredient_id')::UUID FOR UPDATE;
        IF NOT FOUND THEN
            RAISE EXCEPTION 'Bahan baku tidak ditemukan';
        END IF;

        v_qty := (v_item->>'qty')::NUMERIC;
        v_conv := COALESCE((v_item->>'conversion_factor')::NUMERIC, 1);
        v_unit_price := (v_item->>'unit_price')::NUMERIC;
        IF v_qty <= 0 OR v_conv <= 0 OR v_unit_price < 0 THEN
            RAISE EXCEPTION 'Nilai kuantitas/konversi/harga item tidak valid';
        END IF;

        v_base_qty := v_qty * v_conv;
        v_sub := v_qty * v_unit_price;
        v_unit_cost_base := v_sub / v_base_qty;

        IF (v_ing.current_stock + v_base_qty) > 0 THEN
            v_new_avg := ((v_ing.current_stock * v_ing.average_cost) + v_sub) / (v_ing.current_stock + v_base_qty);
        ELSE
            v_new_avg := v_unit_cost_base;
        END IF;

        UPDATE public.ingredients
        SET current_stock = current_stock + v_base_qty, average_cost = round(v_new_avg, 2), updated_at = now()
        WHERE id = v_ing.id;

        INSERT INTO public.purchase_items (
            purchase_id, ingredient_id, qty, unit, conversion_factor, base_qty, unit_price, subtotal
        ) VALUES (
            v_purchase_id, v_ing.id, v_qty, COALESCE(v_item->>'unit', v_ing.base_unit),
            v_conv, v_base_qty, v_unit_price, v_sub
        );

        INSERT INTO public.stock_movements (
            ingredient_id, user_id, movement_type, quantity, unit_cost, reference_type, reference_id, note
        ) VALUES (
            v_ing.id, p_user_id, 'purchase', v_base_qty, round(v_unit_cost_base, 2),
            'purchases', v_purchase_id, 'Pembelian ' || v_purchase_number
        );

        v_total := v_total + v_sub;
    END LOOP;

    UPDATE public.purchases SET total_amount = v_total WHERE id = v_purchase_id;

    IF p_payment_status = 'paid' AND v_total > 0 THEN
        INSERT INTO public.cash_transactions (
            cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note
        ) VALUES (
            p_cash_account_id, 'purchase_out', -v_total, 'purchases', v_purchase_id, p_purchase_date,
            'Pembelian bahan ' || v_purchase_number
        );
    END IF;

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (p_user_id, 'post_purchase', 'purchases', v_purchase_id, jsonb_build_object('purchase_number', v_purchase_number, 'total', v_total, 'payment_status', p_payment_status));

    RETURN jsonb_build_object('id', v_purchase_id, 'purchase_number', v_purchase_number, 'total_amount', v_total);
END;
$$;

-- 7. Settle Unpaid Purchase Payable
CREATE OR REPLACE FUNCTION public.settle_purchase_payable(
    p_purchase_id UUID,
    p_user_id UUID,
    p_cash_account_id UUID,
    p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_po public.purchases%ROWTYPE;
BEGIN
    SELECT * INTO v_po FROM public.purchases WHERE id = p_purchase_id FOR UPDATE;
    IF NOT FOUND OR v_po.payment_status <> 'unpaid' THEN
        RAISE EXCEPTION 'Pembelian tidak ditemukan atau sudah lunas';
    END IF;

    UPDATE public.purchases
    SET payment_status = 'paid', cash_account_id = p_cash_account_id, paid_at = now()
    WHERE id = p_purchase_id;

    IF v_po.total_amount > 0 THEN
        INSERT INTO public.cash_transactions (
            cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note
        ) VALUES (
            p_cash_account_id, 'payable_settlement', -v_po.total_amount, 'purchases', p_purchase_id,
            public.current_business_date(), COALESCE(NULLIF(trim(p_note), ''), 'Pelunasan utang ' || v_po.purchase_number)
        );
    END IF;

    RETURN jsonb_build_object('id', p_purchase_id, 'payment_status', 'paid');
END;
$$;

-- 8. Post Expense / Owner Equity / Owner Draw
CREATE OR REPLACE FUNCTION public.post_expense(
    p_user_id UUID,
    p_category_id UUID,
    p_amount NUMERIC,
    p_payment_method TEXT,
    p_cash_account_id UUID,
    p_expense_date DATE,
    p_note TEXT DEFAULT '',
    p_receipt_url TEXT DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_cat public.expense_categories%ROWTYPE;
    v_exp_id UUID := gen_random_uuid();
    v_tx_type TEXT;
    v_tx_amount NUMERIC(14,2);
BEGIN
    IF p_amount <= 0 THEN
        RAISE EXCEPTION 'Nominal harus lebih dari 0';
    END IF;
    SELECT * INTO v_cat FROM public.expense_categories WHERE id = p_category_id AND is_active = TRUE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Kategori keuangan tidak ditemukan';
    END IF;

    IF p_payment_method <> 'payable' AND p_cash_account_id IS NULL THEN
        RAISE EXCEPTION 'Akun kas wajib dipilih';
    END IF;

    INSERT INTO public.expenses (
        id, user_id, expense_category_id, amount, payment_method, payment_status,
        cash_account_id, expense_date, note, receipt_url
    ) VALUES (
        v_exp_id, p_user_id, p_category_id, p_amount, p_payment_method,
        CASE WHEN p_payment_method = 'payable' THEN 'unpaid' ELSE 'paid' END,
        CASE WHEN p_payment_method = 'payable' THEN NULL ELSE p_cash_account_id END,
        p_expense_date, COALESCE(p_note, ''), p_receipt_url
    );

    IF p_payment_method <> 'payable' THEN
        v_tx_type := CASE v_cat.accounting_type
            WHEN 'owner_equity' THEN 'owner_equity_in'
            WHEN 'owner_draw' THEN 'owner_draw_out'
            WHEN 'payable_settlement' THEN 'payable_settlement'
            ELSE 'expense_out'
        END;
        v_tx_amount := CASE WHEN v_cat.accounting_type = 'owner_equity' THEN p_amount ELSE -p_amount END;

        INSERT INTO public.cash_transactions (
            cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note
        ) VALUES (
            p_cash_account_id, v_tx_type, v_tx_amount, 'expenses', v_exp_id, p_expense_date,
            v_cat.name || CASE WHEN length(trim(COALESCE(p_note, ''))) > 0 THEN ' - ' || trim(p_note) ELSE '' END
        );
    END IF;

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (p_user_id, 'post_expense', 'expenses', v_exp_id, jsonb_build_object('category', v_cat.name, 'accounting_type', v_cat.accounting_type, 'amount', p_amount));

    RETURN jsonb_build_object('id', v_exp_id, 'amount', p_amount);
END;
$$;

-- 9. Cash Transfer Between Accounts (Neutral to Revenue & Expense)
CREATE OR REPLACE FUNCTION public.transfer_cash(
    p_user_id UUID,
    p_from_account_id UUID,
    p_to_account_id UUID,
    p_amount NUMERIC,
    p_transfer_date DATE,
    p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_ref_id UUID := gen_random_uuid();
BEGIN
    IF p_from_account_id = p_to_account_id THEN
        RAISE EXCEPTION 'Akun asal dan akun tujuan harus berbeda';
    END IF;
    IF p_amount <= 0 THEN
        RAISE EXCEPTION 'Nominal transfer harus lebih dari 0';
    END IF;

    INSERT INTO public.cash_transactions (cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note)
    VALUES (p_from_account_id, 'transfer_out', -p_amount, 'cash_transfer', v_ref_id, p_transfer_date, COALESCE(NULLIF(trim(p_note), ''), 'Transfer keluar antar akun'));

    INSERT INTO public.cash_transactions (cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note)
    VALUES (p_to_account_id, 'transfer_in', p_amount, 'cash_transfer', v_ref_id, p_transfer_date, COALESCE(NULLIF(trim(p_note), ''), 'Transfer masuk antar akun'));

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (p_user_id, 'transfer_cash', 'cash_transactions', v_ref_id, jsonb_build_object('amount', p_amount));

    RETURN jsonb_build_object('reference_id', v_ref_id, 'amount', p_amount);
END;
$$;

-- 10. QRIS Settlement (Moves QRIS Clearing balance to Bank/Cash; optional MDR fee)
CREATE OR REPLACE FUNCTION public.settle_qris(
    p_user_id UUID,
    p_source_qris_account_id UUID,
    p_dest_account_id UUID,
    p_gross_amount NUMERIC,
    p_fee_amount NUMERIC,
    p_settlement_date DATE,
    p_reference_number TEXT DEFAULT '',
    p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_settle_id UUID := gen_random_uuid();
    v_net NUMERIC(14,2) := p_gross_amount - COALESCE(p_fee_amount, 0);
    v_fee_cat_id UUID;
BEGIN
    IF p_gross_amount <= 0 OR COALESCE(p_fee_amount, 0) < 0 OR v_net <= 0 THEN
        RAISE EXCEPTION 'Nominal settlement QRIS tidak valid';
    END IF;

    INSERT INTO public.qris_settlements (
        id, user_id, source_account_id, destination_account_id, gross_amount, fee_amount,
        net_amount, settlement_date, reference_number, note
    ) VALUES (
        v_settle_id, p_user_id, p_source_qris_account_id, p_dest_account_id, p_gross_amount,
        COALESCE(p_fee_amount, 0), v_net, p_settlement_date, COALESCE(p_reference_number, ''), COALESCE(p_note, '')
    );

    INSERT INTO public.cash_transactions (cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note)
    VALUES (p_source_qris_account_id, 'qris_settlement_out', -p_gross_amount, 'qris_settlements', v_settle_id, p_settlement_date, 'Settlement QRIS keluar');

    INSERT INTO public.cash_transactions (cash_account_id, transaction_type, amount, reference_type, reference_id, transaction_date, note)
    VALUES (p_dest_account_id, 'qris_settlement_in', v_net, 'qris_settlements', v_settle_id, p_settlement_date, 'Pencairan settlement QRIS');

    IF COALESCE(p_fee_amount, 0) > 0 THEN
        SELECT id INTO v_fee_cat_id FROM public.expense_categories WHERE name ILIKE '%QRIS%' AND accounting_type = 'operating_expense' LIMIT 1;
        IF v_fee_cat_id IS NOT NULL THEN
            INSERT INTO public.expenses (user_id, expense_category_id, amount, payment_method, payment_status, cash_account_id, expense_date, note)
            VALUES (p_user_id, v_fee_cat_id, p_fee_amount, 'qris', 'paid', p_source_qris_account_id, p_settlement_date, 'Potongan MDR Settlement QRIS');
        END IF;
    END IF;

    RETURN jsonb_build_object('id', v_settle_id, 'net_amount', v_net);
END;
$$;

-- 11. Authoritative Cash Account Balances
CREATE OR REPLACE FUNCTION public.get_account_balances()
RETURNS TABLE (
    account_id UUID,
    name TEXT,
    account_type TEXT,
    opening_balance NUMERIC,
    ledger_delta NUMERIC,
    current_balance NUMERIC
)
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT
        ca.id AS account_id,
        ca.name,
        ca.account_type,
        ca.opening_balance,
        COALESCE(SUM(ct.amount), 0) AS ledger_delta,
        ca.opening_balance + COALESCE(SUM(ct.amount), 0) AS current_balance
    FROM public.cash_accounts ca
    LEFT JOIN public.cash_transactions ct ON ct.cash_account_id = ca.id
    WHERE ca.is_active = TRUE
    GROUP BY ca.id, ca.name, ca.account_type, ca.opening_balance
    ORDER BY CASE ca.account_type WHEN 'cash' THEN 1 WHEN 'qris_clearing' THEN 2 ELSE 3 END, ca.name;
$$;

-- 12. Daily Cash Closing (Owner-only snapshot per business_date)
CREATE OR REPLACE FUNCTION public.close_cash_day(
    p_user_id UUID,
    p_business_date DATE,
    p_actual_balances JSONB,
    p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_user public.users%ROWTYPE;
    v_closing_id UUID := gen_random_uuid();
    v_opening_cash NUMERIC(14,2) := 0;
    v_expected_cash NUMERIC(14,2) := 0;
    v_actual_cash NUMERIC(14,2) := 0;
    v_diff NUMERIC(14,2) := 0;
    v_row RECORD;
    v_actual NUMERIC(14,2);
BEGIN
    SELECT * INTO v_user FROM public.users WHERE id = p_user_id AND is_active = TRUE;
    IF NOT FOUND OR v_user.role <> 'owner' THEN
        RAISE EXCEPTION 'Hanya Owner yang dapat melakukan Tutup Kas harian';
    END IF;

    IF EXISTS (SELECT 1 FROM public.cash_closings WHERE business_date = p_business_date) THEN
        RAISE EXCEPTION 'Tutup kas untuk tanggal % sudah dilakukan', p_business_date;
    END IF;

    FOR v_row IN
        SELECT
            ca.id, ca.account_type,
            ca.opening_balance + COALESCE(SUM(CASE WHEN ct.transaction_date < p_business_date THEN ct.amount ELSE 0 END), 0) AS day_open,
            ca.opening_balance + COALESCE(SUM(CASE WHEN ct.transaction_date <= p_business_date THEN ct.amount ELSE 0 END), 0) AS day_expected
        FROM public.cash_accounts ca
        LEFT JOIN public.cash_transactions ct ON ct.cash_account_id = ca.id
        WHERE ca.is_active = TRUE
        GROUP BY ca.id, ca.account_type, ca.opening_balance
    LOOP
        v_actual := COALESCE((p_actual_balances->>v_row.id::TEXT)::NUMERIC, v_row.day_expected);
        IF v_row.account_type = 'cash' THEN
            v_opening_cash := v_opening_cash + v_row.day_open;
            v_expected_cash := v_expected_cash + v_row.day_expected;
            v_actual_cash := v_actual_cash + v_actual;
        END IF;
    END LOOP;

    v_diff := v_actual_cash - v_expected_cash;
    IF v_diff <> 0 AND length(trim(COALESCE(p_note, ''))) = 0 THEN
        RAISE EXCEPTION 'Catatan alasan selisih wajib diisi jika kas aktual berbeda dari ekspektasi';
    END IF;

    INSERT INTO public.cash_closings (
        id, business_date, opening_cash, expected_cash, actual_cash, difference, note, closed_by
    ) VALUES (
        v_closing_id, p_business_date, v_opening_cash, v_expected_cash, v_actual_cash, v_diff, COALESCE(p_note, ''), p_user_id
    );

    FOR v_row IN
        SELECT
            ca.id,
            ca.opening_balance + COALESCE(SUM(CASE WHEN ct.transaction_date <= p_business_date THEN ct.amount ELSE 0 END), 0) AS day_expected
        FROM public.cash_accounts ca
        LEFT JOIN public.cash_transactions ct ON ct.cash_account_id = ca.id
        WHERE ca.is_active = TRUE
        GROUP BY ca.id, ca.opening_balance
    LOOP
        v_actual := COALESCE((p_actual_balances->>v_row.id::TEXT)::NUMERIC, v_row.day_expected);
        INSERT INTO public.closing_details (closing_id, cash_account_id, expected_balance, actual_balance, difference)
        VALUES (v_closing_id, v_row.id, v_row.day_expected, v_actual, v_actual - v_row.day_expected);
    END LOOP;

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (p_user_id, 'close_cash_day', 'cash_closings', v_closing_id, jsonb_build_object('business_date', p_business_date, 'difference', v_diff));

    RETURN jsonb_build_object('id', v_closing_id, 'expected_cash', v_expected_cash, 'actual_cash', v_actual_cash, 'difference', v_diff);
END;
$$;

-- 13. Authoritative Financial Reports RPC (Sales, COGS, Operating Expenses, Cash Flow)
CREATE OR REPLACE FUNCTION public.get_financial_reports(p_start_date DATE, p_end_date DATE)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_gross_sales NUMERIC(14,2) := 0;
    v_discounts NUMERIC(14,2) := 0;
    v_net_sales NUMERIC(14,2) := 0;
    v_tx_count INT := 0;
    v_void_count INT := 0;
    v_cogs_sales NUMERIC(14,2) := 0;
    v_cogs_usage NUMERIC(14,2) := 0;
    v_cogs_used NUMERIC(14,2) := 0;
    v_cogs_is_estimated BOOLEAN := TRUE;
    v_cogs_source_label TEXT := 'Estimasi HPP Menu';
    v_operating_expenses NUMERIC(14,2) := 0;
    v_cash_in NUMERIC(14,2) := 0;
    v_cash_out NUMERIC(14,2) := 0;
    v_owner_equity_in NUMERIC(14,2) := 0;
    v_owner_draw_out NUMERIC(14,2) := 0;
    v_top_menus JSONB := '[]'::JSONB;
BEGIN
    SELECT
        COALESCE(SUM(subtotal), 0),
        COALESCE(SUM(discount), 0),
        COALESCE(SUM(total), 0),
        COUNT(*),
        COALESCE(SUM(cogs_total), 0),
        BOOL_OR(cogs_source <> 'recipe')
    INTO v_gross_sales, v_discounts, v_net_sales, v_tx_count, v_cogs_sales, v_cogs_is_estimated
    FROM public.sales
    WHERE business_date BETWEEN p_start_date AND p_end_date AND status = 'completed';

    SELECT COUNT(*) INTO v_void_count
    FROM public.sales
    WHERE business_date BETWEEN p_start_date AND p_end_date AND status = 'voided';

    -- Prefer actual ingredient usage + waste cost if recorded, else menu/recipe COGS
    SELECT COALESCE(SUM(ABS(sm.quantity) * sm.unit_cost), 0) INTO v_cogs_usage
    FROM public.stock_movements sm
    WHERE (sm.created_at AT TIME ZONE 'Asia/Jakarta')::DATE BETWEEN p_start_date AND p_end_date
      AND sm.movement_type IN ('usage', 'waste');

    IF v_cogs_usage > 0 THEN
        v_cogs_used := v_cogs_usage;
        v_cogs_is_estimated := FALSE;
        v_cogs_source_label := 'Pemakaian & Waste Bahan Aktual';
    ELSIF v_cogs_sales > 0 AND NOT COALESCE(v_cogs_is_estimated, TRUE) THEN
        v_cogs_used := v_cogs_sales;
        v_cogs_source_label := 'Resep (BOM) Terukur';
    ELSE
        v_cogs_used := v_cogs_sales;
        v_cogs_is_estimated := TRUE;
        v_cogs_source_label := 'Estimasi HPP Menu (Perlu Pemakaian/Resep Lengkap)';
    END IF;

    SELECT COALESCE(SUM(e.amount), 0) INTO v_operating_expenses
    FROM public.expenses e
    JOIN public.expense_categories ec ON ec.id = e.expense_category_id
    WHERE e.expense_date BETWEEN p_start_date AND p_end_date
      AND ec.accounting_type = 'operating_expense';

    SELECT
        COALESCE(SUM(CASE WHEN amount > 0 AND transaction_type NOT IN ('transfer_in','qris_settlement_in') THEN amount ELSE 0 END), 0),
        COALESCE(SUM(CASE WHEN amount < 0 AND transaction_type NOT IN ('transfer_out','qris_settlement_out') THEN ABS(amount) ELSE 0 END), 0),
        COALESCE(SUM(CASE WHEN transaction_type = 'owner_equity_in' THEN amount ELSE 0 END), 0),
        COALESCE(SUM(CASE WHEN transaction_type = 'owner_draw_out' THEN ABS(amount) ELSE 0 END), 0)
    INTO v_cash_in, v_cash_out, v_owner_equity_in, v_owner_draw_out
    FROM public.cash_transactions
    WHERE transaction_date BETWEEN p_start_date AND p_end_date;

    SELECT COALESCE(jsonb_agg(t), '[]'::JSONB) INTO v_top_menus
    FROM (
        SELECT si.menu_name_snapshot AS name, SUM(si.qty) AS qty_sold, SUM(si.line_total) AS revenue
        FROM public.sale_items si
        JOIN public.sales s ON s.id = si.sale_id
        WHERE s.business_date BETWEEN p_start_date AND p_end_date AND s.status = 'completed'
        GROUP BY si.menu_name_snapshot
        ORDER BY qty_sold DESC
        LIMIT 5
    ) t;

    RETURN jsonb_build_object(
        'start_date', p_start_date,
        'end_date', p_end_date,
        'gross_sales', v_gross_sales,
        'discounts', v_discounts,
        'net_sales', v_net_sales,
        'tx_count', v_tx_count,
        'void_count', v_void_count,
        'cogs_total', v_cogs_used,
        'cogs_is_estimated', v_cogs_is_estimated,
        'cogs_source_label', v_cogs_source_label,
        'gross_profit', v_net_sales - v_cogs_used,
        'operating_expenses', v_operating_expenses,
        'operating_profit', (v_net_sales - v_cogs_used) - v_operating_expenses,
        'cash_in', v_cash_in,
        'cash_out', v_cash_out,
        'net_cash_flow', v_cash_in - v_cash_out,
        'owner_equity_in', v_owner_equity_in,
        'owner_draw_out', v_owner_draw_out,
        'top_menus', v_top_menus
    );
END;
$$;
