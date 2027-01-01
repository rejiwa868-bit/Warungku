-- WarungKu Catering Add-On Rollback Script for Migrations 0003 & 0004
-- Execute ONLY if reverting the Catering add-on completely. Back up data first!

DROP FUNCTION IF EXISTS public.cancel_catering_order(UUID, TEXT);
DROP FUNCTION IF EXISTS public.return_production_materials(UUID, UUID, NUMERIC, TEXT);
DROP FUNCTION IF EXISTS public.issue_production_materials(UUID, UUID, NUMERIC, TEXT);
DROP FUNCTION IF EXISTS public.reverse_catering_payment(UUID, BOOLEAN, TEXT);
DROP FUNCTION IF EXISTS public.record_catering_payment(UUID, UUID, NUMERIC, TEXT, UUID, DATE, TEXT, TEXT);
DROP FUNCTION IF EXISTS public.current_warung_role();

ALTER TABLE public.sales
    DROP COLUMN IF EXISTS customer_id,
    DROP COLUMN IF EXISTS business_unit,
    DROP COLUMN IF EXISTS sales_channel;

ALTER TABLE public.purchases
    DROP COLUMN IF EXISTS business_unit,
    DROP COLUMN IF EXISTS catering_order_id,
    DROP COLUMN IF EXISTS production_batch_id,
    DROP COLUMN IF EXISTS purchase_purpose;

ALTER TABLE public.expenses
    DROP COLUMN IF EXISTS business_unit,
    DROP COLUMN IF EXISTS catering_order_id,
    DROP COLUMN IF EXISTS production_batch_id,
    DROP COLUMN IF EXISTS expense_scope,
    DROP COLUMN IF EXISTS expense_type;

DROP TABLE IF EXISTS public.delivery_items CASCADE;
DROP TABLE IF EXISTS public.deliveries CASCADE;
DROP TABLE IF EXISTS public.production_materials CASCADE;
DROP TABLE IF EXISTS public.production_batches CASCADE;
DROP TABLE IF EXISTS public.catering_payments CASCADE;
DROP TABLE IF EXISTS public.catering_quotation_items CASCADE;
DROP TABLE IF EXISTS public.catering_quotations CASCADE;
DROP TABLE IF EXISTS public.catering_order_items CASCADE;
DROP TABLE IF EXISTS public.catering_orders CASCADE;
DROP TABLE IF EXISTS public.recipe_items CASCADE;
DROP TABLE IF EXISTS public.recipes CASCADE;
DROP TABLE IF EXISTS public.catering_package_items CASCADE;
DROP TABLE IF EXISTS public.catering_packages CASCADE;
DROP TABLE IF EXISTS public.customers CASCADE;
DROP TABLE IF EXISTS public.business_units CASCADE;

ALTER TABLE public.users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE public.users
    ADD CONSTRAINT users_role_check CHECK (role IN ('owner', 'cashier', 'inventory'));
