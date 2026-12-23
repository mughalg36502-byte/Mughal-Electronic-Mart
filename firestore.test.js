const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "mughalg36502@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("catalog_items").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(unauth.collection("orders").where("ownerId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("User profile isolation and schema validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ali Electronics",
      preferredCity: "Lahore",
      mughalCoins: 100,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Catalog items: non-admin can only submit PENDING; admin can approve and delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const validPending = {
    ownerId: ALICE_UID,
    partNumber: "IRF3205Z",
    normalizedKey: "irf3205z",
    title: "Power MOSFET",
    category: "MOSFETs & IGBTs",
    packageType: "TO-220",
    specs: "55V 110A",
    equivalentPart: "IRF3205",
    qualityTag: "Brand New Original",
    pricePkr: 150,
    stockQty: 50,
    stockAvailable: true,
    keywords: "mosfet solar",
    approvalStatus: "PENDING",
    submittedBy: "Ali",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(alice.collection("catalog_items").doc("item_1").set(validPending));
  await assertFails(
    alice.collection("catalog_items").doc("item_2").set({
      ...validPending,
      approvalStatus: "APPROVED",
    })
  );
  await assertFails(spoofAdmin.collection("catalog_items").doc("item_1").delete());
  await assertSucceeds(
    admin.collection("catalog_items").doc("item_1").update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(alice.collection("catalog_items").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(alice.collection("catalog_items").doc("item_1").delete());
  await assertSucceeds(admin.collection("catalog_items").doc("item_1").delete());
});

test("Orders and private PII contact subcollection isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("orders").doc("MEM-2001").set({
      orderCode: "MEM-2001",
      ownerId: ALICE_UID,
      city: "Karachi",
      area: "Saddar",
      paymentMethod: "Cash on Delivery",
      itemCount: 3,
      subtotalPkr: 600,
      deliveryFeePkr: 150,
      totalPkr: 750,
      mughalCoinsEarned: 30,
      status: "PENDING",
      parchaOrder: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("orders").doc("MEM-2001").collection("private").doc("contact").set({
      ownerId: ALICE_UID,
      customerName: "Ali",
      customerPhone: "0300-1234567",
      fullAddress: "Shop 5 Hall Road",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(alice.collection("orders").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bob.collection("orders").doc("MEM-2001").get());
  await assertFails(bob.collection("orders").doc("MEM-2001").collection("private").doc("contact").get());
  await assertFails(alice.collection("orders").get());
});

test("Missing parts: owner submit, query aligned, no cross-user read", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("missing_parts").doc("req_1").set({
      ownerId: ALICE_UID,
      queryText: "STR-W6053S",
      requestedByRole: "Customer Store",
      requestedByName: "Ali",
      city: "Lahore",
      resolved: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(alice.collection("missing_parts").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bob.collection("missing_parts").doc("req_1").get());
});
