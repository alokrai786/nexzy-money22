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

test("Unauthenticated user: cannot read user profile or goals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savingsGoals").get());
});

test("Cross-user isolation: Alice cannot read or write Bob's data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("savingsGoals").doc("bob_goal").set({
      id: "bob_goal",
      name: "Bob Car",
      category: "VEHICLE",
      targetAmount: 500000,
      currentSaved: 50000,
      createdAt: new Date(),
    })
  );
});

test("Authenticated owner: can create valid savings goal", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsGoals").doc("goal_home").set({
      id: "goal_home",
      name: "Dream Home Down Payment",
      category: "HOME",
      targetAmount: 2500000,
      currentSaved: 100000,
      monthlySavingsRate: 45000,
      isCompleted: false,
      createdAt: new Date(),
    })
  );
});

test("Schema validation: negative targetAmount or missing required fields fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsGoals").doc("invalid_goal").set({
      id: "invalid_goal",
      name: "Invalid Goal",
      category: "HOME",
      targetAmount: -500, // Invalid!
      currentSaved: 0,
      createdAt: new Date(),
    })
  );
});
