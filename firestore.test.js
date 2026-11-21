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

// 1. Unauthenticated checks
test("Unauthenticated user: cannot read or write user profile", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Alice",
    email: "alice@test.com",
    createdAt: new Date(),
    updatedAt: new Date()
  }));
});

// 2. Profile create and read
test("Authenticated user: can create and read their own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Astral",
      email: "alice@test.com",
      birthDate: "1995-06-21",
      birthTime: "14:30",
      birthCity: "New York, USA",
      birthLatitude: 40.7128,
      birthLongitude: -74.0060,
      createdAt: new Date(),
      updatedAt: new Date()
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
});

// 3. Cross-user isolation
test("Cross-user isolation: Bob cannot read Alice's profile or subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@test.com",
      createdAt: new Date(),
      updatedAt: new Date()
    });
    await context.firestore().collection("users").doc(ALICE_UID).collection("lists").doc("list_1").set({
      userId: ALICE_UID,
      name: "Dream Trips",
      createdAt: new Date(),
      updatedAt: new Date()
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lists").doc("list_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("lists").get());
});

// 4. Custom Lists CRUD
test("Authenticated user: can manage custom lists", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const listRef = aliceDb.collection("users").doc(ALICE_UID).collection("lists").doc("list_1");

  await assertSucceeds(
    listRef.set({
      userId: ALICE_UID,
      name: "Relocation Options",
      description: "Sun & Jupiter lines for high career and abundance",
      colorTag: "#4CAF50",
      createdAt: new Date(),
      updatedAt: new Date()
    })
  );

  await assertSucceeds(listRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("lists").get());

  await assertSucceeds(
    listRef.update({
      name: "Top Relocation Cities",
      updatedAt: new Date()
    })
  );

  await assertSucceeds(listRef.delete());
});

// 5. Location Inquiries CRUD
test("Authenticated user: can manage location inquiries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const inqRef = aliceDb.collection("users").doc(ALICE_UID).collection("inquiries").doc("inq_tokyo");

  await assertSucceeds(
    inqRef.set({
      userId: ALICE_UID,
      locationName: "Tokyo, Japan",
      latitude: 35.6762,
      longitude: 139.6503,
      listIds: ["list_1"],
      topLine: "Venus MC - Artistic Career & Harmony",
      summary: "Exceptional career recognition and social harmony.",
      resonanceScore: 94,
      category: "Career",
      userNotes: "Visit in spring for cherry blossoms",
      vibeChecks: ["[5★ | Electric & Inspired | Nov 14] Shibuya sunset felt unstoppable."],
      createdAt: new Date(),
      updatedAt: new Date()
    })
  );

  await assertSucceeds(inqRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inquiries").get());

  await assertSucceeds(
    inqRef.update({
      vibeChecks: [
        "[5★ | Electric & Inspired | Nov 14] Shibuya sunset felt unstoppable.",
        "[4★ | Peaceful Sanctuary | Nov 15] Meiji Shrine reset my mood."
      ],
      userNotes: "Updated spring itinerary",
      updatedAt: new Date()
    })
  );

  // Reject oversized vibeChecks array (> 30)
  const tooManyVibes = Array.from({ length: 31 }, (_, i) => `[5★ | Flow | Day ${i}] Note ${i}`);
  await assertFails(
    inqRef.update({
      vibeChecks: tooManyVibes,
      updatedAt: new Date()
    })
  );
});

// 6. Profile onboardingCompleted toggle
test("Authenticated user: can set onboardingCompleted boolean and rejects invalid type", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alice Astral",
      email: "alice@test.com",
      onboardingCompleted: true,
      createdAt: new Date(),
      updatedAt: new Date()
    })
  );

  // Reject non-boolean onboardingCompleted
  await assertFails(
    profileRef.update({
      onboardingCompleted: "yes",
      updatedAt: new Date()
    })
  );
});

// 7. Travel Crew Friends CRUD & Cross-user isolation
test("Authenticated user: can manage saved friends and Bob is isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const friendRef = aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc("friend_maya");

  await assertSucceeds(
    friendRef.set({
      userId: ALICE_UID,
      name: "Maya",
      birthDate: "1994-08-14",
      birthTime: "11:20",
      birthCity: "Los Angeles, USA",
      birthLatitude: 34.0522,
      birthLongitude: -118.2437,
      humanDesignType: "Projector",
      sunSign: "Leo",
      risingSign: "Libra",
      createdAt: new Date(),
      updatedAt: new Date()
    })
  );

  await assertSucceeds(friendRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").get());

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("friends").doc("friend_maya").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("friends").get());

  // Reject invalid latitude (> 90)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc("bad_friend").set({
      userId: ALICE_UID,
      name: "Invalid",
      birthDate: "1994-08-14",
      birthTime: "11:20",
      birthCity: "Mars",
      birthLatitude: 120.0,
      birthLongitude: 0.0,
      createdAt: new Date(),
      updatedAt: new Date()
    })
  );

  await assertSucceeds(friendRef.delete());
});

