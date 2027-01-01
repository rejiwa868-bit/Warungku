-- WarungKu Catering Add-On Migration 0003: Complete Relational Schema, Constraints & Indexes
-- Preserves all existing Warung Makan tables (0001/0002). Safe additive columns with defaults.
-- Currency: IDR NUMERIC(14,2), Stock qty: NUMERIC(14,4), Timezone: Asia/Jakarta

-- 1. Extend existing users.role constraint to support Catering RBAC roles
ALTER TABLE public.users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE public.users
    ADD CONSTRAINT users_role_check CHECK (
        role IN ('owner', 'cashier', 'inventory', 'catering_admin', 'kitchen', 'warehouse', 'delivery')
    );

-- 2. Business Units Master
CREATE TABLE IF NOT EXISTS public.business_units (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT NOT NULL UNIQUE CHECK (code IN ('warung', 'catering', 'shared')),
    name TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO public.business_units (code, name) VALUES
    ('warung', 'Warung Makan'),
    ('catering', 'Catering'),
    ('shared', 'Bersama')
ON CONFLICT (code) DO NOTHING;

-- 3. Customers Master (soft delete via is_active)
CREATE TABLE IF NOT EXISTS public.customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    phone TEXT NOT NULL,
    email TEXT NOT NULL DEFAULT '',
    address TEXT NOT NULL DEFAULT '',
    customer_type TEXT NOT NULL DEFAULT 'personal' CHECK (customer_type IN ('personal', 'company')),
    notes TEXT NOT NULL DEFAULT '',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. Catering Packages & Items
CREATE TABLE IF NOT EXISTS public.catering_packages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    package_code TEXT NOT NULL UNIQUE,
    package_name TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    package_type TEXT NOT NULL CHECK (
        package_type IN (
            'nasi_box_hemat', 'nasi_box_reguler', 'nasi_box_premium',
            'snack_box', 'prasmanan', 'rapat', 'acara_keluarga', 'custom'
        )
    ),
    selling_price_per_portion NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (selling_price_per_portion >= 0),
    minimum_order INT NOT NULL DEFAULT 10 CHECK (minimum_order >= 1),
    image_url TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.catering_package_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    package_id UUID NOT NULL REFERENCES public.catering_packages(id) ON DELETE CASCADE,
    menu_id UUID NOT NULL REFERENCES public.menus(id),
    quantity_per_portion NUMERIC(14,4) NOT NULL DEFAULT 1 CHECK (quantity_per_portion > 0),
    notes TEXT NOT NULL DEFAULT '',
    UNIQUE (package_id, menu_id)
);

-- 5. Versioned Recipes (BOM) & Recipe Items
CREATE TABLE IF NOT EXISTS public.recipes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    menu_id UUID NOT NULL REFERENCES public.menus(id),
    recipe_name TEXT NOT NULL,
    output_quantity NUMERIC(14,4) NOT NULL DEFAULT 1 CHECK (output_quantity > 0),
    output_unit TEXT NOT NULL DEFAULT 'porsi',
    version INT NOT NULL DEFAULT 1 CHECK (version >= 1),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (menu_id, version)
);

CREATE TABLE IF NOT EXISTS public.recipe_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipe_id UUID NOT NULL REFERENCES public.recipes(id) ON DELETE CASCADE,
    ingredient_id UUID NOT NULL REFERENCES public.ingredients(id),
    quantity_required NUMERIC(14,4) NOT NULL CHECK (quantity_required > 0),
    waste_tolerance_percent NUMERIC(6,2) NOT NULL DEFAULT 0 CHECK (waste_tolerance_percent >= 0),
    notes TEXT NOT NULL DEFAULT '',
    UNIQUE (recipe_id, ingredient_id)
);

-- 6. Catering Orders & Order Items
CREATE TABLE IF NOT EXISTS public.catering_orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number TEXT NOT NULL UNIQUE,
    customer_id UUID NOT NULL REFERENCES public.customers(id),
    order_date DATE NOT NULL DEFAULT CURRENT_DATE,
    event_date DATE NOT NULL,
    event_time TIME NOT NULL DEFAULT '11:00:00',
    event_name TEXT NOT NULL,
    event_address TEXT NOT NULL DEFAULT '',
    contact_person TEXT NOT NULL DEFAULT '',
    contact_phone TEXT NOT NULL DEFAULT '',
    total_portions INT NOT NULL DEFAULT 0 CHECK (total_portions >= 0),
    subtotal NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
    discount_amount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
    delivery_fee NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (delivery_fee >= 0),
    additional_fee NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (additional_fee >= 0),
    grand_total NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (grand_total >= 0),
    down_payment_required NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (down_payment_required >= 0),
    notes TEXT NOT NULL DEFAULT '',
    order_status TEXT NOT NULL DEFAULT 'draft' CHECK (
        order_status IN (
            'draft', 'quotation', 'waiting_confirmation', 'confirmed',
            'scheduled', 'in_production', 'ready', 'delivering',
            'completed', 'cancelled'
        )
    ),
    cancel_reason TEXT,
    created_by UUID REFERENCES public.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.catering_order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    catering_order_id UUID NOT NULL REFERENCES public.catering_orders(id) ON DELETE CASCADE,
    package_id UUID REFERENCES public.catering_packages(id),
    menu_id UUID REFERENCES public.menus(id),
    item_name_snapshot TEXT NOT NULL,
    quantity_portions INT NOT NULL CHECK (quantity_portions > 0),
    unit_price NUMERIC(14,2) NOT NULL CHECK (unit_price >= 0),
    subtotal NUMERIC(14,2) NOT NULL CHECK (subtotal >= 0),
    notes TEXT NOT NULL DEFAULT ''
);

-- 7. Catering Quotations & Items (Revision History)
CREATE TABLE IF NOT EXISTS public.catering_quotations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_number TEXT NOT NULL UNIQUE,
    catering_order_id UUID NOT NULL REFERENCES public.catering_orders(id) ON DELETE CASCADE,
    revision_number INT NOT NULL DEFAULT 1 CHECK (revision_number >= 1),
    quotation_date DATE NOT NULL DEFAULT CURRENT_DATE,
    valid_until DATE NOT NULL,
    subtotal NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (subtotal >= 0),
    discount NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (discount >= 0),
    delivery_fee NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (delivery_fee >= 0),
    additional_fee NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (additional_fee >= 0),
    total NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total >= 0),
    quotation_status TEXT NOT NULL DEFAULT 'sent' CHECK (
        quotation_status IN ('draft', 'sent', 'revised', 'accepted', 'rejected', 'expired')
    ),
    terms_conditions TEXT NOT NULL DEFAULT '',
    created_by UUID REFERENCES public.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (catering_order_id, revision_number)
);

CREATE TABLE IF NOT EXISTS public.catering_quotation_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quotation_id UUID NOT NULL REFERENCES public.catering_quotations(id) ON DELETE CASCADE,
    item_name_snapshot TEXT NOT NULL,
    quantity_portions INT NOT NULL CHECK (quantity_portions > 0),
    unit_price NUMERIC(14,2) NOT NULL CHECK (unit_price >= 0),
    subtotal NUMERIC(14,2) NOT NULL CHECK (subtotal >= 0),
    notes TEXT NOT NULL DEFAULT ''
);

-- 8. Catering Payments (DP, Installments, Final, Refunds & Reversals)
CREATE TABLE IF NOT EXISTS public.catering_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    catering_order_id UUID NOT NULL REFERENCES public.catering_orders(id),
    payment_number TEXT NOT NULL UNIQUE,
    idempotency_key UUID UNIQUE,
    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
    amount NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('cash', 'qris', 'transfer')),
    cash_account_id UUID REFERENCES public.cash_accounts(id),
    reference_number TEXT NOT NULL DEFAULT '',
    payment_status TEXT NOT NULL DEFAULT 'paid' CHECK (
        payment_status IN ('pending', 'paid', 'failed', 'refunded', 'reversed')
    ),
    reversal_reason TEXT,
    notes TEXT NOT NULL DEFAULT '',
    created_by UUID REFERENCES public.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 9. Production Batches & Materials (3-layer stock: physical, allocated, issued/actual/returned/waste)
CREATE TABLE IF NOT EXISTS public.production_batches (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    batch_number TEXT NOT NULL UNIQUE,
    catering_order_id UUID NOT NULL REFERENCES public.catering_orders(id),
    production_date DATE NOT NULL,
    planned_portions INT NOT NULL CHECK (planned_portions >= 0),
    actual_portions INT NOT NULL DEFAULT 0 CHECK (actual_portions >= 0),
    production_status TEXT NOT NULL DEFAULT 'planned' CHECK (
        production_status IN ('planned', 'preparing', 'in_progress', 'quality_check', 'completed', 'cancelled')
    ),
    supervisor_id UUID REFERENCES public.users(id),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    notes TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.production_materials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    production_batch_id UUID NOT NULL REFERENCES public.production_batches(id) ON DELETE CASCADE,
    ingredient_id UUID NOT NULL REFERENCES public.ingredients(id),
    planned_quantity NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (planned_quantity >= 0),
    allocated_quantity NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (allocated_quantity >= 0),
    issued_quantity NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (issued_quantity >= 0),
    actual_quantity NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (actual_quantity >= 0),
    returned_quantity NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (returned_quantity >= 0),
    waste_quantity NUMERIC(14,4) NOT NULL DEFAULT 0 CHECK (waste_quantity >= 0),
    unit_cost_snapshot NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (unit_cost_snapshot >= 0),
    total_cost NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (total_cost >= 0),
    UNIQUE (production_batch_id, ingredient_id)
);

-- 10. Deliveries & Delivery Items
CREATE TABLE IF NOT EXISTS public.deliveries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    catering_order_id UUID NOT NULL REFERENCES public.catering_orders(id),
    delivery_number TEXT NOT NULL UNIQUE,
    delivery_date DATE NOT NULL,
    delivery_time TIME NOT NULL DEFAULT '10:00:00',
    recipient_name TEXT NOT NULL,
    recipient_phone TEXT NOT NULL DEFAULT '',
    delivery_address TEXT NOT NULL,
    driver_name TEXT NOT NULL DEFAULT '',
    vehicle_description TEXT NOT NULL DEFAULT '',
    delivery_status TEXT NOT NULL DEFAULT 'scheduled' CHECK (
        delivery_status IN ('scheduled', 'preparing', 'dispatched', 'delivered', 'failed', 'returned')
    ),
    delivery_fee_actual NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (delivery_fee_actual >= 0),
    proof_url TEXT,
    received_at TIMESTAMPTZ,
    notes TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.delivery_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    delivery_id UUID NOT NULL REFERENCES public.deliveries(id) ON DELETE CASCADE,
    catering_order_item_id UUID NOT NULL REFERENCES public.catering_order_items(id),
    planned_quantity INT NOT NULL DEFAULT 0 CHECK (planned_quantity >= 0),
    delivered_quantity INT NOT NULL DEFAULT 0 CHECK (delivered_quantity >= 0),
    returned_quantity INT NOT NULL DEFAULT 0 CHECK (returned_quantity >= 0),
    notes TEXT NOT NULL DEFAULT ''
);

-- 11. Additive columns on existing Warung tables (safe, backward-compatible)
ALTER TABLE public.sales
    ADD COLUMN IF NOT EXISTS customer_id UUID REFERENCES public.customers(id),
    ADD COLUMN IF NOT EXISTS business_unit TEXT NOT NULL DEFAULT 'warung' CHECK (business_unit IN ('warung', 'catering', 'shared')),
    ADD COLUMN IF NOT EXISTS sales_channel TEXT NOT NULL DEFAULT 'dine_in';

ALTER TABLE public.purchases
    ADD COLUMN IF NOT EXISTS business_unit TEXT NOT NULL DEFAULT 'warung' CHECK (business_unit IN ('warung', 'catering', 'shared')),
    ADD COLUMN IF NOT EXISTS catering_order_id UUID REFERENCES public.catering_orders(id),
    ADD COLUMN IF NOT EXISTS production_batch_id UUID REFERENCES public.production_batches(id),
    ADD COLUMN IF NOT EXISTS purchase_purpose TEXT NOT NULL DEFAULT 'general';

ALTER TABLE public.expenses
    ADD COLUMN IF NOT EXISTS business_unit TEXT NOT NULL DEFAULT 'warung' CHECK (business_unit IN ('warung', 'catering', 'shared')),
    ADD COLUMN IF NOT EXISTS catering_order_id UUID REFERENCES public.catering_orders(id),
    ADD COLUMN IF NOT EXISTS production_batch_id UUID REFERENCES public.production_batches(id),
    ADD COLUMN IF NOT EXISTS expense_scope TEXT NOT NULL DEFAULT 'general' CHECK (expense_scope IN ('direct', 'shared', 'general')),
    ADD COLUMN IF NOT EXISTS expense_type TEXT NOT NULL DEFAULT 'operational';

ALTER TABLE public.stock_movements DROP CONSTRAINT IF EXISTS stock_movements_movement_type_check;
ALTER TABLE public.stock_movements
    ADD CONSTRAINT stock_movements_movement_type_check CHECK (
        movement_type IN (
            'purchase', 'purchase_return', 'sale_deduction', 'sale_reversal',
            'production_issue', 'production_return', 'waste', 'transfer',
            'adjustment', 'opening_stock'
        )
    );

-- 12. Performance Indexes
CREATE INDEX IF NOT EXISTS idx_customers_active_name ON public.customers (is_active, name);
CREATE INDEX IF NOT EXISTS idx_catering_orders_event_date ON public.catering_orders (event_date, order_status);
CREATE INDEX IF NOT EXISTS idx_catering_orders_customer ON public.catering_orders (customer_id);
CREATE INDEX IF NOT EXISTS idx_catering_order_items_order ON public.catering_order_items (catering_order_id);
CREATE INDEX IF NOT EXISTS idx_catering_quotations_order ON public.catering_quotations (catering_order_id, revision_number DESC);
CREATE INDEX IF NOT EXISTS idx_catering_payments_order ON public.catering_payments (catering_order_id, payment_status);
CREATE INDEX IF NOT EXISTS idx_catering_payments_date ON public.catering_payments (payment_date);
CREATE INDEX IF NOT EXISTS idx_production_batches_order ON public.production_batches (catering_order_id, production_status);
CREATE INDEX IF NOT EXISTS idx_production_batches_date ON public.production_batches (production_date);
CREATE INDEX IF NOT EXISTS idx_production_materials_ing ON public.production_materials (ingredient_id);
CREATE INDEX IF NOT EXISTS idx_deliveries_date_status ON public.deliveries (delivery_date, delivery_status);
CREATE INDEX IF NOT EXISTS idx_purchases_catering_order ON public.purchases (catering_order_id) WHERE catering_order_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_expenses_catering_order ON public.expenses (catering_order_id) WHERE catering_order_id IS NOT NULL;
