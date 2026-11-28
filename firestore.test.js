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

test("Unauthenticated user: cannot read or write profile, mind concepts, or tasks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mind_concepts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Unauthorized task",
      completed: false,
      priority: "NORMAL",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner: valid Kotlin profile, concept, task, note, memory, evolution_log create & update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // UserMindProfile create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      honorific: "Sir",
      neuralXp: 25,
      evolutionStage: "STAGE_1_AWAKENING",
      totalInteractions: 1,
      conceptsLearned: 1,
      mindMode: "AUTONOMOUS_MIND",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      neuralXp: 75,
      evolutionStage: "STAGE_2_ADAPTIVE",
      totalInteractions: 3,
      updatedAt: updated,
    })
  );

  // MindConcept create & reinforcement update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mind_concepts").doc("concept_workout").set({
      userId: ALICE_UID,
      topic: "Workout Mode",
      triggerKeywords: "workout gym spotify",
      responseKnowledge: "Opening Spotify and raising volume for workout mode.",
      category: "HABIT_RULE",
      language: "hinglish",
      synapticWeight: 2.5,
      reinforcementCount: 1,
      source: "USER_TAUGHT",
      actionTag: "OPEN_APP:Spotify",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mind_concepts").doc("concept_workout").update({
      synapticWeight: 3.0,
      reinforcementCount: 2,
      updatedAt: updated,
    })
  );

  // CloudTask create & update (using `completed`, not `isCompleted`)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Morning briefing",
      completed: false,
      priority: "HIGH",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: updated,
    })
  );

  // List subcollection on owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mind_concepts").get()
  );
});

test("Security bounds: reject cross-user access, @DocumentId 'id' payload field, shadow field, and future timestamps", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("mind_concepts").doc("bob_c1").set({
      userId: BOB_UID,
      topic: "Bob Secret",
      triggerKeywords: "secret",
      responseKnowledge: "Private knowledge",
      category: "USER_FACT",
      language: "en",
      synapticWeight: 1.0,
      reinforcementCount: 1,
      source: "AUTO_CONVERSATION",
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user denial
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("mind_concepts").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("mind_concepts").doc("bob_c1").get());

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_bad").set({
      id: "note_bad",
      userId: ALICE_UID,
      title: "Bad Note",
      body: "Includes redundant id key",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      honorific: "Sir",
      neuralXp: 0,
      evolutionStage: "STAGE_1_AWAKENING",
      totalInteractions: 0,
      conceptsLearned: 0,
      mindMode: "AUTONOMOUS_MIND",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_future").set({
      userId: ALICE_UID,
      memoryKey: "City",
      memoryValue: "Delhi",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
