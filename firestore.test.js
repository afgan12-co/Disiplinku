const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("habitLogs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("evaluations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
});

test("Habits: owner create, partial update, list, and negative security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Valid create (no @DocumentId `id` field, optional reminderTime present)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set({
      userId: ALICE_UID,
      title: "Bangun Pagi & Olahraga",
      description: "Lari 20 menit setelah bangun tidur",
      timeOfDay: "PAGI",
      iconKey: "FITNESS",
      reminderTime: "05:30",
      targetDaysPerWeek: 6,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid create without optional reminderTime
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_2").set({
      userId: ALICE_UID,
      title: "Membaca Buku 15 Menit",
      description: "",
      timeOfDay: "MALAM",
      iconKey: "BOOK",
      targetDaysPerWeek: 7,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // List query matching Kotlin observeHabits
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );

  // Valid partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      title: "Lari Pagi 30 Menit",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost `id` field or future timestamp or invalid enum or immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_bad").set({
      id: "habit_bad",
      userId: ALICE_UID,
      title: "Invalid",
      description: "",
      timeOfDay: "PAGI",
      iconKey: "CHECK",
      targetDaysPerWeek: 7,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_future").set({
      userId: ALICE_UID,
      title: "Future Time",
      description: "",
      timeOfDay: "PAGI",
      iconKey: "CHECK",
      targetDaysPerWeek: 7,
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("HabitLogs: requires existing parent habit on create and enforces owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("h_run").set({
      userId: ALICE_UID,
      title: "Lari",
      description: "",
      timeOfDay: "PAGI",
      iconKey: "FITNESS",
      targetDaysPerWeek: 5,
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Orphaned log for missing habit fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs").doc("missing_20261215").set({
      userId: ALICE_UID,
      habitId: "missing",
      dateKey: "2026-12-15",
      completed: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid log creation and toggle update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs").doc("h_run_20261215").set({
      userId: ALICE_UID,
      habitId: "h_run",
      dateKey: "2026-12-15",
      completed: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitLogs").doc("h_run_20261215").update({
      completed: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("habitLogs").doc("h_run_20261215").get()
  );
});

test("Evaluations and Notes: owner CRUD and strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Evaluation keyed by yyyy-MM-dd
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("2026-12-15").set({
      userId: ALICE_UID,
      dateKey: "2026-12-15",
      disciplineScore: 4,
      mood: "FOKUS",
      wins: "Berhasil bangun pukul 05.00 dan membaca 20 halaman.",
      obstacles: "Agak mengantuk di siang hari.",
      tomorrowPlan: "Tidur lebih awal pukul 22.00.",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("2026-12-15").update({
      disciplineScore: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid score (6) fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("2026-12-16").set({
      userId: ALICE_UID,
      dateKey: "2026-12-16",
      disciplineScore: 6,
      mood: "FOKUS",
      wins: "",
      obstacles: "",
      tomorrowPlan: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Daily note CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-15",
      title: "Refleksi Hari Pertama",
      content: "Konsistensi kecil setiap hari jauh lebih kuat daripada semangat sesaat.",
      tag: "REFLEKSI",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      content: "Catatan diperbarui dengan rencana esok pagi.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("2026-12-15").get()
  );
});
