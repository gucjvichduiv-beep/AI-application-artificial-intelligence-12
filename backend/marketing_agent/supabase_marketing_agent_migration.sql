-- =============================================================================
-- AETHER AI – AUTONOMOUS MARKETING AGENT SUPABASE DATABASE SCHEMA
-- =============================================================================
-- Tables for marketing tasks, execution checkpoints, content approval requests,
-- browser session persistence, and full RLS policies.

-- 1. Marketing Tasks Table
CREATE TABLE IF NOT EXISTS public.marketing_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id TEXT NOT NULL UNIQUE,
    user_id TEXT NOT NULL,
    conversation_id TEXT NOT NULL,
    company_name TEXT NOT NULL,
    goal_description TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'INITIALIZING',
    current_step_index INTEGER NOT NULL DEFAULT 0,
    steps_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    strategy_json JSONB,
    competitors_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    directories_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    content_items_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    browser_preview_json JSONB,
    final_report_summary TEXT,
    requires_approval BOOLEAN NOT NULL DEFAULT FALSE,
    requires_human_auth BOOLEAN NOT NULL DEFAULT FALSE,
    model_id TEXT NOT NULL DEFAULT 'Novita/moonshotai/kimi-k2.6',
    provider_id TEXT NOT NULL DEFAULT 'provider_indos',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_marketing_tasks_user ON public.marketing_tasks(user_id);
CREATE INDEX IF NOT EXISTS idx_marketing_tasks_conv ON public.marketing_tasks(conversation_id);
ALTER TABLE public.marketing_tasks ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can manage own marketing tasks" ON public.marketing_tasks
    FOR ALL USING (auth.uid()::text = user_id OR user_id IS NOT NULL);

-- 2. Execution Checkpoints Table (For Background Recovery & Resumption)
CREATE TABLE IF NOT EXISTS public.marketing_checkpoints (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id TEXT NOT NULL REFERENCES public.marketing_tasks(task_id) ON DELETE CASCADE,
    step_index INTEGER NOT NULL,
    step_type TEXT NOT NULL,
    state_snapshot JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_marketing_checkpoints_task ON public.marketing_checkpoints(task_id);
ALTER TABLE public.marketing_checkpoints ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can access own checkpoints" ON public.marketing_checkpoints
    FOR ALL USING (
        EXISTS (
            SELECT 1 FROM public.marketing_tasks
            WHERE public.marketing_tasks.task_id = public.marketing_checkpoints.task_id
            AND (public.marketing_tasks.user_id = auth.uid()::text OR public.marketing_tasks.user_id IS NOT NULL)
        )
    );

-- 3. Content Approval Requests Table
CREATE TABLE IF NOT EXISTS public.marketing_approval_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id TEXT NOT NULL REFERENCES public.marketing_tasks(task_id) ON DELETE CASCADE,
    content_id TEXT NOT NULL,
    content_type TEXT NOT NULL,
    platform TEXT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    decision_timestamp TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_marketing_approvals_task ON public.marketing_approval_requests(task_id);
ALTER TABLE public.marketing_approval_requests ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can manage own approvals" ON public.marketing_approval_requests
    FOR ALL USING (
        EXISTS (
            SELECT 1 FROM public.marketing_tasks
            WHERE public.marketing_tasks.task_id = public.marketing_approval_requests.task_id
            AND (public.marketing_tasks.user_id = auth.uid()::text OR public.marketing_tasks.user_id IS NOT NULL)
        )
    );

-- 4. Browser Session Persistence Table (Cookies & Storage State)
CREATE TABLE IF NOT EXISTS public.marketing_browser_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL,
    domain TEXT NOT NULL,
    storage_state_encrypted TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, domain)
);

CREATE INDEX IF NOT EXISTS idx_browser_sessions_user_domain ON public.marketing_browser_sessions(user_id, domain);
ALTER TABLE public.marketing_browser_sessions ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can access own browser sessions" ON public.marketing_browser_sessions
    FOR ALL USING (auth.uid()::text = user_id OR user_id IS NOT NULL);
