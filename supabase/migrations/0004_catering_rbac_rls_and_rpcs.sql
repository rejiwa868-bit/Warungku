-- WarungKu Catering Add-On Migration 0004: 6-Role RBAC, RLS Policies & Atomic RPCs
-- Roles: owner, cashier, catering_admin, kitchen, warehouse, delivery (plus legacy 'inventory')
-- Zero-trust RLS enforced on all Catering tables.

-- Helper: resolve current authenticated user role from public.users
CREATE OR REPLACE FUNCTION public.current_warung_role()
RETURNS TEXT
LANGUAGE SQL
STABLE
SECURITY DEFINER
AS $$
    SELECT u.role
    FROM public.users u
    WHERE u.auth_user_id = auth.uid()
      AND u.is_active = TRUE
    LIMIT 1;
$$;

-- Enable RLS on all new Catering tables
ALTER TABLE public.business_units ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.catering_packages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.catering_package_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recipes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.recipe_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.catering_orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.catering_order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.catering_quotations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.catering_quotation_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.catering_payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.production_batches ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.production_materials ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.deliveries ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.delivery_items ENABLE ROW LEVEL SECURITY;

-- Business Units: readable by any active staff, managed by owner
CREATE POLICY bu_select ON public.business_units FOR SELECT
    USING (public.current_warung_role() IS NOT NULL);
CREATE POLICY bu_manage ON public.business_units FOR ALL
    USING (public.current_warung_role() = 'owner');

-- Customers: owner & catering_admin full access; cashier/delivery read
CREATE POLICY customers_select ON public.customers FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'cashier', 'delivery'));
CREATE POLICY customers_write ON public.customers FOR INSERT
    WITH CHECK (public.current_warung_role() IN ('owner', 'catering_admin'));
CREATE POLICY customers_update ON public.customers FOR UPDATE
    USING (public.current_warung_role() IN ('owner', 'catering_admin'));

-- Catering Packages & Items: readable by active staff, managed by owner & catering_admin
CREATE POLICY pkg_select ON public.catering_packages FOR SELECT
    USING (public.current_warung_role() IS NOT NULL);
CREATE POLICY pkg_write ON public.catering_packages FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin'));
CREATE POLICY pkg_items_select ON public.catering_package_items FOR SELECT
    USING (public.current_warung_role() IS NOT NULL);
CREATE POLICY pkg_items_write ON public.catering_package_items FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin'));

-- Recipes & Recipe Items: readable by owner/catering_admin/kitchen/warehouse/inventory; managed by owner/catering_admin/kitchen
CREATE POLICY recipes_select ON public.recipes FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen', 'warehouse', 'inventory'));
CREATE POLICY recipes_write ON public.recipes FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen'));
CREATE POLICY recipe_items_select ON public.recipe_items FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen', 'warehouse', 'inventory'));
CREATE POLICY recipe_items_write ON public.recipe_items FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen'));

-- Catering Orders & Items: owner/catering_admin write; kitchen/warehouse/delivery/cashier read operational info
CREATE POLICY orders_select ON public.catering_orders FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen', 'warehouse', 'inventory', 'delivery', 'cashier'));
CREATE POLICY orders_write ON public.catering_orders FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin'));
CREATE POLICY order_items_select ON public.catering_order_items FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen', 'warehouse', 'inventory', 'delivery', 'cashier'));
CREATE POLICY order_items_write ON public.catering_order_items FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin'));

-- Quotations: owner & catering_admin only
CREATE POLICY quotations_all ON public.catering_quotations FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin'));
CREATE POLICY quotation_items_all ON public.catering_quotation_items FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin'));

-- Payments: owner full, catering_admin select/insert (reversal strictly owner via RPC)
CREATE POLICY cpay_select ON public.catering_payments FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'cashier'));
CREATE POLICY cpay_insert ON public.catering_payments FOR INSERT
    WITH CHECK (public.current_warung_role() IN ('owner', 'catering_admin'));
CREATE POLICY cpay_update_owner ON public.catering_payments FOR UPDATE
    USING (public.current_warung_role() = 'owner');

-- Production Batches & Materials: owner/catering_admin/kitchen/warehouse
CREATE POLICY prod_select ON public.production_batches FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen', 'warehouse', 'inventory'));
CREATE POLICY prod_write ON public.production_batches FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen'));
CREATE POLICY prod_mat_select ON public.production_materials FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'kitchen', 'warehouse', 'inventory'));
CREATE POLICY prod_mat_write ON public.production_materials FOR ALL
    USING (public.current_warung_role() IN ('owner', 'kitchen', 'warehouse', 'inventory'));

-- Deliveries & Items: owner/catering_admin/delivery
CREATE POLICY del_select ON public.deliveries FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'delivery', 'kitchen'));
CREATE POLICY del_write ON public.deliveries FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'delivery'));
CREATE POLICY del_items_select ON public.delivery_items FOR SELECT
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'delivery', 'kitchen'));
CREATE POLICY del_items_write ON public.delivery_items FOR ALL
    USING (public.current_warung_role() IN ('owner', 'catering_admin', 'delivery'));

-- =============================================================================
-- Atomic RPC 1: record_catering_payment (idempotent, anti-overpay, cash ledger)
-- =============================================================================
CREATE OR REPLACE FUNCTION public.record_catering_payment(
    p_order_id UUID,
    p_idempotency_key UUID,
    p_amount NUMERIC,
    p_payment_method TEXT,
    p_cash_account_id UUID,
    p_payment_date DATE,
    p_reference_number TEXT DEFAULT '',
    p_notes TEXT DEFAULT ''
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_role TEXT := public.current_warung_role();
    v_existing_id UUID;
    v_order RECORD;
    v_paid NUMERIC(14,2);
    v_refunded NUMERIC(14,2);
    v_remaining NUMERIC(14,2);
    v_pay_id UUID;
    v_pay_number TEXT;
    v_actor_id UUID;
BEGIN
    IF v_role NOT IN ('owner', 'catering_admin') THEN
        RAISE EXCEPTION 'Forbidden: role % cannot record catering payments', v_role;
    END IF;
    IF p_amount IS NULL OR p_amount <= 0 THEN
        RAISE EXCEPTION 'Payment amount must be greater than zero';
    END IF;

    IF p_idempotency_key IS NOT NULL THEN
        SELECT id INTO v_existing_id FROM public.catering_payments WHERE idempotency_key = p_idempotency_key;
        IF v_existing_id IS NOT NULL THEN
            RETURN v_existing_id;
        END IF;
    END IF;

    SELECT id INTO v_actor_id FROM public.users WHERE auth_user_id = auth.uid() LIMIT 1;
    SELECT * INTO v_order FROM public.catering_orders WHERE id = p_order_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Catering order not found';
    END IF;
    IF v_order.order_status = 'cancelled' THEN
        RAISE EXCEPTION 'Cannot record payment on cancelled order';
    END IF;

    SELECT
        COALESCE(SUM(CASE WHEN payment_status = 'paid' THEN amount ELSE 0 END), 0),
        COALESCE(SUM(CASE WHEN payment_status = 'refunded' THEN amount ELSE 0 END), 0)
    INTO v_paid, v_refunded
    FROM public.catering_payments
    WHERE catering_order_id = p_order_id;

    v_remaining := GREATEST(v_order.grand_total - GREATEST(v_paid - v_refunded, 0), 0);
    IF p_amount > v_remaining THEN
        RAISE EXCEPTION 'Payment (%) exceeds remaining balance (%)', p_amount, v_remaining;
    END IF;

    v_pay_number := 'PAY-' || to_char(p_payment_date, 'YYYYMMDD') || '-' || lpad((floor(random() * 9000) + 1000)::TEXT, 4, '0');

    INSERT INTO public.catering_payments (
        catering_order_id, payment_number, idempotency_key, payment_date,
        amount, payment_method, cash_account_id, reference_number,
        payment_status, notes, created_by
    ) VALUES (
        p_order_id, v_pay_number, p_idempotency_key, p_payment_date,
        p_amount, p_payment_method, p_cash_account_id, COALESCE(p_reference_number, ''),
        'paid', COALESCE(p_notes, ''), v_actor_id
    ) RETURNING id INTO v_pay_id;

    INSERT INTO public.cash_transactions (
        cash_account_id, transaction_type, amount, reference_type, reference_id,
        transaction_date, note, created_by
    ) VALUES (
        p_cash_account_id, 'catering_payment', p_amount, 'catering_payment', v_pay_id,
        p_payment_date, 'Pembayaran catering ' || v_order.order_number || ' (' || v_pay_number || ')', v_actor_id
    );

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (
        v_actor_id, 'RECORD_CATERING_PAYMENT', 'catering_payments', v_pay_id,
        jsonb_build_object('order_number', v_order.order_number, 'amount', p_amount, 'method', p_payment_method)
    );

    RETURN v_pay_id;
END;
$$;

-- =============================================================================
-- Atomic RPC 2: reverse_catering_payment (owner only, preserves ledger history)
-- =============================================================================
CREATE OR REPLACE FUNCTION public.reverse_catering_payment(
    p_payment_id UUID,
    p_as_refund BOOLEAN,
    p_reason TEXT
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_role TEXT := public.current_warung_role();
    v_pay RECORD;
    v_actor_id UUID;
    v_new_status TEXT := CASE WHEN p_as_refund THEN 'refunded' ELSE 'reversed' END;
BEGIN
    IF v_role <> 'owner' THEN
        RAISE EXCEPTION 'Forbidden: only owner can reverse or refund catering payments';
    END IF;
    IF length(trim(COALESCE(p_reason, ''))) < 3 THEN
        RAISE EXCEPTION 'Reversal/refund reason is required';
    END IF;

    SELECT id INTO v_actor_id FROM public.users WHERE auth_user_id = auth.uid() LIMIT 1;
    SELECT * INTO v_pay FROM public.catering_payments WHERE id = p_payment_id FOR UPDATE;
    IF NOT FOUND OR v_pay.payment_status <> 'paid' THEN
        RAISE EXCEPTION 'Only paid payments can be reversed or refunded';
    END IF;

    UPDATE public.catering_payments
    SET payment_status = v_new_status, reversal_reason = trim(p_reason)
    WHERE id = p_payment_id;

    INSERT INTO public.cash_transactions (
        cash_account_id, transaction_type, amount, reference_type, reference_id,
        transaction_date, note, created_by
    ) VALUES (
        v_pay.cash_account_id,
        CASE WHEN p_as_refund THEN 'catering_refund' ELSE 'catering_payment_reversal' END,
        -v_pay.amount, 'catering_payment_reversal', p_payment_id,
        CURRENT_DATE, initcap(v_new_status) || ' ' || v_pay.payment_number || ': ' || trim(p_reason), v_actor_id
    );

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (
        v_actor_id, upper(v_new_status) || '_CATERING_PAYMENT', 'catering_payments', p_payment_id,
        jsonb_build_object('amount', v_pay.amount, 'reason', trim(p_reason))
    );
END;
$$;

-- =============================================================================
-- Atomic RPC 3: issue_production_materials (physical stock out + cost snapshot)
-- =============================================================================
CREATE OR REPLACE FUNCTION public.issue_production_materials(
    p_batch_id UUID,
    p_ingredient_id UUID,
    p_quantity NUMERIC,
    p_note TEXT DEFAULT ''
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_role TEXT := public.current_warung_role();
    v_batch RECORD;
    v_ing RECORD;
    v_actor_id UUID;
BEGIN
    IF v_role NOT IN ('owner', 'warehouse', 'inventory', 'kitchen') THEN
        RAISE EXCEPTION 'Forbidden: role % cannot issue production materials', v_role;
    END IF;
    IF p_quantity IS NULL OR p_quantity <= 0 THEN
        RAISE EXCEPTION 'Issue quantity must be greater than zero';
    END IF;

    SELECT id INTO v_actor_id FROM public.users WHERE auth_user_id = auth.uid() LIMIT 1;
    SELECT * INTO v_batch FROM public.production_batches WHERE id = p_batch_id FOR UPDATE;
    IF NOT FOUND OR v_batch.production_status = 'cancelled' THEN
        RAISE EXCEPTION 'Active production batch not found';
    END IF;

    SELECT * INTO v_ing FROM public.ingredients WHERE id = p_ingredient_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Ingredient not found';
    END IF;
    IF v_ing.current_stock < p_quantity THEN
        RAISE EXCEPTION 'Insufficient stock for % (available %, requested %)', v_ing.name, v_ing.current_stock, p_quantity;
    END IF;

    UPDATE public.ingredients
    SET current_stock = current_stock - p_quantity, updated_at = now()
    WHERE id = p_ingredient_id;

    INSERT INTO public.stock_movements (
        ingredient_id, user_id, movement_type, quantity, unit_cost,
        reference_type, reference_id, note
    ) VALUES (
        p_ingredient_id, v_actor_id, 'production_issue', -p_quantity, v_ing.average_cost,
        'production_batch', p_batch_id, COALESCE(NULLIF(trim(p_note), ''), 'Keluar produksi ' || v_batch.batch_number)
    );

    UPDATE public.production_materials
    SET
        allocated_quantity = GREATEST(allocated_quantity, issued_quantity + p_quantity),
        issued_quantity = issued_quantity + p_quantity,
        actual_quantity = GREATEST((issued_quantity + p_quantity) - returned_quantity, 0),
        unit_cost_snapshot = v_ing.average_cost,
        total_cost = (GREATEST((issued_quantity + p_quantity) - returned_quantity, 0) + waste_quantity) * v_ing.average_cost
    WHERE production_batch_id = p_batch_id AND ingredient_id = p_ingredient_id;

    UPDATE public.production_batches
    SET
        production_status = CASE WHEN production_status IN ('planned', 'preparing') THEN 'in_progress' ELSE production_status END,
        started_at = COALESCE(started_at, now())
    WHERE id = p_batch_id;
END;
$$;

-- =============================================================================
-- Atomic RPC 4: return_production_materials (restores unused stock)
-- =============================================================================
CREATE OR REPLACE FUNCTION public.return_production_materials(
    p_batch_id UUID,
    p_ingredient_id UUID,
    p_quantity NUMERIC,
    p_note TEXT DEFAULT ''
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_role TEXT := public.current_warung_role();
    v_mat RECORD;
    v_batch RECORD;
    v_actor_id UUID;
BEGIN
    IF v_role NOT IN ('owner', 'warehouse', 'inventory', 'kitchen') THEN
        RAISE EXCEPTION 'Forbidden: role % cannot return production materials', v_role;
    END IF;
    IF p_quantity IS NULL OR p_quantity <= 0 THEN
        RAISE EXCEPTION 'Return quantity must be greater than zero';
    END IF;

    SELECT id INTO v_actor_id FROM public.users WHERE auth_user_id = auth.uid() LIMIT 1;
    SELECT * INTO v_batch FROM public.production_batches WHERE id = p_batch_id FOR UPDATE;
    SELECT * INTO v_mat FROM public.production_materials
    WHERE production_batch_id = p_batch_id AND ingredient_id = p_ingredient_id FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Production material record not found';
    END IF;
    IF p_quantity > GREATEST(v_mat.issued_quantity - v_mat.returned_quantity, 0) THEN
        RAISE EXCEPTION 'Return quantity exceeds net issued quantity';
    END IF;

    UPDATE public.ingredients
    SET current_stock = current_stock + p_quantity, updated_at = now()
    WHERE id = p_ingredient_id;

    INSERT INTO public.stock_movements (
        ingredient_id, user_id, movement_type, quantity, unit_cost,
        reference_type, reference_id, note
    ) VALUES (
        p_ingredient_id, v_actor_id, 'production_return', p_quantity, v_mat.unit_cost_snapshot,
        'production_batch', p_batch_id, COALESCE(NULLIF(trim(p_note), ''), 'Sisa produksi kembali ' || v_batch.batch_number)
    );

    UPDATE public.production_materials
    SET
        returned_quantity = returned_quantity + p_quantity,
        actual_quantity = GREATEST(issued_quantity - (returned_quantity + p_quantity), 0),
        total_cost = (GREATEST(issued_quantity - (returned_quantity + p_quantity), 0) + waste_quantity) * unit_cost_snapshot
    WHERE id = v_mat.id;
END;
$$;

-- =============================================================================
-- Atomic RPC 5: cancel_catering_order (releases un-issued allocations only)
-- =============================================================================
CREATE OR REPLACE FUNCTION public.cancel_catering_order(
    p_order_id UUID,
    p_reason TEXT
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_role TEXT := public.current_warung_role();
    v_order RECORD;
    v_actor_id UUID;
BEGIN
    IF v_role NOT IN ('owner', 'catering_admin') THEN
        RAISE EXCEPTION 'Forbidden: role % cannot cancel catering orders', v_role;
    END IF;
    IF length(trim(COALESCE(p_reason, ''))) < 3 THEN
        RAISE EXCEPTION 'Cancellation reason is required';
    END IF;

    SELECT id INTO v_actor_id FROM public.users WHERE auth_user_id = auth.uid() LIMIT 1;
    SELECT * INTO v_order FROM public.catering_orders WHERE id = p_order_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Catering order not found';
    END IF;
    IF v_order.order_status IN ('completed', 'cancelled') THEN
        RAISE EXCEPTION 'Order cannot be cancelled from status %', v_order.order_status;
    END IF;

    UPDATE public.catering_orders
    SET order_status = 'cancelled', cancel_reason = trim(p_reason), updated_at = now()
    WHERE id = p_order_id;

    -- Release un-issued allocations only; issued materials remain on production record for audit
    UPDATE public.production_materials pm
    SET allocated_quantity = LEAST(pm.allocated_quantity, pm.issued_quantity)
    FROM public.production_batches pb
    WHERE pm.production_batch_id = pb.id AND pb.catering_order_id = p_order_id;

    UPDATE public.production_batches
    SET production_status = 'cancelled', notes = concat_ws(' | ', NULLIF(notes, ''), 'Dibatalkan: ' || trim(p_reason))
    WHERE catering_order_id = p_order_id AND production_status <> 'cancelled';

    INSERT INTO public.audit_logs (user_id, action, entity_type, entity_id, new_value)
    VALUES (
        v_actor_id, 'CANCEL_CATERING_ORDER', 'catering_orders', p_order_id,
        jsonb_build_object('order_number', v_order.order_number, 'previous_status', v_order.order_status, 'reason', trim(p_reason))
    );
END;
$$;
