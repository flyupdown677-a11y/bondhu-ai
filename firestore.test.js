const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_student_1";
const BOB = "bob_student_2";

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

test("Unauthenticated users are denied all access", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("studyLogs").get());
  await assertFails(db.collection("users").doc(ALICE).collection("reminders").get());
});

test("User profile create, partial update, shadow field & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 5000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Farabi",
      studyGroup: "Science",
      preferredLanguage: "Banglish",
      dailyGoalMinutes: 60,
      onboardingDone: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      dailyGoalMinutes: 90,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 1000) }));

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow field denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(BOB).set({
      userId: BOB,
      displayName: "Future",
      studyGroup: "undecided",
      preferredLanguage: "English",
      dailyGoalMinutes: 45,
      onboardingDone: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Study logs & quiz results validation and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("studyLogs").doc("log_1").set({
      userId: ALICE,
      subject: "Physics",
      chapter: "Motion",
      minutes: 45,
      confidence: 4,
      studyDate: "2026-12-19",
      notes: "Understood velocity graphs",
      createdAt: past,
    })
  );

  // Extra @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("studyLogs").doc("log_2").set({
      id: "log_2",
      userId: ALICE,
      subject: "Math",
      chapter: "Algebra",
      minutes: 30,
      confidence: 3,
      studyDate: "2026-12-19",
      notes: "",
      createdAt: past,
    })
  );

  // List own logs succeeds, Bob cannot list Alice's logs
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("studyLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("studyLogs").get());

  // Valid quiz result
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("quizResults").doc("q_1").set({
      userId: ALICE,
      subject: "General Math",
      chapter: "Algebra",
      score: 4,
      total: 5,
      quizDate: "2026-12-19",
      createdAt: past,
    })
  );

  // score > total rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("quizResults").doc("q_bad").set({
      userId: ALICE,
      subject: "General Math",
      chapter: "Algebra",
      score: 7,
      total: 5,
      quizDate: "2026-12-19",
      createdAt: past,
    })
  );
});

test("Reminders, animations & chat messages rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("reminders").doc("rem_1").set({
      userId: ALICE,
      title: "Revise Physics Ch 2",
      subject: "Physics",
      dueTime: "19:30",
      done: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("reminders").doc("rem_1").update({
      done: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid HH:MM format denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("reminders").doc("rem_bad").set({
      userId: ALICE,
      title: "Bad time",
      subject: "Math",
      dueTime: "25:99",
      done: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("animations").doc("anim_1").set({
      userId: ALICE,
      title: "Velocity vs Acceleration",
      subject: "Physics",
      summary: "Interactive car motion demo",
      htmlContent: "<!doctype html><html><body><canvas></canvas></body></html>",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("chatMessages").doc("msg_1").set({
      userId: ALICE,
      role: "user",
      teacherId: "science",
      text: "Explain Newton's second law using a rickshaw example",
      createdAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("chatMessages").doc("msg_bad").set({
      userId: ALICE,
      role: "admin",
      teacherId: "science",
      text: "Invalid role",
      createdAt: past,
    })
  );

  // English Expert teacherId allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("chatMessages").doc("msg_en").set({
      userId: ALICE,
      role: "user",
      teacherId: "english",
      text: "Check my grammar sentence please",
      createdAt: past,
    })
  );
});

test("Learner check-ins validation, privacy & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("checkIns").doc("ci_1").set({
      userId: ALICE,
      checkInDate: "2026-12-19",
      mood: "motivated",
      energy: 4,
      learningStyle: "visual",
      biggestChallenge: "Trigonometry formulas",
      winNote: "Completed motion graphs",
      createdAt: past,
    })
  );

  // Owner can list & delete own check-in
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("checkIns").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("checkIns").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("checkIns").doc("ci_1").delete());

  // Invalid mood rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("checkIns").doc("ci_bad_mood").set({
      userId: ALICE,
      checkInDate: "2026-12-19",
      mood: "superman",
      energy: 4,
      learningStyle: "visual",
      biggestChallenge: "",
      winNote: "",
      createdAt: past,
    })
  );

  // Out-of-range energy rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("checkIns").doc("ci_bad_energy").set({
      userId: ALICE,
      checkInDate: "2026-12-19",
      mood: "okay",
      energy: 9,
      learningStyle: "examples",
      biggestChallenge: "",
      winNote: "",
      createdAt: past,
    })
  );

  // Owner can delete
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("checkIns").doc("ci_1").delete());
});

test("Syllabus chapter progress rules, updates & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 5000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("syllabusProgress").doc("physics_ch02").set({
      userId: ALICE,
      chapterKey: "physics_ch02",
      subject: "Physics",
      chapterNumber: 2,
      title: "Motion",
      status: "learning",
      updatedAt: past,
    })
  );

  // Valid status transition update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("syllabusProgress").doc("physics_ch02").update({
      status: "revised",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid status denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("syllabusProgress").doc("physics_ch02").update({
      status: "mastered_99",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mismatched chapterKey rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("syllabusProgress").doc("physics_ch03").set({
      userId: ALICE,
      chapterKey: "wrong_key",
      subject: "Physics",
      chapterNumber: 3,
      title: "Force",
      status: "not_started",
      updatedAt: past,
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE).collection("syllabusProgress").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("syllabusProgress").doc("physics_ch02").update({
      status: "not_started",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Motivation state rules, freeze bounds & cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 5000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("motivation").doc("state").set({
      userId: ALICE,
      visionText: "I want to make my parents proud and build apps.",
      freezeDates: ["2026-12-18"],
      lowEnergyWinDates: ["2026-12-19"],
      freezesRemaining: 2,
      updatedAt: past,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("motivation").doc("state").update({
      freezesRemaining: 1,
      freezeDates: ["2026-12-18", "2026-12-17"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Wrong document ID rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("motivation").doc("other").set({
      userId: ALICE,
      visionText: "Bad id",
      freezeDates: [],
      lowEnergyWinDates: [],
      freezesRemaining: 2,
      updatedAt: past,
    })
  );

  // Out-of-bounds freezesRemaining rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("motivation").doc("state").update({
      freezesRemaining: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE).collection("motivation").doc("state").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("motivation").doc("state").update({
      visionText: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

