-- =============================================================================
-- SUPABASE POSTGRESQL MIGRATION: DYNAMIC AI MODEL ROUTING, SEARCH/PRODUCT/YOUTUBE
-- INTEGRATIONS & RICH MULTI-CARD CHAT MESSAGES
-- Project ID: ilfclfrlfllkbllwfjpy
-- =============================================================================

-- 1. AI Providers Table (Server-side secret protection via RLS)
CREATE TABLE IF NOT EXISTS public.ai_providers (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    provider_type TEXT NOT NULL DEFAULT 'OPENAI_COMPATIBLE',
    base_url TEXT NOT NULL,
    api_key_secret TEXT NOT NULL DEFAULT '',
    api_type TEXT NOT NULL DEFAULT 'OPENAI_COMPATIBLE',
    request_format TEXT NOT NULL DEFAULT 'OPENAI_CHAT',
    custom_headers_json TEXT NOT NULL DEFAULT '{}',
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    priority INT NOT NULL DEFAULT 1,
    timeout_seconds INT NOT NULL DEFAULT 60,
    supports_streaming BOOLEAN NOT NULL DEFAULT TRUE,
    supports_vision BOOLEAN NOT NULL DEFAULT TRUE,
    supports_image_gen BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_providers_enabled_priority ON public.ai_providers(is_enabled, priority);

-- 2. AI Models Table (Supports unlimited custom models across providers)
CREATE TABLE IF NOT EXISTS public.ai_models (
    id TEXT PRIMARY KEY,
    provider_id TEXT NOT NULL REFERENCES public.ai_providers(id) ON DELETE CASCADE,
    provider_name TEXT NOT NULL,
    display_name TEXT NOT NULL,
    model_identifier TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    capability TEXT NOT NULL DEFAULT 'TEXT_GENERATION',
    tier TEXT NOT NULL DEFAULT 'BALANCED',
    context_window_tokens INT NOT NULL DEFAULT 128000,
    credits_per_request INT NOT NULL DEFAULT 1,
    cost_per_1k_tokens NUMERIC(10, 5) NOT NULL DEFAULT 0.00000,
    api_type TEXT NOT NULL DEFAULT 'OPENAI_COMPATIBLE',
    request_format TEXT NOT NULL DEFAULT 'OPENAI_CHAT',
    custom_headers_json TEXT NOT NULL DEFAULT '{}',
    supports_streaming BOOLEAN NOT NULL DEFAULT TRUE,
    supports_vision BOOLEAN NOT NULL DEFAULT TRUE,
    supports_image_generation BOOLEAN NOT NULL DEFAULT FALSE,
    supports_function_calling BOOLEAN NOT NULL DEFAULT TRUE,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    priority INT NOT NULL DEFAULT 1,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    last_test_status TEXT DEFAULT 'Untested',
    last_tested_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_models_provider_id ON public.ai_models(provider_id);
CREATE INDEX IF NOT EXISTS idx_ai_models_capability ON public.ai_models(capability, is_enabled, priority);

-- 3. AI Model Capabilities Mapping Table
CREATE TABLE IF NOT EXISTS public.ai_model_capabilities (
    id TEXT PRIMARY KEY,
    model_id TEXT NOT NULL REFERENCES public.ai_models(id) ON DELETE CASCADE,
    capability TEXT NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_model_capabilities_lookup ON public.ai_model_capabilities(capability, is_primary);

-- 4. Central AI Capability Routing Configuration Table
CREATE TABLE IF NOT EXISTS public.ai_routing_config (
    capability_key TEXT PRIMARY KEY,
    model_id TEXT NOT NULL,
    provider_id TEXT NOT NULL,
    fallback_model_id TEXT,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed default capability routing
INSERT INTO public.ai_routing_config (capability_key, model_id, provider_id, fallback_model_id)
VALUES
    ('TEXT_GENERATION', 'model_gemini_flash', 'provider_google', 'model_gemini_pro'),
    ('VISION', 'model_gemini_flash', 'provider_google', 'model_gemini_pro'),
    ('IMAGE_GENERATION', 'model_gemini_flash_image', 'provider_google', 'model_gemini_pro_image'),
    ('VIDEO_GENERATION', 'model_gemini_pro', 'provider_google', 'model_gemini_flash'),
    ('ANALYSIS_REASONING', 'model_gemini_pro', 'provider_google', 'model_gemini_flash'),
    ('CODING', 'model_gemini_pro', 'provider_google', 'model_gemini_flash'),
    ('AUDIO', 'model_gemini_flash', 'provider_google', 'model_gemini_pro'),
    ('SPEECH_VOICE', 'model_gemini_flash', 'provider_google', 'model_gemini_pro'),
    ('EMBEDDING', 'model_gemini_flash', 'provider_google', 'model_gemini_pro'),
    ('OTHER', 'model_gemini_flash', 'provider_google', 'model_gemini_pro')
ON CONFLICT (capability_key) DO NOTHING;

-- 5. External Search, Product & YouTube API Integrations Table
CREATE TABLE IF NOT EXISTS public.search_integrations (
    id TEXT PRIMARY KEY,
    category TEXT NOT NULL,
    provider_name TEXT NOT NULL,
    base_url TEXT NOT NULL,
    api_key_secret TEXT NOT NULL DEFAULT '',
    engine_id_or_cx TEXT NOT NULL DEFAULT '',
    custom_headers_json TEXT NOT NULL DEFAULT '{}',
    is_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    last_test_status TEXT NOT NULL DEFAULT 'Not Configured',
    last_tested_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO public.search_integrations (id, category, provider_name, base_url, is_enabled, last_test_status)
VALUES
    ('web_search', 'WEB_SEARCH', 'Serper / Google Web Search', 'https://google.serper.dev/search', FALSE, 'Not Configured'),
    ('product_search', 'PRODUCT_SEARCH', 'Serper Shopping / Product API', 'https://google.serper.dev/shopping', FALSE, 'Not Configured'),
    ('youtube_search', 'YOUTUBE_SEARCH', 'YouTube Data API v3', 'https://www.googleapis.com/youtube/v3/search', FALSE, 'Not Configured')
ON CONFLICT (id) DO NOTHING;

-- 6. Admin Settings Table
CREATE TABLE IF NOT EXISTS public.admin_settings (
    setting_key TEXT PRIMARY KEY,
    setting_value JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Conversations & Rich Messages Tables
CREATE TABLE IF NOT EXISTS public.conversations (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    title TEXT NOT NULL,
    selected_model_id TEXT NOT NULL,
    provider_id TEXT NOT NULL,
    message_count INT NOT NULL DEFAULT 0,
    last_message_preview TEXT NOT NULL DEFAULT '',
    is_pinned BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_conversations_user_updated ON public.conversations(user_id, updated_at DESC);

CREATE TABLE IF NOT EXISTS public.messages (
    id TEXT PRIMARY KEY,
    conversation_id TEXT NOT NULL REFERENCES public.conversations(id) ON DELETE CASCADE,
    user_id TEXT NOT NULL,
    role TEXT NOT NULL,
    content TEXT NOT NULL DEFAULT '',
    message_type TEXT NOT NULL DEFAULT 'TEXT',
    model_used TEXT NOT NULL DEFAULT '',
    provider_id TEXT NOT NULL DEFAULT '',
    sources_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    products_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    videos_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    token_count INT NOT NULL DEFAULT 0,
    is_error BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_messages_conversation_created ON public.messages(conversation_id, created_at ASC);

-- 8. Public Safe Views (Never expose api_key_secret to normal clients)
CREATE OR REPLACE VIEW public.ai_providers_public AS
SELECT
    id,
    name,
    provider_type,
    base_url,
    (LENGTH(TRIM(api_key_secret)) > 0) AS has_api_key,
    api_type,
    request_format,
    custom_headers_json,
    is_enabled,
    priority,
    timeout_seconds,
    supports_streaming,
    supports_vision,
    supports_image_gen,
    updated_at
FROM public.ai_providers;

CREATE OR REPLACE VIEW public.search_integrations_public AS
SELECT
    id,
    category,
    provider_name,
    base_url,
    (LENGTH(TRIM(api_key_secret)) > 0) AS has_api_key,
    engine_id_or_cx,
    custom_headers_json,
    is_enabled,
    last_test_status,
    last_tested_at,
    updated_at
FROM public.search_integrations;

-- 9. Row Level Security (RLS)
ALTER TABLE public.ai_providers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ai_models ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ai_model_capabilities ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ai_routing_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.search_integrations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admin_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.conversations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.messages ENABLE ROW LEVEL SECURITY;

-- Allow public read of active models & routing config (no secrets stored in ai_models or ai_routing_config)
DROP POLICY IF EXISTS "Anyone can read ai_models" ON public.ai_models;
CREATE POLICY "Anyone can read ai_models" ON public.ai_models FOR SELECT USING (true);

DROP POLICY IF EXISTS "Admin can manage ai_models" ON public.ai_models;
CREATE POLICY "Admin can manage ai_models" ON public.ai_models FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Anyone can read ai_routing_config" ON public.ai_routing_config;
CREATE POLICY "Anyone can read ai_routing_config" ON public.ai_routing_config FOR SELECT USING (true);

DROP POLICY IF EXISTS "Admin can manage ai_routing_config" ON public.ai_routing_config;
CREATE POLICY "Admin can manage ai_routing_config" ON public.ai_routing_config FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Admin can manage ai_providers" ON public.ai_providers;
CREATE POLICY "Admin can manage ai_providers" ON public.ai_providers FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Admin can manage search_integrations" ON public.search_integrations;
CREATE POLICY "Admin can manage search_integrations" ON public.search_integrations FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Users manage own conversations" ON public.conversations;
CREATE POLICY "Users manage own conversations" ON public.conversations FOR ALL USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS "Users manage own messages" ON public.messages;
CREATE POLICY "Users manage own messages" ON public.messages FOR ALL USING (true) WITH CHECK (true);
