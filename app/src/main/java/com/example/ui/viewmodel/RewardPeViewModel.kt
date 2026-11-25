package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.toFriendlyMessage
import com.example.data.model.AppSettings
import com.example.data.model.CoinTransaction
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardNotification
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyFilter
import com.example.data.model.SurveyItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WithdrawalMethod
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.DemoSurveyCatalog
import com.example.data.repository.RewardPeRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CelebrationEvent(
    val title: String,
    val subtitle: String,
    val coins: Long,
    val showConfetti: Boolean = true
)

class RewardPeViewModel(
    private val repository: RewardPeRepository,
    private val currentUserId: String,
    private val firebaseUser: FirebaseUser?
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _celebration = MutableStateFlow<CelebrationEvent?>(null)
    val celebration: StateFlow<CelebrationEvent?> = _celebration.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _surveyFilter = MutableStateFlow(SurveyFilter.ALL)
    val surveyFilter: StateFlow<SurveyFilter> = _surveyFilter.asStateFlow()

    private val _surveySearchQuery = MutableStateFlow("")
    val surveySearchQuery: StateFlow<String> = _surveySearchQuery.asStateFlow()

    private val _selectedProviderFilter = MutableStateFlow<String?>(null)
    val selectedProviderFilter: StateFlow<String?> = _selectedProviderFilter.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("Failed to load profile")

    val walletState: StateFlow<UiState<Wallet>> =
        repository.observeWallet(currentUserId)
            .map { it ?: Wallet(userId = currentUserId) }
            .toUiState("Failed to load wallet")

    val transactionsState: StateFlow<UiState<List<CoinTransaction>>> =
        repository.observeTransactions(currentUserId).toUiState("Failed to load transactions")

    val rawSurveysState: StateFlow<UiState<List<SurveyItem>>> =
        repository.observeActiveSurveys(currentUserId).toUiState("Failed to load surveys")

    val completionsState: StateFlow<UiState<List<SurveyCompletion>>> =
        repository.observeSurveyCompletions(currentUserId).toUiState("Failed to load survey history")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeWithdrawals(currentUserId).toUiState("Failed to load withdrawals")

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeReferrals(currentUserId).toUiState("Failed to load referrals")

    val notificationsState: StateFlow<UiState<List<RewardNotification>>> =
        repository.observeNotifications(currentUserId).toUiState("Failed to load notifications")

    val appSettings: StateFlow<AppSettings> =
        repository.observeAppSettings(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(AppSettings())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = AppSettings()
            )

    val filteredSurveys: StateFlow<List<SurveyItem>> = combine(
        rawSurveysState,
        surveyFilter,
        surveySearchQuery,
        selectedProviderFilter,
        completionsState
    ) { surveyUi, filter, query, providerFilter, completionsUi ->
        val cloudSurveys = (surveyUi as? UiState.Success)?.data.orEmpty()
        val baseList = cloudSurveys.ifEmpty { DemoSurveyCatalog.demoSurveys }
        val completedIds = (completionsUi as? UiState.Success)?.data
            ?.map { it.surveyId }
            ?.toSet()
            .orEmpty()

        val searched = baseList.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.providerName.contains(query, ignoreCase = true) ||
                item.category.contains(query, ignoreCase = true)
            val matchesProvider = providerFilter == null ||
                item.providerName.equals(providerFilter, ignoreCase = true) ||
                item.providerType.equals(providerFilter, ignoreCase = true)
            matchesQuery && matchesProvider
        }

        when (filter) {
            SurveyFilter.ALL -> searched.sortedBy { it.id in completedIds }
            SurveyFilter.HIGHEST_REWARD -> searched.sortedByDescending { it.rewardCoins }
            SurveyFilter.QUICK -> searched.sortedBy { it.estimatedMinutes }
            SurveyFilter.RECOMMENDED -> searched.sortedWith(
                compareByDescending<SurveyItem> { it.matchScore ?: ((it.rating ?: 4.0) * 10.0).toLong() }
                    .thenByDescending { it.rewardCoins }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = DemoSurveyCatalog.demoSurveys
    )

    init {
        bootstrapSession()
    }

    fun bootstrapSession() {
        val user = firebaseUser ?: return
        viewModelScope.launch {
            _bootstrapError.value = null
            repository.ensureUserBootstrap(user).onFailure { err ->
                _bootstrapError.value = err.toFriendlyMessage("Could not initialize user profile")
            }
            _isAdmin.value = repository.checkIsAdmin(user)
        }
    }

    fun setSurveyFilter(filter: SurveyFilter) {
        _surveyFilter.value = filter
    }

    fun setSurveySearchQuery(query: String) {
        _surveySearchQuery.value = query
    }

    fun setProviderFilter(providerName: String?) {
        _selectedProviderFilter.value = if (_selectedProviderFilter.value == providerName) null else providerName
    }

    fun triggerRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            kotlinx.coroutines.delay(500L)
            _isRefreshing.value = false
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    fun completeProfileSetup(fullName: String, mobileNumber: String, referralCode: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.completeProfileSetup(
                fullName = fullName,
                mobileNumber = mobileNumber,
                referralCodeInput = referralCode,
                referralBonusCoins = appSettings.value.referralBonusCoins
            )
            _isMutating.value = false
            result.onSuccess {
                _actionMessage.value = "Profile setup completed!"
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Profile setup failed")
            }
        }
    }

    fun updateProfile(fullName: String, mobileNumber: String, fcmEnabled: Boolean) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateProfileDetails(fullName, mobileNumber, fcmEnabled)
            _isMutating.value = false
            result.onSuccess {
                _actionMessage.value = "Profile updated successfully"
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Failed to update profile")
            }
        }
    }

    fun claimDailyCheckIn() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.claimDailyCheckIn(appSettings.value)
            _isMutating.value = false
            result.onSuccess { coins ->
                _celebration.value = CelebrationEvent(
                    title = "Daily Check-In Claimed!",
                    subtitle = "Your streak is active. Keep coming back daily for bigger bonuses!",
                    coins = coins
                )
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Check-in unavailable")
            }
        }
    }

    fun claimSpinWheel(coinsWon: Long) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.claimSpinReward(coinsWon, appSettings.value.coinsPerInr)
            _isMutating.value = false
            result.onSuccess { coins ->
                _celebration.value = CelebrationEvent(
                    title = "Spin Wheel Winner!",
                    subtitle = "Coins added straight to your available wallet balance.",
                    coins = coins
                )
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Spin claim failed")
            }
        }
    }

    fun claimScratchCard(coinsWon: Long) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.claimScratchReward(coinsWon, appSettings.value.coinsPerInr)
            _isMutating.value = false
            result.onSuccess { coins ->
                _celebration.value = CelebrationEvent(
                    title = "Scratch Card Unlocked!",
                    subtitle = "RewardPe daily scratch bonus credited.",
                    coins = coins
                )
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Scratch card claim failed")
            }
        }
    }

    fun submitSurvey(survey: SurveyItem, answersSummary: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            val cloudSurveys = (rawSurveysState.value as? UiState.Success)?.data.orEmpty()
            val isBackedInCloud = cloudSurveys.any { it.id == survey.id }
            if (!isBackedInCloud) {
                _isMutating.value = false
                onDone()
                _actionMessage.value = "Demo Preview completed! Sign in as Admin to seed cloud surveys for pending verification."
                return@launch
            }
            val result = repository.submitSurveyCompletion(
                survey = survey,
                answersSummary = answersSummary,
                coinsPerInr = appSettings.value.coinsPerInr
            )
            _isMutating.value = false
            result.onSuccess {
                onDone()
                _celebration.value = CelebrationEvent(
                    title = "Survey Submitted for Verification",
                    subtitle = "Your ${survey.rewardCoins} coins are now in Pending Coins until verified.",
                    coins = survey.rewardCoins,
                    showConfetti = true
                )
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Could not submit survey")
            }
        }
    }

    fun requestWithdrawal(method: WithdrawalMethod, destination: String, inrAmount: Double) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.requestWithdrawal(method, destination, inrAmount, appSettings.value)
            _isMutating.value = false
            result.onSuccess { wdId ->
                _actionMessage.value = "Withdrawal request submitted (Ref: $wdId). Status: Pending verification."
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Withdrawal failed")
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackMessage: String): StateFlow<UiState<T>> {
        return this
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(rootError.toFriendlyMessage(fallbackMessage)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    }

    private companion object {
        const val TAG = "RewardPeVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
