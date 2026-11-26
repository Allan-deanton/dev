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

test("Unauthenticated user cannot read or write any Track Record collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("activities").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("activities").doc("act_1").set({
      userId: ALICE_UID,
      title: "Morning Run",
      description: "5k run",
      category: "Exercise",
      dateKey: "2026-11-25",
      timeLabel: "07:00",
      durationMinutes: 35,
      status: "COMPLETED",
      notes: "Felt strong",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete UserProfile and ActivityRecord; ghost/id fields rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      dailyTargetMinutes: 120,
      remindersEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Activity create matching Kotlin payload (no @DocumentId `id`)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_1").set({
      userId: ALICE_UID,
      title: "Kotlin Architecture Study",
      description: "Compose state holders",
      category: "Programming",
      dateKey: "2026-11-25",
      timeLabel: "09:30",
      durationMinutes: 60,
      status: "PENDING",
      notes: "Review ViewModel patterns",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_1").update({
      status: "COMPLETED",
      notes: "Completed all modules",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List subcollection
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("activities").get());

  // Reject `@DocumentId` id field in body
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_2").set({
      id: "act_2",
      userId: ALICE_UID,
      title: "Bad payload",
      description: "",
      category: "Work",
      dateKey: "2026-11-25",
      timeLabel: "10:00",
      durationMinutes: 20,
      status: "PENDING",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_3").set({
      userId: ALICE_UID,
      title: "Future write",
      description: "",
      category: "Work",
      dateKey: "2026-11-25",
      timeLabel: "10:00",
      durationMinutes: 20,
      status: "PENDING",
      notes: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Delete succeeds for owner
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_1").delete());
});

test("Goals, Habits, HabitRecords, JournalEntries, Notifications, and Achievements enforce schema & ownership", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Goal
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Ship Track Record",
      description: "Complete all modules",
      timeframe: "WEEKLY",
      deadlineDate: "2026-11-30",
      progressPercent: 50,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Habit & HabitRecord
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").set({
      userId: ALICE_UID,
      name: "Daily Reading",
      category: "Reading",
      targetPerWeek: 7,
      currentStreak: 1,
      bestStreak: 1,
      totalCheckIns: 1,
      lastCheckedDate: "2026-11-25",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("habit_records").doc("hab_1_2026-11-25").set({
      userId: ALICE_UID,
      habitId: "hab_1",
      dateKey: "2026-11-25",
      completed: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Journal
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("journal_entries").doc("j_1").set({
      userId: ALICE_UID,
      dateKey: "2026-11-25",
      reflection: "Deep focus today.",
      lessonsLearned: "Keep tasks small.",
      challenges: "Context switching.",
      achievements: "Finished 3 milestones.",
      tomorrowIntentions: "Start with 45m reading.",
      mood: "FOCUSED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Notification
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("not_1").set({
      userId: ALICE_UID,
      title: "Habit Check-In",
      message: "Time for Daily Reading",
      reminderType: "HABIT",
      dueDate: "2026-11-25",
      dueTime: "20:00",
      read: false,
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Achievement
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("achievements").doc("ach_1").set({
      userId: ALICE_UID,
      code: "FIRST_ACTIVITY",
      title: "First Step",
      description: "Recorded your first activity.",
      category: "Activity",
      unlockedAtDate: "2026-11-25",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation: Bob cannot read or modify Alice's data
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").update({ name: "Hacked", updatedAt: now }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("journal_entries").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("achievements").get());

  // Invalid progressPercent (> 100) rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").update({
      progressPercent: 150,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
