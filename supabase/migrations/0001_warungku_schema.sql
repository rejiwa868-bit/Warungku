-- WarungKu Migration 0001: Core Relational Schema, Constraints & Indexes
-- Currency: IDR (NUMERIC(14,2)), Timezone: Asia/Jakarta

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Business Settings
CREATE TABLE IF NOT EXISTS public.business_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_name TEXT NOT NULL,
    business_address TEXT NOT NULL DEFAULT '',
    timezone TEXT NOT NULL DEFAULT 'Asia/Jakarta',
    currency TEXT NOT NULL DEFAULT 'IDR',
    business_date_cutoff TIME NOT NULL DEFAULT '00:00:00',
    auto_deduct_recipe_stock BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. Users (Staff & Owner profiles; authentication handled by Supabase Auth + bcrypt staff PIN)
CREATE TABLE IF NOT EXISTS public.users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    auth_user_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    name TEXT NOT NULL,
    email TEXT UNIQUE NOT NULL,
    phone TEXT NOT NULL DEFAULT '',
    role TEXT NOT NULL CHECK (role IN ('owner', 'cashier', 'inventory')),
    pin_hash TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 3. Cash Accounts
CREATE TABLE IF NOT EXISTS public.cash_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    account_type TEXT NOT NULL CHECK (account_type IN ('cash', 'bank', 'qris_clearing')),
    opening_balance NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (opening_balance >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. Menu Categories & Menus
CREATE TABLE IF NOT EXISTS public.menu_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    sort_order INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.menus (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id UUID NOT NULL REFERENCES public.menu_categories(id),
    name TEXT NOT NULL,
    price NUMERIC(14,2) NOT NULL CHECK (price >= 0),
    cost_estimate NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (cost_estimate >= 0),
    image_url TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 5. Ingredient Categories & Ingredients
CREATE TABLE IF NOT EXISTS public.ingredient_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.ingredients (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id UUID NOT NULL REFERENCES public.ingredient_categories(id),
    name TEXT NOT NULL UNIQUE,
    base_unit TEXT NOT NULL,
    current_stock NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (current_stock >= 0),
    minimum_stock NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (minimum_stock >= 0),
    average_cost NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (average_cost >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 6. Menu Recipes (BOM / HPP)
CREATE TABLE IF NOT EXISTS public.menu_recipes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    menu_id UUID NOT NULL REFERENCES public.menus(id) ON DELETE CASCADE,
    ingredient_id UUID NOT NULL REFERENCES public.ingredients(id),
    qty_required NUMERIC(14,4) NOT NULL CHECK (qty_required > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (menu_id, ingredient_id)
);

-- 7. Sales, Sale Items & Payments
CREATE TABLE IF NOT EXISTS public.sales (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_number TEXT NOT NULL UNIQUE,
    idempotency_key UUID NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES public.users(id),
    business_date DATE NOT NULL,
    subtotal NUMERIC(14,2) NOT NULL CHECK (subtotal >= 0),
    discount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (discount >= 0),
    total NUMERIC(14,2) NOT NULL CHECK (total >= 0),
    cogs_total NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (cogs_total >= 0),
    cogs_source TEXT NOT NULL DEFAULT 'estimate' CHECK (cogs_source IN ('recipe', 'estimate', 'none')),
    status TEXT NOT NULL CHECK (status IN ('pending', 'completed', 'voided')),
    note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    voided_at TIMESTAMPTZ,
    void_reason TEXT,
    voided_by UUID REFERENCES public.users(id)
);

CREATE TABLE IF NOT EXISTS public.sale_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_id UUID NOT NULL REFERENCES public.sales(id),
    menu_id UUID NOT NULL REFERENCES public.menus(id),
    menu_name_snapshot TEXT NOT NULL,
    qty INT NOT NULL CHECK (qty > 0),
    price_snapshot NUMERIC(14,2) NOT NULL CHECK (price_snapshot >= 0),
    discount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (discount >= 0),
    cost_snapshot NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (cost_snapshot >= 0),
    line_total NUMERIC(14,2) NOT NULL CHECK (line_total >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_id UUID NOT NULL REFERENCES public.sales(id),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('cash', 'qris', 'transfer')),
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    status TEXT NOT NULL CHECK (status IN ('paid', 'reversed')),
    reference_number TEXT NOT NULL DEFAULT '',
    paid_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 8. Stock Movements & Purchases
CREATE TABLE IF NOT EXISTS public.stock_movements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ingredient_id UUID NOT NULL REFERENCES public.ingredients(id),
    user_id UUID NOT NULL REFERENCES public.users(id),
    movement_type TEXT NOT NULL CHECK (
        movement_type IN ('opening', 'purchase', 'usage', 'waste', 'adjustment_in', 'adjustment_out', 'sale_deduction', 'sale_reversal')
    ),
    quantity NUMERIC(14,4) NOT NULL CHECK (quantity <> 0),
    unit_cost NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (unit_cost >= 0),
    reference_type TEXT NOT NULL,
    reference_id UUID,
    note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_stock_movement_ref_or_note CHECK (reference_id IS NOT NULL OR length(trim(note)) > 0)
);

CREATE TABLE IF NOT EXISTS public.purchases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_number TEXT NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES public.users(id),
    purchase_date DATE NOT NULL,
    supplier_name TEXT NOT NULL DEFAULT '',
    total_amount NUMERIC(14,2) NOT NULL CHECK (total_amount >= 0),
    payment_status TEXT NOT NULL CHECK (payment_status IN ('paid', 'unpaid')),
    cash_account_id UUID REFERENCES public.cash_accounts(id),
    paid_at TIMESTAMPTZ,
    note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.purchase_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    purchase_id UUID NOT NULL REFERENCES public.purchases(id),
    ingredient_id UUID NOT NULL REFERENCES public.ingredients(id),
    qty NUMERIC(14,4) NOT NULL CHECK (qty > 0),
    unit TEXT NOT NULL,
    conversion_factor NUMERIC(14,4) NOT NULL DEFAULT 1 CHECK (conversion_factor > 0),
    base_qty NUMERIC(14,4) NOT NULL CHECK (base_qty > 0),
    unit_price NUMERIC(14,2) NOT NULL CHECK (unit_price >= 0),
    subtotal NUMERIC(14,2) NOT NULL CHECK (subtotal >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 9. Expense Categories, Expenses & Cash Ledger
CREATE TABLE IF NOT EXISTS public.expense_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    accounting_type TEXT NOT NULL CHECK (
        accounting_type IN ('operating_expense', 'owner_equity', 'owner_draw', 'inventory_purchase', 'payable_settlement', 'other')
    ),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.expenses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id),
    expense_category_id UUID NOT NULL REFERENCES public.expense_categories(id),
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('cash', 'qris', 'transfer', 'payable')),
    payment_status TEXT NOT NULL DEFAULT 'paid' CHECK (payment_status IN ('paid', 'unpaid')),
    cash_account_id UUID REFERENCES public.cash_accounts(id),
    expense_date DATE NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    receipt_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.cash_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cash_account_id UUID NOT NULL REFERENCES public.cash_accounts(id),
    transaction_type TEXT NOT NULL CHECK (
        transaction_type IN (
            'sale_in', 'sale_reversal', 'expense_out', 'purchase_out',
            'payable_settlement', 'owner_equity_in', 'owner_draw_out',
            'transfer_in', 'transfer_out', 'qris_settlement_out', 'qris_settlement_in'
        )
    ),
    amount NUMERIC(14,2) NOT NULL CHECK (amount <> 0),
    reference_type TEXT NOT NULL,
    reference_id UUID,
    transaction_date DATE NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Prevent duplicate ledger posting for the same reference + account + transaction type
CREATE UNIQUE INDEX IF NOT EXISTS uq_cash_tx_ref
    ON public.cash_transactions (cash_account_id, transaction_type, reference_type, reference_id)
    WHERE reference_id IS NOT NULL;

-- 10. QRIS Settlements
CREATE TABLE IF NOT EXISTS public.qris_settlements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.users(id),
    source_account_id UUID NOT NULL REFERENCES public.cash_accounts(id),
    destination_account_id UUID NOT NULL REFERENCES public.cash_accounts(id),
    gross_amount NUMERIC(14,2) NOT NULL CHECK (gross_amount > 0),
    fee_amount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (fee_amount >= 0),
    net_amount NUMERIC(14,2) NOT NULL CHECK (net_amount > 0),
    settlement_date DATE NOT NULL,
    reference_number TEXT NOT NULL DEFAULT '',
    note TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 11. Cash Closings & Details
CREATE TABLE IF NOT EXISTS public.cash_closings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_date DATE NOT NULL UNIQUE,
    opening_cash NUMERIC(14,2) NOT NULL,
    expected_cash NUMERIC(14,2) NOT NULL,
    actual_cash NUMERIC(14,2) NOT NULL CHECK (actual_cash >= 0),
    difference NUMERIC(14,2) NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    closed_by UUID NOT NULL REFERENCES public.users(id),
    closed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.closing_details (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    closing_id UUID NOT NULL REFERENCES public.cash_closings(id) ON DELETE CASCADE,
    cash_account_id UUID NOT NULL REFERENCES public.cash_accounts(id),
    expected_balance NUMERIC(14,2) NOT NULL,
    actual_balance NUMERIC(14,2) NOT NULL,
    difference NUMERIC(14,2) NOT NULL,
    UNIQUE (closing_id, cash_account_id)
);

-- 12. Audit Logs
CREATE TABLE IF NOT EXISTS public.audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES public.users(id),
    action TEXT NOT NULL,
    entity_type TEXT NOT NULL,
    entity_id UUID,
    old_value JSONB,
    new_value JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Performance Indexes
CREATE INDEX IF NOT EXISTS idx_sales_business_date ON public.sales (business_date, status);
CREATE INDEX IF NOT EXISTS idx_sales_user_id ON public.sales (user_id);
CREATE INDEX IF NOT EXISTS idx_sale_items_sale_id ON public.sale_items (sale_id);
CREATE INDEX IF NOT EXISTS idx_payments_sale_id ON public.payments (sale_id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_ingredient ON public.stock_movements (ingredient_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_purchases_date ON public.purchases (purchase_date DESC);
CREATE INDEX IF NOT EXISTS idx_expenses_date ON public.expenses (expense_date DESC);
CREATE INDEX IF NOT EXISTS idx_cash_tx_account_date ON public.cash_transactions (cash_account_id, transaction_date);
CREATE INDEX IF NOT EXISTS idx_audit_logs_created ON public.audit_logs (created_at DESC);
