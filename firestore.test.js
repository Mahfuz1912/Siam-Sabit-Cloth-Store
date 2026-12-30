const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_smart_dokan_1";
const OTHER_UID = "other_user_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write Smart Dokan records", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(OWNER_UID).collection("sales").get());
  await assertFails(
    db.collection("users").doc(OWNER_UID).collection("sales").doc("sale-1").set({
      ownerUid: OWNER_UID,
      totalPoisha: 150000,
      serverUpdatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can write and list own sales & customers", async () => {
  const db = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    db.collection("users").doc(OWNER_UID).collection("sales").doc("sale-001").set({
      ownerUid: OWNER_UID,
      invoiceNumber: "বিক্রি-০০০০১",
      totalPoisha: 150000,
      paidPoisha: 100000,
      duePoisha: 50000,
      updatedAtMs: Date.now(),
      serverUpdatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("users").doc(OWNER_UID).collection("sales").get()
  );

  // Reject future tampered timestamp
  await assertFails(
    db.collection("users").doc(OWNER_UID).collection("sales").doc("sale-002").set({
      ownerUid: OWNER_UID,
      serverUpdatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject delete to preserve immutable financial history
  await assertFails(
    db.collection("users").doc(OWNER_UID).collection("sales").doc("sale-001").delete()
  );
});

test("Cross-user isolation blocks other accounts", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await ownerDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust-1").set({
    ownerUid: OWNER_UID,
    name: "রহিম মিয়া",
    openingBalancePoisha: 200000,
    serverUpdatedAt: new Date(Date.now() - 2000),
  });

  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    otherDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust-1").get()
  );
  await assertFails(
    otherDb.collection("users").doc(OWNER_UID).collection("customers").get()
  );
  await assertFails(
    otherDb.collection("users").doc(OWNER_UID).collection("customers").doc("cust-2").set({
      ownerUid: OTHER_UID,
      name: "Spoof",
      serverUpdatedAt: new Date(Date.now() - 2000),
    })
  );
});

test("Disallowed collection names are rejected", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertFails(
    ownerDb.collection("users").doc(OWNER_UID).collection("hackedCollection").doc("x1").set({
      ownerUid: OWNER_UID,
      serverUpdatedAt: new Date(Date.now() - 1000),
    })
  );
});
