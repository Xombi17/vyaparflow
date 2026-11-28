const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "merchant_alice_01";
const BOB_UID = "merchant_bob_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function validProfile(uid) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    shopName: "Ananya Handlooms",
    ownerName: "Ananya Deshmukh",
    gstin: "27AAACA1234A1Z5",
    udyamNumber: "UDYAM-MH-26-0041921",
    city: "Pune, Maharashtra",
    businessCategory: "Handloom & Apparel",
    preferredDialect: "hi-IN",
    upiId: "ananya.handlooms@upi",
    ondcSellerEnabled: true,
    whatsappCatalogEnabled: true,
    onboardingCompleted: false,
    walkthroughCompleted: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProduct(uid) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    skuCode: "VF-KUR-101",
    nameEnglish: "Pure Cotton Handloom Kurta",
    nameRegional: "शुद्ध कॉटन हैंडलूम कुर्ता",
    category: "Handloom & Apparel",
    priceInr: 850,
    stockQty: 20,
    lowStockThreshold: 5,
    unit: "piece",
    variants: ["M", "L", "XL"],
    hsnCode: "6205",
    gstRatePercent: 5,
    seoDescriptionEn: "Breathable pure cotton handloom kurta woven by local artisans.",
    seoDescriptionRegional: "स्थानीय बुनकरों द्वारा बनाया गया शुद्ध कॉटन हैंडलूम कुर्ता।",
    ondcPublished: true,
    whatsappPublished: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validOrder(uid) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    orderNumber: "ONDC-2026-4812",
    buyerName: "Rohan Kulkarni",
    buyerCity: "Pune",
    channel: "ONDC",
    productName: "Pure Cotton Handloom Kurta (M)",
    hsnCode: "6205",
    gstRatePercent: 5,
    quantity: 2,
    unitPriceInr: 850,
    taxableAmountInr: 1619.05,
    gstAmountInr: 80.95,
    totalAmountInr: 1700,
    paymentMode: "UPI_PAID",
    upiRef: "UPI4829104921",
    status: "NEW",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLedgerEntry(uid) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    entryType: "UDHAAR_GIVEN",
    partyName: "Suresh Kirana",
    description: "2 cotton kurtas on credit",
    amountInr: 1700,
    gstAmountInr: 80.95,
    hsnCode: "6205",
    paymentMode: "UDHAAR",
    settled: false,
    invoiceNumber: "INV-2026-001",
    createdAt: ts,
    updatedAt: ts,
  };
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

test("Unauthenticated users cannot read or write any VyaparFlow collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set(validProduct(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ledger").get());
});

test("MerchantProfile: owner create/update succeeds; cross-user, ghost fields, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed fields (including onboarding & walkthrough flags)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      shopName: "Ananya Handloom Collective",
      businessCategory: "Handicrafts & Decor",
      preferredDialect: "mr-IN",
      onboardingCompleted: true,
      walkthroughCompleted: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      shopName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());

  // Reject ghost field ("shadow update")
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject future timestamp
  const futureProfile = {
    ...validProfile(BOB_UID),
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  };
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(futureProfile));
});

test("Products: owner create/list/stock update succeeds; invalid GST slab, id field, and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty subcollection list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("products").get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set(validProduct(ALICE_UID))
  );

  // Stock, threshold, and channel toggle partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").update({
      stockQty: 4,
      lowStockThreshold: 5,
      ondcPublished: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject invalid negative lowStockThreshold
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_bad_threshold").set({
      ...validProduct(ALICE_UID),
      lowStockThreshold: -1,
    })
  );

  // Reject invalid GST slab (e.g. 15%)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_bad_gst").set({
      ...validProduct(ALICE_UID),
      gstRatePercent: 15,
    })
  );

  // Reject forbidden @DocumentId `id` field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_with_id").set({
      ...validProduct(ALICE_UID),
      id: "prod_with_id",
    })
  );

  // Reject cross-user list and update
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").update({
      stockQty: 0,
      updatedAt: pastDate(500),
    })
  );
});

test("Orders: lifecycle transitions and terminal state locking enforce integrity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1");

  await assertSucceeds(orderRef.set(validOrder(ALICE_UID)));

  // Schedule pickup (NEW -> PICKUP_SCHEDULED)
  await assertSucceeds(
    orderRef.update({
      status: "PICKUP_SCHEDULED",
      courierPartner: "Shiprocket Express",
      pickupSlot: "Tomorrow 10:00 AM",
      trackingId: "SR92847102IN",
      updatedAt: pastDate(1000),
    })
  );

  // Advance to DELIVERED
  await assertSucceeds(
    orderRef.update({
      status: "DELIVERED",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: cannot modify DELIVERED order
  await assertFails(
    orderRef.update({
      status: "CANCELLED",
      updatedAt: pastDate(200),
    })
  );

  // Cannot tamper with totalAmountInr on active order
  const order2Ref = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_2");
  await assertSucceeds(order2Ref.set(validOrder(ALICE_UID)));
  await assertFails(
    order2Ref.update({
      totalAmountInr: 1,
      updatedAt: pastDate(200),
    })
  );
});

test("Ledger: create, settle udhaar, list, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const entryRef = aliceDb.collection("users").doc(ALICE_UID).collection("ledger").doc("led_1");

  await assertSucceeds(entryRef.set(validLedgerEntry(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ledger").get());

  // Settle udhaar
  await assertSucceeds(
    entryRef.update({
      settled: true,
      paymentMode: "UPI",
      updatedAt: pastDate(500),
    })
  );

  // Reject mutating immutable entryType or amountInr
  await assertFails(
    entryRef.update({
      amountInr: 50000,
      updatedAt: pastDate(400),
    })
  );

  // Reject cross-user access
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ledger").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ledger").doc("led_1").delete());
});
