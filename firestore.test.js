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

test("Unauthenticated user cannot read or write profiles, opponents, or matches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("opponents").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("opponents").doc("opp_1").set({
      userId: ALICE_UID,
      firstName: "Anita",
      lastName: "Lopez",
      sport: "TENNIS",
      dominantHand: "RIGHT",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Gilberto",
      email: "gilberto@example.com",
      dominantHand: "RIGHT",
      language: "SYSTEM",
      theme: "SYSTEM",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "DARK",
      language: "ES",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / immutable field mutation / cross-user access
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Opponents CRUD, partial update, validation bounds, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Valid Kotlin create payload (no `id` field, optional null fields omitted)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("opponents").doc("opp_anita").set({
      userId: ALICE_UID,
      firstName: "Anita",
      lastName: "Garcia",
      club: "Club Tenis",
      sport: "TENNIS",
      dominantHand: "LEFT",
      notes: "Strong forehand",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List subcollection succeeds even for empty or populated collection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("opponents").get()
  );

  // Update notes only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("opponents").doc("opp_anita").update({
      notes: "Strong forehand, avoid high balls",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject `@DocumentId` id field leakage
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("opponents").doc("opp_bad").set({
      id: "opp_bad",
      userId: ALICE_UID,
      firstName: "Bad",
      lastName: "Id",
      sport: "TENNIS",
      dominantHand: "RIGHT",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp & cross-user read/write
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("opponents").doc("opp_future").set({
      userId: ALICE_UID,
      firstName: "Future",
      lastName: "Boy",
      sport: "TENNIS",
      dominantHand: "RIGHT",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("opponents").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("opponents").doc("opp_anita").delete());
});

test("Matches CRUD (Singles & Doubles, archive, rating, sets) and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Valid Singles match
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").set({
      userId: ALICE_UID,
      opponentId: "opp_anita",
      opponentName: "Anita Garcia",
      sport: "TENNIS",
      format: "SINGLES",
      surface: "HARD",
      matchDateMillis: Date.now() - 86400000,
      durationMinutes: 60,
      location: "Center Court",
      result: "WON",
      sets: [
        { setNumber: 1, userGames: 6, opponentGames: 3 },
        { setNumber: 2, userGames: 6, opponentGames: 4 },
      ],
      notes: "Good serve today",
      rating: 5,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid Doubles match saved as TIED / INCOMPLETE
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_2").set({
      userId: ALICE_UID,
      opponentId: "opp_francesco",
      opponentName: "Francesco Rossi",
      teammateId: "opp_anita",
      teammateName: "Anita Garcia",
      opponent2Id: "opp_rocio",
      opponent2Name: "Rocio Diaz",
      sport: "TENNIS",
      format: "DOUBLES",
      surface: "CLAY",
      matchDateMillis: Date.now() - 3600000,
      durationMinutes: 90,
      result: "INCOMPLETE",
      sets: [
        { setNumber: 1, userGames: 6, opponentGames: 4 },
        { setNumber: 2, userGames: 4, opponentGames: 6 },
      ],
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Archive toggle partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").update({
      archived: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List matches succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );

  // Reject invalid rating (> 5), empty sets, immutable createdAt mutation, and cross-user access
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_bad_rating").set({
      userId: ALICE_UID,
      opponentId: "opp_anita",
      opponentName: "Anita Garcia",
      sport: "TENNIS",
      format: "SINGLES",
      surface: "HARD",
      matchDateMillis: Date.now(),
      durationMinutes: 30,
      result: "WON",
      sets: [{ setNumber: 1, userGames: 6, opponentGames: 0 }],
      rating: 6,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").delete());
});
