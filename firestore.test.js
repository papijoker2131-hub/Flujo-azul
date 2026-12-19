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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTransactionPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    type: "EXPENSE",
    amountCents: 18550,
    category: "COMIDA",
    paymentMethod: "TARJETA",
    note: "Almuerzo ejecutivo",
    pendingPaid: false,
    dateKey: "2026-12-18",
    timeLabel: "13:45",
    entryEpochMs: Date.now() - 1000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSettingsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    monthlyBudgetCents: 150000,
    monthlySavingsGoalCents: 30000,
    currencySymbol: "$",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSavingsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    tier: "SUAVE",
    scaleMultiplier: 5,
    completedCells: [0, 2, 5],
    savedTotalCents: 4500,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validBillPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    title: "Internet",
    type: "EXPENSE",
    amountCents: 45000,
    category: "CASA",
    paymentMethod: "TRANSFERENCIA",
    dayOfMonth: 30,
    active: true,
    note: "Fibra óptica mensual",
    lastPostedMonthKey: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDebtPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    direction: "OWED_TO_ME",
    personName: "Carlos Pérez",
    concept: "Cena dividida",
    totalAmountCents: 100000,
    paidAmountCents: 0,
    dueDateKey: "2026-12-30",
    createdDateKey: "2026-12-18",
    paymentMethod: "TRANSFERENCIA",
    note: "Acordado en dos partes",
    settled: false,
    paymentHistory: [],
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot access any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savings_challenge").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scheduled_bills").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("debts").get());
});

test("Owner transactions CRUD and validation rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txCol = aliceDb.collection("users").doc(ALICE_UID).collection("transactions");
  await assertSucceeds(txCol.get());
  await assertSucceeds(txCol.doc("tx_1").set(validTransactionPayload(ALICE_UID)));
  await assertSucceeds(txCol.doc("tx_1").update({ pendingPaid: true, updatedAt: new Date(Date.now() - 200) }));
  await assertFails(txCol.doc("tx_2").set({ ...validTransactionPayload(ALICE_UID), id: "tx_2" }));
  await assertFails(txCol.doc("tx_3").set(validTransactionPayload(ALICE_UID, { amountCents: 0 })));
  await assertSucceeds(txCol.doc("tx_1").delete());
});

test("Owner savings challenge CRUD and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("savings_challenge").doc("active");
  await assertSucceeds(ref.set(validSavingsPayload(ALICE_UID)));
  await assertSucceeds(ref.update({
    completedCells: [0, 1, 2, 5],
    savedTotalCents: 5500,
    updatedAt: new Date(Date.now() - 200),
  }));
  // Reject invalid tier & oversized cells
  await assertFails(ref.update({ tier: "INVALID", updatedAt: new Date(Date.now() - 100) }));
  await assertFails(ref.update({
    completedCells: Array.from({ length: 51 }, (_, i) => i),
    updatedAt: new Date(Date.now() - 100),
  }));
});

test("Owner scheduled bills CRUD and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("scheduled_bills");
  await assertSucceeds(col.get());
  await assertSucceeds(col.doc("bill_1").set(validBillPayload(ALICE_UID)));
  await assertSucceeds(col.doc("bill_1").update({
    lastPostedMonthKey: "2026-12",
    updatedAt: new Date(Date.now() - 200),
  }));
  await assertFails(col.doc("bill_bad").set(validBillPayload(ALICE_UID, { dayOfMonth: 32 })));
  await assertFails(col.doc("bill_bad2").set(validBillPayload(ALICE_UID, { lastPostedMonthKey: "2026-12-01" })));
  await assertSucceeds(col.doc("bill_1").delete());
});

test("Owner debts CRUD, proportional/full payment updates, and overpay rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("debts");
  await assertSucceeds(col.get());
  await assertSucceeds(col.doc("debt_1").set(validDebtPayload(ALICE_UID)));

  // Proportional 50% payment
  await assertSucceeds(col.doc("debt_1").update({
    paidAmountCents: 50000,
    settled: false,
    paymentHistory: ["2026-12-18|50000|Abono 50%"],
    updatedAt: new Date(Date.now() - 300),
  }));

  // Overpay rejected
  await assertFails(col.doc("debt_1").update({
    paidAmountCents: 120000,
    updatedAt: new Date(Date.now() - 200),
  }));

  // Full settlement
  await assertSucceeds(col.doc("debt_1").update({
    paidAmountCents: 100000,
    settled: true,
    paymentHistory: ["2026-12-18|50000|Abono 50%", "2026-12-19|50000|Pago total"],
    updatedAt: new Date(Date.now() - 100),
  }));

  await assertSucceeds(col.doc("debt_1").delete());
});

test("Cross-user access is denied across all collections", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobRef = context.firestore().collection("users").doc(BOB_UID);
    await bobRef.collection("savings_challenge").doc("active").set(validSavingsPayload(BOB_UID));
    await bobRef.collection("scheduled_bills").doc("b1").set(validBillPayload(BOB_UID));
    await bobRef.collection("debts").doc("d1").set(validDebtPayload(BOB_UID));
  });

  const aliceRef = testEnv.authenticatedContext(ALICE_UID).firestore().collection("users").doc(BOB_UID);
  await assertFails(aliceRef.collection("savings_challenge").get());
  await assertFails(aliceRef.collection("scheduled_bills").get());
  await assertFails(aliceRef.collection("debts").get());
  await assertFails(aliceRef.collection("debts").doc("d1").delete());
});
