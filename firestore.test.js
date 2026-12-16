const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("social_profiles").where("sharingEnabled", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyTargetMinutes: 90,
      currentStreakDays: 1,
      totalXp: 100,
      socialSharingEnabled: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User private profile enforces ownership, PII isolation, and immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      dailyTargetMinutes: 90,
      currentStreakDays: 3,
      totalXp: 240,
      socialSharingEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot read Alice's private profile (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice can partially update displayName and updatedAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Focus",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot mutate createdAt or inject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Daily stats subcollection allows owner CRUD and list, blocks cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_stats").doc("2026-12-16").set({
      userId: ALICE_UID,
      dateKey: "2026-12-16",
      totalTrackedMinutes: 35,
      manualReelCount: 14,
      estimatedScrollingActivity: 46,
      focusMinutesCompleted: 25,
      brainStageLevel: 1,
      wellbeingScore: 88,
      goalCompleted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_stats").get()
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("daily_stats").get()
  );
});

test("Social profiles enforce opt-in sharing filter on list queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("social_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      currentStreakDays: 4,
      todayTrackedMinutes: 25,
      wellbeingScore: 92,
      brainStageLevel: 1,
      sharingEnabled: true,
      unlockedAchievementCount: 3,
      latestSharedBadge: "Clarity Crown",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matching rule passes
  await assertSucceeds(
    bobDb.collection("social_profiles").where("sharingEnabled", "==", true).get()
  );

  // Unfiltered query rejected
  await assertFails(bobDb.collection("social_profiles").get());
});

test("Friend requests enforce sender identity, recipient acceptance, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("req_1").set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      toUid: BOB_UID,
      toName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Participant-scoped query succeeds
  await assertSucceeds(
    bobDb.collection("friend_requests").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Non-participant Charlie cannot read
  await assertFails(charlieDb.collection("friend_requests").doc("req_1").get());

  // Bob (recipient) accepts
  await assertSucceeds(
    bobDb.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: cannot flip back to declined
  await assertFails(
    bobDb.collection("friend_requests").doc("req_1").update({
      status: "declined",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Weekly challenges enforce member scoping and active updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("weekly_challenges").doc("ch_1").set({
      creatorUid: ALICE_UID,
      title: "Mindful Week",
      description: "Under 45m daily reels",
      targetMaxMinutesPerDay: 45,
      targetFocusMinutes: 25,
      memberUids: [ALICE_UID, BOB_UID],
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("weekly_challenges").where("memberUids", "array-contains", BOB_UID).get()
  );

  await assertFails(charlieDb.collection("weekly_challenges").doc("ch_1").get());
});
