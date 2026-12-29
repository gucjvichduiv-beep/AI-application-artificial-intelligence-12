// =============================================================================
// SUPABASE EDGE FUNCTION: zapupi-order-status
// Endpoint: POST https://<project_ref>.supabase.co/functions/v1/zapupi-order-status
// Verifies a pending order with ZapUPI Order Status API on behalf of the backend
// and returns the authoritative subscription state from Supabase.
// =============================================================================

import { serve } from "https://deno.land/std@0.192.0/http/server.ts";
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
    const supabaseServiceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const supabase = createClient(supabaseUrl, supabaseServiceKey);

    const body = await req.json();
    const orderId = String(body.order_id ?? "").trim();
    const userId = String(body.user_id ?? "").trim();

    if (orderId) {
      const { data: order } = await supabase
        .from("payment_orders")
        .select("*")
        .eq("order_id", orderId)
        .single();

      // If order is still pending, check ZapUPI Order Status API server-side
      if (order && order.status === "pending") {
        const { data: gwConfig } = await supabase
          .from("payment_gateway_settings")
          .select("*")
          .eq("id", "zapupi")
          .single();

        const zapApiKey = (gwConfig?.api_key_secret || Deno.env.get("ZAPUPI_API_KEY") || "").trim();
        const orderStatusUrl = gwConfig?.order_status_url || "https://pay.zapupi.com/api/order-status";

        if (zapApiKey) {
          const statusParams = new URLSearchParams();
          statusParams.append("token_key", zapApiKey);
          statusParams.append("secret_key", zapApiKey);
          statusParams.append("order_id", orderId);

          const statusResp = await fetch(orderStatusUrl, {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body: statusParams.toString(),
          });

          const statusJson = await statusResp.json();
          const apiStatus = String(
            statusJson?.status ?? statusJson?.data?.status ?? ""
          ).trim();
          const verifiedAmount = Number(
            statusJson?.amount ?? statusJson?.data?.amount ?? 0
          );
          const txnId = String(statusJson?.txn_id ?? statusJson?.data?.txn_id ?? "").trim();
          const utr = String(statusJson?.utr ?? statusJson?.data?.utr ?? "").trim();

          if (apiStatus.toLowerCase() === "success") {
            await supabase.rpc("activate_subscription_from_verified_webhook", {
              p_order_id: orderId,
              p_verified_amount: verifiedAmount,
              p_txn_id: txnId,
              p_utr: utr,
            });
          }
        }
      }
    }

    const { data: sub } = await supabase
      .from("user_subscriptions")
      .select("*")
      .eq("user_id", userId)
      .single();

    const { data: latestOrder } = orderId
      ? await supabase.from("payment_orders").select("*").eq("order_id", orderId).single()
      : await supabase
          .from("payment_orders")
          .select("*")
          .eq("user_id", userId)
          .order("created_at", { ascending: false })
          .limit(1)
          .single();

    return new Response(
      JSON.stringify({
        status: "ok",
        order: latestOrder ?? null,
        subscription: sub ?? null,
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
