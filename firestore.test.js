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

function validUserProfile(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Ahmed Hassan",
    currentLevel: "A0",
    dailyGoalMinutes: 10,
    preferredAccent: "US",
    speechRate: 1.0,
    arabicHelpEnabled: true,
    leaderboardOptIn: true,
    microModeEnabled: false,
    darkModePref: "SYSTEM",
    fontScalePref: "NORMAL",
    streakDays: 1,
    totalXp: 25,
    studyMinutesTotal: 10,
    wordsLearnedCount: 5,
    speakingAccuracySum: 85.5,
    speakingAttemptsCount: 1,
    lastActiveDate: "2026-12-11",
    placementCompleted: false,
    reminderHour: 20,
    reminderMinute: 0,
    reminderEnabled: false,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("optedIn", "==", true).get()
  );
});

test("Authenticated owner can create and partially update UserProfile; rejects ghost fields and invalid level", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validUserProfile(ALICE_UID)));
  await assertSucceeds(
    profileRef.update({
      currentLevel: "A1",
      totalXp: 120,
      placementCompleted: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId id injection
  await assertFails(
    profileRef.update({
      id: ALICE_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject invalid CEFR level
  await assertFails(
    profileRef.update({
      currentLevel: "C9",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation on users/{uid} and subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("reviews")
      .doc("vocab_hello")
      .set({
        userId: BOB_UID,
        vocabId: "vocab_hello",
        word: "Hello",
        ipa: "/həˈloʊ/",
        meaningAr: "أهلاً",
        exampleEn: "Hello, I am Omar.",
        exampleAr: "أهلاً، أنا عمر.",
        soundTipAr: "انطق الهاء بوضوح.",
        levelId: "A0",
        easeFactor: 2.5,
        intervalDays: 1,
        repetitions: 1,
        dueAtMillis: Date.now(),
        lastQuality: 4,
        wrongCount: 0,
        savedByUser: true,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reviews").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("progress")
      .doc("a0_u1_l1")
      .set({
        userId: ALICE_UID,
        lessonId: "a0_u1_l1",
        unitId: "a0_u1",
        levelId: "A0",
        completed: true,
        bestScore: 100,
        attemptsCount: 1,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create and update progress, reviews, streakLogs, and immutable attempts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const progressRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("progress")
    .doc("a0_u1_l1");
  await assertSucceeds(
    progressRef.set({
      userId: ALICE_UID,
      lessonId: "a0_u1_l1",
      unitId: "a0_u1",
      levelId: "A0",
      completed: true,
      bestScore: 90,
      attemptsCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    progressRef.update({
      bestScore: 100,
      attemptsCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const reviewRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reviews")
    .doc("v_water");
  await assertSucceeds(
    reviewRef.set({
      userId: ALICE_UID,
      vocabId: "v_water",
      word: "Water",
      ipa: "/ˈwɔːtər/",
      meaningAr: "ماء",
      exampleEn: "I drink water every morning.",
      exampleAr: "أشرب الماء كل صباح.",
      soundTipAr: "حرف W ينطق بضم الشفتين مثل الواو.",
      levelId: "A1",
      easeFactor: 2.5,
      intervalDays: 1,
      repetitions: 1,
      dueAtMillis: Date.now() + 86400000,
      lastQuality: 4,
      wrongCount: 0,
      savedByUser: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    reviewRef.update({
      easeFactor: 2.6,
      intervalDays: 6,
      repetitions: 2,
      dueAtMillis: Date.now() + 6 * 86400000,
      lastQuality: 5,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  const attemptRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("attempts")
    .doc("att_1");
  await assertSucceeds(
    attemptRef.set({
      userId: ALICE_UID,
      lessonId: "a0_u1_l1",
      exerciseId: "ex_1",
      exerciseType: "SPEAK_SENTENCE",
      score: 88,
      recognizedText: "hello my name is sara",
      durationSec: 6,
      createdAt: now,
    })
  );
  // Attempts are immutable
  await assertFails(attemptRef.update({ score: 100 }));

  const streakRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("streakLogs")
    .doc("2026-12-11");
  await assertSucceeds(
    streakRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-11",
      minutesStudied: 10,
      xpEarned: 45,
      lessonsCompleted: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Leaderboard enforces optedIn filter on list and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ahmed",
      currentLevel: "A1",
      weeklyXp: 240,
      streakDays: 5,
      optedIn: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can list optedIn == true entries
  await assertSucceeds(
    bobDb.collection("leaderboard").where("optedIn", "==", true).get()
  );
  // Unfiltered list query must fail
  await assertFails(bobDb.collection("leaderboard").get());
  // Bob cannot modify Alice's entry
  await assertFails(
    bobDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .update({ weeklyXp: 9999, updatedAt: now })
  );
});
