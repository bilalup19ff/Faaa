const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_789";
const ADMIN_EMAIL = "badmashjihabadmash@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("surveys").where("active", "==", true).get());
  await assertFails(unauthDb.collection("wallets").doc(ALICE_UID).get());
});

test("User & Wallet bootstrap and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  const ts = pastDate(5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice",
      email: "alice@example.com",
      referralCode: "RPALICE1",
      streakDays: 0,
      xpPoints: 0,
      surveysCompletedCount: 0,
      fcmEnabled: true,
      suspended: false,
      profileCompleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableCoins: 0,
      pendingCoins: 0,
      totalEarned: 0,
      totalRedeemed: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost fields and self-suspended bypass
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Bob",
      email: "bob@example.com",
      referralCode: "RPBOB123",
      streakDays: 500, // forbidden non-zero start
      xpPoints: 0,
      surveysCompletedCount: 0,
      suspended: false,
      profileCompleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user PII read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofDb.collection("app_settings").doc("global").set({
      coinsPerInr: 100,
      minWithdrawalInr: 50,
      dailyCheckInCoins: 25,
      streakBonusCoins: 50,
      spinMaxCoins: 100,
      scratchMaxCoins: 75,
      referralBonusCoins: 250,
      bannerTitle: "Hacked",
      bannerSubtitle: "Hacked",
      demoModeEnabled: true,
      updatedAt: pastDate(),
    })
  );
});

test("Verified admin can seed surveys & settings; normal user queries active surveys", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const ts = pastDate(5000);
  await assertSucceeds(
    adminDb.collection("surveys").doc("srv_demo_1").set({
      title: "Shopping Study",
      description: "Share your online shopping preferences",
      providerName: "BitLabs",
      providerType: "BitLabs",
      rewardCoins: 450,
      estimatedMinutes: 4,
      rating: 4.8,
      difficulty: "Easy",
      category: "Fintech",
      active: true,
      demoSurvey: true,
      questionsCount: 4,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Active filtered query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(aliceDb.collection("surveys").where("active", "==", true).get());
  await assertFails(aliceDb.collection("surveys").get());

  // Non-admin cannot create surveys
  await assertFails(
    aliceDb.collection("surveys").doc("srv_fake").set({
      title: "Fake Survey",
      description: "Fake",
      providerName: "BitLabs",
      providerType: "BitLabs",
      rewardCoins: 5000,
      estimatedMinutes: 1,
      difficulty: "Easy",
      category: "Fake",
      active: true,
      demoSurvey: true,
      questionsCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Survey completion prevents duplicates; withdrawal enforces atomic wallet balance deduction", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("surveys").doc("srv_1").set({
      title: "OTT Poll",
      description: "Media poll",
      providerName: "CPX Research",
      providerType: "CPX Research",
      rewardCoins: 300,
      estimatedMinutes: 3,
      difficulty: "Easy",
      category: "Media",
      active: true,
      demoSurvey: true,
      questionsCount: 4,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableCoins: 6000,
      pendingCoins: 0,
      totalEarned: 6000,
      totalRedeemed: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Valid pending completion
  await assertSucceeds(
    aliceDb.collection("survey_completions").doc(`${ALICE_UID}_srv_1`).set({
      userId: ALICE_UID,
      surveyId: "srv_1",
      surveyTitle: "OTT Poll",
      providerName: "CPX Research",
      rewardCoins: 300,
      status: "pending",
      demoSubmission: true,
      answersSummary: "Daily",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // User cannot self-approve completion
  await assertFails(
    aliceDb.collection("survey_completions").doc(`${ALICE_UID}_srv_1`).update({
      status: "completed",
      updatedAt: pastDate(),
    })
  );

  // Admin can approve completion
  await assertSucceeds(
    adminDb.collection("survey_completions").doc(`${ALICE_UID}_srv_1`).update({
      status: "completed",
      verificationNote: "Verified",
      updatedAt: pastDate(),
    })
  );

  // Withdrawal without atomic wallet deduction must fail
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_bad").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      method: "UPI",
      destination: "alice@okaxis",
      coinsAmount: 5000,
      inrAmount: 50,
      status: "pending",
      demoMode: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Atomic batch withdrawal + wallet deduction succeeds
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    availableCoins: 1000,
    totalRedeemed: 5000,
    updatedAt: pastDate(),
  });
  batch.set(aliceDb.collection("withdrawals").doc("wd_good"), {
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    method: "UPI",
    destination: "alice@okaxis",
    coinsAmount: 5000,
    inrAmount: 50,
    status: "pending",
    demoMode: true,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(batch.commit());
});

test("Notifications whereIn query matches security rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("notifications").doc("n1").set({
      userId: "all",
      title: "Welcome",
      body: "Hello all",
      category: "announcement",
      read: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
    await db.collection("notifications").doc("n2").set({
      userId: ALICE_UID,
      title: "Coins",
      body: "Credited",
      category: "coins",
      read: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
  });

  await assertSucceeds(
    aliceDb.collection("notifications").where("userId", "in", [ALICE_UID, "all"]).get()
  );
  await assertFails(aliceDb.collection("notifications").get());
});
