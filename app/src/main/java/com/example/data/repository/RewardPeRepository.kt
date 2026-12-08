package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppSettings
import com.example.data.model.CoinTransaction
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardNotification
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyItem
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WithdrawalMethod
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RewardPeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun forceRefreshAuthToken(): Boolean {
        val user = auth.currentUser ?: return false
        return try {
            user.getIdToken(true).await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun <T> withPermissionRetry(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fsEx = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && auth.currentUser != null) {
                forceRefreshAuthToken()
                auth.currentUser?.let { runCatching { ensureUserBootstrap(it) } }
                block()
            } else {
                throw e
            }
        }
    }

    private suspend fun ensureUserDocsReady() {
        val user = auth.currentUser ?: return
        val uid = user.uid
        val userSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
        val walletSnap = runCatching { db.collection("wallets").document(uid).get().await() }.getOrNull()
        val needsUserRepair = userSnap == null || !userSnap.exists() ||
            userSnap.getString("userId").isNullOrBlank() ||
            userSnap.getString("fullName").isNullOrBlank() ||
            userSnap.getString("referralCode").let { it.isNullOrBlank() || it.length < 4 } ||
            userSnap.get("surveysCompletedCount") == null ||
            userSnap.get("xpPoints") == null ||
            userSnap.get("streakDays") == null ||
            userSnap.get("suspended") == null ||
            userSnap.get("profileCompleted") == null ||
            userSnap.get("createdAt") == null
        val needsWalletRepair = walletSnap == null || !walletSnap.exists() ||
            walletSnap.get("availableCoins") == null ||
            walletSnap.get("pendingCoins") == null ||
            walletSnap.get("totalEarned") == null ||
            walletSnap.get("totalRedeemed") == null ||
            walletSnap.get("createdAt") == null
        if (needsUserRepair || needsWalletRepair) {
            ensureUserBootstrap(user).getOrThrow()
        }
    }

    private fun todayDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.GET, "users/$userId", userId) }

    fun observeWallet(userId: String): Flow<Wallet?> =
        db.collection("wallets").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.GET, "wallets/$userId", userId) }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, "transactions", userId) }

    fun observeActiveSurveys(userId: String): Flow<List<SurveyItem>> =
        db.collection("surveys")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SurveyItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.rewardCoins }
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, "surveys", userId) }

    fun observeSurveyCompletions(userId: String): Flow<List<SurveyCompletion>> =
        db.collection("survey_completions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SurveyCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, "survey_completions", userId) }

    fun observeWithdrawals(userId: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, "withdrawals", userId) }

    fun observeReferrals(userId: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, "referrals", userId) }

    fun observeNotifications(userId: String): Flow<List<RewardNotification>> =
        db.collection("notifications")
            .whereIn("userId", listOf(userId, "all"))
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(RewardNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.LIST, "notifications", userId) }

    fun observeAppSettings(userId: String): Flow<AppSettings> =
        db.collection("app_settings").document("global")
            .snapshots()
            .map { snapshot ->
                val raw = snapshot.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppSettings()
                if (raw.dailyCheckInCoins == 25L) raw.copy(dailyCheckInCoins = 50L) else raw
            }
            .catch { error -> logAndRethrowIfNeeded(error, OperationType.GET, "app_settings/global", userId) }

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        val email = user.email?.lowercase(Locale.US)
        if (email == BOOTSTRAP_ADMIN_EMAIL && user.isEmailVerified) {
            return true
        }
        return try {
            val snap = db.collection("admin_users").document(user.uid).get().await()
            snap.exists() && (snap.getBoolean("active") == true)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserBootstrap(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val walletRef = db.collection("wallets").document(uid)
            val userSnap = userRef.get().await()
            val walletSnap = walletRef.get().await()

            val referralCode = generateReferralCode(uid)
            val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() }?.take(80)
                ?: firebaseUser.email?.substringBefore("@")?.take(40)
                ?: "RewardPe Member"
            val email = (firebaseUser.email ?: "").take(120)
            val photoUrl = firebaseUser.photoUrl?.toString()?.take(500)

            if (!userSnap.exists()) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "fullName" to displayName,
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "referralCode" to referralCode,
                    "streakDays" to 0L,
                    "xpPoints" to 0L,
                    "surveysCompletedCount" to 0L,
                    "fcmEnabled" to true,
                    "suspended" to false,
                    "profileCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(userPayload).await()
            } else {
                val repairs = mutableMapOf<String, Any>()
                if (userSnap.getString("fullName").isNullOrBlank()) repairs["fullName"] = displayName
                if (userSnap.getString("referralCode").let { it.isNullOrBlank() || it.length < 4 }) repairs["referralCode"] = referralCode
                if (userSnap.get("streakDays") == null) repairs["streakDays"] = 0L
                if (userSnap.get("xpPoints") == null) repairs["xpPoints"] = 0L
                if (userSnap.get("surveysCompletedCount") == null) repairs["surveysCompletedCount"] = 0L
                if (userSnap.get("fcmEnabled") == null) repairs["fcmEnabled"] = true
                if (userSnap.get("suspended") == null) repairs["suspended"] = false
                if (userSnap.get("profileCompleted") == null) repairs["profileCompleted"] = false
                if (userSnap.get("createdAt") == null) repairs["createdAt"] = FieldValue.serverTimestamp()
                if (repairs.isNotEmpty()) {
                    repairs["updatedAt"] = FieldValue.serverTimestamp()
                    userRef.update(repairs).await()
                }
            }

            if (!walletSnap.exists()) {
                val walletPayload = mapOf(
                    "userId" to uid,
                    "availableCoins" to 0L,
                    "pendingCoins" to 0L,
                    "totalEarned" to 0L,
                    "totalRedeemed" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                walletRef.set(walletPayload).await()
            } else {
                val walletRepairs = mutableMapOf<String, Any>()
                if (walletSnap.get("availableCoins") == null) walletRepairs["availableCoins"] = 0L
                if (walletSnap.get("pendingCoins") == null) walletRepairs["pendingCoins"] = 0L
                if (walletSnap.get("totalEarned") == null) walletRepairs["totalEarned"] = (walletSnap.getLong("availableCoins") ?: 0L)
                if (walletSnap.get("totalRedeemed") == null) walletRepairs["totalRedeemed"] = 0L
                if (walletSnap.get("createdAt") == null) walletRepairs["createdAt"] = FieldValue.serverTimestamp()
                if (walletRepairs.isNotEmpty()) {
                    walletRepairs["updatedAt"] = FieldValue.serverTimestamp()
                    walletRef.update(walletRepairs).await()
                }
            }

            val codeRef = db.collection("referral_codes").document(referralCode)
            if (!codeRef.get().await().exists()) {
                val codePayload = mapOf(
                    "ownerId" to uid,
                    "ownerName" to displayName,
                    "code" to referralCode,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                codeRef.set(codePayload).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun completeProfileSetup(
        fullName: String,
        mobileNumber: String,
        referralCodeInput: String,
        referralBonusCoins: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            ensureUserDocsReady()
            val cleanName = fullName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Full name is required" }
            val cleanMobile = mobileNumber.trim().take(20)
            val rawCodeInput = referralCodeInput.trim()
            val cleanCode = rawCodeInput
                .uppercase(Locale.US)
                .filter { it.isLetterOrDigit() || it == '_' || it == '-' }
                .take(20)
            if (rawCodeInput.isNotEmpty() && cleanCode.length < 4) {
                return Result.failure(IllegalArgumentException("Please enter a valid referral code (at least 4 characters)."))
            }

            var validReferrerId: String? = null
            if (cleanCode.isNotEmpty()) {
                val codeDoc = withPermissionRetry {
                    db.collection("referral_codes").document(cleanCode).get().await()
                }
                if (codeDoc.exists()) {
                    val ownerId = codeDoc.getString("ownerId")
                    if (!ownerId.isNullOrBlank() && ownerId != uid) {
                        validReferrerId = ownerId
                    } else if (ownerId == uid) {
                        return Result.failure(IllegalArgumentException("You cannot use your own referral code."))
                    }
                } else {
                    return Result.failure(IllegalArgumentException("Referral code '$cleanCode' was not found."))
                }
            }

            val existingUserSnap = db.collection("users").document(uid).get().await()
            val alreadyHasReferrer = !existingUserSnap.getString("referredBy").isNullOrBlank()

            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "profileCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanMobile.isNotEmpty()) {
                updates["mobileNumber"] = cleanMobile
            }
            if (validReferrerId != null && !alreadyHasReferrer) {
                updates["referredBy"] = cleanCode
            }

            withPermissionRetry {
                db.collection("users").document(uid).update(updates).await()
            }

            if (validReferrerId != null) {
                val refId = "${validReferrerId}_$uid"
                val refDoc = db.collection("referrals").document(refId)
                if (!refDoc.get().await().exists()) {
                    val refPayload = mapOf(
                        "referrerId" to validReferrerId,
                        "referredUserId" to uid,
                        "referredName" to cleanName,
                        "referralCode" to cleanCode,
                        "status" to "pending",
                        "rewardCoins" to referralBonusCoins.coerceIn(1L, 5000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    refDoc.set(refPayload).await()
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(
        fullName: String,
        mobileNumber: String,
        fcmEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanName = fullName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Full name cannot be empty" }
            val cleanMobile = mobileNumber.trim().take(20)
            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "fcmEnabled" to fcmEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanMobile.isNotEmpty()) {
                updates["mobileNumber"] = cleanMobile
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimDailyCheckIn(settings: AppSettings): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val today = todayDateKey()
        return try {
            ensureUserDocsReady()
            val rewardCoins = withPermissionRetry {
                db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)
                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Initializing your wallet. Please try again.")
                }

                val lastCheckIn = userSnap.getString("lastCheckInDate")
                if (lastCheckIn == today) {
                    throw IllegalStateException("Daily check-in already claimed today.")
                }

                val currentStreak = userSnap.getLong("streakDays") ?: 0L
                val nextStreak = currentStreak + 1L
                val bonus = if (nextStreak % 7L == 0L) settings.streakBonusCoins else 0L
                val effectiveDaily = if (settings.dailyCheckInCoins == 25L) 50L else settings.dailyCheckInCoins
                val totalCoins = (effectiveDaily + bonus).coerceIn(1L, 250L)

                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val currentXp = userSnap.getLong("xpPoints") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "lastCheckInDate" to today,
                        "streakDays" to nextStreak,
                        "xpPoints" to (currentXp + 20L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (available + totalCoins),
                        "totalEarned" to (totalEarned + totalCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = db.collection("transactions").document("checkin_${uid}_$today")
                val inrEq = totalCoins.toDouble() / settings.coinsPerInr.coerceAtLeast(1L)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to if (bonus > 0) "7-Day Streak Bonus + Check-In" else "Daily Check-In Bonus",
                        "description" to "Day $nextStreak streak reward",
                        "type" to "daily_checkin",
                        "status" to "completed",
                        "coins" to totalCoins,
                        "inrEquivalent" to inrEq,
                        "referenceId" to today,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifRef = db.collection("notifications").document("notif_checkin_${uid}_$today")
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Daily Check-In Credited!",
                        "body" to "+$totalCoins Coins added to your RewardPe wallet (Day $nextStreak streak).",
                        "category" to "daily",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                totalCoins
            }.await()
            }
            Result.success(rewardCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "wallets/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimSpinReward(rewardCoins: Long, coinsPerInr: Long): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val today = todayDateKey()
        val boundedCoins = rewardCoins.coerceIn(5L, 250L)
        return try {
            ensureUserDocsReady()
            withPermissionRetry {
                db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)
                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Initializing your wallet. Please try again.")
                }

                if (userSnap.getString("lastSpinDate") == today) {
                    throw IllegalStateException("Daily Spin Wheel already used today.")
                }

                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val currentXp = userSnap.getLong("xpPoints") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "lastSpinDate" to today,
                        "xpPoints" to (currentXp + 15L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (available + boundedCoins),
                        "totalEarned" to (totalEarned + boundedCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = db.collection("transactions").document("spin_${uid}_$today")
                val inrEq = boundedCoins.toDouble() / coinsPerInr.coerceAtLeast(1L)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Lucky Spin Wheel Reward",
                        "description" to "Daily spin reward claimed",
                        "type" to "spin_wheel",
                        "status" to "completed",
                        "coins" to boundedCoins,
                        "inrEquivalent" to inrEq,
                        "referenceId" to today,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            }
            Result.success(boundedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "wallets/$uid")
            Result.failure(e)
        }
    }

    suspend fun claimScratchReward(rewardCoins: Long, coinsPerInr: Long): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val today = todayDateKey()
        val boundedCoins = rewardCoins.coerceIn(5L, 250L)
        return try {
            ensureUserDocsReady()
            withPermissionRetry {
                db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)
                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Initializing your wallet. Please try again.")
                }

                if (userSnap.getString("lastScratchDate") == today) {
                    throw IllegalStateException("Daily Scratch Card already claimed today.")
                }

                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val currentXp = userSnap.getLong("xpPoints") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "lastScratchDate" to today,
                        "xpPoints" to (currentXp + 15L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (available + boundedCoins),
                        "totalEarned" to (totalEarned + boundedCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = db.collection("transactions").document("scratch_${uid}_$today")
                val inrEq = boundedCoins.toDouble() / coinsPerInr.coerceAtLeast(1L)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Scratch & Win Bonus",
                        "description" to "Daily scratch card reward",
                        "type" to "scratch_card",
                        "status" to "completed",
                        "coins" to boundedCoins,
                        "inrEquivalent" to inrEq,
                        "referenceId" to today,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            }
            Result.success(boundedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "wallets/$uid")
            Result.failure(e)
        }
    }

    suspend fun submitSurveyCompletion(
        survey: SurveyItem,
        answersSummary: String,
        coinsPerInr: Long
    ): Result<Pair<Long, Boolean>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!answersSummary.contains("verified=true") || !answersSummary.contains("q1=")) {
            return Result.failure(IllegalArgumentException("Please complete all survey questions and the verification step first."))
        }
        val completionId = "${uid}_${survey.id}"
        return try {
            ensureUserDocsReady()
            val catalogMatch = DemoSurveyCatalog.findSurveyById(survey.id)
            val isBuiltInDemo = catalogMatch != null || (survey.demoSurvey && survey.id.startsWith("demo_"))
            val authoritativeCoins: Long = if (!isBuiltInDemo) {
                val surveySnap = db.collection("surveys").document(survey.id).get().await()
                if (!surveySnap.exists() || surveySnap.getBoolean("active") != true) {
                    return Result.failure(
                        IllegalStateException("This survey is no longer active on the server.")
                    )
                }
                (surveySnap.getLong("rewardCoins") ?: survey.rewardCoins).coerceIn(10L, 50000L)
            } else {
                (catalogMatch?.rewardCoins ?: survey.rewardCoins).coerceIn(10L, 250L)
            }

            // Surveys <= 250 coins that passed all in-app verification checks auto-credit directly to Available Balance
            val autoVerify = authoritativeCoins <= 250L

            withPermissionRetry {
                db.runTransaction { tx ->
                    val compRef = db.collection("survey_completions").document(completionId)
                    val walletRef = db.collection("wallets").document(uid)
                    val userRef = db.collection("users").document(uid)
                    val compSnap = tx.get(compRef)
                    val walletSnap = tx.get(walletRef)
                    val userSnap = if (autoVerify) tx.get(userRef) else null

                    if (compSnap.exists()) {
                        throw IllegalStateException("You have already submitted this survey. Duplicate rewards are not allowed.")
                    }
                    if (!walletSnap.exists() || (userSnap != null && !userSnap.exists())) {
                        throw IllegalStateException("Initializing your wallet. Please try again.")
                    }

                    if (autoVerify) {
                        val currentAvailable = walletSnap.getLong("availableCoins") ?: 0L
                        val currentTotalEarned = walletSnap.getLong("totalEarned") ?: 0L
                        val currentSurveysCount = userSnap?.getLong("surveysCompletedCount") ?: 0L
                        val currentXp = userSnap?.getLong("xpPoints") ?: 0L

                        tx.update(
                            walletRef,
                            mapOf(
                                "availableCoins" to (currentAvailable + authoritativeCoins),
                                "totalEarned" to (currentTotalEarned + authoritativeCoins),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )

                        tx.update(
                            userRef,
                            mapOf(
                                "surveysCompletedCount" to (currentSurveysCount + 1L),
                                "xpPoints" to (currentXp + 30L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val currentPending = walletSnap.getLong("pendingCoins") ?: 0L
                        tx.update(
                            walletRef,
                            mapOf(
                                "pendingCoins" to (currentPending + authoritativeCoins),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }

                    tx.set(
                        compRef,
                        mapOf(
                            "userId" to uid,
                            "surveyId" to survey.id,
                            "surveyTitle" to survey.title.ifBlank { "Survey Task" }.take(120),
                            "providerName" to survey.providerName.ifBlank { "RewardPe" }.take(60),
                            "rewardCoins" to authoritativeCoins,
                            "status" to if (autoVerify) "completed" else "pending",
                            "demoSubmission" to (survey.demoSurvey || survey.id.startsWith("demo_")),
                            "verificationNote" to if (autoVerify) {
                                "Verified & Credited to Wallet"
                            } else {
                                "Submitted • Awaiting admin verification"
                            },
                            "answersSummary" to answersSummary.take(1000),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val txId = "tx_$completionId".take(128)
                    val txRef = db.collection("transactions").document(txId)
                    val inrEq = authoritativeCoins.toDouble() / coinsPerInr.coerceAtLeast(1L)
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "title" to survey.title.ifBlank { "Survey Reward" }.take(120),
                            "description" to if (autoVerify) {
                                "${survey.providerName} • Verified & Credited".take(300)
                            } else {
                                "${survey.providerName} • Pending verification".take(300)
                            },
                            "type" to "survey",
                            "status" to if (autoVerify) "completed" else "pending",
                            "coins" to authoritativeCoins,
                            "inrEquivalent" to inrEq,
                            "referenceId" to completionId.take(128),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val notifId = "notif_sub_$completionId".take(128)
                    val notifRef = db.collection("notifications").document(notifId)
                    tx.set(
                        notifRef,
                        mapOf(
                            "userId" to uid,
                            "title" to if (autoVerify) {
                                "Survey Verified: +$authoritativeCoins Coins!".take(120)
                            } else {
                                "Survey Submitted for Review"
                            },
                            "body" to if (autoVerify) {
                                "${survey.title.take(70)} verified! +$authoritativeCoins Coins added to your Available Balance.".take(400)
                            } else {
                                "${survey.title.take(70)} submitted (+$authoritativeCoins Pending Coins until verified).".take(400)
                            },
                            "category" to if (autoVerify) "coins" else "survey",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }

            Result.success(authoritativeCoins to autoVerify)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "survey_completions/$completionId")
            Result.failure(e)
        }
    }

    suspend fun claimGameReward(
        gameId: String,
        gameTitle: String,
        rewardCoins: Long,
        coinsPerInr: Long
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val today = todayDateKey()
        val playStoreMatch = DemoSurveyCatalog.playStoreGames.firstOrNull { it.trackingKey == gameId }
        val miniGameMatch = DemoSurveyCatalog.miniGames.firstOrNull { it.id == gameId }
        val boundedCoins = when {
            playStoreMatch != null -> playStoreMatch.rewardCoins.coerceIn(5L, 50L)
            miniGameMatch != null -> rewardCoins.coerceIn(5L, miniGameMatch.maxRewardCoins)
            else -> return Result.failure(IllegalArgumentException("Invalid game reward task."))
        }
        val txId = "game_${gameId}_${uid}_$today"
        return try {
            ensureUserDocsReady()
            withPermissionRetry {
                db.runTransaction { tx ->
                val userRef = db.collection("users").document(uid)
                val walletRef = db.collection("wallets").document(uid)
                val txRef = db.collection("transactions").document(txId)

                val userSnap = tx.get(userRef)
                val walletSnap = tx.get(walletRef)
                val txSnap = tx.get(txRef)

                if (txSnap.exists()) {
                    throw IllegalStateException("Today's reward for $gameTitle is already claimed. Come back tomorrow!")
                }
                if (!userSnap.exists() || !walletSnap.exists()) {
                    throw IllegalStateException("Initializing your wallet. Please try again.")
                }

                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val currentXp = userSnap.getLong("xpPoints") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "xpPoints" to (currentXp + 25L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (available + boundedCoins),
                        "totalEarned" to (totalEarned + boundedCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val inrEq = boundedCoins.toDouble() / coinsPerInr.coerceAtLeast(1L)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "$gameTitle Reward".take(120),
                        "description" to "Play & Earn daily challenge reward",
                        "type" to "game_reward",
                        "status" to "completed",
                        "coins" to boundedCoins,
                        "inrEquivalent" to inrEq,
                        "referenceId" to "${gameId}_$today".take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifRef = db.collection("notifications").document("notif_$txId".take(128))
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Game Reward Credited!",
                        "body" to "+$boundedCoins Coins won in $gameTitle and added to your wallet.".take(400),
                        "category" to "coins",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            }
            Result.success(boundedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions/$txId")
            Result.failure(e)
        }
    }

    suspend fun claimDailyMissionReward(
        missionId: String,
        coinsPerInr: Long
    ): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val mission = DemoSurveyCatalog.dailyMissions.firstOrNull { it.id == missionId }
            ?: return Result.failure(IllegalArgumentException("Unknown daily mission."))
        val today = todayDateKey()
        val boundedCoins = mission.rewardCoins.coerceIn(5L, 250L)
        val txId = "mission_${mission.id}_${uid}_$today".take(128)
        return try {
            ensureUserDocsReady()
            withPermissionRetry {
                db.runTransaction { tx ->
                    val userRef = db.collection("users").document(uid)
                    val walletRef = db.collection("wallets").document(uid)
                    val txRef = db.collection("transactions").document(txId)

                    val userSnap = tx.get(userRef)
                    val walletSnap = tx.get(walletRef)
                    val txSnap = tx.get(txRef)

                    if (txSnap.exists()) {
                        throw IllegalStateException("Today's reward for '${mission.title}' is already claimed!")
                    }
                    if (!userSnap.exists() || !walletSnap.exists()) {
                        throw IllegalStateException("Initializing your wallet. Please try again.")
                    }

                    val available = walletSnap.getLong("availableCoins") ?: 0L
                    val totalEarned = walletSnap.getLong("totalEarned") ?: 0L
                    val currentXp = userSnap.getLong("xpPoints") ?: 0L

                    tx.update(
                        userRef,
                        mapOf(
                            "xpPoints" to (currentXp + 20L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        walletRef,
                        mapOf(
                            "availableCoins" to (available + boundedCoins),
                            "totalEarned" to (totalEarned + boundedCoins),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val inrEq = boundedCoins.toDouble() / coinsPerInr.coerceAtLeast(1L)
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "title" to "Mission: ${mission.title}".take(120),
                            "description" to "Daily Mission completed (${mission.description})".take(300),
                            "type" to "daily_checkin",
                            "status" to "completed",
                            "coins" to boundedCoins,
                            "inrEquivalent" to inrEq,
                            "referenceId" to "mission_${mission.id}_$today".take(128),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val notifRef = db.collection("notifications").document("notif_$txId".take(128))
                    tx.set(
                        notifRef,
                        mapOf(
                            "userId" to uid,
                            "title" to "Daily Mission Reward: +$boundedCoins Coins!".take(120),
                            "body" to "You completed '${mission.title}' and earned +$boundedCoins Bonus Coins.".take(400),
                            "category" to "daily",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }
            Result.success(boundedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "transactions/$txId")
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        method: WithdrawalMethod,
        destination: String,
        inrAmount: Double,
        settings: AppSettings
    ): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val cleanDest = destination.trim().take(120)
        if (cleanDest.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter a valid ${method.inputLabel}."))
        }
        val minAllowedInr = settings.minWithdrawalInr.coerceIn(10L, 1000L)
        if (inrAmount < minAllowedInr) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal is ₹$minAllowedInr."))
        }

        val coinsRequired = (inrAmount * settings.coinsPerInr).toLong()
        val withdrawalId = "wd_${uid.take(8)}_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val txId = "tx_$withdrawalId"

        return try {
            ensureUserDocsReady()
            withPermissionRetry {
                db.runTransaction { tx ->
                val walletRef = db.collection("wallets").document(uid)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Initializing your wallet. Please try again.")
                }
                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalRedeemed = walletSnap.getLong("totalRedeemed") ?: 0L

                if (available < coinsRequired) {
                    throw IllegalStateException("Insufficient coins. Need $coinsRequired coins for ₹${inrAmount.toInt()}.")
                }

                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (available - coinsRequired),
                        "totalRedeemed" to (totalRedeemed + coinsRequired),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val wdRef = db.collection("withdrawals").document(withdrawalId)
                tx.set(
                    wdRef,
                    mapOf(
                        "userId" to uid,
                        "userEmail" to (user.email ?: "").take(120),
                        "method" to method.wireValue,
                        "destination" to cleanDest,
                        "coinsAmount" to coinsRequired,
                        "inrAmount" to inrAmount,
                        "status" to "pending",
                        "adminNote" to if (settings.demoModeEnabled) "Demo mode request awaiting admin review" else "Awaiting payout processing",
                        "demoMode" to settings.demoModeEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = db.collection("transactions").document(txId)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "${method.displayName} Withdrawal",
                        "description" to "To $cleanDest • Pending verification",
                        "type" to "withdrawal",
                        "status" to "pending",
                        "coins" to -coinsRequired,
                        "inrEquivalent" to -inrAmount,
                        "referenceId" to withdrawalId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifRef = db.collection("notifications").document("notif_$withdrawalId")
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Withdrawal Request Submitted",
                        "body" to "₹${inrAmount.toInt()} via ${method.displayName} is pending verification (ID: $withdrawalId).",
                        "category" to "withdrawal",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            }

            Result.success(withdrawalId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals/$withdrawalId")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val docRef = db.collection("notifications").document(notificationId)
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("userId") == uid) {
                docRef.update(
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }
    }

    private fun generateReferralCode(uid: String): String {
        val cleaned = uid.filter { it.isLetterOrDigit() }.uppercase(Locale.US)
        return ("RP" + cleaned.take(6)).padEnd(8, '7')
    }

    private fun logAndRethrowIfNeeded(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "badmashjihabadmash@gmail.com"
    }
}
