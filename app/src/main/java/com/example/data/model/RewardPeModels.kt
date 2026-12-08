package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val mobileNumber: String? = null,
    val photoUrl: String? = null,
    val referralCode: String = "",
    val referredBy: String? = null,
    val streakDays: Long = 0L,
    val xpPoints: Long = 0L,
    val surveysCompletedCount: Long = 0L,
    val lastCheckInDate: String? = null,
    val lastSpinDate: String? = null,
    val lastScratchDate: String? = null,
    val fcmEnabled: Boolean = true,
    val suspended: Boolean = false,
    val profileCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val availableCoins: Long = 0L,
    val pendingCoins: Long = 0L,
    val totalEarned: Long = 0L,
    val totalRedeemed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val type: String = "survey",
    val status: String = "pending",
    val coins: Long = 0L,
    val inrEquivalent: Double = 0.0,
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SurveyItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val providerName: String = "",
    val providerType: String = "RewardPe Demo",
    val rewardCoins: Long = 0L,
    val estimatedMinutes: Long = 5L,
    val rating: Double? = null,
    val difficulty: String = "Easy",
    val category: String = "Consumer",
    val surveyUrl: String? = null,
    val matchScore: Long? = null,
    val active: Boolean = true,
    val demoSurvey: Boolean = true,
    val questionsCount: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SurveyCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val surveyId: String = "",
    val surveyTitle: String = "",
    val providerName: String = "",
    val rewardCoins: Long = 0L,
    val status: String = "pending",
    val demoSubmission: Boolean = true,
    val verificationNote: String? = null,
    val answersSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val method: String = "UPI",
    val destination: String = "",
    val coinsAmount: Long = 0L,
    val inrAmount: Double = 0.0,
    val status: String = "pending",
    val transactionRef: String? = null,
    val adminNote: String? = null,
    val demoMode: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerId: String = "",
    val referredUserId: String = "",
    val referredName: String = "",
    val referralCode: String = "",
    val status: String = "pending",
    val rewardCoins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "announcement",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "global",
    val coinsPerInr: Long = 100L, // 1000 Coins = ₹10
    val minWithdrawalInr: Long = 10L,
    val dailyCheckInCoins: Long = 50L,
    val streakBonusCoins: Long = 50L,
    val spinMaxCoins: Long = 100L,
    val scratchMaxCoins: Long = 75L,
    val referralBonusCoins: Long = 250L,
    val bannerTitle: String = "Earn Rewards for Your Opinion",
    val bannerSubtitle: String = "Complete verified surveys & redeem ₹10 – ₹1,000 via UPI or Gift Cards",
    val demoModeEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminUserRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = "super_admin",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SurveyProviderInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val availabilityLabel: String,
    val estimatedRewardRange: String,
    val accentHex: Long,
    val apiConfigured: Boolean = false
)

data class DemoQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>
)

enum class SurveyFilter(val label: String) {
    ALL("All Surveys"),
    DAILY("Daily Surveys"),
    HIGHEST_REWARD("Highest Reward"),
    QUICK("Quick Surveys"),
    RECOMMENDED("Recommended")
}

enum class WithdrawalMethod(
    val wireValue: String,
    val displayName: String,
    val subtitle: String,
    val inputLabel: String,
    val inputHint: String
) {
    UPI("UPI", "UPI Payment", "Instant bank transfer via UPI ID", "Enter UPI ID", "yourname@okaxis"),
    GOOGLE_PLAY("Google Play", "Google Play Gift Card", "Digital redeem code via email", "Delivery Email", "you@gmail.com"),
    AMAZON("Amazon", "Amazon Pay Gift Card", "Amazon India voucher code", "Delivery Email", "you@gmail.com"),
    FLIPKART("Flipkart", "Flipkart Gift Card", "Flipkart e-Gift voucher", "Delivery Email", "you@gmail.com"),
    PHONEPE("PhonePe", "PhonePe Reward", "PhonePe linked UPI or mobile", "PhonePe UPI / Mobile", "9876543210@ybl"),
    GIFT_CARD("Gift Card", "Other Gift Cards", "Myntra, Swiggy & Zomato vouchers", "Delivery Email", "you@gmail.com");

    companion object {
        fun fromWire(raw: String): WithdrawalMethod =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: UPI
    }
}
