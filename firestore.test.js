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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    fullName: "Aarav Sharma",
    email: "aarav@example.com",
    username: "aarav_travels",
    country: "India",
    state: "Delhi",
    city: "New Delhi",
    preferredLanguage: "English",
    preferredCurrency: "INR",
    travelInterests: ["Local Markets", "Street Food"],
    showPublicUsername: true,
    showProfilePhoto: false,
    notificationsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validContributionPayload(uid, ts) {
  return {
    userId: uid,
    contributorLabel: "aarav_travels",
    visibility: "public",
    contributionType: "PRODUCT",
    itemName: "Packaged Drinking Water",
    category: "Water & Beverages",
    brand: "Bisleri",
    quantity: 1.0,
    unit: "litre",
    price: 20.0,
    currency: "INR",
    shopName: "Janpath Corner Store",
    country: "India",
    state: "Delhi",
    city: "New Delhi",
    neighbourhood: "Connaught Place",
    observedDate: "2026-11-19",
    notes: "Sold at official MRP.",
    verificationStatus: "UNVERIFIED_COMMUNITY_REPORT",
    confirmationsCount: 0,
    disputesCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("price_contributions").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("price_contributions").doc("contrib_1").set(validContributionPayload(ALICE_UID, ts))
  );
});

test("User profile PII isolation & valid create/update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Alice creates her own profile (no @DocumentId `id` field)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts)));

  // Bob cannot read or update Alice's profile (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ city: "Mumbai", updatedAt: new Date(Date.now() - 1000) })
  );

  // Alice can partially update her own profile while preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "Jaipur",
      preferredCurrency: "USD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot inject ghost fields or change createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc("extra_profile").set({
      ...validProfilePayload(ALICE_UID, ts),
      isAdmin: true,
    })
  );
});

test("Saved products & locations under user subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_products").doc("sp_1").set({
      userId: ALICE_UID,
      itemName: "Packaged Drinking Water",
      category: "Water & Beverages",
      targetCity: "New Delhi",
      targetCountry: "India",
      referenceMinPrice: 20.0,
      referenceMaxPrice: 30.0,
      currency: "INR",
      watchEnabled: true,
      alertThresholdPercent: 20,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_products").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_products").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_locations").doc("loc_1").set({
      userId: ALICE_UID,
      country: "India",
      state: "Delhi",
      city: "New Delhi",
      neighbourhood: "Connaught Place",
      currency: "INR",
      offlineSaved: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_locations").get());
});

test("Price contributions enforce initial UNVERIFIED status, query alignment, and owner edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Reject self-verification or pre-inflated counters
  await assertFails(
    aliceDb.collection("price_contributions").doc("c_bad_1").set({
      ...validContributionPayload(ALICE_UID, ts),
      verificationStatus: "RECEIPT_VERIFIED",
    })
  );
  await assertFails(
    aliceDb.collection("price_contributions").doc("c_bad_2").set({
      ...validContributionPayload(ALICE_UID, ts),
      confirmationsCount: 5,
    })
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("price_contributions").doc("c_bad_ts").set(
      validContributionPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Valid create
  await assertSucceeds(
    aliceDb.collection("price_contributions").doc("c_1").set(validContributionPayload(ALICE_UID, ts))
  );

  // Filtered queries succeed; unfiltered list query fails
  await assertSucceeds(
    bobDb.collection("price_contributions").where("visibility", "==", "public").get()
  );
  await assertSucceeds(
    aliceDb.collection("price_contributions").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("price_contributions").get());

  // Bob cannot edit Alice's price fields
  await assertFails(
    bobDb.collection("price_contributions").doc("c_1").update({
      price: 999.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can edit her own price contribution
  await assertSucceeds(
    aliceDb.collection("price_contributions").doc("c_1").update({
      price: 25.0,
      notes: "Updated after checking receipt",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Community voting uses atomic batch with votes subcollection and prevents duplicate inflation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("price_contributions").doc("c_vote").set(validContributionPayload(ALICE_UID, ts))
  );

  // Incrementing confirmationsCount WITHOUT creating votes/{uid} must fail
  await assertFails(
    bobDb.collection("price_contributions").doc("c_vote").update({
      confirmationsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic WriteBatch creating vote + incrementing confirmationsCount by 1 succeeds
  const batch = bobDb.batch();
  const contribRef = bobDb.collection("price_contributions").doc("c_vote");
  const voteRef = contribRef.collection("votes").doc(BOB_UID);
  batch.set(voteRef, {
    userId: BOB_UID,
    voteType: "CONFIRM",
    createdAt: new Date(Date.now() - 1000),
  });
  batch.update(contribRef, {
    confirmationsCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Bob cannot vote a second time on the same contribution
  const duplicateBatch = bobDb.batch();
  duplicateBatch.set(voteRef, {
    userId: BOB_UID,
    voteType: "CONFIRM",
    createdAt: new Date(Date.now() - 500),
  });
  duplicateBatch.update(contribRef, {
    confirmationsCount: 2,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(duplicateBatch.commit());
});

test("Community reports allow flagging existing contributions and isolate reporter queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("price_contributions").doc("c_flag").set(validContributionPayload(ALICE_UID, ts))
  );

  await assertSucceeds(
    bobDb.collection("community_reports").doc("rep_1").set({
      userId: BOB_UID,
      targetContributionId: "c_flag",
      reason: "OUTLIER_OR_INCORRECT",
      details: "Standard 1L bottle here is INR 20 MRP.",
      suggestedPrice: 20.0,
      status: "PENDING",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(bobDb.collection("community_reports").where("userId", "==", BOB_UID).get());
  await assertFails(aliceDb.collection("community_reports").doc("rep_1").get());
  await assertFails(aliceDb.collection("community_reports").get());
});
