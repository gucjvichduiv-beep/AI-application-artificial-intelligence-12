-- ============================================================================
-- INDIA DPDP ACT 2023 & DPDP RULES 2025 COMPREHENSIVE SUPABASE POSTGRESQL SCHEMA
-- Row Level Security (RLS), Foreign Keys, Server-Side Constraints, and Audit Trails
-- ============================================================================

-- 1. USER PROFILES
CREATE TABLE IF NOT EXISTS public.user_profiles (
    user_id TEXT PRIMARY KEY,
    email TEXT NOT NULL UNIQUE,
    display_name TEXT NOT NULL,
    role TEXT NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN', 'SUPER_ADMIN')),
    date_of_birth DATE,
    age INT CHECK (age >= 0 AND age <= 130),
    is_minor BOOLEAN NOT NULL DEFAULT FALSE,
    tracking_disabled BOOLEAN NOT NULL DEFAULT TRUE,
    targeted_ads_disabled BOOLEAN NOT NULL DEFAULT TRUE,
    child_protection_guardrails BOOLEAN NOT NULL DEFAULT FALSE,
    dpdp_consent_active BOOLEAN NOT NULL DEFAULT TRUE,
    dpdp_consent_given_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    nominee_name TEXT,
    nominee_contact TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. USER AGE VERIFICATION
CREATE TABLE IF NOT EXISTS public.user_age_verification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL REFERENCES public.user_profiles(user_id) ON DELETE CASCADE,
    declared_dob DATE NOT NULL,
    calculated_age INT NOT NULL CHECK (calculated_age >= 0),
    is_minor BOOLEAN NOT NULL,
    verification_method TEXT NOT NULL DEFAULT 'DOB_DECLARATION' CHECK (verification_method IN ('DOB_DECLARATION', 'GOVT_ID', 'DIGILOCKER_TOKEN')),
    is_verified BOOLEAN NOT NULL DEFAULT TRUE,
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    client_ip_hash TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. USER CONSENTS (Itemized Section 5 & 6 Records)
CREATE TABLE IF NOT EXISTS public.user_consents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT NOT NULL REFERENCES public.user_profiles(user_id) ON DELETE CASCADE,
    policy_version TEXT NOT NULL DEFAULT 'DPDP-2023-V2.5',
    scope_id TEXT NOT NULL,
    scope_title TEXT NOT NULL,
    purpose TEXT NOT NULL,
    is_mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    is_granted BOOLEAN NOT NULL DEFAULT TRUE,
    third_parties_disclosed JSONB DEFAULT '["Indos.tech (openai/gpt-5.6-luna)", "Kie.ai (Multimedia API)"]'::jsonb,
    consent_status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (consent_status IN ('ACTIVE', 'WITHDRAWN', 'PENDING')),
    granted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    withdrawn_at TIMESTAMPTZ,
    ip_signature TEXT NOT NULL DEFAULT 'keystore_signed'
);

-- 4. PARENTAL CONSENTS (Section 9 & DPDP Rule 10 Verifiable Parental Consent)
CREATE TABLE IF NOT EXISTS public.parental_consents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    child_user_id TEXT NOT NULL REFERENCES public.user_profiles(user_id) ON DELETE CASCADE,
    parent_full_name TEXT NOT NULL,
    parent_email TEXT,
    parent_phone TEXT,
    relationship TEXT NOT NULL DEFAULT 'Parent' CHECK (relationship IN ('Parent', 'Legal Guardian')),
    verification_method TEXT NOT NULL DEFAULT 'OTP_VERIFIED' CHECK (verification_method IN ('OTP_VERIFIED', 'DIGILOCKER', 'GOVT_ID_TOKEN')),
    verification_reference_id TEXT NOT NULL UNIQUE,
    statutory_adult_declaration_accepted BOOLEAN NOT NULL DEFAULT TRUE,
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at TIMESTAMPTZ,
    withdrawn_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. POLICY VERSIONS (Notice & Governance Management)
CREATE TABLE IF NOT EXISTS public.policy_versions (
    id TEXT PRIMARY KEY,
    document_type TEXT NOT NULL CHECK (document_type IN ('PRIVACY_POLICY', 'TERMS_AND_CONDITIONS', 'DPDP_NOTICE')),
    version_string TEXT NOT NULL,
    effective_date DATE NOT NULL,
    summary_of_changes TEXT NOT NULL,
    dpo_name TEXT NOT NULL DEFAULT 'Ms. Ananya Sharma',
    dpo_email TEXT NOT NULL DEFAULT 'grievance@aether.ai',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. PRIVACY REQUESTS (Data Principal Rights Sections 11–14)
CREATE TABLE IF NOT EXISTS public.privacy_requests (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES public.user_profiles(user_id) ON DELETE CASCADE,
    user_email TEXT NOT NULL,
    request_type TEXT NOT NULL CHECK (request_type IN ('ACCESS_SUMMARY', 'CORRECTION', 'ERASURE', 'NOMINATION')),
    details TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'UNDER_REVIEW', 'FULFILLED', 'REJECTED')),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolution_notes TEXT,
    resolved_at TIMESTAMPTZ,
    resolved_by TEXT
);

-- 7. DATA DELETION REQUESTS (Right to Erasure Section 12)
CREATE TABLE IF NOT EXISTS public.data_deletion_requests (
    id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL REFERENCES public.user_profiles(user_id) ON DELETE CASCADE,
    user_email TEXT NOT NULL,
    reason TEXT NOT NULL DEFAULT 'Statutory Right to Erasure under Section 12 DPDP Act 2023',
    status TEXT NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED')),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 8. SECURITY AUDIT LOGS (Compliance & Integrity)
CREATE TABLE IF NOT EXISTS public.security_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id TEXT,
    event_type TEXT NOT NULL,
    description TEXT NOT NULL,
    severity TEXT NOT NULL DEFAULT 'INFO' CHECK (severity IN ('INFO', 'WARN', 'ERROR', 'CRITICAL')),
    ip_hash TEXT,
    timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. DATA BREACH INCIDENTS (Section 8(6) Incident Response Management)
CREATE TABLE IF NOT EXISTS public.data_breach_incidents (
    incident_id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    severity TEXT NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    affected_scope TEXT NOT NULL,
    detected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status TEXT NOT NULL DEFAULT 'CONTAINED' CHECK (status IN ('DETECTED', 'CONTAINED', 'RESOLVED')),
    notified_to_board BOOLEAN NOT NULL DEFAULT FALSE,
    notified_to_users BOOLEAN NOT NULL DEFAULT FALSE,
    remediation_summary TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indices for rapid querying & lookup
CREATE INDEX IF NOT EXISTS idx_user_consents_user ON public.user_consents(user_id);
CREATE INDEX IF NOT EXISTS idx_parental_consents_child ON public.parental_consents(child_user_id);
CREATE INDEX IF NOT EXISTS idx_privacy_requests_user ON public.privacy_requests(user_id);
CREATE INDEX IF NOT EXISTS idx_security_audit_logs_time ON public.security_audit_logs(timestamp DESC);

-- ============================================================================
-- ROW LEVEL SECURITY (RLS) POLICIES
-- ============================================================================

ALTER TABLE public.user_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_age_verification ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_consents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parental_consents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.policy_versions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.privacy_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.data_deletion_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.security_audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.data_breach_incidents ENABLE ROW LEVEL SECURITY;

-- 1. User Profiles RLS
CREATE POLICY "Users can view own profile" ON public.user_profiles
    FOR SELECT USING (auth.uid()::text = user_id);

CREATE POLICY "Users can update own profile" ON public.user_profiles
    FOR UPDATE USING (auth.uid()::text = user_id)
    WITH CHECK (auth.uid()::text = user_id);

CREATE POLICY "Users can insert own profile" ON public.user_profiles
    FOR INSERT WITH CHECK (auth.uid()::text = user_id);

-- 2. Age Verification RLS
CREATE POLICY "Users can view own age verification" ON public.user_age_verification
    FOR SELECT USING (auth.uid()::text = user_id);

CREATE POLICY "Users can insert own age verification" ON public.user_age_verification
    FOR INSERT WITH CHECK (auth.uid()::text = user_id);

-- 3. User Consents RLS
CREATE POLICY "Users can view own consent records" ON public.user_consents
    FOR SELECT USING (auth.uid()::text = user_id);

CREATE POLICY "Users can insert own consent records" ON public.user_consents
    FOR INSERT WITH CHECK (auth.uid()::text = user_id);

-- 4. Parental Consents RLS
CREATE POLICY "Users can view own parental consent" ON public.parental_consents
    FOR SELECT USING (auth.uid()::text = child_user_id);

CREATE POLICY "Users can insert parental consent" ON public.parental_consents
    FOR INSERT WITH CHECK (auth.uid()::text = child_user_id);

-- 5. Policy Versions RLS (Public Read-Only)
CREATE POLICY "Anyone can view active policy versions" ON public.policy_versions
    FOR SELECT USING (is_active = true);

-- 6. Privacy Requests RLS
CREATE POLICY "Users can view own privacy requests" ON public.privacy_requests
    FOR SELECT USING (auth.uid()::text = user_id);

CREATE POLICY "Users can submit privacy requests" ON public.privacy_requests
    FOR INSERT WITH CHECK (auth.uid()::text = user_id);

-- 7. Data Deletion Requests RLS
CREATE POLICY "Users can view own data deletion requests" ON public.data_deletion_requests
    FOR SELECT USING (auth.uid()::text = user_id);

CREATE POLICY "Users can submit data deletion requests" ON public.data_deletion_requests
    FOR INSERT WITH CHECK (auth.uid()::text = user_id);

-- 8. Audit Logs & Breach Incidents RLS (Admin Only / Service Role)
CREATE POLICY "Only admins view audit logs" ON public.security_audit_logs
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.user_profiles
            WHERE user_id = auth.uid()::text AND role IN ('ADMIN', 'SUPER_ADMIN')
        )
    );

CREATE POLICY "Only admins view breach incidents" ON public.data_breach_incidents
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.user_profiles
            WHERE user_id = auth.uid()::text AND role IN ('ADMIN', 'SUPER_ADMIN')
        )
    );
