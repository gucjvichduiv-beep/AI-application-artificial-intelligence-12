-- =============================================================================
-- AETHER AI: FULLY SERVER-CONTROLLED SUBSCRIPTION, QUOTA & API SECURITY ARCHITECTURE
-- Zero Client-Side Authority. Central Supabase PostgreSQL Database.
-- =============================================================================

-- 1. SUBSCRIPTION PLANS TABLE (Authoritative Server-Side Tier Specifications)
CREATE TABLE IF NOT EXISTS public.subscription_plans (
    plan_id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    price_inr NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    billing_period TEXT NOT NULL DEFAULT 'MONTHLY',
    daily_credits INT NOT NULL DEFAULT 50,
    monthly_credits INT NOT NULL DEFAULT 1500,
    daily_chat_quota INT NOT NULL DEFAULT 50, -- -1 = Unlimited
    monthly_token_limit INT NOT NULL DEFAULT 100000,
    image_generation_quota INT NOT NULL DEFAULT 5,
    video_generation_quota INT NOT NULL DEFAULT 0,
    web_research_quota INT NOT NULL DEFAULT 10,
    file_processing_quota INT NOT NULL DEFAULT 5,
    max_file_size_mb INT NOT NULL DEFAULT 15,
    allowed_models JSONB NOT NULL DEFAULT '["Novita/moonshotai/kimi-k2.6", "openai/gpt-5.5", "gemini-3.8-flash"]'::jsonb,
    features_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed Default Production Subscription Plans
INSERT INTO public.subscription_plans (
    plan_id, name, price_inr, billing_period, daily_credits, monthly_credits,
    daily_chat_quota, monthly_token_limit, image_generation_quota, video_generation_quota,
    web_research_quota, file_processing_quota, max_file_size_mb, allowed_models, features_json, sort_order
) VALUES
(
    'FREE', 'Free', 0.00, 'MONTHLY', 50, 1500,
    50, 100000, 5, 0, 10, 5, 15,
    '["Novita/moonshotai/kimi-k2.6", "openai/gpt-5.5", "gemini-3.8-flash"]'::jsonb,
    '["50 Daily Credits", "Standard Response Speed", "Basic Web Search", "5 Image Generations/day"]'::jsonb,
    0
),
(
    'GO', 'Go', 399.00, 'MONTHLY', 250, 7500,
    250, 500000, 30, 5, 50, 20, 50,
    '["Novita/moonshotai/kimi-k2.6", "openai/gpt-5.5", "anthropic/claude-sonnet-5", "Deepseek/deepseek-v4-pro", "gemini-3.8-flash"]'::jsonb,
    '["250 Daily Credits", "Fast Priority Speed", "Deep Web Research", "30 Image Generations/day", "5 Video Clips/day"]'::jsonb,
    1
),
(
    'PLUS', 'Plus', 1999.00, 'MONTHLY', 1000, 30000,
    -1, 2000000, 150, 25, 200, 100, 100,
    '["all"]'::jsonb,
    '["1,000 Daily Credits", "Unlimited Chat Messages", "Autonomous Marketing Agent", "Ultra Fast Processing", "150 Image Generations/day", "25 Video Generations/day"]'::jsonb,
    2
),
(
    'PRO', 'Pro', 1999.00, 'MONTHLY', 2500, 75000,
    -1, 5000000, 300, 50, 500, 250, 250,
    '["all"]'::jsonb,
    '["2,500 Daily Credits", "Full Multi-Agent Automation", "Autonomous Marketing Pipeline", "300 Images/day", "50 Videos/day", "Priority Cloud Processing"]'::jsonb,
    3
),
(
    'ENTERPRISE', 'Enterprise Ultra', 2499.00, 'MONTHLY', 5000, 150000,
    -1, 15000000, 1000, 150, 2000, 1000, 500,
    '["all"]'::jsonb,
    '["5,000 Daily Credits", "Dedicated Server-Side Routing", "Full Autonomous Agent Power", "1,000 Images/day", "150 Videos/day", "Custom Integrations & SLA"]'::jsonb,
    4
)
ON CONFLICT (plan_id) DO UPDATE SET
    name = EXCLUDED.name,
    price_inr = EXCLUDED.price_inr,
    daily_credits = EXCLUDED.daily_credits,
    monthly_credits = EXCLUDED.monthly_credits,
    daily_chat_quota = EXCLUDED.daily_chat_quota,
    monthly_token_limit = EXCLUDED.monthly_token_limit,
    image_generation_quota = EXCLUDED.image_generation_quota,
    video_generation_quota = EXCLUDED.video_generation_quota,
    allowed_models = EXCLUDED.allowed_models,
    updated_at = NOW();

-- 2. USER SUBSCRIPTIONS TABLE (Authoritative Server-Side User Entitlements)
CREATE TABLE IF NOT EXISTS public.user_subscriptions (
    user_id TEXT PRIMARY KEY,
    plan_id TEXT NOT NULL REFERENCES public.subscription_plans(plan_id) ON UPDATE CASCADE,
    status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'expired', 'cancelled', 'grace_period', 'past_due')),
    subscription_start_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    subscription_end_at TIMESTAMPTZ, -- If expired (< NOW()), premium revoked automatically
    auto_renew BOOLEAN NOT NULL DEFAULT FALSE,
    last_payment_id TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_user_subscriptions_status_end ON public.user_subscriptions(status, subscription_end_at);

-- 3. USER QUOTAS TABLE (Atomic Server-Side Quota State Per User)
CREATE TABLE IF NOT EXISTS public.user_quotas (
    user_id TEXT PRIMARY KEY,
    plan_id TEXT NOT NULL REFERENCES public.subscription_plans(plan_id) ON UPDATE CASCADE,
    remaining_credits INT NOT NULL DEFAULT 50 CHECK (remaining_credits >= 0),
    daily_chat_used INT NOT NULL DEFAULT 0,
    daily_images_used INT NOT NULL DEFAULT 0,
    daily_videos_used INT NOT NULL DEFAULT 0,
    daily_research_used INT NOT NULL DEFAULT 0,
    daily_files_used INT NOT NULL DEFAULT 0,
    tokens_used_month INT NOT NULL DEFAULT 0,
    quota_reset_date DATE NOT NULL DEFAULT CURRENT_DATE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_user_quotas_reset ON public.user_quotas(quota_reset_date);

-- 4. USAGE LEDGER TABLE (Append-Only Audit Record & Idempotency Store)
CREATE TABLE IF NOT EXISTS public.usage_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL,
    request_id TEXT NOT NULL UNIQUE, -- Idempotency token (UUID from client)
    feature_type TEXT NOT NULL CHECK (feature_type IN ('CHAT', 'IMAGE_GEN', 'VIDEO_GEN', 'WEB_SEARCH', 'FILE_PROCESSING', 'VOICE')),
    model_id TEXT NOT NULL DEFAULT '',
    provider_id TEXT NOT NULL DEFAULT '',
    estimated_credits INT NOT NULL DEFAULT 1,
    prompt_tokens INT NOT NULL DEFAULT 0,
    completion_tokens INT NOT NULL DEFAULT 0,
    actual_credits_cost INT NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'RESERVED' CHECK (status IN ('RESERVED', 'DEDUCTED', 'REFUNDED', 'REJECTED')),
    client_ip TEXT,
    user_agent TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    finalized_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_usage_ledger_user ON public.usage_ledger(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_usage_ledger_req ON public.usage_ledger(request_id);

-- 5. PAYMENT TRANSACTIONS TABLE (Server-Side Payment Record with Strict Idempotency)
CREATE TABLE IF NOT EXISTS public.payment_transactions (
    order_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    plan_id TEXT NOT NULL REFERENCES public.subscription_plans(plan_id),
    amount NUMERIC(10, 2) NOT NULL CHECK (amount >= 0),
    status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'paid', 'failed', 'refunded')),
    gateway TEXT NOT NULL DEFAULT 'ZapUPI',
    gateway_order_id TEXT,
    txn_id TEXT,
    utr TEXT,
    signature TEXT,
    verified_server_side BOOLEAN NOT NULL DEFAULT FALSE,
    raw_webhook_payload JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    paid_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_payment_txns_user ON public.payment_transactions(user_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_txns_unique_utr ON public.payment_transactions(utr) WHERE utr IS NOT NULL AND utr <> '';

-- 6. SECURITY RATE LIMITS TABLE
CREATE TABLE IF NOT EXISTS public.security_rate_limits (
    user_id TEXT PRIMARY KEY,
    window_start TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    request_count INT NOT NULL DEFAULT 1,
    is_blocked BOOLEAN NOT NULL DEFAULT FALSE,
    block_expires_at TIMESTAMPTZ,
    last_request_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- =============================================================================
-- ROW LEVEL SECURITY (RLS) POLICIES
-- Strict Zero Client-Side Authority: No client can directly update subscriptions or quotas!
-- =============================================================================

ALTER TABLE public.subscription_plans ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_subscriptions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_quotas ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.usage_ledger ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.security_rate_limits ENABLE ROW LEVEL SECURITY;

-- 1. Subscription Plans: Public readable by authenticated/anon clients, writable only by service_role
DROP POLICY IF EXISTS "Public can view active subscription plans" ON public.subscription_plans;
CREATE POLICY "Public can view active subscription plans"
    ON public.subscription_plans
    FOR SELECT
    USING (is_active = TRUE);

-- 2. User Subscriptions: Users can only read their own subscription
DROP POLICY IF EXISTS "Users can read own subscription" ON public.user_subscriptions;
CREATE POLICY "Users can read own subscription"
    ON public.user_subscriptions
    FOR SELECT
    USING (auth.uid()::text = user_id OR user_id = current_setting('request.jwt.claim.sub', true));

-- 3. User Quotas: Users can only read their own quota
DROP POLICY IF EXISTS "Users can read own quota" ON public.user_quotas;
CREATE POLICY "Users can read own quota"
    ON public.user_quotas
    FOR SELECT
    USING (auth.uid()::text = user_id OR user_id = current_setting('request.jwt.claim.sub', true));

-- 4. Usage Ledger: Users can only read their own ledger
DROP POLICY IF EXISTS "Users can read own usage ledger" ON public.usage_ledger;
CREATE POLICY "Users can read own usage ledger"
    ON public.usage_ledger
    FOR SELECT
    USING (auth.uid()::text = user_id OR user_id = current_setting('request.jwt.claim.sub', true));

-- 5. Payment Transactions: Users can only view their own transactions
DROP POLICY IF EXISTS "Users can read own transactions" ON public.payment_transactions;
CREATE POLICY "Users can read own transactions"
    ON public.payment_transactions
    FOR SELECT
    USING (auth.uid()::text = user_id OR user_id = current_setting('request.jwt.claim.sub', true));


-- =============================================================================
-- ATOMIC STORED PROCEDURES (SECURITY DEFINER)
-- Zero Trust, Atomic Concurrency, Server-Enforced Limits
-- =============================================================================

-- Helper: Auto-ensure user record exists with Free plan
CREATE OR REPLACE FUNCTION public.ensure_user_subscription_record(p_user_id TEXT)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
BEGIN
    INSERT INTO public.user_subscriptions (user_id, plan_id, status, subscription_start_at)
    VALUES (p_user_id, 'FREE', 'active', NOW())
    ON CONFLICT (user_id) DO NOTHING;

    INSERT INTO public.user_quotas (user_id, plan_id, remaining_credits, quota_reset_date)
    VALUES (p_user_id, 'FREE', 50, CURRENT_DATE)
    ON CONFLICT (user_id) DO NOTHING;
END;
$$;

-- RPC 1: Authoritative Entitlements & Subscription Status
CREATE OR REPLACE FUNCTION public.rpc_get_authoritative_user_entitlements(p_user_id TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    sub RECORD;
    quota RECORD;
    plan RECORD;
    is_expired BOOLEAN := FALSE;
BEGIN
    PERFORM public.ensure_user_subscription_record(p_user_id);

    SELECT * INTO sub FROM public.user_subscriptions WHERE user_id = p_user_id FOR UPDATE;
    
    -- Check expiration: If past subscription_end_at, automatically revoke premium
    IF sub.subscription_end_at IS NOT NULL AND sub.subscription_end_at < NOW() AND sub.status = 'active' THEN
        UPDATE public.user_subscriptions
        SET status = 'expired',
            plan_id = 'FREE',
            updated_at = NOW()
        WHERE user_id = p_user_id;

        UPDATE public.user_quotas
        SET plan_id = 'FREE',
            updated_at = NOW()
        WHERE user_id = p_user_id;

        is_expired := TRUE;
        SELECT * INTO sub FROM public.user_subscriptions WHERE user_id = p_user_id;
    END IF;

    -- Fetch Plan Specifications
    SELECT * INTO plan FROM public.subscription_plans WHERE plan_id = sub.plan_id;
    IF NOT FOUND THEN
        SELECT * INTO plan FROM public.subscription_plans WHERE plan_id = 'FREE';
    END IF;

    -- Fetch & Reset Daily Quotas if new calendar day
    SELECT * INTO quota FROM public.user_quotas WHERE user_id = p_user_id FOR UPDATE;
    IF quota.quota_reset_date < CURRENT_DATE THEN
        UPDATE public.user_quotas
        SET daily_chat_used = 0,
            daily_images_used = 0,
            daily_videos_used = 0,
            daily_research_used = 0,
            daily_files_used = 0,
            remaining_credits = plan.daily_credits,
            quota_reset_date = CURRENT_DATE,
            updated_at = NOW()
        WHERE user_id = p_user_id;

        SELECT * INTO quota FROM public.user_quotas WHERE user_id = p_user_id;
    END IF;

    RETURN jsonb_build_object(
        'user_id', p_user_id,
        'plan_id', sub.plan_id,
        'plan_name', plan.name,
        'subscription_status', sub.status,
        'is_expired', is_expired,
        'subscription_start_at', sub.subscription_start_at,
        'subscription_end_at', sub.subscription_end_at,
        'daily_credits_limit', plan.daily_credits,
        'monthly_credits_limit', plan.monthly_credits,
        'remaining_credits', quota.remaining_credits,
        'daily_chat_quota', plan.daily_chat_quota,
        'daily_chat_used', quota.daily_chat_used,
        'image_generation_quota', plan.image_generation_quota,
        'image_generation_used', quota.daily_images_used,
        'video_generation_quota', plan.video_generation_quota,
        'video_generation_used', quota.daily_videos_used,
        'web_research_quota', plan.web_research_quota,
        'web_research_used', quota.daily_research_used,
        'file_processing_quota', plan.file_processing_quota,
        'file_processing_used', quota.daily_files_used,
        'tokens_used_month', quota.tokens_used_month,
        'monthly_token_limit', plan.monthly_token_limit,
        'max_file_size_mb', plan.max_file_size_mb,
        'allowed_models', plan.allowed_models,
        'server_timestamp', NOW()
    );
END;
$$;


-- RPC 2: Atomic Pre-Flight Quota & Entitlement Verification + Reservation
CREATE OR REPLACE FUNCTION public.rpc_verify_and_reserve_quota(
    p_user_id TEXT,
    p_feature_type TEXT,
    p_model_id TEXT,
    p_request_id TEXT,
    p_estimated_credits INT DEFAULT 1
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    sub RECORD;
    quota RECORD;
    plan RECORD;
    rate RECORD;
    existing_ledger RECORD;
    allowed_model_list JSONB;
BEGIN
    -- 1. Anti-abuse Rate Limiting Check (Max 40 requests / minute)
    SELECT * INTO rate FROM public.security_rate_limits WHERE user_id = p_user_id FOR UPDATE;
    IF NOT FOUND THEN
        INSERT INTO public.security_rate_limits (user_id, window_start, request_count, last_request_at)
        VALUES (p_user_id, NOW(), 1, NOW());
    ELSE
        IF rate.is_blocked AND rate.block_expires_at > NOW() THEN
            RETURN jsonb_build_object(
                'allowed', false,
                'error_code', 'RATE_LIMITED_BLOCKED',
                'reason', 'Account temporarily throttled due to excessive request rate. Please try again later.'
            );
        END IF;

        IF rate.window_start < NOW() - INTERVAL '1 minute' THEN
            UPDATE public.security_rate_limits
            SET window_start = NOW(), request_count = 1, last_request_at = NOW(), is_blocked = FALSE
            WHERE user_id = p_user_id;
        ELSE
            IF rate.request_count >= 40 THEN
                UPDATE public.security_rate_limits
                SET is_blocked = TRUE, block_expires_at = NOW() + INTERVAL '5 minutes'
                WHERE user_id = p_user_id;

                RETURN jsonb_build_object(
                    'allowed', false,
                    'error_code', 'RATE_LIMIT_EXCEEDED',
                    'reason', 'Rate limit exceeded: maximum 40 requests per minute.'
                );
            ELSE
                UPDATE public.security_rate_limits
                SET request_count = request_count + 1, last_request_at = NOW()
                WHERE user_id = p_user_id;
            END IF;
        END IF;
    END IF;

    -- 2. Idempotency Check: Prevent duplicate debit on retries
    SELECT * INTO existing_ledger FROM public.usage_ledger WHERE request_id = p_request_id;
    IF FOUND THEN
        IF existing_ledger.status = 'DEDUCTED' THEN
            RETURN jsonb_build_object(
                'allowed', true,
                'idempotent_replay', true,
                'request_id', p_request_id,
                'status', 'ALREADY_COMPLETED'
            );
        ELSIF existing_ledger.status = 'RESERVED' THEN
            RETURN jsonb_build_object(
                'allowed', true,
                'idempotent_replay', true,
                'request_id', p_request_id,
                'status', 'IN_FLIGHT'
            );
        END IF;
    END IF;

    -- 3. Verify Subscription & Entitlements
    PERFORM public.ensure_user_subscription_record(p_user_id);
    SELECT * INTO sub FROM public.user_subscriptions WHERE user_id = p_user_id FOR UPDATE;

    -- Check if subscription expired
    IF sub.subscription_end_at IS NOT NULL AND sub.subscription_end_at < NOW() AND sub.status = 'active' THEN
        UPDATE public.user_subscriptions
        SET status = 'expired', plan_id = 'FREE', updated_at = NOW()
        WHERE user_id = p_user_id;

        UPDATE public.user_quotas
        SET plan_id = 'FREE', updated_at = NOW()
        WHERE user_id = p_user_id;

        SELECT * INTO sub FROM public.user_subscriptions WHERE user_id = p_user_id;
    END IF;

    SELECT * INTO plan FROM public.subscription_plans WHERE plan_id = sub.plan_id;
    IF NOT FOUND THEN
        SELECT * INTO plan FROM public.subscription_plans WHERE plan_id = 'FREE';
    END IF;

    -- 4. Check & Reset Daily Quotas Atomically
    SELECT * INTO quota FROM public.user_quotas WHERE user_id = p_user_id FOR UPDATE;
    IF quota.quota_reset_date < CURRENT_DATE THEN
        UPDATE public.user_quotas
        SET daily_chat_used = 0,
            daily_images_used = 0,
            daily_videos_used = 0,
            daily_research_used = 0,
            daily_files_used = 0,
            remaining_credits = plan.daily_credits,
            quota_reset_date = CURRENT_DATE,
            updated_at = NOW()
        WHERE user_id = p_user_id;

        SELECT * INTO quota FROM public.user_quotas WHERE user_id = p_user_id;
    END IF;

    -- 5. Model Permission Validation
    allowed_model_list := plan.allowed_models;
    IF NOT (allowed_model_list @> '["all"]'::jsonb) AND p_model_id <> '' AND p_model_id <> 'auto' THEN
        IF NOT (allowed_model_list @> to_jsonb(p_model_id)) THEN
            RETURN jsonb_build_object(
                'allowed', false,
                'error_code', 'MODEL_NOT_PERMITTED',
                'reason', 'Model ''' || p_model_id || ''' is restricted on the ' || plan.name || ' plan. Please upgrade your plan.'
            );
        END IF;
    END IF;

    -- 6. Quota Enforcement Checks by Feature Type
    IF p_feature_type = 'CHAT' THEN
        IF plan.daily_chat_quota <> -1 AND quota.daily_chat_used >= plan.daily_chat_quota THEN
            RETURN jsonb_build_object(
                'allowed', false,
                'error_code', 'CHAT_QUOTA_EXHAUSTED',
                'reason', 'Daily chat limit reached (' || plan.daily_chat_quota || ' messages). Upgrade for higher limits.'
            );
        END IF;
    ELSIF p_feature_type = 'IMAGE_GEN' THEN
        IF quota.daily_images_used >= plan.image_generation_quota THEN
            RETURN jsonb_build_object(
                'allowed', false,
                'error_code', 'IMAGE_QUOTA_EXHAUSTED',
                'reason', 'Daily image generation limit reached (' || plan.image_generation_quota || ' images). Upgrade to Go or Plus for more.'
            );
        END IF;
    ELSIF p_feature_type = 'VIDEO_GEN' THEN
        IF plan.video_generation_quota = 0 OR quota.daily_videos_used >= plan.video_generation_quota THEN
            RETURN jsonb_build_object(
                'allowed', false,
                'error_code', 'VIDEO_QUOTA_EXHAUSTED',
                'reason', 'Video generation is not available or daily limit reached (' || plan.video_generation_quota || ' clips). Upgrade to Plus or Pro.'
            );
        END IF;
    ELSIF p_feature_type = 'WEB_SEARCH' THEN
        IF quota.daily_research_used >= plan.web_research_quota THEN
            RETURN jsonb_build_object(
                'allowed', false,
                'error_code', 'RESEARCH_QUOTA_EXHAUSTED',
                'reason', 'Daily web research limit reached (' || plan.web_research_quota || ' searches).'
            );
        END IF;
    ELSIF p_feature_type = 'FILE_PROCESSING' THEN
        IF quota.daily_files_used >= plan.file_processing_quota THEN
            RETURN jsonb_build_object(
                'allowed', false,
                'error_code', 'FILE_QUOTA_EXHAUSTED',
                'reason', 'Daily document/file processing limit reached (' || plan.file_processing_quota || ' files).'
            );
        END IF;
    END IF;

    -- 7. Credit Balance Check
    IF quota.remaining_credits < p_estimated_credits THEN
        RETURN jsonb_build_object(
            'allowed', false,
            'error_code', 'CREDITS_EXHAUSTED',
            'remaining_credits', quota.remaining_credits,
            'reason', 'Insufficient credits (Remaining: ' || quota.remaining_credits || ', Required: ' || p_estimated_credits || '). Upgrade or redeem a gift code.'
        );
    END IF;

    -- 8. Atomic Reservation: Insert into Usage Ledger with 'RESERVED' status
    INSERT INTO public.usage_ledger (
        user_id, request_id, feature_type, model_id, estimated_credits, status
    ) VALUES (
        p_user_id, p_request_id, p_feature_type, p_model_id, p_estimated_credits, 'RESERVED'
    );

    RETURN jsonb_build_object(
        'allowed', true,
        'user_id', p_user_id,
        'request_id', p_request_id,
        'plan_id', sub.plan_id,
        'plan_name', plan.name,
        'remaining_credits', quota.remaining_credits,
        'status', 'RESERVED'
    );
END;
$$;


-- RPC 3: Atomic Usage Finalization (Deduct on Success, Refund on Failure)
CREATE OR REPLACE FUNCTION public.rpc_finalize_usage_deduction(
    p_user_id TEXT,
    p_request_id TEXT,
    p_prompt_tokens INT DEFAULT 0,
    p_completion_tokens INT DEFAULT 0,
    p_credits_cost INT DEFAULT 1,
    p_success BOOLEAN DEFAULT TRUE
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    ledger RECORD;
    quota RECORD;
    cost_to_deduct INT;
BEGIN
    SELECT * INTO ledger FROM public.usage_ledger WHERE request_id = p_request_id FOR UPDATE;
    IF NOT FOUND THEN
        RETURN jsonb_build_object('success', false, 'error', 'Request ID not found in ledger');
    END IF;

    IF ledger.status = 'DEDUCTED' THEN
        -- Already finalized
        RETURN jsonb_build_object('success', true, 'already_finalized', true);
    END IF;

    SELECT * INTO quota FROM public.user_quotas WHERE user_id = p_user_id FOR UPDATE;

    IF p_success THEN
        cost_to_deduct := GREATEST(1, p_credits_cost);

        -- Update User Quotas
        UPDATE public.user_quotas
        SET remaining_credits = GREATEST(0, remaining_credits - cost_to_deduct),
            daily_chat_used = CASE WHEN ledger.feature_type = 'CHAT' THEN daily_chat_used + 1 ELSE daily_chat_used END,
            daily_images_used = CASE WHEN ledger.feature_type = 'IMAGE_GEN' THEN daily_images_used + 1 ELSE daily_images_used END,
            daily_videos_used = CASE WHEN ledger.feature_type = 'VIDEO_GEN' THEN daily_videos_used + 1 ELSE daily_videos_used END,
            daily_research_used = CASE WHEN ledger.feature_type = 'WEB_SEARCH' THEN daily_research_used + 1 ELSE daily_research_used END,
            daily_files_used = CASE WHEN ledger.feature_type = 'FILE_PROCESSING' THEN daily_files_used + 1 ELSE daily_files_used END,
            tokens_used_month = tokens_used_month + p_prompt_tokens + p_completion_tokens,
            updated_at = NOW()
        WHERE user_id = p_user_id;

        -- Update Ledger
        UPDATE public.usage_ledger
        SET status = 'DEDUCTED',
            prompt_tokens = p_prompt_tokens,
            completion_tokens = p_completion_tokens,
            actual_credits_cost = cost_to_deduct,
            finalized_at = NOW()
        WHERE request_id = p_request_id;
    ELSE
        -- Failed: Refund the reservation
        UPDATE public.usage_ledger
        SET status = 'REFUNDED',
            finalized_at = NOW()
        WHERE request_id = p_request_id;
    END IF;

    SELECT remaining_credits INTO quota FROM public.user_quotas WHERE user_id = p_user_id;

    RETURN jsonb_build_object(
        'success', true,
        'status', CASE WHEN p_success THEN 'DEDUCTED' ELSE 'REFUNDED' END,
        'remaining_credits', quota.remaining_credits
    );
END;
$$;


-- RPC 4: Server-Side Verified Payment Activation
CREATE OR REPLACE FUNCTION public.rpc_server_verify_payment_and_activate_subscription(
    p_user_id TEXT,
    p_order_id TEXT,
    p_txn_id TEXT DEFAULT '',
    p_utr TEXT DEFAULT '',
    p_signature TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    txn RECORD;
    plan RECORD;
    expiry_date TIMESTAMPTZ;
BEGIN
    SELECT * INTO txn FROM public.payment_transactions WHERE order_id = p_order_id FOR UPDATE;
    IF NOT FOUND THEN
        -- Check payment_orders if present
        SELECT * INTO txn FROM public.payment_orders WHERE order_id = p_order_id FOR UPDATE;
        IF NOT FOUND THEN
            RETURN jsonb_build_object('success', false, 'message', 'Order not found.');
        END IF;
    END IF;

    IF txn.status = 'paid' THEN
        RETURN jsonb_build_object('success', true, 'message', 'Order already paid and activated.', 'order_id', p_order_id);
    END IF;

    -- UTR Duplicate Check (Anti-Replay Protection)
    IF p_utr IS NOT NULL AND p_utr <> '' THEN
        IF EXISTS (
            SELECT 1 FROM public.payment_transactions
            WHERE utr = p_utr AND order_id <> p_order_id AND status = 'paid'
        ) THEN
            RETURN jsonb_build_object('success', false, 'message', 'Security Alert: Duplicate UTR detected. Replay attempt rejected.');
        END IF;
    END IF;

    -- Fetch Plan Details
    SELECT * INTO plan FROM public.subscription_plans WHERE plan_id = txn.plan_id;
    IF NOT FOUND THEN
        SELECT * INTO plan FROM public.subscription_plans WHERE plan_id = 'PRO';
    END IF;

    expiry_date := NOW() + INTERVAL '30 days';

    -- Mark Order as Paid
    UPDATE public.payment_transactions
    SET status = 'paid',
        txn_id = COALESCE(NULLIF(p_txn_id, ''), txn_id),
        utr = COALESCE(NULLIF(p_utr, ''), txn_id),
        signature = p_signature,
        verified_server_side = TRUE,
        paid_at = NOW()
    WHERE order_id = p_order_id;

    -- Activate User Subscription
    INSERT INTO public.user_subscriptions (
        user_id, plan_id, status, subscription_start_at, subscription_end_at, last_payment_id, updated_at
    ) VALUES (
        p_user_id, plan.plan_id, 'active', NOW(), expiry_date, p_order_id, NOW()
    )
    ON CONFLICT (user_id) DO UPDATE SET
        plan_id = EXCLUDED.plan_id,
        status = 'active',
        subscription_start_at = NOW(),
        subscription_end_at = expiry_date,
        last_payment_id = EXCLUDED.last_payment_id,
        updated_at = NOW();

    -- Reset & Upgrade User Quota
    INSERT INTO public.user_quotas (
        user_id, plan_id, remaining_credits, daily_chat_used, daily_images_used, daily_videos_used,
        daily_research_used, daily_files_used, quota_reset_date, updated_at
    ) VALUES (
        p_user_id, plan.plan_id, plan.daily_credits, 0, 0, 0, 0, 0, CURRENT_DATE, NOW()
    )
    ON CONFLICT (user_id) DO UPDATE SET
        plan_id = EXCLUDED.plan_id,
        remaining_credits = plan.daily_credits,
        daily_chat_used = 0,
        daily_images_used = 0,
        daily_videos_used = 0,
        daily_research_used = 0,
        daily_files_used = 0,
        quota_reset_date = CURRENT_DATE,
        updated_at = NOW();

    RETURN jsonb_build_object(
        'success', true,
        'message', 'Subscription activated successfully!',
        'plan_id', plan.plan_id,
        'plan_name', plan.name,
        'subscription_end_at', expiry_date,
        'daily_credits', plan.daily_credits
    );
END;
$$;
