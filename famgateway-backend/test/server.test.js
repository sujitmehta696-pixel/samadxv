const test = require("node:test");
const assert = require("node:assert/strict");
const crypto = require("node:crypto");
const { createApp } = require("../server");

function listenApp(app) {
  return new Promise((resolve) => {
    const server = app.listen(0, "127.0.0.1", () => {
      const addr = server.address();
      resolve({ server, baseUrl: `http://127.0.0.1:${addr.port}` });
    });
  });
}

test("GET /health normalizes famgateways.in typo to https://famgateway.in", async () => {
  const app = createApp({ gatewayBaseUrl: "https://famgateways.in" });
  const { server, baseUrl } = await listenApp(app);
  try {
    const res = await fetch(`${baseUrl}/health`);
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.ok, true);
    assert.equal(body.gateway, "https://famgateway.in");
  } finally {
    server.close();
  }
});

test("POST /create-order rejects missing API key without calling upstream", async () => {
  const app = createApp({
    fetchImpl: async () => {
      throw new Error("Should not reach upstream");
    },
  });
  const { server, baseUrl } = await listenApp(app);
  try {
    const res = await fetch(`${baseUrl}/create-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ order_id: "ord_123", amount: 99 }),
    });
    assert.equal(res.status, 400);
    const data = await res.json();
    assert.match(data.message, /API key/i);
  } finally {
    server.close();
  }
});

test("POST /create-order uses POST /api/create-order and verifies via GET /api/verify-order.php", async () => {
  let upstreamStatus = "pending";
  const app = createApp({
    gatewayBaseUrl: "https://famgateway.in",
    fetchImpl: async (url, init) => {
      if (url === "https://famgateway.in/api/create-order" && init.method === "POST") {
        const sent = JSON.parse(init.body);
        assert.equal(sent.api_key, "fam_live_test_key");
        assert.equal(sent.amount, 99);
        return new Response(
          JSON.stringify({
            status: "success",
            data: {
              order_id: "fg_order_777",
              payable_amount: 99,
              checkout_url: "https://famgateway.in/checkout/fg_order_777",
            },
          }),
          { status: 200, headers: { "Content-Type": "application/json" } }
        );
      }
      if (
        url.startsWith("https://famgateway.in/api/verify-order.php?") &&
        init.method === "GET"
      ) {
        const parsed = new URL(url);
        assert.equal(parsed.searchParams.get("api_key"), "fam_live_test_key");
        assert.equal(parsed.searchParams.get("order_id"), "fg_order_777");
        return new Response(
          JSON.stringify({
            status: upstreamStatus,
            data: {
              order_id: "fg_order_777",
              amount: 99,
              utr: upstreamStatus === "success" ? "432198765432" : "",
            },
          }),
          { status: 200, headers: { "Content-Type": "application/json" } }
        );
      }
      return new Response("Not Found", { status: 404 });
    },
  });

  const { server, baseUrl } = await listenApp(app);
  try {
    const createRes = await fetch(`${baseUrl}/create-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        api_key: "fam_live_test_key",
        order_id: "ord_abc_123",
        amount: 99,
        plan_id: "plan_1_day",
      }),
    });
    assert.equal(createRes.status, 200);
    const created = await createRes.json();
    assert.equal(created.gateway_order_id, "fg_order_777");
    assert.equal(created.payment_url, "https://famgateway.in/checkout/fg_order_777");

    const pendingRes = await fetch(`${baseUrl}/verify-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        api_key: "fam_live_test_key",
        order_id: "ord_abc_123",
        gateway_order_id: "fg_order_777",
      }),
    });
    const pending = await pendingRes.json();
    assert.equal(pending.paid, false);

    upstreamStatus = "success";
    const paidRes = await fetch(`${baseUrl}/verify-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        api_key: "fam_live_test_key",
        order_id: "ord_abc_123",
        gateway_order_id: "fg_order_777",
      }),
    });
    const paid = await paidRes.json();
    assert.equal(paid.paid, true);
    assert.equal(paid.status, "PAID");
    assert.equal(paid.gateway_tx_id, "432198765432");
  } finally {
    server.close();
  }
});

test("POST /create-order falls back to GET /api/qr.php and renders UPI QR checkout page", async () => {
  const app = createApp({
    gatewayBaseUrl: "https://famgateway.in",
    fetchImpl: async (url) => {
      if (url.endsWith("/api/create-order")) {
        return new Response("Not Found", { status: 404 });
      }
      if (url.startsWith("https://famgateway.in/api/qr.php?")) {
        return new Response(
          JSON.stringify({
            status: "success",
            data: {
              order_id: "fg_qr_900",
              upi_intent: "upi://pay?pa=merchant@fam&pn=BMWV6&am=399.00&cu=INR",
            },
          }),
          { status: 200, headers: { "Content-Type": "application/json" } }
        );
      }
      return new Response("Not Found", { status: 404 });
    },
  });

  const { server, baseUrl } = await listenApp(app);
  try {
    const createRes = await fetch(`${baseUrl}/create-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        api_key: "fam_live_v1_key",
        order_id: "ord_v1_900",
        amount: 399,
        plan_id: "plan_1_week",
      }),
    });
    assert.equal(createRes.status, 200);
    const created = await createRes.json();
    assert.equal(created.gateway_order_id, "fg_qr_900");
    assert.equal(created.payment_url, `${baseUrl}/checkout/ord_v1_900`);

    const htmlRes = await fetch(created.payment_url);
    assert.equal(htmlRes.status, 200);
    const html = await htmlRes.text();
    assert.match(html, /FAMGATEWAY IN-APP CHECKOUT/);
    assert.match(html, /data:image\/png;base64,/);
  } finally {
    server.close();
  }
});

test("POST /webhook/famgateway validates X-FamGateway-Signature and marks order paid", async () => {
  const secret = "super_secret_hmac";
  const app = createApp({
    webhookSecret: secret,
    fetchImpl: async () =>
      new Response(
        JSON.stringify({
          status: "success",
          data: {
            order_id: "fg_wh_1",
            checkout_url: "https://famgateway.in/checkout/fg_wh_1",
          },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      ),
  });

  const { server, baseUrl } = await listenApp(app);
  try {
    await fetch(`${baseUrl}/create-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        api_key: "fam_live_key",
        order_id: "ord_wh_1",
        amount: 799,
        plan_id: "plan_1_month",
      }),
    });

    const payload = JSON.stringify({
      order_id: "fg_wh_1",
      status: "success",
      utr: "998877665544",
    });

    const badRes = await fetch(`${baseUrl}/webhook/famgateway`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-famgateway-signature": "invalid" },
      body: payload,
    });
    assert.equal(badRes.status, 401);

    const validSig = crypto.createHmac("sha256", secret).update(payload).digest("hex");
    const goodRes = await fetch(`${baseUrl}/webhook/famgateway`, {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-famgateway-signature": validSig },
      body: payload,
    });
    assert.equal(goodRes.status, 200);

    const verifyRes = await fetch(`${baseUrl}/verify-order`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        api_key: "fam_live_key",
        order_id: "ord_wh_1",
        gateway_order_id: "fg_wh_1",
      }),
    });
    const verified = await verifyRes.json();
    assert.equal(verified.paid, true);
    assert.equal(verified.gateway_tx_id, "998877665544");
  } finally {
    server.close();
  }
});
