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

function validProfile(uid, now) {
  return {
    userId: uid,
    callsign: "Michael",
    personalityMode: "CLASSIC_80S",
    provider: "GEMINI_AI_LOGIC",
    visualizerMode: "DUAL",
    missionCount: 0,
    pilotRank: "ROOKIE",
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

test("Unauthenticated users cannot access profiles or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
});

test("Owner can create, read, and partially update PilotProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      callsign: "Ace",
      personalityMode: "ARCADE_90S",
      missionCount: 5,
      pilotRank: "FIELD_AGENT",
      updatedAt: updated,
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      callsign: "TimeTraveler",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      personalityMode: "EVIL_KARR",
      updatedAt: updated,
    })
  );
});

test("Owner can create, list, and delete TranscriptEntry messages; updates blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Empty subcollection list must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").orderBy("createdAt").get()
  );

  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      role: "USER",
      text: "KITT, activate Turbo Boost!",
      personaTag: "CLASSIC_80S",
      createdAt: past,
    })
  );

  // Optional personaTag omitted must succeed
  const msg2Ref = aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_2");
  await assertSucceeds(
    msg2Ref.set({
      role: "KITT",
      text: "Turbo Boost engaged. Do try to keep us on the asphalt.",
      createdAt: past,
    })
  );

  // Reject @DocumentId `id` key in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_bad").set({
      id: "msg_bad",
      role: "USER",
      text: "Bad payload",
      createdAt: past,
    })
  );

  // Reject immutable transcript update
  await assertFails(msgRef.update({ text: "Tampered" }));

  // List and delete succeed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").orderBy("createdAt").get()
  );
  await assertSucceeds(msgRef.delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past));
    await db.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      role: "KITT",
      text: "Classified mission log.",
      createdAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ callsign: "Hijacked", updatedAt: past })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").delete()
  );
});
