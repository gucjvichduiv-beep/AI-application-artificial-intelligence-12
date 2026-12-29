// =============================================================================
// SUPABASE EDGE FUNCTION: zapupi-webhook
// Endpoint: POST https://<project_ref>.supabase.co/functions/v1/zapupi-webhook
// Authoritative Backend Webhook for ZapUPI Payment Confirmation & Subscription Activation
// =============================================================================

import { serve } from "https://deno.land/std@0.192.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.39.0";

serve(async (req: Request) => {
  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supabaseServiceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const supabase = createClient(supabaseUrl, supabaseServiceKey);

    // Parse webhook payload (supports both JSON and application/x-www-form-urlencoded)
    const contentType = req.headers.get("content-type") || "";
    let payload: Record<string, unknown> = {};
    if (contentType.includes("application/json")) {
      payload = await req.json();
    } else {
      const text = await req.text();
      const params = new URLSearchParams(text);
      params.forEach((v, k) => {
        payload[k] = v;
      });
    }

    const orderId = String(payload.order_id ?? payload.orderId ?? "").trim();
    const webhookTxnId = String(payload.txn_id ?? payload.txnId ?? "").trim();
    const webhookUtr = String(payload.utr ?? payload.cust_ref ?? "").trim();

    if (!orderId) {
      return new Response(JSON.stringify({ status: "error", message: "Missing order_id" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 1 & 2. Find the order by order_id and verify it exists
    const { data: order, error: orderErr } = await supabase
      .from("payment_orders")
      .select("*")
      .eq("order_id", orderId)
      .single();

    if (orderErr || !order) {
      await supabase
        .from("payment_gateway_settings")
        .update({
          last_webhook_received_at: new Date().toISOString(),
          last_error: `Webhook order_id not found: ${orderId}`,
          updated_at: new Date().toISOString(),
        })
        .eq("id", "zapupi");

      return new Response(JSON.stringify({ status: "error", message: "Order not found" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 8. Prevent duplicate processing: If already paid, NEVER activate twice
    if (order.status === "paid") {
      return new Response(JSON.stringify({ status: "ok" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 3. Verify the user exists
    if (!order.user_id) {
      return new Response(JSON.stringify({ status: "error", message: "Invalid order user" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }

    // Load ZapUPI gateway credentials from Supabase
    const { data: gwConfig } = await supabase
      .from("payment_gateway_settings")
      .select("*")
      .eq("id", "zapupi")
      .single();

    const zapApiKey = (gwConfig?.api_key_secret || Deno.env.get("ZAPUPI_API_KEY") || "").trim();
    const orderStatusUrl = gwConfig?.order_status_url || "https://pay.zapupi.com/api/order-status";

    // 5. Call ZapUPI Order Status API to independently verify payment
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
      statusJson?.status ?? statusJson?.data?.status ?? statusJson?.txn_status ?? ""
    ).trim();
    const verifiedAmount = Number(
      statusJson?.amount ?? statusJson?.data?.amount ?? payload.amount ?? 0
    );
    const finalTxnId = String(
      statusJson?.txn_id ?? statusJson?.data?.txn_id ?? webhookTxnId
    ).trim();
    const finalUtr = String(statusJson?.utr ?? statusJson?.data?.utr ?? webhookUtr).trim();

    // 6. Confirm final status is Success
    if (apiStatus.toLowerCase() !== "success") {
      await supabase
        .from("payment_gateway_settings")
        .update({
          last_webhook_received_at: new Date().toISOString(),
          last_payment_status: apiStatus || "Failed",
          last_txn_id: finalTxnId,
          last_utr: finalUtr,
          last_error: `ZapUPI order-status returned non-success: ${apiStatus}`,
          updated_at: new Date().toISOString(),
        })
        .eq("id", "zapupi");

      return new Response(
        JSON.stringify({ status: "error", message: `Order status is ${apiStatus}` }),
        { status: 400, headers: { "Content-Type": "application/json" } }
      );
    }

    // 4, 7, 8, 9, 10, 11, 12. Atomically verify amount, prevent duplicate processing,
    // mark order as paid, activate subscription, set start/end dates, and update Supabase
    const { data: rpcResult, error: rpcError } = await supabase.rpc(
      "activate_subscription_from_verified_webhook",
      {
        p_order_id: orderId,
        p_verified_amount: verifiedAmount,
        p_txn_id: finalTxnId,
        p_utr: finalUtr,
      }
    );

    if (rpcError || rpcResult?.status !== "ok") {
      return new Response(
        JSON.stringify({ status: "error", message: rpcResult?.message || String(rpcError) }),
        { status: 400, headers: { "Content-Type": "application/json" } }
      );
    }

    // 13. Return HTTP 200 with {"status":"ok"}
    return new Response(JSON.stringify({ status: "ok" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ status: "error", message: String(err) }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }
});
