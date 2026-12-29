// =============================================================================
// SUPABASE EDGE FUNCTION: zapupi-create-order
// Endpoint: POST https://<project_ref>.supabase.co/functions/v1/zapupi-create-order
// Creates a unique pending payment order in Supabase and calls ZapUPI Create Order API
// using the server-side ZapUPI API Key stored in `payment_gateway_settings`.
// =============================================================================

import { serve } from "https://deno.land/std@0.192.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.39.0";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

const PLAN_PRICES: Record<string, number> = {
  BASIC: 199,
  PRO: 599,
  CUSTOM: 1999,
};

serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supabaseServiceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const supabase = createClient(supabaseUrl, supabaseServiceKey);

    const body = await req.json();
    const userId = (body.user_id ?? "").trim();
    const planId = (body.plan_id ?? "").trim().toUpperCase();
    const customerMobile = (body.cust_mobile ?? "9999999999").trim();

    if (!userId || !PLAN_PRICES[planId]) {
      return new Response(
        JSON.stringify({ status: "error", message: "Invalid user_id or plan_id" }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    const expectedAmount = PLAN_PRICES[planId];

    // 1. Load ZapUPI settings securely from Supabase
    const { data: gwConfig, error: gwError } = await supabase
      .from("payment_gateway_settings")
      .select("*")
      .eq("id", "zapupi")
      .single();

    if (gwError || !gwConfig || !gwConfig.is_enabled) {
      return new Response(
        JSON.stringify({ status: "error", message: "ZapUPI payment gateway is currently disabled by Admin." }),
        { status: 403, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    const zapApiKey = (gwConfig.api_key_secret || Deno.env.get("ZAPUPI_API_KEY") || "").trim();
    if (!zapApiKey) {
      return new Response(
        JSON.stringify({ status: "error", message: "ZapUPI API Key is not configured in Admin Panel." }),
        { status: 400, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // 2. Generate unique order_id and insert initial PENDING row in Supabase
    const orderId = `ZAP_${Date.now()}_${Math.random().toString(36).substring(2, 8).toUpperCase()}`;

    const { error: insertErr } = await supabase.from("payment_orders").insert({
      order_id: orderId,
      user_id: userId,
      plan_id: planId,
      amount: expectedAmount,
      status: "pending",
      created_at: new Date().toISOString(),
    });

    if (insertErr) {
      return new Response(
        JSON.stringify({ status: "error", message: "Failed to record order in database." }),
        { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
      );
    }

    // 3. Call ZapUPI Create Order API (POST https://pay.zapupi.com/api/create-order)
    const createOrderUrl = gwConfig.create_order_url || "https://pay.zapupi.com/api/create-order";
    const formBody = new URLSearchParams();
    formBody.append("token_key", zapApiKey);
    formBody.append("secret_key", zapApiKey);
    formBody.append("amount", expectedAmount.toString());
    formBody.append("order_id", orderId);
    formBody.append("cust_mobile", customerMobile);
    formBody.append("redirect_url", gwConfig.webhook_url || `${supabaseUrl}/functions/v1/zapupi-webhook`);
    formBody.append("remark", `Bharat AI ${planId} Subscription`);

    const zapResponse = await fetch(createOrderUrl, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: formBody.toString(),
    });

    const zapData = await zapResponse.json();
    const paymentUrl = zapData?.payment_url || zapData?.data?.payment_url || "";

    if (paymentUrl) {
      await supabase
        .from("payment_orders")
        .update({ payment_url: paymentUrl })
        .eq("order_id", orderId);
    }

    return new Response(
      JSON.stringify({
        status: "ok",
        order_id: orderId,
        user_id: userId,
        plan_id: planId,
        amount: expectedAmount,
        order_status: "pending",
        payment_url: paymentUrl,
      }),
      { status: 200, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  } catch (err) {
    return new Response(
      JSON.stringify({ status: "error", message: String(err) }),
      { status: 500, headers: { ...corsHeaders, "Content-Type": "application/json" } }
    );
  }
});
