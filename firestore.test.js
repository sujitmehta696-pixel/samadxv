const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sujit";
const ADMIN_EMAIL = "sujitmehta696@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureDate(msAhead = 86400000) {
  return new Date(Date.now() + msAhead);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("app_config").doc("gateway").get());
  await assertFails(unauth.collection("subscription_plans").get());
  await assertFails(unauth.collection("licenses").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      email: "a@b.com",
      deviceId: "device_123456",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Email spoofing attack without email_verified fails admin access", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("app_config").doc("gateway").set({
      famgatewayApiKey: "hacked",
      backendUrl: "https://evil.test",
      telegramUrl: "https://t.me/evil",
      gatewayEnabled: true,
      updatedByUid: "spoof_uid",
      updatedAt: pastDate(),
    })
  );
});

test("Admin can configure Famgateway settings, secrets, and 4 plans; regular user can only read public gateway & plans", async () => {
  const admDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    admDb.collection("app_config").doc("gateway").set({
      famgatewayApiKey: "fam_live_key_123",
      backendUrl: "https://pay.bmwv6vip.example/api",
      telegramUrl: "https://t.me/+GjK8Q57gdzMyMmJl",
      gatewayEnabled: true,
      updatedByUid: ADMIN_UID,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    admDb.collection("app_config").doc("admin_secrets").set({
      famgatewaySecret: "fam_secret_xyz",
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    admDb.collection("subscription_plans").doc("plan_1d").set({
      title: "1 DAY VIP",
      priceInr: 99,
      durationHours: 24,
      badge: "STARTER",
      active: true,
      sortOrder: 1,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(aliceDb.collection("app_config").doc("gateway").get());
  await assertSucceeds(aliceDb.collection("subscription_plans").get());

  // Regular user cannot read admin_secrets or write plans/gateway
  await assertFails(aliceDb.collection("app_config").doc("admin_secrets").get());
  await assertFails(
    aliceDb.collection("app_config").doc("gateway").update({
      gatewayEnabled: false,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("subscription_plans").doc("plan_1d").update({
      priceInr: 1,
      updatedAt: pastDate(500),
    })
  );
});

test("User cannot forge a license without a verified PAID order or UNCLAIMED voucher", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      keyCode: "BMW6-FAKE-9999",
      planId: "plan_1d",
      planTitle: "1 DAY VIP",
      durationHours: 24,
      priceInr: 99,
      deviceId: "device_alice_123",
      status: "ACTIVE",
      source: "FAMGATEWAY",
      paymentOrderId: "nonexistent_order",
      expiresAt: futureDate(),
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User can create PENDING order matching plan price, verify PAID in batch, and activate 1 license bound to device", async () => {
  const admDb = adminContext().firestore();
  await admDb.collection("subscription_plans").doc("plan_1w").set({
    title: "1 WEEK VIP",
    priceInr: 399,
    durationHours: 168,
    badge: "PRO",
    active: true,
    sortOrder: 3,
    createdAt: pastDate(10000),
    updatedAt: pastDate(10000),
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Tampered price (1 INR instead of 399) must fail
  await assertFails(
    aliceDb.collection("payment_orders").doc("order_bad").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      planId: "plan_1w",
      amountInr: 1,
      durationHours: 168,
      gateway: "FAMGATEWAY",
      status: "PENDING",
      deviceId: "device_alice_123",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Valid PENDING order succeeds
  await assertSucceeds(
    aliceDb.collection("payment_orders").doc("order_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      planId: "plan_1w",
      amountInr: 399,
      durationHours: 168,
      gateway: "FAMGATEWAY",
      status: "PENDING",
      deviceId: "device_alice_123",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Atomic batch: mark order PAID with gatewayTxId + create single user license
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("payment_orders").doc("order_1"), {
    status: "PAID",
    gatewayOrderId: "fg_ord_7788",
    gatewayTxId: "fg_tx_990011",
    paidAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  batch.set(aliceDb.collection("licenses").doc(ALICE_UID), {
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    keyCode: "BMW6-ALICE-0001",
    planId: "plan_1w",
    planTitle: "1 WEEK VIP",
    durationHours: 168,
    priceInr: 399,
    deviceId: "device_alice_123",
    status: "ACTIVE",
    source: "FAMGATEWAY",
    paymentOrderId: "order_1",
    expiresAt: futureDate(168 * 3600 * 1000),
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Cross-user isolation: Bob cannot read Alice's order or license or list all orders
  await assertFails(bobDb.collection("licenses").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("payment_orders").doc("order_1").get());
  await assertFails(bobDb.collection("payment_orders").get());
  await assertSucceeds(
    aliceDb.collection("payment_orders").where("userId", "==", ALICE_UID).get()
  );

  // Alice cannot alter deviceId or extend expiresAt directly
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      deviceId: "another_device_999",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      expiresAt: futureDate(9999999999),
      updatedAt: pastDate(500),
    })
  );

  // Admin can lock Alice's license, and Alice cannot self-unlock
  await assertSucceeds(
    admDb.collection("licenses").doc(ALICE_UID).update({
      status: "LOCKED",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    aliceDb.collection("licenses").doc(ALICE_UID).update({
      status: "ACTIVE",
      updatedAt: pastDate(100),
    })
  );
});

test("Admin voucher key can be claimed once in batch by 1 user and cannot be listed or reused", async () => {
  const admDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await admDb.collection("voucher_keys").doc("BMW6-TEST-KEY1").set({
    keyCode: "BMW6-TEST-KEY1",
    planId: "plan_1d",
    durationHours: 24,
    status: "UNCLAIMED",
    note: "VIP tester",
    createdAt: pastDate(5000),
    updatedAt: pastDate(5000),
  });

  // Users cannot list voucher_keys
  await assertFails(aliceDb.collection("voucher_keys").get());

  // Alice claims voucher key atomically
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("voucher_keys").doc("BMW6-TEST-KEY1"), {
    status: "CLAIMED",
    claimedByUid: ALICE_UID,
    deviceId: "device_alice_123",
    claimedAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  batch.set(aliceDb.collection("licenses").doc(ALICE_UID), {
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    keyCode: "BMW6-TEST-KEY1",
    planId: "plan_1d",
    planTitle: "1 DAY VIP",
    durationHours: 24,
    priceInr: 0,
    deviceId: "device_alice_123",
    status: "ACTIVE",
    source: "VOUCHER",
    expiresAt: futureDate(24 * 3600 * 1000),
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(batch.commit());

  // Bob cannot claim the already-claimed voucher key
  const bobBatch = bobDb.batch();
  bobBatch.update(bobDb.collection("voucher_keys").doc("BMW6-TEST-KEY1"), {
    status: "CLAIMED",
    claimedByUid: BOB_UID,
    deviceId: "device_bob_456",
    claimedAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  bobBatch.set(bobDb.collection("licenses").doc(BOB_UID), {
    userId: BOB_UID,
    userEmail: "bob@example.com",
    keyCode: "BMW6-TEST-KEY1",
    planId: "plan_1d",
    planTitle: "1 DAY VIP",
    durationHours: 24,
    priceInr: 0,
    deviceId: "device_bob_456",
    status: "ACTIVE",
    source: "VOUCHER",
    expiresAt: futureDate(24 * 3600 * 1000),
    createdAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  await assertFails(bobBatch.commit());
});
