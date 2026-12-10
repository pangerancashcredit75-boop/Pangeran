const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_muyu_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreditTx(userId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    customerName: "Budi Santoso",
    customerPhone: "081234567890",
    customerAddress: "Jl. Merdeka No. 12, Bandung",
    customerIdNumber: "3273011204900001",
    itemName: "Kulkas 2 Pintu LG",
    category: "ELEKTRONIK",
    saleType: "CREDIT",
    capitalAmount: 3200000,
    sellingPrice: 4500000,
    downPayment: 900000,
    initialDebt: 3600000,
    totalPaid: 900000,
    remainingDebt: 3600000,
    tenorMonths: 6,
    monthlyInstallment: 600000,
    installmentsPaidCount: 0,
    status: "BERJALAN",
    notes: "Garansi resmi 1 tahun",
    createdAt: now,
    updatedAt: now,
  };
}

function validCashflow(userId, now = new Date(Date.now() - 5000)) {
  return {
    userId,
    type: "MASUK",
    category: "CICILAN_PELANGGAN",
    amount: 600000,
    title: "Cicilan ke-1: Budi Santoso",
    description: "Kulkas 2 Pintu LG • Sisa hutang Rp 3.000.000",
    transactionId: "tx_1",
    customerName: "Budi Santoso",
    installmentNumber: 1,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot list, read, or write transactions or cashflows", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cashflows").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .set(validCreditTx(ALICE_UID))
  );
});

test("Owner can list empty subcollections and create/update valid Kotlin transaction payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions");

  // Empty collection list must succeed
  await assertSucceeds(txCol.get());

  // Valid create
  await assertSucceeds(txCol.doc("tx_1").set(validCreditTx(ALICE_UID)));

  // Valid installment payment update
  await assertSucceeds(
    txCol.doc("tx_1").update({
      totalPaid: 1500000,
      remainingDebt: 3000000,
      installmentsPaidCount: 1,
      status: "BERJALAN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid customer identity edit update
  await assertSucceeds(
    txCol.doc("tx_1").update({
      customerName: "Budi Santoso SE",
      customerPhone: "081299998888",
      customerAddress: "Jl. Asia Afrika No. 9",
      customerIdNumber: "3273011204900001",
      notes: "Pembayaran lancar",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Security rules reject invalid transaction fields, ghost keys, @DocumentId id field, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions");

  // Extra @DocumentId 'id' field must fail
  const withId = { ...validCreditTx(ALICE_UID), id: "tx_bad" };
  await assertFails(txCol.doc("tx_bad").set(withId));

  // Ghost field privilege escalation must fail
  const withGhost = { ...validCreditTx(ALICE_UID), isAdmin: true };
  await assertFails(txCol.doc("tx_ghost").set(withGhost));

  // Future timestamp must fail
  const futureTime = new Date(Date.now() + 60000);
  await assertFails(
    txCol.doc("tx_future").set(validCreditTx(ALICE_UID, futureTime))
  );

  // Invalid category or saleType must fail
  await assertFails(
    txCol
      .doc("tx_bad_cat")
      .set({ ...validCreditTx(ALICE_UID), category: "MAKANAN" })
  );

  // Immutable field tampering on update must fail
  await assertSucceeds(txCol.doc("tx_1").set(validCreditTx(ALICE_UID)));
  await assertFails(
    txCol.doc("tx_1").update({
      capitalAmount: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    txCol.doc("tx_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create and delete valid cashflows; invalid cashflows fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const cfCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cashflows");

  await assertSucceeds(cfCol.get());
  await assertSucceeds(cfCol.doc("cf_1").set(validCashflow(ALICE_UID)));

  // Amount <= 0 must fail
  await assertFails(
    cfCol.doc("cf_zero").set({ ...validCashflow(ALICE_UID), amount: 0 })
  );

  // Extra id field must fail
  await assertFails(
    cfCol.doc("cf_id").set({ ...validCashflow(ALICE_UID), id: "cf_id" })
  );

  await assertSucceeds(cfCol.doc("cf_1").delete());
});

test("Cross-user access is strictly denied across transactions and cashflows", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_alice")
      .set(validCreditTx(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cashflows")
      .doc("cf_alice")
      .set(validCashflow(ALICE_UID))
  );

  // Bob cannot list, get, update, create, or delete in Alice's namespace
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_alice")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_alice")
      .update({
        customerName: "Hacked",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_alice")
      .delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cashflows").get()
  );

  // Alice cannot spoof Bob's userId into her own collection
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_spoof")
      .set(validCreditTx(BOB_UID))
  );
});
