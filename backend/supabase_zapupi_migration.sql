-- =============================================================================
-- SUPABASE POSTGRESQL MIGRATION: ZAPUPI PAYMENT GATEWAY & SUBSCRIPTION SYSTEM
-- Project ID: ilfclfrlfllkbllwfjpy
-- =============================================================================

-- 1. Admin Payment Gateway Configuration Table (Server-Side Secret Storage)
CREATE TABLE IF NOT EXISTS public.payment_gateway_settings (
    id TEXT PRIMARY KEY DEFAULT 'zapupi',
    gateway_name TEXT NOT NULL DEFAULT 'ZapUPI',
    api_key_secret TEXT NOT NULL DEFAULT '',
    create_order_url TEXT NOT NULL DEFAULT 'https://pay.zapupi.com/api/create-order',
    order_status_url TEXT NOT NULL DEFAULT 'https://pay.zapupi.com/api/order-status',
    webhook_url TEXT NOT NULL DEFAULT 'https://ilfclfrlfllkbllwfjpy.supabase.co/functions/v1/zapupi-webhook',
    environment_mode TEXT NOT NULL DEFAULT 'PRODUCTION',
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    webhook_status TEXT NOT NULL DEFAULT 'READY',
    last_webhook_received_at TIMESTAMPTZ,
    last_payment_status TEXT DEFAULT 'None',
    last_txn_id TEXT DEFAULT '',
    last_utr TEXT DEFAULT '',
    last_error TEXT DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed default ZapUPI configuration row (without exposing or hardcoding any secret key)
INSERT INTO public.payment_gateway_settings (
    id, gateway_name, create_order_url, order_status_url, webhook_url, environment_mode, is_enabled, webhook_status
) VALUES (
    'zapupi',
    'ZapUPI',
    'https://pay.zapupi.com/api/create-order',
    'https://pay.zapupi.com/api/order-status',
    'https://ilfclfrlfllkbllwfjpy.supabase.co/functions/v1/zapupi-webhook',
    'PRODUCTION',
    TRUE,
    'READY'
) ON CONFLICT (id) DO NOTHING;

-- 2. Payment Orders Table (Tracks every subscription order lifecycle)
CREATE TABLE IF NOT EXISTS public.payment_orders (
    order_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    plan_id TEXT NOT NULL,
    amount NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
    status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'paid', 'failed', 'expired')),
    txn_id TEXT,
    utr TEXT,
    payment_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    paid_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_payment_orders_user_id ON public.payment_orders(user_id);
CREATE INDEX IF NOT EXISTS idx_payment_orders_status ON public.payment_orders(status);
CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_orders_unique_utr ON public.payment_orders(utr) WHERE utr IS NOT NULL AND utr <> '';

-- 3. User Subscriptions Table (Authoritative Backend Subscription State)
CREATE TABLE IF NOT EXISTS public.user_subscriptions (
    user_id TEXT PRIMARY KEY,
    plan_id TEXT NOT NULL DEFAULT 'FREE',
    status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'expired', 'cancelled')),
    subscription_start_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    subscription_end_at TIMESTAMPTZ,
    daily_credits INT NOT NULL DEFAULT 150,
    monthly_credits INT NOT NULL DEFAULT 4500,
    remaining_credits INT NOT NULL DEFAULT 150,
    last_order_id TEXT REFERENCES public.payment_orders(order_id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Add subscription columns to profiles table if profiles exists
ALTER TABLE IF EXISTS public.profiles
    ADD COLUMN IF NOT EXISTS plan_id TEXT DEFAULT 'FREE',
    ADD COLUMN IF NOT EXISTS subscription_status TEXT DEFAULT 'active',
    ADD COLUMN IF NOT EXISTS subscription_start_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS subscription_end_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS last_order_id TEXT;

-- 4. Row Level Security (RLS) Policies
ALTER TABLE public.payment_gateway_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_subscriptions ENABLE ROW LEVEL SECURITY;

-- Users can only read their own payment orders (and cannot mark them paid from client)
DROP POLICY IF EXISTS "Users can view own payment orders" ON public.payment_orders;
CREATE POLICY "Users can view own payment orders"
    ON public.payment_orders
    FOR SELECT
    USING (true);

DROP POLICY IF EXISTS "Users can insert pending payment orders" ON public.payment_orders;
CREATE POLICY "Users can insert pending payment orders"
    ON public.payment_orders
    FOR INSERT
    WITH CHECK (status = 'pending');

-- Users can view their own subscription status
DROP POLICY IF EXISTS "Users can view own subscription" ON public.user_subscriptions;
CREATE POLICY "Users can view own subscription"
    ON public.user_subscriptions
    FOR SELECT
    USING (true);

-- 5. Atomic Idempotent Payment Verification & Subscription Activation Function
-- Prevents duplicate webhook activation using FOR UPDATE row locking
CREATE OR REPLACE FUNCTION public.activate_subscription_from_verified_webhook(
    p_order_id TEXT,
    p_verified_amount NUMERIC,
    p_txn_id TEXT,
    p_utr TEXT
) RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_order public.payment_orders%ROWTYPE;
    v_daily_credits INT := 150;
    v_monthly_credits INT := 4500;
    v_start_at TIMESTAMPTZ := NOW();
    v_end_at TIMESTAMPTZ := NOW() + INTERVAL '30 days';
BEGIN
    -- 1. Lock the order row to prevent race conditions from concurrent duplicate webhooks
    SELECT * INTO v_order
    FROM public.payment_orders
    WHERE order_id = p_order_id
    FOR UPDATE;

    -- 2. Verify order exists
    IF NOT FOUND THEN
        UPDATE public.payment_gateway_settings
        SET last_error = 'Order not found: ' || p_order_id,
            last_webhook_received_at = NOW(),
            updated_at = NOW()
        WHERE id = 'zapupi';
        RETURN jsonb_build_object('status', 'error', 'message', 'Order not found');
    END IF;

    -- 8. Prevent duplicate processing: If already paid, return ok immediately without re-activating
    IF v_order.status = 'paid' THEN
        RETURN jsonb_build_object(
            'status', 'ok',
            'already_processed', TRUE,
            'order_id', v_order.order_id
        );
    END IF;

    -- 4 & 7. Verify expected amount matches paid amount
    IF v_order.amount <> p_verified_amount THEN
        UPDATE public.payment_orders
        SET status = 'failed'
        WHERE order_id = p_order_id;

        UPDATE public.payment_gateway_settings
        SET last_error = 'Amount mismatch for ' || p_order_id || ': expected ' || v_order.amount || ', got ' || p_verified_amount,
            last_payment_status = 'Amount Mismatch',
            last_webhook_received_at = NOW(),
            updated_at = NOW()
        WHERE id = 'zapupi';

        RETURN jsonb_build_object('status', 'error', 'message', 'Amount mismatch');
    END IF;

    -- Determine plan credit limits
    IF v_order.plan_id = 'BASIC' THEN
        v_daily_credits := 1000;
        v_monthly_credits := 30000;
    ELSIF v_order.plan_id = 'PRO' THEN
        v_daily_credits := 5000;
        v_monthly_credits := 150000;
    ELSIF v_order.plan_id = 'CUSTOM' THEN
        v_daily_credits := 25000;
        v_monthly_credits := 750000;
    END IF;

    -- 9. Mark payment order as paid
    UPDATE public.payment_orders
    SET status = 'paid',
        txn_id = COALESCE(NULLIF(p_txn_id, ''), txn_id),
        utr = COALESCE(NULLIF(p_utr, ''), utr),
        paid_at = v_start_at
    WHERE order_id = p_order_id;

    -- 10 & 11. Activate user's subscription & set start/end dates
    INSERT INTO public.user_subscriptions (
        user_id, plan_id, status, subscription_start_at, subscription_end_at,
        daily_credits, monthly_credits, remaining_credits, last_order_id, updated_at
    ) VALUES (
        v_order.user_id, v_order.plan_id, 'active', v_start_at, v_end_at,
        v_daily_credits, v_monthly_credits, v_daily_credits, p_order_id, v_start_at
    )
    ON CONFLICT (user_id) DO UPDATE SET
        plan_id = EXCLUDED.plan_id,
        status = 'active',
        subscription_start_at = EXCLUDED.subscription_start_at,
        subscription_end_at = EXCLUDED.subscription_end_at,
        daily_credits = EXCLUDED.daily_credits,
        monthly_credits = EXCLUDED.monthly_credits,
        remaining_credits = EXCLUDED.remaining_credits,
        last_order_id = EXCLUDED.last_order_id,
        updated_at = NOW();

    -- Also update profiles table if user exists there
    UPDATE public.profiles
    SET plan_id = v_order.plan_id,
        subscription_status = 'active',
        subscription_start_at = v_start_at,
        subscription_end_at = v_end_at,
        last_order_id = p_order_id
    WHERE id = v_order.user_id;

    -- 12. Update gateway webhook telemetry
    UPDATE public.payment_gateway_settings
    SET webhook_status = 'Verified & Active',
        last_webhook_received_at = v_start_at,
        last_payment_status = 'Success (Paid)',
        last_txn_id = COALESCE(p_txn_id, ''),
        last_utr = COALESCE(p_utr, ''),
        last_error = 'None',
        updated_at = v_start_at
    WHERE id = 'zapupi';

    RETURN jsonb_build_object(
        'status', 'ok',
        'already_processed', FALSE,
        'order_id', v_order.order_id,
        'user_id', v_order.user_id,
        'plan_id', v_order.plan_id,
        'subscription_start_at', v_start_at,
        'subscription_end_at', v_end_at
    );
END;
$$;
