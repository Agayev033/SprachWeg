const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";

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

test("Unauthenticated users are denied all access", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection(`users/${ALICE_UID}/sync_profile`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/backups`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/sync_profile/current`).set({
      userId: ALICE_UID,
      cefrLevel: "A1",
      dailyGoalMinutes: 20,
      streakDays: 3,
      completedLessonsCount: 2,
      reviewedCardsCount: 15,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, read, list, and delete sync_profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const ref = aliceDb.doc(`users/${ALICE_UID}/sync_profile/current`);

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      displayName: "Alice",
      cefrLevel: "A2",
      uiLanguage: "en",
      supportLanguage: "tr",
      dailyGoalMinutes: 20,
      streakDays: 4,
      completedLessonsCount: 6,
      reviewedCardsCount: 40,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(ref.get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/sync_profile`).get());

  await assertSucceeds(
    ref.update({
      cefrLevel: "B1",
      streakDays: 5,
      updatedAt: updated,
    })
  );

  // Reject ghost field & immutable createdAt mutation
  await assertFails(ref.update({ isAdmin: true, updatedAt: updated }));
  await assertFails(ref.update({ createdAt: updated, updatedAt: updated }));

  // Reject future timestamp
  await assertFails(
    ref.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user isolation blocks Bob from Alice's profile and backups", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 5000);
    await ctx.firestore().doc(`users/${ALICE_UID}/sync_profile/current`).set({
      userId: ALICE_UID,
      cefrLevel: "A1",
      dailyGoalMinutes: 15,
      streakDays: 1,
      completedLessonsCount: 1,
      reviewedCardsCount: 5,
      createdAt: now,
      updatedAt: now,
    });
    await ctx.firestore().doc(`users/${ALICE_UID}/backups/latest`).set({
      userId: ALICE_UID,
      schemaVersion: 1,
      backupJson: '{"lessons":[]}',
      summary: "1 lesson, 5 cards",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/sync_profile/current`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/sync_profile`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/backups/latest`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/backups/latest`).delete());
});

test("Owner backups enforce schema bounds and reject extra id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const ref = aliceDb.doc(`users/${ALICE_UID}/backups/latest`);

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      schemaVersion: 1,
      backupJson: '{"version":1,"lessons":[]}',
      summary: "Initial backup",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    ref.update({
      backupJson: '{"version":1,"lessons":["a0_1"]}',
      summary: "Updated backup",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid CEFR and extra @DocumentId `id` field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/backups/bad_id`).set({
      id: "bad_id",
      userId: ALICE_UID,
      schemaVersion: 1,
      backupJson: "{}",
      summary: "Extra id",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sync_profile/bad_cefr`).set({
      userId: ALICE_UID,
      cefrLevel: "Z9",
      dailyGoalMinutes: 20,
      streakDays: 0,
      completedLessonsCount: 0,
      reviewedCardsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});
