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

    private val _isBootstrapping = MutableStateFlow(true)
    val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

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
        val dailyToday = DemoSurveyCatalog.dailySurveysForToday()
        val demoById = DemoSurveyCatalog.demoSurveys.associateBy { it.id }
        val keptIds = DemoSurveyCatalog.keptCatalogIds
        val cloudSurveys = (surveyUi as? UiState.Success)?.data.orEmpty()
            .filter { srv ->
                !(srv.id.startsWith("demo_") &&
                    srv.demoSurvey &&
                    srv.id !in keptIds &&
                    !DemoSurveyCatalog.isDailySurvey(srv))
            }
            .map { srv ->
                val updatedDemo = demoById[srv.id]
                if (updatedDemo != null && srv.rewardCoins >= 120L) {
                    srv.copy(rewardCoins = updatedDemo.rewardCoins)
                } else {
                    srv
                }
            }
        val baseList = dailyToday +
            cloudSurveys.filter { srv -> dailyToday.none { it.id == srv.id } } +
            DemoSurveyCatalog.demoSurveys.filter { demo -> cloudSurveys.none { it.id == demo.id } }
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
            SurveyFilter.ALL -> searched.sortedWith(
                compareBy<SurveyItem> { it.id in completedIds }
                    .thenByDescending { DemoSurveyCatalog.isDailySurvey(it) }
            )
            SurveyFilter.DAILY -> searched
                .filter { DemoSurveyCatalog.isDailySurvey(it) }
                .sortedBy { it.id in completedIds }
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
        initialValue = DemoSurveyCatalog.dailySurveysForToday() + DemoSurveyCatalog.demoSurveys
    )

    init {
        bootstrapSession()
    }

    fun bootstrapSession() {
        val user = firebaseUser
        if (user == null) {
            _isBootstrapping.value = false
            return
        }
        viewModelScope.launch {
            _isBootstrapping.value = true
            _bootstrapError.value = null
            repository.forceRefreshAuthToken()
            var result = repository.ensureUserBootstrap(user)
            if (result.isFailure) {
                repository.forceRefreshAuthToken()
                result = repository.ensureUserBootstrap(user)
            }
            result.onFailure { err ->
                _bootstrapError.value = err.toFriendlyMessage("Could not initialize user profile")
            }
            _isAdmin.value = repository.checkIsAdmin(user)
            _isBootstrapping.value = false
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

    fun claimGameReward(
        gameId: String,
        gameTitle: String,
        coinsWon: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.claimGameReward(
                gameId = gameId,
                gameTitle = gameTitle,
                rewardCoins = coinsWon,
                coinsPerInr = appSettings.value.coinsPerInr
            )
            _isMutating.value = false
            result.onSuccess { coins ->
                onDone()
                _celebration.value = CelebrationEvent(
                    title = "Game Reward Unlocked!",
                    subtitle = "+$coins Coins earned from $gameTitle added to your Available Balance.",
                    coins = coins
                )
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Could not claim game reward")
            }
        }
    }

    fun claimDailyMission(mission: com.example.data.repository.DailyMissionInfo) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.claimDailyMissionReward(
                missionId = mission.id,
                coinsPerInr = appSettings.value.coinsPerInr
            )
            _isMutating.value = false
            result.onSuccess { coins ->
                _celebration.value = CelebrationEvent(
                    title = "Daily Mission Completed!",
                    subtitle = "+$coins Bonus Coins added for '${mission.title}'.",
                    coins = coins
                )
            }.onFailure { err ->
                _actionMessage.value = err.toFriendlyMessage("Could not claim mission reward")
            }
        }
    }

    fun submitSurvey(survey: SurveyItem, answersSummary: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.submitSurveyCompletion(
                survey = survey,
                answersSummary = answersSummary,
                coinsPerInr = appSettings.value.coinsPerInr
            )
            _isMutating.value = false
            result.onSuccess { (coins, isAutoVerified) ->
                onDone()
                _celebration.value = if (isAutoVerified) {
                    CelebrationEvent(
                        title = "Survey Verified & Credited!",
                        subtitle = "+$coins Coins added straight to your Available Balance.",
                        coins = coins,
                        showConfetti = true
                    )
                } else {
                    CelebrationEvent(
                        title = "Submitted for Verification",
                        subtitle = "+$coins Pending Coins added. Coins move to Available Balance after review.",
                        coins = coins,
                        showConfetti = false
                    )
                }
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
