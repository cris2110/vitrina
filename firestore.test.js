const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_1";
const BOB_UID = "bob_store_2";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validStore(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerId,
    name: "Casa Vela",
    slug: "casa-vela",
    description: "Velas artesanales hechas con cera de soya.",
    instagramHandle: "casavela.shop",
    whatsappNumber: "5215512345678",
    brandColorHex: "#FF6B4A",
    themeId: "minimal",
    currencyCode: "USD",
    deliveryOptions: ["Recoger en tienda", "Envío a domicilio"],
    deliveryFee: 5,
    paymentInfo: "Transferencia o efectivo contra entrega",
    businessHours: "Lun - Sáb 9:00 a 19:00",
    policies: "Cambios dentro de 7 días",
    vacationMode: false,
    plan: "free",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProduct(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerId,
    name: "Vela de lavanda",
    description: "Aroma relajante natural de 220g.",
    price: 12,
    compareAtPrice: 15,
    category: "Velas",
    tags: ["Nuevo", "Oferta"],
    variants: ["Pequeña", "Grande"],
    variantDetails: [
      { name: "Pequeña", priceOverride: 12, stock: 8, outOfStock: false },
      { name: "Grande", priceOverride: 18, stock: 4, outOfStock: false },
    ],
    photoRefs: ["bundled:candle", "bundled:earrings"],
    featured: true,
    outOfStock: false,
    sortOrder: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrder(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerId,
    orderNumber: "V-1042",
    buyerName: "Camila López",
    buyerWhatsapp: "5215598765432",
    deliveryMethod: "Envío a domicilio",
    deliveryAddress: "Calle Reforma 123",
    notes: "Sin prisa",
    whatsappConsent: true,
    items: [
      {
        productId: "prod_1",
        name: "Vela de lavanda",
        variant: "Grande",
        quantity: 2,
        unitPrice: 12,
      },
    ],
    total: 24,
    currencyCode: "USD",
    status: "nuevo",
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write stores, products, or orders", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("stores").doc(ALICE_UID).get());
  await assertFails(unauth.collection("stores").doc(ALICE_UID).set(validStore(ALICE_UID)));
  await assertFails(
    unauth.collection("stores").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    unauth.collection("stores").doc(ALICE_UID).collection("orders").get()
  );
});

test("Owner can create and partially update store, but cannot escalate plan or inject ghost fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(alice.collection("stores").doc(ALICE_UID).set(validStore(ALICE_UID)));

  await assertSucceeds(
    alice.collection("stores").doc(ALICE_UID).update({
      name: "Casa Vela Studio",
      vacationMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Plan escalation blocked
  await assertFails(
    alice.collection("stores").doc(ALICE_UID).update({
      plan: "pro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with extra field blocked
  await assertFails(
    alice.collection("stores").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp blocked
  await assertFails(
    alice.collection("stores").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Cross-user isolation
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("stores").doc(ALICE_UID).get());
  await assertFails(bob.collection("stores").doc(ALICE_UID).update({ name: "Hijacked" }));
});

test("Products CRUD aligns with Kotlin schema and rejects @DocumentId id field", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prodRef = alice.collection("stores").doc(ALICE_UID).collection("products").doc("prod_1");

  await assertSucceeds(prodRef.set(validProduct(ALICE_UID)));
  await assertSucceeds(
    alice.collection("stores").doc(ALICE_UID).collection("products").get()
  );

  await assertSucceeds(
    prodRef.update({
      price: 14,
      outOfStock: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    prodRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` written inside document body
  await assertFails(
    alice
      .collection("stores")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_2")
      .set(validProduct(ALICE_UID, { id: "prod_2" }))
  );

  // Bob cannot list Alice's products
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bob.collection("stores").doc(ALICE_UID).collection("products").get()
  );
});

test("Orders enforce whatsappConsent == true, initial status nuevo, and terminal state lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ordersCol = alice.collection("stores").doc(ALICE_UID).collection("orders");

  // Missing consent must fail
  await assertFails(ordersCol.doc("ord_bad").set(validOrder(ALICE_UID, { whatsappConsent: false })));

  // Non-nuevo initial status must fail
  await assertFails(ordersCol.doc("ord_bad2").set(validOrder(ALICE_UID, { status: "pagado" })));

  // Valid order succeeds
  await assertSucceeds(ordersCol.doc("ord_1").set(validOrder(ALICE_UID)));

  // Status transitions allowed until terminal state
  await assertSucceeds(
    ordersCol.doc("ord_1").update({
      status: "confirmado",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    ordersCol.doc("ord_1").update({
      status: "entregado",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Locked after terminal state
  await assertFails(
    ordersCol.doc("ord_1").update({
      status: "nuevo",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot access Alice's orders
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("stores").doc(ALICE_UID).collection("orders").get());
});

test("Only verified admin email can set or change store plan; others are denied", async () => {
  const ADMIN_UID = "admin_cristhian";
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "cristhiangbrl@gmail.com",
      email_verified: true,
    })
    .firestore();

  // Verified admin can create directly on pro_plus and switch plans
  const adminStoreRef = adminDb.collection("stores").doc(ADMIN_UID);
  await assertSucceeds(adminStoreRef.set(validStore(ADMIN_UID, { plan: "pro_plus" })));
  await assertSucceeds(
    adminStoreRef.update({
      plan: "pro",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminStoreRef.update({
      plan: "free",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    adminStoreRef.update({
      plan: "invalid_tier",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified token with admin email MUST be denied
  const unverifiedUid = "fake_admin_unverified";
  const unverifiedDb = testEnv
    .authenticatedContext(unverifiedUid, {
      email: "cristhiangbrl@gmail.com",
      email_verified: false,
    })
    .firestore();
  await assertFails(
    unverifiedDb.collection("stores").doc(unverifiedUid).set(validStore(unverifiedUid, { plan: "pro_plus" }))
  );

  // Regular verified user cannot escalate plan
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  await assertFails(
    aliceDb.collection("stores").doc(ALICE_UID).set(validStore(ALICE_UID, { plan: "pro" }))
  );
  await assertSucceeds(
    aliceDb.collection("stores").doc(ALICE_UID).set(validStore(ALICE_UID, { plan: "free" }))
  );
  await assertFails(
    aliceDb.collection("stores").doc(ALICE_UID).update({
      plan: "pro_plus",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation remains enforced even for admin token
  await assertFails(adminDb.collection("stores").doc(ALICE_UID).get());
  await assertFails(adminDb.collection("stores").doc(ALICE_UID).update({ plan: "pro_plus" }));
});
