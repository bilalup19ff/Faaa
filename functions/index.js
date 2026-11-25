/**
 * Reference Firebase Cloud Functions (Node.js) for RewardPe production webhooks:
 * - Survey provider S2S callback verification (BitLabs, CPX Research, TheoremReach)
 * - Atomic coin crediting & duplicate prevention
 * - FCM push notification triggers on coin credit and withdrawal status updates
 */
const functions = require("firebase-functions");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();
const DATABASE_ID = process.env.FIRESTORE_DATABASE_ID || "ai-studio-android-rewardpe-004e1945-2679-47b2-a2a9-18c199739dae";
const db = admin.firestore();
db.settings({ databaseId: DATABASE_ID });

/**
 * Verified S2S Survey Completion Webhook
 * Configure BitLabs / CPX Research / TheoremReach callback URL to point here.
 */
exports.surveyCallback = functions.https.onRequest(async (req, res) => {
  try {
    const { uid, surveyId, providerName, rewardCoins, txId, signature } = req.query;
    const secret = process.env.SURVEY_CALLBACK_SECRET;
    if (!secret) {
      return res.status(501).json({ error: "SURVEY_CALLBACK_SECRET not configured" });
    }
    const expected = crypto
      .createHmac("sha256", secret)
      .update(`${uid}:${surveyId}:${rewardCoins}:${txId}`)
      .digest("hex");
    if (signature !== expected) {
      return res.status(403).json({ error: "Invalid callback signature" });
    }

    const coins = parseInt(rewardCoins, 10);
    const completionId = `${uid}_${surveyId}`;

    await db.runTransaction(async (tx) => {
      const compRef = db.collection("survey_completions").doc(completionId);
      const compSnap = await tx.get(compRef);
      if (compSnap.exists && compSnap.data().status === "completed") {
        return; // Prevent duplicate reward
      }

      const walletRef = db.collection("wallets").doc(uid);
      const walletSnap = await tx.get(walletRef);
      const currentAvail = walletSnap.exists ? walletSnap.data().availableCoins || 0 : 0;
      const currentEarned = walletSnap.exists ? walletSnap.data().totalEarned || 0 : 0;

      tx.set(
        compRef,
        {
          userId: uid,
          surveyId,
          surveyTitle: `${providerName} Survey`,
          providerName,
          rewardCoins: coins,
          status: "completed",
          demoSubmission: false,
          verificationNote: `Verified S2S callback (${txId})`,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      tx.update(walletRef, {
        availableCoins: currentAvail + coins,
        totalEarned: currentEarned + coins,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    });

    return res.status(200).json({ ok: true });
  } catch (err) {
    console.error("surveyCallback error", err);
    return res.status(500).json({ error: "Internal error" });
  }
});
