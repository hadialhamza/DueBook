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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ledgers").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_1")
      .set({
        userId: ALICE_UID,
        name: "Rahim Grocery",
        category: "SHOP",
        currency: "৳",
        openingDue: 0,
        totalDueAdded: 0,
        totalPaid: 0,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Owner can manage user settings, cross-user denied, list denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      defaultCurrency: "৳",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultCurrency: "$",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid currency rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultCurrency: "XYZ",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create, list, update, and delete ledgers with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const ledgerRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("ledgers")
    .doc("ledger_1");

  // Empty collection list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ledgers").get()
  );

  // Valid create payload (no @DocumentId `id` field)
  await assertSucceeds(
    ledgerRef.set({
      userId: ALICE_UID,
      name: "Rahim Grocery",
      category: "SHOP",
      currency: "৳",
      phone: "01711000000",
      address: "House 12, Road 5, Dhanmondi",
      note: "Monthly kitchen items",
      openingDue: 250.5,
      totalDueAdded: 0,
      totalPaid: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra `id` field or ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_2")
      .set({
        id: "ledger_2",
        userId: ALICE_UID,
        name: "Bad Ledger",
        category: "SHOP",
        currency: "৳",
        openingDue: 0,
        totalDueAdded: 0,
        totalPaid: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_future")
      .set({
        userId: ALICE_UID,
        name: "Future Ledger",
        category: "SHOP",
        currency: "৳",
        openingDue: 0,
        totalDueAdded: 0,
        totalPaid: 0,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject oversized name
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_long")
      .set({
        userId: ALICE_UID,
        name: "A".repeat(61),
        category: "SHOP",
        currency: "৳",
        openingDue: 0,
        totalDueAdded: 0,
        totalPaid: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update succeeds
  await assertSucceeds(
    ledgerRef.update({
      name: "Rahim General Store",
      totalDueAdded: 195.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable userId / createdAt change rejected
  await assertFails(
    ledgerRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Negative balance total rejected
  await assertFails(
    ledgerRef.update({
      totalPaid: -50,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/list/update/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ledgers").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_1")
      .update({
        name: "Hijacked",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_1")
      .delete()
  );

  await assertSucceeds(ledgerRef.delete());
});

test("Entries require existing parent ledger and validate bounds strictly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const ledgerRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("ledgers")
    .doc("ledger_1");
  const entryRef = ledgerRef.collection("entries").doc("entry_1");

  // Orphaned entry creation fails when parent ledger does not exist
  await assertFails(
    entryRef.set({
      userId: ALICE_UID,
      ledgerId: "ledger_1",
      type: "DUE",
      amount: 195.0,
      expression: "120+45+30",
      note: "Rice and oil",
      entryDateMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create parent ledger first
  await assertSucceeds(
    ledgerRef.set({
      userId: ALICE_UID,
      name: "City Pharmacy",
      category: "PHARMACY",
      currency: "৳",
      openingDue: 0,
      totalDueAdded: 0,
      totalPaid: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid DUE entry succeeds
  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      ledgerId: "ledger_1",
      type: "DUE",
      amount: 195.0,
      expression: "120 + 45 + 30",
      note: "Vitamins & syrup",
      entryDateMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Query ordered by entryDateMillis matches Kotlin repo query
  await assertSucceeds(
    ledgerRef.collection("entries").orderBy("entryDateMillis", "desc").get()
  );

  // Zero or negative amount rejected
  await assertFails(
    ledgerRef.collection("entries").doc("entry_zero").set({
      userId: ALICE_UID,
      ledgerId: "ledger_1",
      type: "DUE",
      amount: 0,
      entryDateMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Wrong ledgerId rejected
  await assertFails(
    ledgerRef.collection("entries").doc("entry_mismatch").set({
      userId: ALICE_UID,
      ledgerId: "other_ledger",
      type: "PAYMENT",
      amount: 100,
      entryDateMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update entry amount and type succeeds
  await assertSucceeds(
    entryRef.update({
      type: "PAYMENT",
      amount: 100.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("ledgers")
      .doc("ledger_1")
      .collection("entries")
      .get()
  );

  // Delete entry succeeds
  await assertSucceeds(entryRef.delete());
});
