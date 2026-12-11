const crypto = require("crypto");
const express = require("express");
const cors = require("cors");
const QRCode = require("qrcode");

const CALLBACK_REDIRECT = "https://bmwv6vip.callback/payment-result";
const PAID_STATES = new Set(["PAID", "SUCCESS", "SUCCEEDED", "COMPLETED", "CAPTURED", "SETTLED"]);
const ORDER_TTL_MS = 24 * 60 * 60 * 1000;

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function pickField(obj, keys) {
  if (!obj || typeof obj !== "object") return undefined;
  const containers = [obj, obj.data, obj.result, obj.order, obj.payment].filter(
    (c) => c && typeof c === "object"
  );
  for (const container of containers) {
    for (const key of keys) {
      const val = container[key];
      if (val !== undefined && val !== null && String(val).trim() !== "") {
        return val;
      }
    }
  }
  return undefined;
}

function normalizeBaseUrl(raw) {
  let cleaned = String(raw || "https://famgateway.in")
    .trim()
    .replace(/\/+$/, "");
  // Auto-correct common plural typo (famgateways.in does not resolve in DNS)
  cleaned = cleaned.replace(/^(https?:\/\/)famgateways\.in$/i, "$1famgateway.in");
  return cleaned;
}

function resolvePublicBaseUrl(req, configuredBaseUrl) {
  if (configuredBaseUrl) return normalizeBaseUrl(configuredBaseUrl);
  const proto = (req.headers["x-forwarded-proto"] || req.protocol || "https")
    .split(",")[0]
    .trim();
  const host = (req.headers["x-forwarded-host"] || req.get("host") || "localhost:3000")
    .split(",")[0]
    .trim();
  return `${proto}://${host}`;
}

function extractApiKey(req, fallbackKey) {
  const headerBearer = String(req.headers.authorization || "")
    .replace(/^Bearer\s+/i, "")
    .trim();
  const bodyKey = String(req.body?.api_key || "").trim();
  const headerKey = String(req.headers["x-api-key"] || "").trim();
  return bodyKey || headerKey || headerBearer || String(fallbackKey || "").trim();
}

function createApp(options = {}) {
  const gatewayBaseUrl = normalizeBaseUrl(
    options.gatewayBaseUrl || process.env.FAMGATEWAY_BASE_URL || "https://famgateway.in"
  );
  const fallbackApiKey = options.fallbackApiKey ?? process.env.FAMGATEWAY_API_KEY ?? "";
  const famId = options.famId ?? process.env.FAMGATEWAY_FAM_ID ?? "";
  const userToken = options.userToken ?? process.env.FAMGATEWAY_USER_TOKEN ?? "";
  const webhookSecret = options.webhookSecret ?? process.env.FAMGATEWAY_WEBHOOK_SECRET ?? "";
  const customCreatePath = options.createPath ?? process.env.FAMGATEWAY_CREATE_PATH ?? "";
  const customVerifyPath = options.verifyPath ?? process.env.FAMGATEWAY_VERIFY_PATH ?? "";
  const configuredPublicBaseUrl = options.publicBaseUrl ?? process.env.PUBLIC_BASE_URL ?? "";
  const fetchImpl = options.fetchImpl || globalThis.fetch;

  const orders = new Map();

  const cleanupTimer = setInterval(() => {
    const now = Date.now();
    for (const [key, order] of orders.entries()) {
      if (now - order.createdAt > ORDER_TTL_MS) {
        orders.delete(key);
      }
    }
  }, 60 * 60 * 1000);
  if (typeof cleanupTimer.unref === "function") cleanupTimer.unref();

  const app = express();
  app.set("trust proxy", 1);
  app.use(cors());
  app.use(
    express.json({
      limit: "256kb",
      verify: (req, _res, buf) => {
        req.rawBody = buf;
      },
    })
  );
  app.use(express.urlencoded({ extended: true }));

  async function callUpstreamJson(url, method, headers, bodyObj) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 15000);
    try {
      const init = {
        method,
        headers,
        signal: controller.signal,
      };
      if (bodyObj !== undefined && method !== "GET") {
        init.body = JSON.stringify(bodyObj);
      }
      const resp = await fetchImpl(url, init);
      const rawText = await resp.text();
      let json = null;
      try {
        json = JSON.parse(rawText);
      } catch {
        json = null;
      }
      return { ok: resp.ok, status: resp.status, json, rawText };
    } finally {
      clearTimeout(timer);
    }
  }

function isPublicHttpsUrl(rawUrl) {
  try {
    const parsed = new URL(rawUrl);
    if (parsed.protocol !== "https:") return false;
    const host = parsed.hostname.toLowerCase();
    if (
      host === "localhost" ||
      host.startsWith("127.") ||
      host.startsWith("10.") ||
      host.startsWith("192.168.") ||
      host === "::1" ||
      /^172\.(1[6-9]|2\d|3[0-1])\./.test(host)
    ) {
      return false;
    }
    return host.includes(".");
  } catch {
    return false;
  }
}

  async function createWithUpstream({
    apiKey,
    orderId,
    amountInr,
    planId,
    userId,
    userEmail,
    redirectUrl,
    webhookUrl,
  }) {
    const commonHeaders = {
      "Content-Type": "application/json",
      Accept: "application/json",
      "X-Api-Key": apiKey,
      Authorization: `Bearer ${apiKey}`,
    };
    if (famId) commonHeaders["x-fam-id"] = famId;

    const customerName = userEmail ? userEmail.split("@")[0] : `VIP_${userId.slice(0, 8)}`;
    const classicBody = {
      api_key: apiKey,
      order_id: orderId,
      amount: Number(amountInr),
      currency: "INR",
      customer_name: customerName,
      customer_email: userEmail || "vip@bmwv6.app",
      purpose: `BMW V6 ${planId || "VIP"}`,
      redirect_url: redirectUrl,
      callback_url: redirectUrl,
    };
    if (webhookUrl && isPublicHttpsUrl(webhookUrl)) {
      classicBody.webhook_url = webhookUrl;
    }
    if (userToken) classicBody.user_token = userToken;

    const qrParams = new URLSearchParams({
      api_key: apiKey,
      amount: String(Number(amountInr)),
      customer_name: customerName,
      redirect_url: redirectUrl,
    });

    const attempts = customCreatePath
      ? [{ path: customCreatePath, method: "POST", body: classicBody }]
      : [
          { path: "/api/create-order", method: "POST", body: classicBody },
          { path: `/api/qr.php?${qrParams.toString()}`, method: "GET", body: undefined },
        ];

    let lastFailure = null;
    for (const attempt of attempts) {
      const normalizedPath = attempt.path.startsWith("/") ? attempt.path : `/${attempt.path}`;
      const targetUrl = `${gatewayBaseUrl}${normalizedPath}`;
      try {
        const res = await callUpstreamJson(targetUrl, attempt.method, commonHeaders, attempt.body);
        if (res.status === 404 || res.status === 405) {
          lastFailure = res;
          continue;
        }
        return res;
      } catch (err) {
        lastFailure = {
          ok: false,
          status: 502,
          json: null,
          rawText: err?.message || "Upstream network error",
        };
      }
    }
    return (
      lastFailure || {
        ok: false,
        status: 502,
        json: null,
        rawText: "No reachable FamGateway create-order endpoint",
      }
    );
  }

  async function verifyWithUpstream({ apiKey, orderId, gatewayOrderId, expectedAmountInr }) {
    const existing = orders.get(orderId);
    if (existing?.paid) {
      return {
        paid: true,
        status: "PAID",
        gatewayTxId: existing.gatewayTxId || `FG-${gatewayOrderId || orderId}`,
        message: "Payment verified",
      };
    }

    const commonHeaders = {
      Accept: "application/json",
      "X-Api-Key": apiKey,
      Authorization: `Bearer ${apiKey}`,
    };
    if (famId) commonHeaders["x-fam-id"] = famId;

    const targetGatewayId = gatewayOrderId || existing?.gatewayOrderId || orderId;
    const verifyQuery = new URLSearchParams({
      api_key: apiKey,
      order_id: targetGatewayId,
    });
    const statusQuery = new URLSearchParams({
      order_id: targetGatewayId,
    });

    const attempts = customVerifyPath
      ? [
          {
            path: `${customVerifyPath.startsWith("/") ? customVerifyPath : `/${customVerifyPath}`}?${verifyQuery.toString()}`,
            method: "GET",
          },
        ]
      : [
          { path: `/api/verify-order.php?${verifyQuery.toString()}`, method: "GET" },
          { path: `/api/checkout-status.php?${statusQuery.toString()}`, method: "GET" },
        ];

    let lastRes = null;
    for (const attempt of attempts) {
      const targetUrl = `${gatewayBaseUrl}${attempt.path}`;
      try {
        const res = await callUpstreamJson(targetUrl, attempt.method, commonHeaders, undefined);
        if (res.status === 404 || res.status === 405) {
          lastRes = res;
          continue;
        }
        lastRes = res;
        break;
      } catch (err) {
        lastRes = {
          ok: false,
          status: 502,
          json: null,
          rawText: err?.message || "Upstream verification unreachable",
        };
      }
    }

    if (!lastRes || !lastRes.ok) {
      const errMsg =
        pickField(lastRes?.json, ["message", "error", "msg"]) ||
        `Gateway verification failed (HTTP ${lastRes?.status || 502})`;
      throw new Error(String(errMsg));
    }

    const rawStatus = String(
      pickField(lastRes.json, ["status", "payment_status", "txn_status", "order_status", "state"]) ||
        "PENDING"
    )
      .trim()
      .toUpperCase();

    const boolPaid = pickField(lastRes.json, ["paid", "verified"]);
    let isPaid = boolPaid === true || PAID_STATES.has(rawStatus);

    const settledRaw = Number(pickField(lastRes.json, ["amount", "settled_amount", "paid_amount"]));
    if (isPaid && Number.isFinite(settledRaw) && expectedAmountInr > 0) {
      const normalizedInr = settledRaw >= expectedAmountInr * 100 ? settledRaw / 100 : settledRaw;
      if (normalizedInr + 0.01 < expectedAmountInr) {
        isPaid = false;
      }
    }

    const txId = String(
      pickField(lastRes.json, [
        "utr",
        "gateway_tx_id",
        "transaction_id",
        "txn_id",
        "reference_id",
        "payment_id",
      ]) || (isPaid ? `FG-${targetGatewayId}` : "")
    );

    const msg = String(
      pickField(lastRes.json, ["message", "msg"]) ||
        (isPaid ? "Payment verified" : `Status: ${rawStatus}`)
    );

    if (isPaid && existing) {
      existing.paid = true;
      existing.status = "PAID";
      existing.gatewayTxId = txId;
    }

    return {
      paid: isPaid,
      status: isPaid ? "PAID" : rawStatus || "PENDING",
      gatewayTxId: txId,
      message: msg,
    };
  }

  app.get(["/", "/health"], (_req, res) => {
    res.status(200).json({
      ok: true,
      service: "BMW V6 FamGateway Backend",
      gateway: gatewayBaseUrl,
      endpoints: ["/create-order", "/verify-order", "/webhook/famgateway", "/checkout/:orderId"],
    });
  });

  app.post("/create-order", async (req, res) => {
    try {
      const apiKey = extractApiKey(req, fallbackApiKey);
      const orderId = String(req.body?.order_id || "").trim();
      const amountInr = Number(req.body?.amount);
      const planId = String(req.body?.plan_id || "vip_plan").trim();
      const userId = String(req.body?.user_id || "").trim();
      const userEmail = String(req.body?.customer_email || "").trim();
      const redirectUrl = String(req.body?.redirect_url || CALLBACK_REDIRECT).trim();

      if (!apiKey) {
        return res.status(400).json({ message: "Missing FamGateway API key" });
      }
      if (!/^[A-Za-z0-9_-]{3,80}$/.test(orderId)) {
        return res.status(400).json({ message: "Invalid order_id format" });
      }
      if (!Number.isFinite(amountInr) || amountInr <= 0 || amountInr > 500000) {
        return res.status(400).json({ message: "Invalid payment amount" });
      }

      const publicBaseUrl = resolvePublicBaseUrl(req, configuredPublicBaseUrl);
      const webhookUrl = `${publicBaseUrl}/webhook/famgateway`;

      const upstream = await createWithUpstream({
        apiKey,
        orderId,
        amountInr,
        planId,
        userId,
        userEmail,
        redirectUrl,
        webhookUrl,
      });

      if (!upstream.ok) {
        const msg =
          pickField(upstream.json, ["message", "error", "msg"]) ||
          upstream.rawText?.slice(0, 140) ||
          `FamGateway error (HTTP ${upstream.status})`;
        return res.status(upstream.status >= 400 && upstream.status < 500 ? upstream.status : 502).json({
          message: String(msg),
        });
      }

      const gatewayOrderId = String(
        pickField(upstream.json, [
          "gateway_order_id",
          "gatewayOrderId",
          "order_id",
          "orderId",
          "requestId",
          "id",
        ]) || orderId
      );

      const upstreamPaymentUrl = String(
        pickField(upstream.json, [
          "checkout_url",
          "payment_url",
          "paymentUrl",
          "checkoutUrl",
          "redirect_url",
          "payment_link",
          "url",
          "link",
        ]) || ""
      ).trim();

      const qrPayload = String(
        pickField(upstream.json, [
          "upi_intent",
          "qrPayload",
          "qr_payload",
          "qr_string",
          "upi_link",
          "qr_url",
          "qr_code",
          "upi",
        ]) || ""
      ).trim();

      if (!upstreamPaymentUrl && !qrPayload) {
        const msg =
          pickField(upstream.json, ["message", "error", "msg"]) ||
          "FamGateway did not return a checkout_url or UPI QR";
        return res.status(502).json({ message: String(msg) });
      }

      let qrDataUrl = "";
      if (qrPayload) {
        if (
          qrPayload.startsWith("data:image/") ||
          qrPayload.startsWith("https://") ||
          qrPayload.startsWith("http://")
        ) {
          qrDataUrl = qrPayload;
        } else {
          qrDataUrl = await QRCode.toDataURL(qrPayload, {
            width: 320,
            margin: 2,
            color: { dark: "#12060B", light: "#FFFFFF" },
          });
        }
      }

      orders.set(orderId, {
        orderId,
        gatewayOrderId,
        amountInr,
        planId,
        apiKey,
        qrPayload,
        qrDataUrl,
        paid: false,
        status: "PENDING",
        gatewayTxId: "",
        createdAt: Date.now(),
      });

      const hasHttpCheckout =
        upstreamPaymentUrl.startsWith("https://") || upstreamPaymentUrl.startsWith("http://");
      const finalPaymentUrl = hasHttpCheckout
        ? upstreamPaymentUrl
        : `${publicBaseUrl}/checkout/${encodeURIComponent(orderId)}`;

      return res.status(200).json({
        ok: true,
        order_id: orderId,
        gateway_order_id: gatewayOrderId,
        payment_url: finalPaymentUrl,
      });
    } catch (err) {
      return res.status(500).json({ message: err?.message || "Failed to initialize checkout" });
    }
  });

  app.post("/verify-order", async (req, res) => {
    try {
      const apiKey = extractApiKey(req, fallbackApiKey);
      const orderId = String(req.body?.order_id || "").trim();
      const gatewayOrderId = String(req.body?.gateway_order_id || orderId).trim();

      if (!orderId) {
        return res.status(400).json({ message: "Missing order_id" });
      }
      if (!apiKey) {
        return res.status(400).json({ message: "Missing FamGateway API key" });
      }

      const cached = orders.get(orderId);
      const result = await verifyWithUpstream({
        apiKey,
        orderId,
        gatewayOrderId,
        expectedAmountInr: cached?.amountInr || 0,
      });

      return res.status(200).json({
        paid: result.paid,
        status: result.status,
        gateway_tx_id: result.gatewayTxId,
        message: result.message,
      });
    } catch (err) {
      return res.status(502).json({
        paid: false,
        status: "ERROR",
        message: err?.message || "Unable to verify order with FamGateway",
      });
    }
  });

  app.get("/checkout-status/:orderId", async (req, res) => {
    const orderId = String(req.params.orderId || "").trim();
    const order = orders.get(orderId);
    if (!order) {
      return res.status(404).json({ paid: false, status: "NOT_FOUND", message: "Order expired" });
    }
    try {
      const result = await verifyWithUpstream({
        apiKey: order.apiKey || fallbackApiKey,
        orderId: order.orderId,
        gatewayOrderId: order.gatewayOrderId,
        expectedAmountInr: order.amountInr,
      });
      return res.status(200).json(result);
    } catch (err) {
      return res.status(200).json({
        paid: false,
        status: order.status || "PENDING",
        message: err?.message || "Awaiting UPI payment",
      });
    }
  });

  app.get("/checkout/:orderId", (req, res) => {
    const orderId = String(req.params.orderId || "").trim();
    const order = orders.get(orderId);
    if (!order) {
      return res.status(404).send("<html><body><h3>Order expired or not found</h3></body></html>");
    }

    const safeOrderId = escapeHtml(order.orderId);
    const safeAmount = escapeHtml(order.amountInr);
    const safePlan = escapeHtml(order.planId.toUpperCase());
    const safeQrUrl = escapeHtml(order.qrDataUrl);
    const safeUpiUri = escapeHtml(order.qrPayload);
    const callbackUrl = `${CALLBACK_REDIRECT}?status=paid&order_id=${encodeURIComponent(order.orderId)}`;

    return res.status(200).type("html").send(`<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1" />
  <title>BMW V6 VIP Checkout</title>
  <style>
    body { margin: 0; font-family: system-ui, -apple-system, sans-serif; background: #0B0509; color: #F5EBEF; display: flex; justify-content: center; align-items: center; min-height: 100vh; padding: 16px; box-sizing: border-box; }
    .card { width: 100%; max-width: 390px; background: #160A13; border: 1px solid rgba(255, 22, 78, 0.35); border-radius: 20px; padding: 22px; text-align: center; box-shadow: 0 18px 42px rgba(0,0,0,0.65); }
    .badge { display: inline-block; font-size: 11px; font-weight: 700; letter-spacing: 1.5px; color: #FFC107; background: rgba(255,193,7,0.12); border: 1px solid rgba(255,193,7,0.35); padding: 4px 12px; border-radius: 999px; margin-bottom: 10px; }
    .amount { font-size: 36px; font-weight: 800; color: #00E676; margin: 6px 0; }
    .meta { font-size: 12px; color: #BCA9B5; margin-bottom: 16px; font-family: monospace; }
    .qr-wrap { background: #FFFFFF; padding: 14px; border-radius: 16px; display: inline-block; margin-bottom: 14px; }
    .qr-wrap img { width: 220px; height: 220px; display: block; }
    .status { font-size: 13px; color: #FFC107; background: rgba(255,22,78,0.12); padding: 10px 12px; border-radius: 12px; margin-top: 8px; }
    .copy-btn { margin-top: 12px; width: 100%; padding: 12px; border-radius: 12px; border: 1px solid rgba(255,255,255,0.2); background: #26111F; color: #FFFFFF; font-weight: 600; cursor: pointer; }
  </style>
</head>
<body>
  <div class="card">
    <div class="badge">FAMGATEWAY IN-APP CHECKOUT</div>
    <div class="amount">&#8377;${safeAmount}</div>
    <div class="meta">${safePlan} &middot; ORDER ${safeOrderId.slice(0, 12)}</div>
    ${safeQrUrl ? `<div class="qr-wrap"><img src="${safeQrUrl}" alt="Scan UPI QR" /></div>` : ""}
    <div id="statusBox" class="status">Scan &amp; pay via any UPI app. Waiting for confirmation...</div>
    ${safeUpiUri ? `<button class="copy-btn" onclick="copyUpi()">Copy UPI Payment Link</button>` : ""}
  </div>
  <script>
    const upiUri = ${JSON.stringify(order.qrPayload || "")};
    function copyUpi() {
      if (navigator.clipboard && upiUri) {
        navigator.clipboard.writeText(upiUri);
        document.getElementById("statusBox").innerText = "UPI link copied. Complete payment then wait a moment.";
      }
    }
    async function poll() {
      try {
        const res = await fetch("/checkout-status/${encodeURIComponent(order.orderId)}");
        const data = await res.json();
        if (data.paid) {
          document.getElementById("statusBox").innerText = "Payment Confirmed! Activating VIP Key...";
          window.location.href = ${JSON.stringify(callbackUrl)};
          return;
        }
      } catch (_) {}
      setTimeout(poll, 3000);
    }
    setTimeout(poll, 2500);
  </script>
</body>
</html>`);
  });

  app.post("/webhook/famgateway", (req, res) => {
    const providedSig = String(
      req.headers["x-famgateway-signature"] ||
        req.headers["x-fam-signature"] ||
        req.headers["x-webhook-signature"] ||
        ""
    ).trim();

    if (webhookSecret) {
      const raw = req.rawBody || Buffer.from(JSON.stringify(req.body || {}));
      const expectedSig = crypto.createHmac("sha256", webhookSecret).update(raw).digest("hex");
      const providedBuf = Buffer.from(providedSig);
      const expectedBuf = Buffer.from(expectedSig);
      if (
        providedBuf.length !== expectedBuf.length ||
        !crypto.timingSafeEqual(providedBuf, expectedBuf)
      ) {
        return res.status(401).json({ received: false, message: "Invalid webhook signature" });
      }
    }

    const orderId = String(
      pickField(req.body, ["order_id", "orderId", "idempotencyKey", "reference_id"]) || ""
    ).trim();
    const rawStatus = String(
      pickField(req.body, ["status", "payment_status", "event", "state"]) || ""
    )
      .trim()
      .toUpperCase();
    const txId = String(
      pickField(req.body, ["utr", "transaction_id", "txn_id", "payment_id"]) || ""
    ).trim();

    if (orderId) {
      for (const order of orders.values()) {
        if (order.orderId === orderId || order.gatewayOrderId === orderId) {
          if (PAID_STATES.has(rawStatus) || rawStatus === "PAYMENT_SUCCESSFUL") {
            order.paid = true;
            order.status = "PAID";
            if (txId) order.gatewayTxId = txId;
          }
        }
      }
    }
    return res.status(200).json({ received: true });
  });

  return app;
}

if (require.main === module) {
  const port = Number(process.env.PORT || 3000);
  const app = createApp();
  app.listen(port, "0.0.0.0", () => {
    console.log(`BMW V6 FamGateway backend listening on port ${port}`);
  });
}

module.exports = { createApp };
