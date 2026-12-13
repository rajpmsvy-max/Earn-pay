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
const OWNER_UID = "owner_rajpmsvy";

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

test("Unauthenticated users cannot read or write users, leaderboard, or config", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertFails(unauthDb.collection("app_config").doc("monetization").get());
});

test("User signup, bounded spin reward credit, and cheat blocking work properly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      username: "Alice",
      totalPoints: 0,
      cashBalance: 0,
      totalEarnings: 0,
      adTokens: 0,
      isOwner: false,
      createdAt: Date.now(),
    })
  );

  // Bounded spin coin reward (+10 pts) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalPoints: 10,
      spinsUsedToday: 1,
      lastSpinDayKey: "2026-12-04",
    })
  );

  // Excessive point cheat (+500 pts) fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalPoints: 500,
    })
  );

  // Fake cash cheat or owner privilege escalation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cashBalance: 99.0,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isOwner: true,
    })
  );
});

test("Leaderboard enforces non-PII schema, self-only writes, and authenticated list queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      uniqueUserId: "EP-ALICE1",
      totalPoints: 120,
      totalReferrals: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject PII leak (email) into leaderboard
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      uniqueUserId: "EP-ALICE1",
      email: "alice@example.com",
      totalPoints: 120,
      totalReferrals: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user write rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({ totalPoints: 9999 })
  );

  // Authenticated leaderboard query succeeds
  await assertSucceeds(
    bobDb.collection("leaderboard").orderBy("totalPoints", "desc").limit(30).get()
  );
});

test("Owner email spoofing without email_verified=true is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: "rajpmsvy@gmail.com", email_verified: false }).firestore();
  await assertFails(
    spoofDb.collection("app_config").doc("monetization").set({ pointsPerDollar: 1500 })
  );

  const realOwnerDb = testEnv.authenticatedContext(OWNER_UID, { email: "rajpmsvy@gmail.com", email_verified: true }).firestore();
  await assertSucceeds(
    realOwnerDb.collection("app_config").doc("monetization").set({ pointsPerDollar: 1500 })
  );
});
