const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_01";
const BOB_UID = "bob_student_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, createdAt, updatedAt = createdAt) {
  return {
    userId: uid,
    fullName: "Ariful Islam",
    email: "ariful@butex.edu.bd",
    institution: "Bangladesh University of Textiles (BUTEX)",
    departmentCode: "WPE",
    studentId: "2021-1-4-042",
    batch: "46th",
    rollNumber: "042",
    createdAt,
    updatedAt,
  };
}

function validTaskPayload(uid, createdAt, updatedAt = createdAt) {
  return {
    userId: uid,
    taskNumber: 1,
    taskName: "Task 01",
    currentStep: 3,
    fiberId: "cotton",
    fiberName: "Cotton",
    fiberCategory: "NATURAL",
    blended: false,
    shadeMode: "SOLID",
    shadeName: "Red",
    shadeHex: "#C82333",
    selectedColors: ["Red"],
    selectedDyeClass: "Reactive Dyes",
    totalFabricWeightGrams: 10.0,
    weightDisplayUnit: "g",
    volumeDisplayUnit: "mL",
    components: [
      {
        componentId: "comp_1",
        fiberName: "Cotton",
        blendPercentage: 100.0,
        recommendedDyeClass: "Reactive Dyes",
        liquorRatio: 10.0,
        stockConcentrationMode: "PERCENT_WV",
        manualWaterAdjustmentMl: 0.0,
        selectedDyeNames: ["Remazol Brilliant Red 3BS"],
        dyes: [
          {
            rowId: "d1",
            name: "Remazol Brilliant Red 3BS",
            dyeClass: "Reactive Dyes",
            dyePercent: 2.0,
            stockPercent: 1.0,
            unitPricePerKg: 0.0,
            supplier: "DyStar",
          },
        ],
        auxiliaries: [
          {
            rowId: "a1",
            name: "Glauber's Salt",
            dosageGpl: 40.0,
            stockPercent: 20.0,
            solidDirectAddition: false,
          },
        ],
        afterTreatments: [],
      },
    ],
    notes: "Standard lab exhaust dyeing",
    createdAt,
    updatedAt,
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

test("Unauthenticated users cannot read or write profiles or tasks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_01")
      .set(validTaskPayload(ALICE_UID, now))
  );
});

test("Owner can create, read, update profile; cannot list users or spoof UID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      batch: "47th",
      rollNumber: "105",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listing /users is forbidden (PII protection)
  await assertFails(aliceDb.collection("users").get());

  // Ghost field injection fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access fails
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can list empty tasks, create, rename, update recipe, and delete task", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );

  // Create valid Kotlin-mirrored task (no `id` key)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_01")
      .set(validTaskPayload(ALICE_UID, created))
  );

  // Action 1: Rename task
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_01")
      .update({
        taskName: "Cotton Reactive Red Lab",
        updatedAt: new Date(Date.now() - 2000),
      })
  );

  // Action 2: Full recipe progress update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_01")
      .update({
        currentStep: 4,
        totalFabricWeightGrams: 15.5,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_01")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject @DocumentId `id` field in create payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_02")
      .set({
        id: "task_02",
        ...validTaskPayload(ALICE_UID, created),
      })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_03")
      .set(validTaskPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Delete succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_01").delete()
  );
});

test("Cross-user isolation: Bob cannot list, read, write, or delete Alice's tasks", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_alice")
      .set(validTaskPayload(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_alice").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_alice")
      .update({ taskName: "Stolen", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_alice").delete()
  );
});
