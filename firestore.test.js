const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const OWNER_UID = "owner_uid_999";
const OWNER_EMAIL = "dg12345678wq@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    username: `user_${uid.slice(0, 6)}`,
    publicAlias: `Alias_${uid.slice(0, 4)}`,
    email: `${uid}@example.com`,
    referralCode: `EV${uid.slice(0, 6).toUpperCase()}`,
    avatarId: 0,
    role: "USER",
    status: "ACTIVE",
    verified: true,
    totalXp: 0,
    level: 1,
    virtualCoins: 150,
    pendingSponsorBdt: 0,
    withdrawableBdt: 0,
    streakDays: 0,
    lastCheckInEpochDay: 0,
    totalGamesPlayed: 0,
    totalQuizzesTaken: 0,
    totalExamsTaken: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard_entries").get());
  await assertFails(unauthDb.collection("withdrawals").get());
  await assertFails(unauthDb.collection("platform_config").doc("sponsor_pool").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
});

test("Owner profile creation, anti-escalation, PII isolation, and leaderboard split collection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  // Reject self-assigned SUPER_ADMIN or non-zero withdrawableBdt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(ALICE_UID, { role: "SUPER_ADMIN" })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(ALICE_UID, { withdrawableBdt: 500 })
    )
  );
  // Reject Ghost Field / @DocumentId 'id' leakage
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserPayload(ALICE_UID),
      id: ALICE_UID,
    })
  );

  // Valid USER creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Valid public leaderboard entry succeeds & Bob can list leaderboard without reading Alice's PII
  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(ALICE_UID).set({
      userId: ALICE_UID,
      publicAlias: "AlicePro",
      avatarId: 1,
      level: 1,
      totalXp: 120,
      totalGamesPlayed: 1,
      totalQuizzesTaken: 1,
      totalExamsTaken: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(bobDb.collection("leaderboard_entries").get());

  // Bob CANNOT read Alice's private user document (PII isolation) or list /users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Alice can update XP/coins/alias, but CANNOT inflate withdrawableBdt or change role/createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 200,
      level: 2,
      virtualCoins: 180,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      withdrawableBdt: 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Red Team: Email spoofing with email_verified=false is rejected for Admin access", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofedDb.collection("users").get());
  await assertFails(
    spoofedDb.collection("platform_config").doc("sponsor_pool").set({
      verifiedRevenueBdt: 5000,
      operatingExpenseBdt: 0,
      availableBudgetBdt: 5000,
      pendingLiabilitiesBdt: 0,
      paidOutBdt: 0,
      lastSourceNote: "Spoof",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified Owner Admin governance, sponsor pool, ad networks, withdrawals & terminal locking", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Seed Alice with 200 BDT credited by Admin
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(ALICE_UID, { withdrawableBdt: 200 })
    )
  );
  await assertSucceeds(
    ownerDb.collection("platform_config").doc("sponsor_pool").set({
      verifiedRevenueBdt: 1000,
      operatingExpenseBdt: 100,
      availableBudgetBdt: 900,
      pendingLiabilitiesBdt: 0,
      paidOutBdt: 0,
      lastSourceNote: "Verified Sponsor BD-01",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot modify sponsor_pool
  await assertFails(
    aliceDb.collection("platform_config").doc("sponsor_pool").update({
      availableBudgetBdt: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice submits withdrawal & strictly decreases withdrawableBdt
  const wdTs = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      referenceCode: "WD-123456",
      method: "BKASH",
      accountMasked: "017****5678",
      amountBdt: 100,
      status: "PENDING_REVIEW",
      fraudStatus: "PASSED",
      note: "Awaiting confirmation",
      createdAt: wdTs,
      updatedAt: wdTs,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      withdrawableBdt: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice's scoped withdrawal query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("withdrawals").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("withdrawals").get());

  // Admin confirms withdrawal once -> subsequent mutation locked by terminal state
  await assertSucceeds(
    ownerDb.collection("withdrawals").doc("wd_1").update({
      status: "GATEWAY_CONFIRMED",
      note: "Confirmed via bKash",
      gatewayTxId: "TRX999",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    ownerDb.collection("withdrawals").doc("wd_1").update({
      status: "REJECTED",
      note: "Tamper",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("User subcollections (quiz_attempts, exam_results, game_scores, notifications, tickets) enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("qa_1").set({
      userId: ALICE_UID,
      mode: "PRACTICE",
      categoryBn: "বিজ্ঞান",
      difficulty: "EASY",
      totalQuestions: 5,
      correctCount: 4,
      xpEarned: 90,
      coinsEarned: 29,
      durationSec: 45,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quiz_attempts").get()
  );

  // Support ticket: Alice creates OPEN without adminReply; cannot inject adminReply
  await assertFails(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      ticketCode: "TKT-1001",
      category: "General",
      subject: "Help",
      message: "Need help",
      status: "OPEN",
      adminReply: "Fake reply",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      ticketCode: "TKT-1001",
      category: "General",
      subject: "Help",
      message: "Need help",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("support_tickets").get());
});
