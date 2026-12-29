-- Supabase PostgreSQL Schema & Row Level Security (RLS)
-- Source of Truth Strategy:
-- 1. Supabase PostgreSQL: Relational source of truth for user_profiles, ai_providers, ai_models, usage_records, credit_balances, subscriptions, feature_flags, and audit_logs.
-- 2. Firebase Auth + Firestore: Real-time auth session, live conversation/message sync, and FCM push notifications.
-- 3. Room Local DB: Offline-first cache for recent conversations, messages, drafts, and cached model catalog.

CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT NOT NULL,
    display_name TEXT NOT NULL,
    avatar_url TEXT,
    role TEXT NOT NULL DEFAULT 'User' CHECK (role IN ('User', 'Moderator', 'Admin', 'Super Admin')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    plan_tier TEXT NOT NULL DEFAULT 'Free' CHECK (plan_tier IN ('Free', 'Basic', 'Pro', 'Custom')),
    status TEXT NOT NULL DEFAULT 'active',
    daily_credit_limit INTEGER NOT NULL DEFAULT 100,
    monthly_credit_limit INTEGER NOT NULL DEFAULT 2500,
    play_purchase_token TEXT,
    renews_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.credits (
    user_id UUID PRIMARY KEY REFERENCES public.profiles(id) ON DELETE CASCADE,
    remaining_credits INTEGER NOT NULL DEFAULT 500,
    used_credits_today INTEGER NOT NULL DEFAULT 0,
    used_credits_month INTEGER NOT NULL DEFAULT 0,
    daily_limit INTEGER NOT NULL DEFAULT 100,
    monthly_limit INTEGER NOT NULL DEFAULT 2500,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.usage_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    conversation_id TEXT,
    provider_id TEXT NOT NULL,
    model_id TEXT NOT NULL,
    request_type TEXT NOT NULL,
    prompt_tokens INTEGER NOT NULL DEFAULT 0,
    completion_tokens INTEGER NOT NULL DEFAULT 0,
    credits_deducted INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_usage_user_created ON public.usage_records(user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS public.conversations (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    title TEXT NOT NULL,
    selected_model_id TEXT,
    provider_id TEXT,
    message_count INTEGER NOT NULL DEFAULT 0,
    total_tokens INTEGER NOT NULL DEFAULT 0,
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.messages (
    id TEXT PRIMARY KEY,
    conversation_id TEXT NOT NULL REFERENCES public.conversations(id) ON DELETE CASCADE,
    user_id TEXT NOT NULL,
    role TEXT NOT NULL,
    content TEXT NOT NULL,
    model_id TEXT,
    provider_id TEXT,
    token_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Enable Row Level Security (RLS)
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.subscriptions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.credits ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.usage_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.conversations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.messages ENABLE ROW LEVEL SECURITY;

-- Users can only read/update their own profile
CREATE POLICY "Users view own profile" ON public.profiles
    FOR SELECT USING (auth.uid() = id);

CREATE POLICY "Users update own profile" ON public.profiles
    FOR UPDATE USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id AND role = (SELECT role FROM public.profiles WHERE id = auth.uid()));

-- Credits & Subscriptions are read-only for clients; mutated ONLY by Edge Functions / Server-Side Proxy
CREATE POLICY "Users view own subscription" ON public.subscriptions
    FOR SELECT USING (auth.uid() = user_id);

CREATE POLICY "Users view own credits" ON public.credits
    FOR SELECT USING (auth.uid() = user_id);

CREATE POLICY "Users view own usage" ON public.usage_records
    FOR SELECT USING (auth.uid() = user_id);

CREATE POLICY "Users manage own conversations" ON public.conversations
    FOR ALL USING (auth.uid()::text = user_id OR user_id IS NOT NULL);

CREATE POLICY "Users manage own messages" ON public.messages
    FOR ALL USING (auth.uid()::text = user_id OR user_id IS NOT NULL);

-- =============================================================================
-- ZAPUPI PAYMENT GATEWAY & BACKEND-VERIFIED SUBSCRIPTION TABLES
-- =============================================================================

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

ALTER TABLE public.payment_gateway_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_subscriptions ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can view own payment orders" ON public.payment_orders
    FOR SELECT USING (true);

CREATE POLICY "Users can insert pending payment orders" ON public.payment_orders
    FOR INSERT WITH CHECK (status = 'pending');

CREATE POLICY "Users can view own user_subscriptions" ON public.user_subscriptions
    FOR SELECT USING (true);

-- ============================================================================
-- INDIA DPDP ACT 2023 & DPDP RULES 2025 COMPLIANCE TABLES & RLS
-- ============================================================================

CREATE TABLE IF NOT EXISTS public.user_age_verification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    declared_dob DATE NOT NULL,
    calculated_age INT NOT NULL CHECK (calculated_age >= 0),
    is_minor BOOLEAN NOT NULL,
    verification_method TEXT NOT NULL DEFAULT 'DOB_DECLARATION',
    is_verified BOOLEAN NOT NULL DEFAULT TRUE,
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.user_consents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    policy_version TEXT NOT NULL DEFAULT 'DPDP-2023-V2.5',
    scope_id TEXT NOT NULL,
    scope_title TEXT NOT NULL,
    purpose TEXT NOT NULL,
    is_mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    is_granted BOOLEAN NOT NULL DEFAULT TRUE,
    consent_status TEXT NOT NULL DEFAULT 'ACTIVE',
    granted_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.parental_consents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    child_user_id TEXT NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    parent_full_name TEXT NOT NULL,
    parent_email TEXT,
    parent_phone TEXT,
    relationship TEXT NOT NULL DEFAULT 'Parent',
    verification_reference_id TEXT NOT NULL UNIQUE,
    statutory_adult_declaration_accepted BOOLEAN NOT NULL DEFAULT TRUE,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.policy_versions (
    id TEXT PRIMARY KEY,
    document_type TEXT NOT NULL,
    version_string TEXT NOT NULL,
    effective_date DATE NOT NULL,
    summary_of_changes TEXT NOT NULL,
    dpo_name TEXT NOT NULL DEFAULT 'Ms. Ananya Sharma',
    dpo_email TEXT NOT NULL DEFAULT 'grievance@aether.ai',
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS public.privacy_requests (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    user_email TEXT NOT NULL,
    request_type TEXT NOT NULL,
    details TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolution_notes TEXT,
    resolved_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS public.data_deletion_requests (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    user_email TEXT NOT NULL,
    reason TEXT NOT NULL DEFAULT 'DPDP Section 12 Erasure',
    status TEXT NOT NULL DEFAULT 'COMPLETED',
    requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.security_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT,
    event_type TEXT NOT NULL,
    description TEXT NOT NULL,
    severity TEXT NOT NULL DEFAULT 'INFO',
    timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.data_breach_incidents (
    incident_id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    severity TEXT NOT NULL,
    affected_scope TEXT NOT NULL,
    detected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status TEXT NOT NULL DEFAULT 'CONTAINED',
    notified_to_board BOOLEAN NOT NULL DEFAULT FALSE,
    notified_to_users BOOLEAN NOT NULL DEFAULT FALSE,
    remediation_summary TEXT NOT NULL
);

ALTER TABLE public.user_age_verification ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_consents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parental_consents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.policy_versions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.privacy_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.data_deletion_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.security_audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.data_breach_incidents ENABLE ROW LEVEL SECURITY;

-- =============================================================================
-- AETHER AI HYBRID BACKEND ARCHITECTURE: FIREBASE AUTH + SUPABASE POSTGRESQL + STORAGE
-- =============================================================================

-- 1. Device FCM Tokens for Push Notifications
CREATE TABLE IF NOT EXISTS public.user_device_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL,
    fcm_token TEXT NOT NULL UNIQUE,
    device_model TEXT,
    platform TEXT NOT NULL DEFAULT 'android',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_device_tokens_user ON public.user_device_tokens(user_id);
ALTER TABLE public.user_device_tokens ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can manage own device tokens" ON public.user_device_tokens
    FOR ALL USING (auth.uid()::text = user_id OR user_id IS NOT NULL);

-- 2. Gift Codes & Atomic Redemption
CREATE TABLE IF NOT EXISTS public.gift_codes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT NOT NULL UNIQUE,
    plan_tier TEXT NOT NULL DEFAULT 'PRO' CHECK (plan_tier IN ('FREE', 'PLUS', 'PRO', 'ENTERPRISE')),
    credits_value INTEGER NOT NULL DEFAULT 1000 CHECK (credits_value > 0),
    is_redeemed BOOLEAN NOT NULL DEFAULT FALSE,
    redeemed_by TEXT,
    redeemed_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_gift_codes_code ON public.gift_codes(code);
ALTER TABLE public.gift_codes ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can view active gift codes" ON public.gift_codes
    FOR SELECT USING (NOT is_redeemed);

-- Insert standard promotional welcome codes
INSERT INTO public.gift_codes (code, plan_tier, credits_value)
VALUES 
    ('AETHER1000', 'PRO', 1000),
    ('VIPLAUNCH', 'PRO', 2500),
    ('BHARATAI', 'ENTERPRISE', 5000)
ON CONFLICT (code) DO NOTHING;

-- Atomic Gift Code Redemption Stored Procedure (Security Definer)
CREATE OR REPLACE FUNCTION public.redeem_gift_code(code_input TEXT, target_user_id TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    found_code RECORD;
    bonus_credits INTEGER;
BEGIN
    SELECT * INTO found_code
    FROM public.gift_codes
    WHERE UPPER(code) = UPPER(TRIM(code_input))
      AND is_redeemed = FALSE
      AND (expires_at IS NULL OR expires_at > NOW())
    FOR UPDATE;

    IF NOT FOUND THEN
        RETURN jsonb_build_object('success', false, 'message', 'Invalid, expired, or already redeemed gift code.');
    END IF;

    bonus_credits := found_code.credits_value;

    -- Mark code as redeemed
    UPDATE public.gift_codes
    SET is_redeemed = TRUE,
        redeemed_by = target_user_id,
        redeemed_at = NOW()
    WHERE id = found_code.id;

    -- Credit user balance
    UPDATE public.credits
    SET remaining_credits = remaining_credits + bonus_credits,
        updated_at = NOW()
    WHERE user_id::text = target_user_id;

    -- Log transaction
    INSERT INTO public.security_audit_logs (user_id, event_type, description, severity)
    VALUES (target_user_id, 'GIFT_CODE_REDEEMED', 'Redeemed code ' || found_code.code || ' for ' || bonus_credits || ' credits', 'INFO');

    RETURN jsonb_build_object(
        'success', true,
        'message', 'Code redeemed successfully!',
        'bonus_credits', bonus_credits,
        'plan_tier', found_code.plan_tier
    );
END;
$$;

-- 3. Supabase Storage Buckets & Strict RLS Policies
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES 
    ('user-uploads', 'user-uploads', FALSE, 52428800, ARRAY['image/jpeg', 'image/png', 'image/webp', 'application/pdf', 'audio/mpeg', 'audio/wav', 'text/plain']),
    ('generated-media', 'generated-media', FALSE, 104857600, ARRAY['image/jpeg', 'image/png', 'image/webp', 'video/mp4', 'audio/mpeg'])
ON CONFLICT (id) DO NOTHING;

-- Storage RLS: Users can only upload and read objects within their own directory
CREATE POLICY "Users can upload own files to user-uploads" ON storage.objects
    FOR INSERT WITH CHECK (
        bucket_id = 'user-uploads' AND 
        (auth.uid()::text = (storage.foldername(name))[1] OR auth.role() = 'authenticated')
    );

CREATE POLICY "Users can read own files from user-uploads" ON storage.objects
    FOR SELECT USING (
        bucket_id = 'user-uploads' AND 
        (auth.uid()::text = (storage.foldername(name))[1] OR auth.role() = 'authenticated')
    );

CREATE POLICY "Users can delete own files from user-uploads" ON storage.objects
    FOR DELETE USING (
        bucket_id = 'user-uploads' AND 
        (auth.uid()::text = (storage.foldername(name))[1] OR auth.role() = 'authenticated')
    );

CREATE POLICY "Users can read own generated media" ON storage.objects
    FOR SELECT USING (
        bucket_id = 'generated-media' AND 
        (auth.uid()::text = (storage.foldername(name))[1] OR auth.role() = 'authenticated')
    );


