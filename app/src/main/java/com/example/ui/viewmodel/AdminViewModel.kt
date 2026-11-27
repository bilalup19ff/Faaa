package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.toFriendlyMessage
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppSettings
import com.example.data.model.ReferralRecord
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.AdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepository: AdminRepository
) : ViewModel() {

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        adminRepository.observeAllUsers().toUiState("Failed to load users")

    val surveysState: StateFlow<UiState<List<SurveyItem>>> =
        adminRepository.observeAllSurveys().toUiState("Failed to load surveys")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        adminRepository.observeAllWithdrawals().toUiState("Failed to load withdrawals")

    val completionsState: StateFlow<UiState<List<SurveyCompletion>>> =
        adminRepository.observeAllSurveyCompletions().toUiState("Failed to load completions")

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> =
        adminRepository.observeAllReferrals().toUiState("Failed to load referrals")

    val walletsState: StateFlow<UiState<List<Wallet>>> =
        adminRepository.observeAllWallets().toUiState("Failed to load wallets")

    val adminUsersState: StateFlow<UiState<List<AdminUserRecord>>> =
        adminRepository.observeAllAdminUsers().toUiState("Failed to load admin list")

    private val _totalDistributedCoins = MutableStateFlow(0L)
    val totalDistributedCoins: StateFlow<Long> = _totalDistributedCoins.asStateFlow()

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        refreshDistributedCoins()
    }

    fun refreshDistributedCoins() {
        viewModelScope.launch {
            _totalDistributedCoins.value = adminRepository.getTotalDistributedCoins()
        }
    }

    fun clearMessage() {
        _adminMessage.value = null
    }

    fun seedDemoCatalog() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.seedInitialCatalogIfEmpty()
            _isBusy.value = false
            res.onSuccess { count ->
                _adminMessage.value = if (count > 0) {
                    "Seeded $count demo surveys, global settings, and welcome announcement."
                } else {
                    "Cloud catalog & global settings verified."
                }
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to seed catalog")
            }
        }
    }

    fun toggleUserSuspended(user: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.toggleUserSuspended(user.userId, !user.suspended)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = if (!user.suspended) "Suspended ${user.fullName}" else "Restored ${user.fullName}"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to update user")
            }
        }
    }

    fun adjustUserCoins(user: UserProfile, deltaCoins: Long, reason: String, coinsPerInr: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.adjustUserCoins(user.userId, deltaCoins, reason, coinsPerInr)
            _isBusy.value = false
            res.onSuccess {
                refreshDistributedCoins()
                val verb = if (deltaCoins > 0) "Credited +$deltaCoins" else "Deducted ${-deltaCoins}"
                _adminMessage.value = "$verb coins for ${user.fullName}"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to adjust coins")
            }
        }
    }

    fun toggleUserAdmin(user: UserProfile, makeAdmin: Boolean, role: String = "super_admin") {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.setUserAdminRole(user, makeAdmin, role)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = if (makeAdmin) {
                    val label = if (role == "moderator") "Moderator" else "Super Admin"
                    "${user.fullName} granted $label access"
                } else {
                    "Admin access revoked for ${user.fullName}"
                }
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to update admin role")
            }
        }
    }

    fun verifyCloudHealth() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.verifyCloudHealth()
            _isBusy.value = false
            res.onSuccess { summary ->
                _adminMessage.value = summary
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Cloud health check failed")
            }
        }
    }

    fun saveSurvey(survey: SurveyItem) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveSurvey(survey)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Survey saved"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to save survey")
            }
        }
    }

    fun deleteSurvey(surveyId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.deleteSurvey(surveyId)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Survey deleted"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to delete survey")
            }
        }
    }

    fun verifyCompletion(completion: SurveyCompletion, approve: Boolean, note: String, coinsPerInr: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.verifySurveyCompletion(completion, approve, note, coinsPerInr)
            _isBusy.value = false
            res.onSuccess {
                refreshDistributedCoins()
                _adminMessage.value = if (approve) {
                    "Approved & credited ${completion.rewardCoins} coins!"
                } else {
                    "Submission rejected."
                }
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Verification failed")
            }
        }
    }

    fun updateWithdrawal(withdrawal: WithdrawalRequest, newStatus: String, txRef: String, adminNote: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.updateWithdrawalStatus(withdrawal, newStatus, txRef, adminNote)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Withdrawal updated to $newStatus"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to update withdrawal")
            }
        }
    }

    fun rewardReferral(referral: ReferralRecord, coinsPerInr: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.rewardReferral(referral, coinsPerInr)
            _isBusy.value = false
            res.onSuccess {
                refreshDistributedCoins()
                _adminMessage.value = "Referral bonus credited to referrer!"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to reward referral")
            }
        }
    }

    fun saveSettings(settings: AppSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.saveAppSettings(settings)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "App settings updated globally"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to save settings")
            }
        }
    }

    fun sendBroadcast(title: String, body: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepository.sendBroadcastNotification(title, body)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Broadcast announcement sent"
            }.onFailure { err ->
                _adminMessage.value = err.toFriendlyMessage("Failed to send announcement")
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallback: String): StateFlow<UiState<T>> {
        return this
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", fallback, rootError)
                emit(UiState.Error(rootError.toFriendlyMessage(fallback)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }
}
