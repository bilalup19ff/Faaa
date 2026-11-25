package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.model.AppSettings
import com.example.data.model.SurveyItem
import com.example.data.model.UiState
import com.example.data.model.Wallet
import com.example.data.network.ConnectivityObserver
import com.example.data.preferences.ThemePreferences
import com.example.data.repository.AdminRepository
import com.example.data.repository.RewardPeRepository
import com.example.ui.components.ConfettiCelebrationDialog
import com.example.ui.components.MainTab
import com.example.ui.components.OfflineBanner
import com.example.ui.components.RewardPeBottomNavBar
import com.example.ui.components.RewardPeNavRail
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InteractiveSurveyDialog
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsAndReferralScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SurveysScreen
import com.example.ui.screens.UserProfileSetupScreen
import com.example.ui.screens.WalletAndWithdrawScreen
import com.example.ui.theme.RewardPeTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.RewardPeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val themePrefs = remember { ThemePreferences(context.applicationContext) }
            val isDarkMode by themePrefs.isDarkMode.collectAsStateWithLifecycle(initialValue = false)
            val onboardingCompleted by themePrefs.isOnboardingCompleted.collectAsStateWithLifecycle(initialValue = false)
            val connectivityObserver = remember { ConnectivityObserver(context.applicationContext) }
            val isOnline by connectivityObserver.observeIsOnline().collectAsStateWithLifecycle(initialValue = true)
            val scope = rememberCoroutineScope()

            RewardPeTheme(darkTheme = isDarkMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot(
                        isOnline = isOnline,
                        isDarkMode = isDarkMode,
                        onboardingCompleted = onboardingCompleted,
                        onToggleDarkMode = { enabled -> scope.launch { themePrefs.setDarkMode(enabled) } },
                        onCompleteOnboarding = { scope.launch { themePrefs.setOnboardingCompleted(true) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppRoot(
    isOnline: Boolean,
    isDarkMode: Boolean,
    onboardingCompleted: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onCompleteOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInChecked by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (!autoSignInChecked) {
            autoSignInChecked = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (showSplash) {
            SplashScreen(onSplashFinished = { showSplash = false })
        } else if (!onboardingCompleted && currentUser == null) {
            OnboardingScreen(onFinishOnboarding = onCompleteOnboarding)
        } else if (currentUser == null) {
            OfflineBanner(isOnline = isOnline)
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        } else {
            val user = currentUser!!
            key(user.uid) {
                AuthenticatedRewardPeShell(
                    firebaseUser = user,
                    isOnline = isOnline,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onSignOut = {
                        signOutUser(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedRewardPeShell(
    firebaseUser: FirebaseUser,
    isOnline: Boolean,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val uid = firebaseUser.uid
    val viewModel: RewardPeViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                RewardPeViewModel(RewardPeRepository(db), uid, firebaseUser)
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val rawSurveysState by viewModel.rawSurveysState.collectAsStateWithLifecycle()
    val filteredSurveys by viewModel.filteredSurveys.collectAsStateWithLifecycle()
    val completionsState by viewModel.completionsState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val referralsState by viewModel.referralsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val bootstrapError by viewModel.bootstrapError.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val surveyFilter by viewModel.surveyFilter.collectAsStateWithLifecycle()
    val surveySearchQuery by viewModel.surveySearchQuery.collectAsStateWithLifecycle()
    val selectedProvider by viewModel.selectedProviderFilter.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var showNotifications by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var activeSurvey by remember { mutableStateOf<SurveyItem?>(null) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    LaunchedEffect(bootstrapError) {
        val err = bootstrapError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(err)
    }

    val userProfile = (profileState as? UiState.Success)?.data
    val wallet = (walletState as? UiState.Success)?.data ?: Wallet(userId = uid)
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val completions = (completionsState as? UiState.Success)?.data.orEmpty()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data.orEmpty()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifCount = notifications.count { !it.read && it.userId != "all" }

    if (profileState is UiState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (userProfile != null && userProfile.suspended) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Account Suspended", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                Text("Contact support@rewardpe.app for assistance.")
                androidx.compose.material3.Button(onClick = onSignOut) { Text("Logout") }
            }
        }
        return
    }

    if (userProfile != null && !userProfile.profileCompleted) {
        UserProfileSetupScreen(
            initialName = userProfile.fullName,
            email = userProfile.email,
            isSubmitting = isMutating,
            errorMessage = actionMessage,
            onCompleteSetup = { name, mobile, refCode ->
                viewModel.completeProfileSetup(name, mobile, refCode)
            }
        )
        return
    }

    if (showAdminDashboard && isAdmin) {
        val adminViewModel: AdminViewModel = viewModel(
            key = "admin_$uid",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val dbId = app.getString(R.string.firestore_database_id)
                    AdminViewModel(AdminRepository(FirebaseFirestore.getInstance(dbId)))
                }
            }
        )
        AdminDashboardScreen(
            adminViewModel = adminViewModel,
            currentSettings = appSettings,
            onBack = { showAdminDashboard = false }
        )
        return
    }

    if (showNotifications) {
        NotificationsScreen(
            notifications = notifications,
            onMarkRead = { viewModel.markNotificationRead(it) },
            onBack = { showNotifications = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    RewardPeBottomNavBar(
                        currentTab = currentTab,
                        onTabSelected = { currentTab = it }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    RewardPeNavRail(
                        currentTab = currentTab,
                        onTabSelected = { currentTab = it }
                    )
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    OfflineBanner(isOnline = isOnline)
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            MainTab.HOME -> HomeDashboardScreen(
                                userProfile = userProfile,
                                wallet = wallet,
                                settings = appSettings,
                                surveys = filteredSurveys,
                                completions = completions,
                                unreadNotificationCount = unreadNotifCount,
                                selectedFilter = surveyFilter,
                                selectedProvider = selectedProvider,
                                isRefreshing = isRefreshing,
                                isLoadingSurveys = rawSurveysState is UiState.Loading,
                                onRefresh = { viewModel.triggerRefresh() },
                                onSelectFilter = { viewModel.setSurveyFilter(it) },
                                onSelectProvider = { viewModel.setProviderFilter(it) },
                                onStartSurvey = { activeSurvey = it },
                                onOpenNotifications = { showNotifications = true },
                                onOpenWallet = { currentTab = MainTab.WALLET },
                                onOpenProfile = { currentTab = MainTab.PROFILE },
                                onOpenAllSurveys = { currentTab = MainTab.SURVEYS }
                            )

                            MainTab.SURVEYS -> SurveysScreen(
                                surveys = filteredSurveys,
                                completions = completions,
                                coinsPerInr = appSettings.coinsPerInr,
                                searchQuery = surveySearchQuery,
                                selectedFilter = surveyFilter,
                                isLoading = rawSurveysState is UiState.Loading,
                                onSearchChange = { viewModel.setSurveySearchQuery(it) },
                                onFilterChange = { viewModel.setSurveyFilter(it) },
                                onStartSurvey = { activeSurvey = it }
                            )

                            MainTab.REWARDS -> RewardsAndReferralScreen(
                                userProfile = userProfile,
                                settings = appSettings,
                                referrals = referrals,
                                isMutating = isMutating,
                                onClaimCheckIn = { viewModel.claimDailyCheckIn() },
                                onClaimSpin = { coins -> viewModel.claimSpinWheel(coins) },
                                onClaimScratch = { coins -> viewModel.claimScratchCard(coins) },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )

                            MainTab.WALLET -> WalletAndWithdrawScreen(
                                wallet = wallet,
                                settings = appSettings,
                                transactions = transactions,
                                withdrawals = withdrawals,
                                defaultEmail = userProfile?.email.orEmpty(),
                                isMutating = isMutating,
                                onRequestWithdrawal = { method, dest, amount ->
                                    viewModel.requestWithdrawal(method, dest, amount)
                                }
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                userProfile = userProfile,
                                wallet = wallet,
                                isAdmin = isAdmin,
                                isDarkMode = isDarkMode,
                                onToggleDarkMode = onToggleDarkMode,
                                onUpdateProfile = { name, mobile, fcm ->
                                    viewModel.updateProfile(name, mobile, fcm)
                                },
                                onOpenNotifications = { showNotifications = true },
                                onOpenAdminPanel = { showAdminDashboard = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    activeSurvey?.let { survey ->
        InteractiveSurveyDialog(
            survey = survey,
            isSubmitting = isMutating,
            onDismiss = { activeSurvey = null },
            onSubmitAnswers = { summary ->
                viewModel.submitSurvey(survey, summary) {
                    activeSurvey = null
                }
            }
        )
    }

    celebration?.let { event ->
        ConfettiCelebrationDialog(
            event = event,
            onDismiss = { viewModel.dismissCelebration() }
        )
    }
}
