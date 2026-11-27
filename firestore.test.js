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

  // Admin can mark withdrawal processing and then completed
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_good").update({
      status: "processing",
      adminNote: "Initiating UPI payout",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_good").update({
      status: "completed",
      transactionRef: "UTR1234567890",
      adminNote: "Paid via UPI",
      updatedAt: pastDate(),
    })
  );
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

test("Public user can submit built-in demo_* survey without prior cloud seeding and claim game rewards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice",
      email: "alice@example.com",
      referralCode: "RPALICE1",
      streakDays: 0,
      xpPoints: 0,
      surveysCompletedCount: 0,
      fcmEnabled: true,
      suspended: false,
      profileCompleted: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableCoins: 100,
      pendingCoins: 0,
      totalEarned: 100,
      totalRedeemed: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Built-in demo survey completion succeeds even before surveys collection is seeded
  await assertSucceeds(
    aliceDb.collection("survey_completions").doc(`${ALICE_UID}_demo_bitlabs_shopping`).set({
      userId: ALICE_UID,
      surveyId: "demo_bitlabs_shopping",
      surveyTitle: "Online Shopping & UPI Habits 2026",
      providerName: "BitLabs",
      rewardCoins: 450,
      status: "pending",
      demoSubmission: true,
      answersSummary: "q1=Daily",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Forging arbitrary non-demo surveyId fails
  await assertFails(
    aliceDb.collection("survey_completions").doc(`${ALICE_UID}_fake_id`).set({
      userId: ALICE_UID,
      surveyId: "fake_id",
      surveyTitle: "Fake",
      providerName: "Fake",
      rewardCoins: 500,
      status: "pending",
      demoSubmission: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Game reward transaction + wallet credit succeeds (<= 250 coins)
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    xpPoints: 25,
    updatedAt: pastDate(),
  });
  batch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    availableCoins: 135,
    totalEarned: 135,
    updatedAt: pastDate(),
  });
  batch.set(aliceDb.collection("transactions").doc(`game_coin_rush_${ALICE_UID}_2026-11-25`), {
    userId: ALICE_UID,
    title: "Coin Catcher Blitz Reward",
    description: "Mini-game reward",
    type: "game_reward",
    status: "completed",
    coins: 35,
    inrEquivalent: 0.35,
    referenceId: "coin_rush_2026-11-25",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(batch.commit());

  // Verified survey completion (<= 250 coins) auto-credits availableCoins + surveysCompletedCount
  const srvBatch = aliceDb.batch();
  srvBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    xpPoints: 55,
    surveysCompletedCount: 1,
    updatedAt: pastDate(),
  });
  srvBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    availableCoins: 170,
    totalEarned: 170,
    updatedAt: pastDate(),
  });
  srvBatch.set(aliceDb.collection("survey_completions").doc(`${ALICE_UID}_demo_cpx_streaming`), {
    userId: ALICE_UID,
    surveyId: "demo_cpx_streaming",
    surveyTitle: "Mobile Entertainment & OTT Preferences",
    providerName: "CPX Research",
    rewardCoins: 35,
    status: "completed",
    demoSubmission: true,
    verificationNote: "Verified & Credited",
    answersSummary: "q1=Daily; q_verify=Confirm Media Survey; verified=true",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  srvBatch.set(aliceDb.collection("transactions").doc(`tx_${ALICE_UID}_demo_cpx_streaming`), {
    userId: ALICE_UID,
    title: "Mobile Entertainment & OTT Preferences",
    description: "CPX Research • Verified",
    type: "survey",
    status: "completed",
    coins: 35,
    inrEquivalent: 0.35,
    referenceId: `${ALICE_UID}_demo_cpx_streaming`,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(srvBatch.commit());
});

test("Super admin can grant/revoke admin_users and adjust user coins", async () => {
  const superAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      availableCoins: 200,
      pendingCoins: 0,
      totalEarned: 200,
      totalRedeemed: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Super admin grants admin role to Bob
  await assertSucceeds(
    superAdminDb.collection("admin_users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      role: "super_admin",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can now adjust Alice's wallet and record an admin_adjustment transaction
  const batch = bobDb.batch();
  batch.update(bobDb.collection("wallets").doc(ALICE_UID), {
    availableCoins: 700,
    totalEarned: 700,
    updatedAt: pastDate(),
  });
  batch.set(bobDb.collection("transactions").doc("tx_adj_1"), {
    userId: ALICE_UID,
    title: "Admin Bonus Adjustment",
    description: "Loyalty bonus",
    type: "admin_adjustment",
    status: "completed",
    coins: 500,
    inrEquivalent: 5.0,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(batch.commit());

  // Super admin revokes Bob's admin role
  await assertSucceeds(superAdminDb.collection("admin_users").doc(BOB_UID).delete());

  // Bob can no longer modify app_settings
  await assertFails(
    bobDb.collection("app_settings").doc("global").update({
      bannerTitle: "Unauthorized",
      updatedAt: pastDate(),
    })
  );
});

test("Public user end-to-end journey: bootstrap, profile setup, check-in, demo survey, ₹10 & ₹1000 withdrawals", async () => {
  const pubUid = "pub_user_999";
  const pubDb = testEnv.authenticatedContext(pubUid, {
    email: "publicuser@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  // 1. Bootstrap user + wallet + referral code
  await assertSucceeds(
    pubDb.collection("users").doc(pubUid).set({
      userId: pubUid,
      fullName: "Public User",
      email: "publicuser@gmail.com",
      referralCode: "RPPUB999",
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
    pubDb.collection("wallets").doc(pubUid).set({
      userId: pubUid,
      availableCoins: 0,
      pendingCoins: 0,
      totalEarned: 0,
      totalRedeemed: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    pubDb.collection("referral_codes").doc("RPPUB999").set({
      ownerId: pubUid,
      ownerName: "Public User",
      code: "RPPUB999",
      createdAt: ts,
    })
  );

  // 2. Profile setup without referral code
  await assertSucceeds(
    pubDb.collection("users").doc(pubUid).update({
      fullName: "Public User",
      mobileNumber: "9876543210",
      profileCompleted: true,
      updatedAt: pastDate(),
    })
  );

  // 3. Daily check-in batch
  const checkInBatch = pubDb.batch();
  checkInBatch.update(pubDb.collection("users").doc(pubUid), {
    lastCheckInDate: "2026-11-26",
    streakDays: 1,
    xpPoints: 20,
    updatedAt: pastDate(),
  });
  checkInBatch.update(pubDb.collection("wallets").doc(pubUid), {
    availableCoins: 25,
    totalEarned: 25,
    updatedAt: pastDate(),
  });
  checkInBatch.set(pubDb.collection("transactions").doc(`checkin_${pubUid}_2026-11-26`), {
    userId: pubUid,
    title: "Daily Check-In Bonus",
    description: "Day 1 streak reward",
    type: "daily_checkin",
    status: "completed",
    coins: 25,
    inrEquivalent: 0.25,
    referenceId: "2026-11-26",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  checkInBatch.set(pubDb.collection("notifications").doc(`notif_checkin_${pubUid}_2026-11-26`), {
    userId: pubUid,
    title: "Daily Check-In Credited!",
    body: "+25 Coins added",
    category: "daily",
    read: false,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(checkInBatch.commit());

  // 4. Seed balance via rules-disabled for ₹10 and ₹1000 withdrawal test
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(pubUid).update({
      availableCoins: 105000,
      totalEarned: 105000,
    });
  });

  // 5. ₹10 withdrawal (1000 coins) succeeds
  const wd10Batch = pubDb.batch();
  wd10Batch.update(pubDb.collection("wallets").doc(pubUid), {
    availableCoins: 104000,
    totalRedeemed: 1000,
    updatedAt: pastDate(),
  });
  wd10Batch.set(pubDb.collection("withdrawals").doc("wd_pub_10inr"), {
    userId: pubUid,
    userEmail: "publicuser@gmail.com",
    method: "UPI",
    destination: "publicuser@okaxis",
    coinsAmount: 1000,
    inrAmount: 10,
    status: "pending",
    demoMode: true,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(wd10Batch.commit());

  // 6. ₹1000 withdrawal (100000 coins) succeeds
  const wd1000Batch = pubDb.batch();
  wd1000Batch.update(pubDb.collection("wallets").doc(pubUid), {
    availableCoins: 4000,
    totalRedeemed: 101000,
    updatedAt: pastDate(),
  });
  wd1000Batch.set(pubDb.collection("withdrawals").doc("wd_pub_1000inr"), {
    userId: pubUid,
    userEmail: "publicuser@gmail.com",
    method: "UPI",
    destination: "publicuser@okaxis",
    coinsAmount: 100000,
    inrAmount: 1000,
    status: "pending",
    demoMode: true,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(wd1000Batch.commit());
});

test("Spin Wheel, Scratch Card, Play Store games, and auto-verified cloud survey all credit coins cleanly", async () => {
  const pubUid = "gamer_uid_101";
  const pubDb = testEnv.authenticatedContext(pubUid, {
    email: "gamer@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(pubUid).set({
      userId: pubUid,
      fullName: "Gamer User",
      email: "gamer@gmail.com",
      referralCode: "RPGAMER1",
      streakDays: 0,
      xpPoints: 0,
      surveysCompletedCount: 0,
      fcmEnabled: true,
      suspended: false,
      profileCompleted: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("wallets").doc(pubUid).set({
      userId: pubUid,
      availableCoins: 0,
      pendingCoins: 0,
      totalEarned: 0,
      totalRedeemed: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("surveys").doc("cloud_srv_75").set({
      title: "Quick Finance Feedback",
      description: "Share UPI app usage",
      providerName: "BitLabs",
      providerType: "BitLabs",
      rewardCoins: 75,
      estimatedMinutes: 3,
      difficulty: "Easy",
      category: "Fintech",
      active: true,
      demoSurvey: true,
      questionsCount: 4,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // 1. Spin Wheel claim
  const spinBatch = pubDb.batch();
  spinBatch.update(pubDb.collection("users").doc(pubUid), {
    lastSpinDate: "2026-11-26",
    xpPoints: 15,
    updatedAt: pastDate(),
  });
  spinBatch.update(pubDb.collection("wallets").doc(pubUid), {
    availableCoins: 50,
    totalEarned: 50,
    updatedAt: pastDate(),
  });
  spinBatch.set(pubDb.collection("transactions").doc(`spin_${pubUid}_2026-11-26`), {
    userId: pubUid,
    title: "Lucky Spin Wheel Reward",
    description: "Daily spin reward claimed",
    type: "spin_wheel",
    status: "completed",
    coins: 50,
    inrEquivalent: 0.5,
    referenceId: "2026-11-26",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(spinBatch.commit());

  // 2. Scratch Card claim
  const scratchBatch = pubDb.batch();
  scratchBatch.update(pubDb.collection("users").doc(pubUid), {
    lastScratchDate: "2026-11-26",
    xpPoints: 30,
    updatedAt: pastDate(),
  });
  scratchBatch.update(pubDb.collection("wallets").doc(pubUid), {
    availableCoins: 90,
    totalEarned: 90,
    updatedAt: pastDate(),
  });
  scratchBatch.set(pubDb.collection("transactions").doc(`scratch_${pubUid}_2026-11-26`), {
    userId: pubUid,
    title: "Scratch & Win Bonus",
    description: "Daily scratch card reward",
    type: "scratch_card",
    status: "completed",
    coins: 40,
    inrEquivalent: 0.4,
    referenceId: "2026-11-26",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(scratchBatch.commit());

  // 3. Play Store game claim (play_ludo_king -> 25 coins, plus notif)
  const gameBatch = pubDb.batch();
  gameBatch.update(pubDb.collection("users").doc(pubUid), {
    xpPoints: 55,
    updatedAt: pastDate(),
  });
  gameBatch.update(pubDb.collection("wallets").doc(pubUid), {
    availableCoins: 115,
    totalEarned: 115,
    updatedAt: pastDate(),
  });
  gameBatch.set(pubDb.collection("transactions").doc(`game_play_ludo_king_${pubUid}_2026-11-26`), {
    userId: pubUid,
    title: "Ludo King Reward",
    description: "Play & Earn daily challenge reward",
    type: "game_reward",
    status: "completed",
    coins: 25,
    inrEquivalent: 0.25,
    referenceId: "play_ludo_king_2026-11-26",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  gameBatch.set(pubDb.collection("notifications").doc(`notif_game_play_ludo_king_${pubUid}_2026-11-26`), {
    userId: pubUid,
    title: "Game Reward Credited!",
    body: "+25 Coins won in Ludo King and added to your wallet.",
    category: "coins",
    read: false,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(gameBatch.commit());

  // 4. Auto-verified cloud survey claim (75 coins)
  const cloudSrvBatch = pubDb.batch();
  cloudSrvBatch.update(pubDb.collection("wallets").doc(pubUid), {
    availableCoins: 190,
    totalEarned: 190,
    updatedAt: pastDate(),
  });
  cloudSrvBatch.update(pubDb.collection("users").doc(pubUid), {
    surveysCompletedCount: 1,
    xpPoints: 85,
    updatedAt: pastDate(),
  });
  cloudSrvBatch.set(pubDb.collection("survey_completions").doc(`${pubUid}_cloud_srv_75`), {
    userId: pubUid,
    surveyId: "cloud_srv_75",
    surveyTitle: "Quick Finance Feedback",
    providerName: "BitLabs",
    rewardCoins: 75,
    status: "completed",
    demoSubmission: true,
    verificationNote: "Verified & Credited to Wallet",
    answersSummary: "q1=Yes; q_verify=Confirm; verified=true",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  cloudSrvBatch.set(pubDb.collection("transactions").doc(`tx_${pubUid}_cloud_srv_75`), {
    userId: pubUid,
    title: "Quick Finance Feedback",
    description: "BitLabs • Verified & Credited",
    type: "survey",
    status: "completed",
    coins: 75,
    inrEquivalent: 0.75,
    referenceId: `${pubUid}_cloud_srv_75`,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  cloudSrvBatch.set(pubDb.collection("notifications").doc(`notif_sub_${pubUid}_cloud_srv_75`), {
    userId: pubUid,
    title: "Survey Verified: +75 Coins!",
    body: "Quick Finance Feedback verified! +75 Coins added to your Available Balance.",
    category: "coins",
    read: false,
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(cloudSrvBatch.commit());
});

test("Legacy partial user & wallet docs repair cleanly and allow coin credits while blocking tampering", async () => {
  const legacyUid = "legacy_user_202";
  const legacyDb = testEnv.authenticatedContext(legacyUid, {
    email: "legacy@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(10000);

  // Seed legacy partial user/wallet documents missing required counters/timestamps
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(legacyUid).set({
      userId: legacyUid,
      fullName: "Legacy User",
      email: "legacy@gmail.com",
      referralCode: "RPLEG202",
      profileCompleted: true,
      updatedAt: ts,
    });
    await db.collection("wallets").doc(legacyUid).set({
      userId: legacyUid,
      availableCoins: 100,
      updatedAt: ts,
    });
  });

  // 1. Tampering with coins during wallet repair fails
  await assertFails(
    legacyDb.collection("wallets").doc(legacyUid).update({
      availableCoins: 99999,
      pendingCoins: 0,
      totalEarned: 99999,
      totalRedeemed: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // 2. Legitimate repair of missing user fields succeeds
  await assertSucceeds(
    legacyDb.collection("users").doc(legacyUid).update({
      streakDays: 0,
      xpPoints: 0,
      surveysCompletedCount: 0,
      fcmEnabled: true,
      suspended: false,
      createdAt: pastDate(5000),
      updatedAt: pastDate(),
    })
  );

  // 3. Legitimate repair of missing wallet fields succeeds (totalEarned synced to existing availableCoins)
  await assertSucceeds(
    legacyDb.collection("wallets").doc(legacyUid).update({
      pendingCoins: 0,
      totalEarned: 100,
      totalRedeemed: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(),
    })
  );

  // 4. Verified survey submission immediately succeeds after repair
  const batch = legacyDb.batch();
  batch.update(legacyDb.collection("wallets").doc(legacyUid), {
    availableCoins: 145,
    totalEarned: 145,
    updatedAt: pastDate(),
  });
  batch.update(legacyDb.collection("users").doc(legacyUid), {
    surveysCompletedCount: 1,
    xpPoints: 30,
    updatedAt: pastDate(),
  });
  batch.set(legacyDb.collection("survey_completions").doc(`${legacyUid}_demo_legacy_test`), {
    userId: legacyUid,
    surveyId: "demo_legacy_test",
    surveyTitle: "Legacy Compat Survey",
    providerName: "RewardPe",
    rewardCoins: 45,
    status: "completed",
    demoSubmission: true,
    verificationNote: "Verified & Credited to Wallet",
    answersSummary: "q1=Option1; q_verify=Confirm; verified=true",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  });
  await assertSucceeds(batch.commit());
});

test("Pre-existence get() in transactions works for own survey_completions, transactions, referrals; cross-user get() denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Simulates tx.get(compRef) before survey_completions doc exists
  await assertSucceeds(
    aliceDb.collection("survey_completions").doc(`${ALICE_UID}_demo_bitlabs_shopping`).get()
  );
  // Cross-user pre-existence probe must fail
  await assertFails(
    bobDb.collection("survey_completions").doc(`${ALICE_UID}_demo_bitlabs_shopping`).get()
  );

  // Simulates tx.get(txRef) before game transaction doc exists
  await assertSucceeds(
    aliceDb.collection("transactions").doc(`game_play_ludo_king_${ALICE_UID}_2026-11-27`).get()
  );
  await assertFails(
    bobDb.collection("transactions").doc(`game_play_ludo_king_${ALICE_UID}_2026-11-27`).get()
  );

  // Simulates refDoc.get() before referrals doc exists
  await assertSucceeds(
    aliceDb.collection("referrals").doc(`${BOB_UID}_${ALICE_UID}`).get()
  );
  await assertFails(
    bobDb.collection("referrals").doc(`${BOB_UID}_${ALICE_UID}`).get()
  );

  // Admin can check non-existent welcome notification before seeding
  await assertSucceeds(
    adminDb.collection("notifications").doc("welcome_announcement").get()
  );
});





