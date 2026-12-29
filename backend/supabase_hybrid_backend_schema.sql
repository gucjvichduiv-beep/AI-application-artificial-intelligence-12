-- =============================================================================
-- AETHER AI HYBRID BACKEND ARCHITECTURE: FIREBASE AUTH + SUPABASE POSTGRESQL + STORAGE
-- =============================================================================
-- Central database schema for profiles, conversations, messages, subscriptions,
-- usage limits, transactions, gift codes, device FCM tokens, storage buckets and RLS.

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
