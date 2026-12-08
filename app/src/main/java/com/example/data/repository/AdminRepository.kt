package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppSettings
import com.example.data.model.ReferralRecord
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyItem
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { unwrapAndRethrow(it, OperationType.LIST, "users") }

    fun observeAllSurveys(): Flow<List<SurveyItem>> =
        db.collection("surveys")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SurveyItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { unwrapAndRethrow(it, OperationType.LIST, "surveys") }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { unwrapAndRethrow(it, OperationType.LIST, "withdrawals") }

    fun observeAllSurveyCompletions(): Flow<List<SurveyCompletion>> =
        db.collection("survey_completions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SurveyCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { unwrapAndRethrow(it, OperationType.LIST, "survey_completions") }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { unwrapAndRethrow(it, OperationType.LIST, "referrals") }

    fun observeAllWallets(): Flow<List<Wallet>> =
        db.collection("wallets")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { unwrapAndRethrow(it, OperationType.LIST, "wallets") }

    fun observeAllAdminUsers(): Flow<List<AdminUserRecord>> =
        db.collection("admin_users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AdminUserRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { unwrapAndRethrow(it, OperationType.LIST, "admin_users") }

    suspend fun getTotalDistributedCoins(): Long {
        return try {
            val snap = db.collection("wallets").get().await()
            snap.documents.sumOf { it.getLong("totalEarned") ?: 0L }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun seedInitialCatalogIfEmpty(): Result<Int> {
        return try {
            val settingsRef = db.collection("app_settings").document("global")
            val existingSettingsSnap = settingsRef.get().await()
            if (!existingSettingsSnap.exists()) {
                val defaults = AppSettings()
                settingsRef.set(
                    mapOf(
                        "coinsPerInr" to defaults.coinsPerInr,
                        "minWithdrawalInr" to defaults.minWithdrawalInr,
                        "dailyCheckInCoins" to defaults.dailyCheckInCoins,
                        "streakBonusCoins" to defaults.streakBonusCoins,
                        "spinMaxCoins" to defaults.spinMaxCoins,
                        "scratchMaxCoins" to defaults.scratchMaxCoins,
                        "referralBonusCoins" to defaults.referralBonusCoins,
                        "bannerTitle" to defaults.bannerTitle,
                        "bannerSubtitle" to defaults.bannerSubtitle,
                        "demoModeEnabled" to defaults.demoModeEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (existingSettingsSnap.getLong("dailyCheckInCoins") == 25L) {
                settingsRef.update(
                    mapOf(
                        "dailyCheckInCoins" to 50L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val existingSurveys = db.collection("surveys").get().await()
            val existingById = existingSurveys.documents.associateBy { it.id }
            var seededCount = 0
            val keptIds = DemoSurveyCatalog.keptCatalogIds
            existingSurveys.documents.forEach { doc ->
                if (doc.id.startsWith("demo_") &&
                    doc.getBoolean("demoSurvey") == true &&
                    doc.id !in keptIds &&
                    doc.getBoolean("active") == true
                ) {
                    db.collection("surveys").document(doc.id).update(
                        mapOf(
                            "active" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            DemoSurveyCatalog.demoSurveys.forEach { survey ->
                val existingDoc = existingById[survey.id]
                val existingCoins = existingDoc?.getLong("rewardCoins") ?: 0L
                if (existingDoc == null) {
                    val payload = mapOf(
                        "title" to survey.title,
                        "description" to survey.description,
                        "providerName" to survey.providerName,
                        "providerType" to survey.providerType,
                        "rewardCoins" to survey.rewardCoins,
                        "estimatedMinutes" to survey.estimatedMinutes,
                        "rating" to survey.rating,
                        "difficulty" to survey.difficulty,
                        "category" to survey.category,
                        "surveyUrl" to survey.surveyUrl,
                        "matchScore" to survey.matchScore,
                        "active" to survey.active,
                        "demoSurvey" to survey.demoSurvey,
                        "questionsCount" to survey.questionsCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    db.collection("surveys").document(survey.id).set(payload).await()
                    seededCount++
                } else if (existingDoc.getBoolean("active") != true || (existingCoins >= 120L && existingCoins != survey.rewardCoins)) {
                    db.collection("surveys").document(survey.id).update(
                        mapOf(
                            "active" to true,
                            "rewardCoins" to survey.rewardCoins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    seededCount++
                }
            }

            val welcomeNotifRef = db.collection("notifications").document("welcome_announcement")
            if (!welcomeNotifRef.get().await().exists()) {
                welcomeNotifRef.set(
                    mapOf(
                        "userId" to "all",
                        "title" to "Welcome to RewardPe!",
                        "body" to "Complete verified & video surveys, play mini-games, and redeem ₹10 – ₹1,000 via UPI or Gift Cards.",
                        "category" to "announcement",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(seededCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "surveys")
            Result.failure(e)
        }
    }

    suspend fun toggleUserSuspended(userId: String, suspended: Boolean): Result<Unit> {
        return try {
            db.collection("users").document(userId).update(
                mapOf(
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
            Result.failure(e)
        }
    }

    suspend fun adjustUserCoins(
        userId: String,
        deltaCoins: Long,
        reason: String,
        coinsPerInr: Long
    ): Result<Unit> {
        if (deltaCoins == 0L) {
            return Result.failure(IllegalArgumentException("Coin amount cannot be 0."))
        }
        if (deltaCoins !in -1_000_000L..1_000_000L) {
            return Result.failure(IllegalArgumentException("Adjustment must be within ±1,000,000 coins."))
        }
        return try {
            val cleanReason = reason.trim().ifBlank { "Manual admin wallet adjustment" }.take(300)
            val txId = "adj_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.runTransaction { tx ->
                val walletRef = db.collection("wallets").document(userId)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("User wallet does not exist yet.")
                }
                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val newAvailable = available + deltaCoins
                if (newAvailable < 0L) {
                    throw IllegalStateException("Cannot deduct ${-deltaCoins} coins (available: $available).")
                }
                val newTotalEarned = if (deltaCoins > 0L) totalEarned + deltaCoins else totalEarned

                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to newAvailable,
                        "totalEarned" to newTotalEarned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val inrEq = deltaCoins.toDouble() / coinsPerInr.coerceAtLeast(1L).toDouble()
                tx.set(
                    db.collection("transactions").document(txId),
                    mapOf(
                        "userId" to userId,
                        "title" to if (deltaCoins > 0L) "Admin Coin Bonus" else "Admin Coin Deduction",
                        "description" to cleanReason,
                        "type" to "admin_adjustment",
                        "status" to "completed",
                        "coins" to deltaCoins,
                        "inrEquivalent" to inrEq,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    db.collection("notifications").document("notif_$txId"),
                    mapOf(
                        "userId" to userId,
                        "title" to if (deltaCoins > 0L) "+$deltaCoins Bonus Coins Credited!" else "Wallet Adjusted ($deltaCoins Coins)",
                        "body" to cleanReason,
                        "category" to "coins",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "wallets/$userId")
            Result.failure(e)
        }
    }

    suspend fun setUserAdminRole(
        user: UserProfile,
        makeAdmin: Boolean,
        role: String = "super_admin"
    ): Result<Unit> {
        if (!makeAdmin && user.email.equals("badmashjihabadmash@gmail.com", ignoreCase = true)) {
            return Result.failure(IllegalStateException("Primary owner admin cannot be revoked."))
        }
        val safeRole = if (role == "moderator") "moderator" else "super_admin"
        return try {
            val ref = db.collection("admin_users").document(user.userId)
            if (makeAdmin) {
                val existing = ref.get().await()
                if (existing.exists()) {
                    ref.update(
                        mapOf(
                            "role" to safeRole,
                            "active" to true,
                            "email" to user.email.take(120),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    ref.set(
                        mapOf(
                            "userId" to user.userId,
                            "email" to user.email.ifBlank { "admin@rewardpe.app" }.take(120),
                            "role" to safeRole,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_users/${user.userId}")
            Result.failure(e)
        }
    }

    suspend fun verifyCloudHealth(): Result<String> {
        return try {
            val start = System.currentTimeMillis()
            val settingsSnap = db.collection("app_settings").document("global").get().await()
            val surveysCount = db.collection("surveys").get().await().size()
            val usersCount = db.collection("users").get().await().size()
            val latencyMs = System.currentTimeMillis() - start
            Result.success(
                "Cloud Firestore healthy (${latencyMs}ms) • Settings=${if (settingsSnap.exists()) "Synced" else "Default"} • Surveys=$surveysCount • Users=$usersCount"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "app_settings/global")
            Result.failure(e)
        }
    }

    suspend fun saveSurvey(survey: SurveyItem): Result<Unit> {
        val docId = survey.id.ifBlank { "srv_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        return try {
            val docRef = db.collection("surveys").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "title" to survey.title.trim().take(120),
                    "description" to survey.description.trim().take(500),
                    "providerName" to survey.providerName.trim().take(60),
                    "providerType" to survey.providerType,
                    "rewardCoins" to survey.rewardCoins.coerceIn(5L, 50000L),
                    "estimatedMinutes" to survey.estimatedMinutes.coerceIn(1L, 120L),
                    "difficulty" to survey.difficulty,
                    "category" to survey.category.trim().take(40),
                    "active" to survey.active,
                    "demoSurvey" to survey.demoSurvey,
                    "questionsCount" to survey.questionsCount.coerceIn(1L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                survey.rating?.let { updates["rating"] = it.coerceIn(0.0, 5.0) }
                survey.surveyUrl?.takeIf { it.isNotBlank() }?.let { updates["surveyUrl"] = it.take(500) }
                survey.matchScore?.let { updates["matchScore"] = it.coerceIn(0L, 100L) }
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "title" to survey.title.trim().take(120),
                    "description" to survey.description.trim().take(500),
                    "providerName" to survey.providerName.trim().take(60),
                    "providerType" to survey.providerType,
                    "rewardCoins" to survey.rewardCoins.coerceIn(5L, 50000L),
                    "estimatedMinutes" to survey.estimatedMinutes.coerceIn(1L, 120L),
                    "rating" to survey.rating?.coerceIn(0.0, 5.0),
                    "difficulty" to survey.difficulty,
                    "category" to survey.category.trim().take(40),
                    "surveyUrl" to survey.surveyUrl?.takeIf { it.isNotBlank() }?.take(500),
                    "matchScore" to survey.matchScore?.coerceIn(0L, 100L),
                    "active" to survey.active,
                    "demoSurvey" to survey.demoSurvey,
                    "questionsCount" to survey.questionsCount.coerceIn(1L, 100L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "surveys/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteSurvey(surveyId: String): Result<Unit> {
        return try {
            db.collection("surveys").document(surveyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "surveys/$surveyId")
            Result.failure(e)
        }
    }

    suspend fun verifySurveyCompletion(
        completion: SurveyCompletion,
        approve: Boolean,
        note: String,
        coinsPerInr: Long
    ): Result<Unit> {
        return try {
            db.runTransaction { tx ->
                val compRef = db.collection("survey_completions").document(completion.id)
                val compSnap = tx.get(compRef)
                if (!compSnap.exists()) throw IllegalStateException("Completion record not found.")
                if (compSnap.getString("status") != "pending") {
                    throw IllegalStateException("Completion has already been reviewed.")
                }

                val walletRef = db.collection("wallets").document(completion.userId)
                val userRef = db.collection("users").document(completion.userId)
                val txRef = db.collection("transactions").document("tx_${completion.id}")

                val walletSnap = tx.get(walletRef)
                val userSnap = tx.get(userRef)
                val txSnap = tx.get(txRef)

                val pending = walletSnap.getLong("pendingCoins") ?: 0L
                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalEarned = walletSnap.getLong("totalEarned") ?: 0L
                val completedCount = userSnap.getLong("surveysCompletedCount") ?: 0L
                val xp = userSnap.getLong("xpPoints") ?: 0L

                val newPending = (pending - completion.rewardCoins).coerceAtLeast(0L)
                val newStatus = if (approve) "completed" else "rejected"

                tx.update(
                    compRef,
                    mapOf(
                        "status" to newStatus,
                        "verificationNote" to note.ifBlank {
                            if (approve) "Verified by Admin" else "Rejected during review"
                        }.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (approve) {
                    tx.update(
                        walletRef,
                        mapOf(
                            "pendingCoins" to newPending,
                            "availableCoins" to (available + completion.rewardCoins),
                            "totalEarned" to (totalEarned + completion.rewardCoins),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "surveysCompletedCount" to (completedCount + 1L),
                            "xpPoints" to (xp + 50L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        walletRef,
                        mapOf(
                            "pendingCoins" to newPending,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (txSnap.exists()) {
                    tx.update(
                        txRef,
                        mapOf(
                            "status" to newStatus,
                            "description" to if (approve) "${completion.providerName} • Verified" else "${completion.providerName} • Rejected",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val notifRef = db.collection("notifications").document("notif_srv_${completion.id}")
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to completion.userId,
                        "title" to if (approve) "Coins Credited: +${completion.rewardCoins}" else "Survey Not Verified",
                        "body" to if (approve) {
                            "${completion.surveyTitle} verified! +${completion.rewardCoins} coins added to your available balance."
                        } else {
                            "${completion.surveyTitle} could not be verified: ${note.ifBlank { "Quality check failed" }}"
                        },
                        "category" to if (approve) "coins" else "survey",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "survey_completions/${completion.id}")
            Result.failure(e)
        }
    }

    suspend fun updateWithdrawalStatus(
        withdrawal: WithdrawalRequest,
        newStatus: String,
        transactionRef: String,
        adminNote: String
    ): Result<Unit> {
        return try {
            db.runTransaction { tx ->
                val wdRef = db.collection("withdrawals").document(withdrawal.id)
                val wdSnap = tx.get(wdRef)
                if (!wdSnap.exists()) throw IllegalStateException("Withdrawal request not found.")
                val currentStatus = wdSnap.getString("status") ?: "pending"
                if (currentStatus == "completed" || currentStatus == "rejected") {
                    throw IllegalStateException("Withdrawal is already in terminal state '$currentStatus'.")
                }

                val walletRef = db.collection("wallets").document(withdrawal.userId)
                val walletSnap = if (newStatus == "rejected") tx.get(walletRef) else null
                val txDocRef = db.collection("transactions").document("tx_${withdrawal.id}")
                val txDocSnap = if (newStatus == "completed" || newStatus == "rejected") tx.get(txDocRef) else null

                val effectiveTxRef = when {
                    transactionRef.isNotBlank() -> transactionRef.trim().take(120)
                    newStatus == "completed" -> "RWP${System.currentTimeMillis().toString().takeLast(8)}"
                    else -> ""
                }

                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (effectiveTxRef.isNotBlank()) {
                    updates["transactionRef"] = effectiveTxRef
                }
                if (adminNote.isNotBlank()) {
                    updates["adminNote"] = adminNote.trim().take(300)
                } else if (newStatus == "completed") {
                    updates["adminNote"] = "Paid & verified via ${withdrawal.method}"
                }
                tx.update(wdRef, updates)

                if (newStatus == "rejected" && walletSnap != null) {
                    val available = walletSnap.getLong("availableCoins") ?: 0L
                    val totalRedeemed = walletSnap.getLong("totalRedeemed") ?: 0L
                    tx.update(
                        walletRef,
                        mapOf(
                            "availableCoins" to (available + withdrawal.coinsAmount),
                            "totalRedeemed" to (totalRedeemed - withdrawal.coinsAmount).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (txDocSnap != null && txDocSnap.exists() && (newStatus == "completed" || newStatus == "rejected")) {
                    val txUpdates = mutableMapOf<String, Any>(
                        "status" to newStatus,
                        "description" to if (newStatus == "completed") {
                            "Paid via ${withdrawal.method}"
                        } else {
                            "Rejected & coins refunded"
                        },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (effectiveTxRef.isNotBlank()) {
                        txUpdates["referenceId"] = effectiveTxRef
                    }
                    tx.update(txDocRef, txUpdates)
                }

                val notifSuffix = UUID.randomUUID().toString().replace("-", "").take(6)
                val notifRef = db.collection("notifications").document("notif_wd_${withdrawal.id}_${newStatus}_$notifSuffix")
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to withdrawal.userId,
                        "title" to "Withdrawal ${newStatus.replaceFirstChar { it.uppercase() }}",
                        "body" to when (newStatus) {
                            "completed" -> "₹${withdrawal.inrAmount.toInt()} via ${withdrawal.method} paid! Ref: $effectiveTxRef."
                            "rejected" -> "₹${withdrawal.inrAmount.toInt()} request was rejected and ${withdrawal.coinsAmount} coins were refunded."
                            else -> "Your ₹${withdrawal.inrAmount.toInt()} withdrawal is now $newStatus."
                        },
                        "category" to "withdrawal",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${withdrawal.id}")
            Result.failure(e)
        }
    }

    suspend fun rewardReferral(referral: ReferralRecord, coinsPerInr: Long): Result<Unit> {
        return try {
            db.runTransaction { tx ->
                val refDoc = db.collection("referrals").document(referral.id)
                val snap = tx.get(refDoc)
                if (!snap.exists()) throw IllegalStateException("Referral record not found.")
                if (snap.getString("status") == "rewarded") {
                    throw IllegalStateException("Referral already rewarded.")
                }

                val walletRef = db.collection("wallets").document(referral.referrerId)
                val walletSnap = tx.get(walletRef)
                val available = walletSnap.getLong("availableCoins") ?: 0L
                val totalEarned = walletSnap.getLong("totalEarned") ?: 0L

                tx.update(
                    refDoc,
                    mapOf(
                        "status" to "rewarded",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "availableCoins" to (available + referral.rewardCoins),
                        "totalEarned" to (totalEarned + referral.rewardCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = db.collection("transactions").document("tx_ref_${referral.id}")
                val inrEq = referral.rewardCoins.toDouble() / coinsPerInr.coerceAtLeast(1L)
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to referral.referrerId,
                        "title" to "Referral Bonus (${referral.referredName})",
                        "description" to "Verified friend invite reward",
                        "type" to "referral",
                        "status" to "completed",
                        "coins" to referral.rewardCoins,
                        "inrEquivalent" to inrEq,
                        "referenceId" to referral.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val notifRef = db.collection("notifications").document("notif_ref_${referral.id}")
                tx.set(
                    notifRef,
                    mapOf(
                        "userId" to referral.referrerId,
                        "title" to "Referral Reward Unlocked!",
                        "body" to "+${referral.rewardCoins} coins credited for inviting ${referral.referredName}.",
                        "category" to "referral",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "referrals/${referral.id}")
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        return try {
            val payload = mapOf(
                "coinsPerInr" to settings.coinsPerInr.coerceIn(10L, 10000L),
                "minWithdrawalInr" to settings.minWithdrawalInr.coerceIn(10L, 5000L),
                "dailyCheckInCoins" to settings.dailyCheckInCoins.coerceIn(1L, 500L),
                "streakBonusCoins" to settings.streakBonusCoins.coerceIn(1L, 500L),
                "spinMaxCoins" to settings.spinMaxCoins.coerceIn(1L, 500L),
                "scratchMaxCoins" to settings.scratchMaxCoins.coerceIn(1L, 500L),
                "referralBonusCoins" to settings.referralBonusCoins.coerceIn(1L, 2000L),
                "bannerTitle" to settings.bannerTitle.trim().take(100),
                "bannerSubtitle" to settings.bannerSubtitle.trim().take(200),
                "demoModeEnabled" to settings.demoModeEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_settings").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/global")
            Result.failure(e)
        }
    }

    suspend fun sendBroadcastNotification(title: String, body: String, category: String = "announcement"): Result<Unit> {
        val docId = "bc_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        return try {
            db.collection("notifications").document(docId).set(
                mapOf(
                    "userId" to "all",
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(400),
                    "category" to category,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications/$docId")
            Result.failure(e)
        }
    }

    private fun unwrapAndRethrow(error: Throwable, operationType: OperationType, path: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
