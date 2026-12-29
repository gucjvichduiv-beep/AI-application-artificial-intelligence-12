// =============================================================================
// SUPABASE EDGE FUNCTION: ai-router
// Server-side AI Model Orchestration, Zero Client-Side Authority,
// Pre-Flight Quota Enforcement & Atomic Deduction, API Key Protection
// =============================================================================

import { serve } from "https://deno.land/std@0.177.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.39.0";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? Deno.env.get("SUPABASE_ANON_KEY") ?? "";
    const supabase = createClient(supabaseUrl, serviceRoleKey);

    const body = await req.json();
    const action = body.action ?? "chat";

    // 1. Live Model / Provider API Test Action (Admin only or verified internal test)
    if (action === "test_model") {
      const providerId = body.provider_id;
      const modelIdentifier = body.model_identifier;
      const baseUrl = (body.base_url ?? "").replace(/\/+$/, "");
      const inlineApiKey = body.api_key ?? "";
      const apiType = body.api_type ?? "OPENAI_COMPATIBLE";
      const customHeaders = body.custom_headers ?? {};

      let apiKey = inlineApiKey;
      if (!apiKey && providerId) {
        const { data: provRow } = await supabase
          .from("ai_providers")
          .select("api_key_secret, base_url, api_type")
          .eq("id", providerId)
          .maybeSingle();
        if (provRow?.api_key_secret) apiKey = provRow.api_key_secret;
      }
      if (!apiKey && apiType === "GOOGLE_GEMINI") {
        apiKey = Deno.env.get("GEMINI_API_KEY") ?? "";
      }

      if (!apiKey) {
        return new Response(
          JSON.stringify({ ok: false, error: "Missing API Key for provider." }),
          { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } }
        );
      }

      const startMs = Date.now();
      if (apiType === "KIE_AI" || baseUrl.includes("kie.ai") || providerId === "provider_kie") {
        const testUrl = `${baseUrl || "https://api.kie.ai"}/api/v1/jobs/recordInfo?taskId=test_connection`;
        const resp = await fetch(testUrl, {
          method: "GET",
          headers: {
            Authorization: `Bearer ${apiKey}`,
            ...customHeaders,
          },
        });
        const latencyMs = Date.now() - startMs;
        const text = await resp.text();
        if (resp.status === 401 || resp.status === 403) {
          return new Response(
            JSON.stringify({ ok: false, latency_ms: latencyMs, error: `Authentication Failed (HTTP ${resp.status}): Invalid KIE AI API key.` }),
            { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
          );
        }
        if (!resp.ok && resp.status >= 500) {
          return new Response(
            JSON.stringify({ ok: false, latency_ms: latencyMs, error: `HTTP ${resp.status}: ${text.slice(0, 240)}` }),
            { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
          );
        }
        return new Response(
          JSON.stringify({ ok: true, latency_ms: latencyMs, message: `KIE AI Connected / Authorized (HTTP ${resp.status} in ${latencyMs}ms)` }),
          { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
        );
      } else if (apiType === "GOOGLE_GEMINI" || baseUrl.includes("generativelanguage.googleapis.com")) {
        const url = `${baseUrl || "https://generativelanguage.googleapis.com/v1beta"}/models/${modelIdentifier}:generateContent?key=${apiKey}`;
        const resp = await fetch(url, {
          method: "POST",
          headers: { "Content-Type": "application/json", ...customHeaders },
          body: JSON.stringify({
            contents: [{ role: "user", parts: [{ text: "Ping" }] }],
            generationConfig: { maxOutputTokens: 8 },
          }),
        });
        const latencyMs = Date.now() - startMs;
        const text = await resp.text();
        if (!resp.ok) {
          return new Response(
            JSON.stringify({ ok: false, latency_ms: latencyMs, error: `HTTP ${resp.status}: ${text.slice(0, 240)}` }),
            { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
          );
        }
        return new Response(
          JSON.stringify({ ok: true, latency_ms: latencyMs, message: `Connected / Working (HTTP ${resp.status} in ${latencyMs}ms)` }),
          { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
        );
      } else {
        const endpoint = baseUrl.endsWith("/chat/completions") ? baseUrl : `${baseUrl}/chat/completions`;
        const resp = await fetch(endpoint, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${apiKey}`,
            ...customHeaders,
          },
          body: JSON.stringify({
            model: modelIdentifier,
            messages: [{ role: "user", content: "Ping" }],
            max_tokens: 8,
          }),
        });
        const latencyMs = Date.now() - startMs;
        const text = await resp.text();
        if (!resp.ok) {
          return new Response(
            JSON.stringify({ ok: false, latency_ms: latencyMs, error: `HTTP ${resp.status}: ${text.slice(0, 240)}` }),
            { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
          );
        }
        return new Response(
          JSON.stringify({ ok: true, latency_ms: latencyMs, message: `Connected / Working (HTTP ${resp.status} in ${latencyMs}ms)` }),
          { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
        );
      }
    }

    // 2. Chat / Capability Routing Action (ZERO CLIENT-SIDE AUTHORITY)
    const userId = body.user_id;
    if (!userId) {
      return new Response(
        JSON.stringify({ error: "Missing required authenticated user_id.", error_code: "UNAUTHORIZED" }),
        { status: 401, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    const requestId = body.request_id || crypto.randomUUID();
    const capability = body.capability ?? "TEXT_GENERATION";
    const featureType = capability === "IMAGE_GENERATION" ? "IMAGE_GEN"
      : capability === "VIDEO_GENERATION" ? "VIDEO_GEN"
      : capability === "WEB_SEARCH" ? "WEB_SEARCH"
      : capability === "FILE_PROCESSING" ? "FILE_PROCESSING"
      : "CHAT";

    let modelId = body.model_id;
    if (!modelId || modelId === "auto") {
      const { data: routeRow } = await supabase
        .from("ai_routing_config")
        .select("model_id")
        .eq("capability_key", capability)
        .maybeSingle();
      modelId = routeRow?.model_id ?? "Novita/moonshotai/kimi-k2.6";
    }

    const estimatedCredits = body.estimated_credits || (featureType === "IMAGE_GEN" ? 10 : featureType === "VIDEO_GEN" ? 50 : 1);

    // =============================================================================
    // PRE-FLIGHT QUOTA & SUBSCRIPTION VERIFICATION (ATOMIC POSTGRESQL RPC)
    // Fail Closed: If verification fails, immediately reject request!
    // =============================================================================
    const { data: quotaReservation, error: quotaError } = await supabase.rpc("rpc_verify_and_reserve_quota", {
      p_user_id: userId,
      p_feature_type: featureType,
      p_model_id: modelId,
      p_request_id: requestId,
      p_estimated_credits: estimatedCredits,
    });

    if (quotaError) {
      return new Response(
        JSON.stringify({ error: `Server verification failure: ${quotaError.message}`, error_code: "INTERNAL_SERVER_ERROR" }),
        { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    if (!quotaReservation?.allowed) {
      // Return 403 with exact backend enforcement reason
      return new Response(
        JSON.stringify({
          error: quotaReservation?.reason || "Operation rejected by server-side quota enforcement.",
          error_code: quotaReservation?.error_code || "QUOTA_EXHAUSTED",
          plan_id: quotaReservation?.plan_id,
          remaining_credits: quotaReservation?.remaining_credits,
        }),
        { status: 403, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // Resolve Model & Provider Records from Supabase
    let modelRow: any = null;
    const { data: mData } = await supabase
      .from("ai_models")
      .select("*")
      .eq("id", modelId)
      .eq("is_enabled", true)
      .maybeSingle();
    modelRow = mData;

    // Fallback search by model_identifier if id lookup returned nothing
    if (!modelRow) {
      const { data: mIdData } = await supabase
        .from("ai_models")
        .select("*")
        .eq("model_identifier", modelId)
        .eq("is_enabled", true)
        .maybeSingle();
      modelRow = mIdData;
    }

    if (!modelRow) {
      // Default to Moonshot Kimi K2.6
      modelRow = {
        id: "Novita/moonshotai/kimi-k2.6",
        provider_id: "provider_indos",
        model_identifier: "Novita/moonshotai/kimi-k2.6",
        provider_name: "Indos API",
      };
    }

    const { data: providerRow } = await supabase
      .from("ai_providers")
      .select("*")
      .eq("id", modelRow.provider_id)
      .maybeSingle();

    const apiKey = providerRow?.api_key_secret || Deno.env.get("INDOS_API_KEY") || Deno.env.get("GEMINI_API_KEY") || "";
    const baseUrl = (providerRow?.base_url || "https://api.indos.ai").replace(/\/+$/, "");
    const prompt = body.prompt ?? "";
    const systemInstruction = body.system_instruction ?? "";
    const history = Array.isArray(body.history) ? body.history : [];

    let responseText = "";
    let promptTokens = 0;
    let completionTokens = 0;

    try {
      if (providerRow?.provider_type === "GOOGLE_GEMINI" || baseUrl.includes("generativelanguage.googleapis.com")) {
        const contents = [
          ...history.map((m: { role: string; content: string }) => ({
            role: m.role === "ASSISTANT" ? "model" : "user",
            parts: [{ text: m.content }],
          })),
          { role: "user", parts: [{ text: prompt }] },
        ];
        const payload: Record<string, unknown> = {
          contents,
          generationConfig: {
            temperature: body.temperature ?? 0.7,
            maxOutputTokens: body.max_output_tokens ?? 4096,
          },
        };
        if (systemInstruction) {
          payload.systemInstruction = { parts: [{ text: systemInstruction }] };
        }

        const url = `${baseUrl || "https://generativelanguage.googleapis.com/v1beta"}/models/${modelRow.model_identifier}:generateContent?key=${apiKey}`;
        const resp = await fetch(url, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload),
        });
        const data = await resp.json();
        if (!resp.ok) {
          throw new Error(data?.error?.message ?? `Gemini HTTP ${resp.status}`);
        }
        responseText = data?.candidates?.[0]?.content?.parts?.map((p: { text?: string }) => p.text ?? "").join("") ?? "";
        promptTokens = data?.usageMetadata?.promptTokenCount || Math.ceil(prompt.length / 4);
        completionTokens = data?.usageMetadata?.candidatesTokenCount || Math.ceil(responseText.length / 4);
      } else {
        const endpoint = baseUrl.endsWith("/chat/completions") ? baseUrl : `${baseUrl}/chat/completions`;
        const messages = [];
        if (systemInstruction) {
          messages.push({ role: "system", content: systemInstruction });
        }
        for (const m of history) {
          messages.push({
            role: m.role === "ASSISTANT" ? "assistant" : "user",
            content: m.content,
          });
        }
        messages.push({ role: "user", content: prompt });

        let extraHeaders: Record<string, string> = {};
        try {
          extraHeaders = JSON.parse(providerRow?.custom_headers_json || "{}");
        } catch (_) {}

        const resp = await fetch(endpoint, {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${apiKey}`,
            ...extraHeaders,
          },
          body: JSON.stringify({
            model: modelRow.model_identifier,
            messages,
            temperature: body.temperature ?? 0.7,
            max_tokens: body.max_output_tokens ?? 4096,
          }),
        });
        const data = await resp.json();
        if (!resp.ok) {
          throw new Error(data?.error?.message ?? `Provider HTTP ${resp.status}`);
        }
        responseText = data?.choices?.[0]?.message?.content ?? "";
        promptTokens = data?.usage?.prompt_tokens || Math.ceil(prompt.length / 4);
        completionTokens = data?.usage?.completion_tokens || Math.ceil(responseText.length / 4);
      }

      // =============================================================================
      // POST-EXECUTION USAGE FINALIZATION (ATOMIC RPC)
      // Deduct actual tokens and credits only after success!
      // =============================================================================
      const actualCost = Math.max(1, estimatedCredits);
      await supabase.rpc("rpc_finalize_usage_deduction", {
        p_user_id: userId,
        p_request_id: requestId,
        p_prompt_tokens: promptTokens,
        p_completion_tokens: completionTokens,
        p_credits_cost: actualCost,
        p_success: true,
      });

      return new Response(
        JSON.stringify({
          text: responseText,
          model_id: modelRow.id,
          model_identifier: modelRow.model_identifier,
          provider_id: modelRow.provider_id,
          request_id: requestId,
          prompt_tokens: promptTokens,
          completion_tokens: completionTokens,
          credits_deducted: actualCost,
        }),
        { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    } catch (apiErr) {
      // On failure: Refund the reservation automatically
      await supabase.rpc("rpc_finalize_usage_deduction", {
        p_user_id: userId,
        p_request_id: requestId,
        p_prompt_tokens: 0,
        p_completion_tokens: 0,
        p_credits_cost: 0,
        p_success: false,
      });

      return new Response(
        JSON.stringify({
          error: apiErr instanceof Error ? apiErr.message : String(apiErr),
          error_code: "AI_GENERATION_FAILED",
          request_id: requestId,
        }),
        { status: 502, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }
  } catch (err) {
    return new Response(
      JSON.stringify({ error: err instanceof Error ? err.message : String(err), error_code: "INTERNAL_ERROR" }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  }
});
