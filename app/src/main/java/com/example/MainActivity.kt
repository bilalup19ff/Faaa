package com.example

import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.repository.DemoSurveyCatalog
import com.example.data.repository.MiniGameInfo
import com.example.data.repository.MissionDestination
import com.example.data.repository.PlayStoreGameInfo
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
import com.example.ui.screens.PlayGameDialog
import com.example.ui.screens.PlayStoreGameDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsAndReferralScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SurveysScreen
import com.example.ui.screens.UserProfileSetupScreen
import com.example.ui.screens.WalletAndWithdrawScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.theme.RewardPeTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.RewardPeViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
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
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    var firebaseInitAttempt by remember { mutableIntStateOf(0) }
    val isFirebaseReady = remember(context, firebaseInitAttempt) {
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)
    }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember(isFirebaseReady) {
        mutableStateOf(
            if (isFirebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var autoSignInChecked by remember { mutableStateOf(false) }

    DisposableEffect(isFirebaseReady) {
        if (!isFirebaseReady) {
            onDispose {}
        } else {
            val auth = runCatching { Firebase.auth }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            runCatching { auth?.addAuthStateListener(listener) }
            onDispose { runCatching { auth?.removeAuthStateListener(listener) } }
        }
    }

    LaunchedEffect(isFirebaseReady) {
        if (isFirebaseReady && !autoSignInChecked && credentialManager != null) {
            autoSignInChecked = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (showSplash) {
            SplashScreen(onSplashFinished = { showSplash = false })
        } else if (!isFirebaseReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Setup Required",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 10.dp))
                    Text(
                        text = "Firebase configuration (app/google-services.json) was missing when this APK was built. Please include app/google-services.json in your GitHub repository or download the APK from AI Studio Settings -> Generate APK.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 16.dp))
                    androidx.compose.material3.Button(onClick = { firebaseInitAttempt++ }) {
                        Text("Retry Initialization")
                    }
                }
            }
        } else if (!onboardingCompleted && currentUser == null) {
            OnboardingScreen(onFinishOnboarding = onCompleteOnboarding)
        } else if (currentUser == null) {
            OfflineBanner(isOnline = isOnline)
            AuthScreen(onAuthSuccess = {
                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            })
        } else {
            val user = currentUser
            if (user != null) {
                key(user.uid) {
                    AuthenticatedRewardPeShell(
                        firebaseUser = user,
                        isOnline = isOnline,
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = onToggleDarkMode,
                        onSignOut = {
                            if (credentialManager != null) {
                                signOutUser(credentialManager, scope) {
                                    currentUser = null
                                }
                            } else {
                                runCatching { Firebase.auth.signOut() }
                                currentUser = null
                            }
                        }
                    )
                }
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
    val isBootstrapping by viewModel.isBootstrapping.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val bootstrapError by viewModel.bootstrapError.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val surveyFilter by viewModel.surveyFilter.collectAsStateWithLifecycle()
    val surveySearchQuery by viewModel.surveySearchQuery.collectAsStateWithLifecycle()
    val selectedProvider by viewModel.selectedProviderFilter.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var rewardsInitialSection by remember { mutableIntStateOf(0) }
    var showNotifications by remember { mutableStateOf(false) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var adminInitialTab by remember { mutableIntStateOf(0) }
    var activeSurveyId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeGameId by rememberSaveable { mutableStateOf<String?>(null) }
    var activePlayStoreGameId by rememberSaveable { mutableStateOf<String?>(null) }
    var dialogErrorMessage by remember { mutableStateOf<String?>(null) }

    val activeSurvey = remember(activeSurveyId, filteredSurveys) {
        activeSurveyId?.let { id ->
            filteredSurveys.firstOrNull { it.id == id }
                ?: DemoSurveyCatalog.findSurveyById(id)
        }
    }
    val activeGame = remember(activeGameId) {
        activeGameId?.let { id -> DemoSurveyCatalog.miniGames.firstOrNull { it.id == id } }
    }
    val activePlayStoreGame = remember(activePlayStoreGameId) {
        activePlayStoreGameId?.let { id -> DemoSurveyCatalog.playStoreGames.firstOrNull { it.id == id } }
    }
    val hasOpenTaskDialog = activeSurvey != null || activeGame != null || activePlayStoreGame != null

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        if (hasOpenTaskDialog) {
            dialogErrorMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        } else {
            snackbarHostState.showSnackbar(msg)
        }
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
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayUnderscoreKey = remember { SimpleDateFormat("yyyy_MM_dd", Locale.US).format(Date()) }
    val playedGamesToday = remember(transactions, todayKey) {
        transactions
            .filter { it.type == "game_reward" && (it.referenceId ?: "").endsWith("_$todayKey") }
            .mapNotNull { it.referenceId?.removeSuffix("_$todayKey") }
            .toSet()
    }
    val claimedMissionsToday = remember(transactions, todayKey) {
        transactions
            .filter {
                val ref = it.referenceId ?: ""
                ref.startsWith("mission_") && ref.endsWith("_$todayKey")
            }
            .mapNotNull {
                it.referenceId
                    ?.removePrefix("mission_")
                    ?.removeSuffix("_$todayKey")
            }
            .toSet()
    }
    val surveysCompletedToday = remember(completions, todayKey, todayUnderscoreKey) {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        completions.count { comp ->
            val createdDay = comp.createdAt?.toDate()?.let { formatter.format(it) }
            createdDay == todayKey || comp.surveyId.endsWith("_$todayUnderscoreKey")
        }
    }
    val missionProgressMap = remember(userProfile, surveysCompletedToday, playedGamesToday, todayKey) {
        val checkedIn = if (userProfile?.lastCheckInDate == todayKey) 1 else 0
        val spun = if (userProfile?.lastSpinDate == todayKey) 1 else 0
        val scratched = if (userProfile?.lastScratchDate == todayKey) 1 else 0
        val miniPlayed = playedGamesToday.count { !it.startsWith("play_") }
        val playStorePlayed = playedGamesToday.count { it.startsWith("play_") }
        val totalActions = checkedIn + spun + scratched + surveysCompletedToday + playedGamesToday.size
        mapOf(
            "mission_checkin" to checkedIn,
            "mission_spin" to spun,
            "mission_scratch" to scratched,
            "mission_survey_1" to surveysCompletedToday,
            "mission_survey_2" to surveysCompletedToday,
            "mission_survey_3" to surveysCompletedToday,
            "mission_minigame" to miniPlayed,
            "mission_playstore" to playStorePlayed,
            "mission_games_2" to playedGamesToday.size,
            "mission_milestone" to totalActions
        )
    }
    val navigateForMission: (MissionDestination) -> Unit = { dest ->
        when (dest) {
            MissionDestination.DAILY_BONUS -> {
                rewardsInitialSection = 2
                currentTab = MainTab.REWARDS
            }
            MissionDestination.SPIN_SCRATCH -> {
                rewardsInitialSection = 2
                currentTab = MainTab.REWARDS
            }
            MissionDestination.SURVEYS -> {
                currentTab = MainTab.SURVEYS
            }
            MissionDestination.MINI_GAMES,
            MissionDestination.PLAY_STORE_GAMES -> {
                rewardsInitialSection = 0
                currentTab = MainTab.REWARDS
            }
        }
    }

    if (profileState is UiState.Loading || (userProfile == null && isBootstrapping)) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                CircularProgressIndicator()
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 12.dp))
                Text(
                    text = "Setting up your RewardPe wallet...",
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                )
            }
        }
        return
    }

    if (profileState is UiState.Error || userProfile == null) {
        val errorText = bootstrapError
            ?: (profileState as? UiState.Error)?.message
            ?: "We could not sync your account profile right now."
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Syncing Your Account",
                    style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 8.dp))
                Text(
                    text = errorText,
                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 16.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                    androidx.compose.material3.Button(onClick = { viewModel.bootstrapSession() }) {
                        Text("Retry Sync")
                    }
                    androidx.compose.material3.OutlinedButton(onClick = onSignOut) {
                        Text("Sign Out")
                    }
                }
            }
        }
        return
    }

    if (userProfile.suspended) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Account Suspended", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                Text("Contact support@rewardpe.app for assistance.")
                androidx.compose.material3.Button(onClick = onSignOut) { Text("Logout") }
            }
        }
        return
    }

    if (!userProfile.profileCompleted) {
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
            initialTab = adminInitialTab,
            onBack = {
                showAdminDashboard = false
                adminInitialTab = 0
            }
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
                    (walletState as? UiState.Error)?.let { walletErr ->
                        androidx.compose.material3.Surface(
                            color = androidx.compose.ui.graphics.Color(0xFFDC2626).copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Wallet sync error: ${walletErr.message}",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                    color = androidx.compose.ui.graphics.Color(0xFFDC2626),
                                    modifier = Modifier.weight(1f)
                                )
                                androidx.compose.material3.TextButton(onClick = { viewModel.bootstrapSession() }) {
                                    Text("Retry Sync")
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            MainTab.HOME -> HomeDashboardScreen(
                                userProfile = userProfile,
                                wallet = wallet,
                                settings = appSettings,
                                surveys = filteredSurveys,
                                completions = completions,
                                playedGamesToday = playedGamesToday,
                                claimedMissionsToday = claimedMissionsToday,
                                missionProgressMap = missionProgressMap,
                                unreadNotificationCount = unreadNotifCount,
                                isAdmin = isAdmin,
                                selectedFilter = surveyFilter,
                                selectedProvider = selectedProvider,
                                isRefreshing = isRefreshing,
                                isLoadingSurveys = rawSurveysState is UiState.Loading,
                                isClaimingDailyBonus = isMutating,
                                onRefresh = { viewModel.triggerRefresh() },
                                onSelectFilter = { viewModel.setSurveyFilter(it) },
                                onSelectProvider = { viewModel.setProviderFilter(it) },
                                onStartSurvey = {
                                    dialogErrorMessage = null
                                    activeSurveyId = it.id
                                },
                                onPlayGame = {
                                    dialogErrorMessage = null
                                    activeGameId = it.id
                                },
                                onPlayStoreGame = {
                                    dialogErrorMessage = null
                                    activePlayStoreGameId = it.id
                                },
                                onClaimDailyCheckIn = { viewModel.claimDailyCheckIn() },
                                onClaimMission = { mission -> viewModel.claimDailyMission(mission) },
                                onNavigateForMission = navigateForMission,
                                onOpenMissions = {
                                    rewardsInitialSection = 1
                                    currentTab = MainTab.REWARDS
                                },
                                onOpenGames = {
                                    rewardsInitialSection = 0
                                    currentTab = MainTab.REWARDS
                                },
                                onOpenAdminPanel = {
                                    adminInitialTab = 0
                                    showAdminDashboard = true
                                },
                                onOpenNotifications = { showNotifications = true },
                                onOpenWallet = { currentTab = MainTab.WALLET },
                                onOpenProfile = { currentTab = MainTab.PROFILE },
                                onOpenAllSurveys = { currentTab = MainTab.SURVEYS }
                            )

                            MainTab.SURVEYS -> SurveysScreen(
                                surveys = filteredSurveys,
                                completions = completions,
                                coinsPerInr = appSettings.coinsPerInr,
                                bannerTitle = appSettings.bannerTitle,
                                bannerSubtitle = appSettings.bannerSubtitle,
                                searchQuery = surveySearchQuery,
                                selectedFilter = surveyFilter,
                                isLoading = rawSurveysState is UiState.Loading,
                                onSearchChange = { viewModel.setSurveySearchQuery(it) },
                                onFilterChange = { viewModel.setSurveyFilter(it) },
                                onStartSurvey = {
                                    dialogErrorMessage = null
                                    activeSurveyId = it.id
                                }
                            )

                            MainTab.REWARDS -> RewardsAndReferralScreen(
                                userProfile = userProfile,
                                settings = appSettings,
                                referrals = referrals,
                                playedGamesToday = playedGamesToday,
                                claimedMissionsToday = claimedMissionsToday,
                                missionProgressMap = missionProgressMap,
                                initialSection = rewardsInitialSection,
                                isMutating = isMutating,
                                onClaimCheckIn = { viewModel.claimDailyCheckIn() },
                                onClaimSpin = { coins -> viewModel.claimSpinWheel(coins) },
                                onClaimScratch = { coins -> viewModel.claimScratchCard(coins) },
                                onPlayGame = {
                                    dialogErrorMessage = null
                                    activeGameId = it.id
                                },
                                onPlayStoreGame = {
                                    dialogErrorMessage = null
                                    activePlayStoreGameId = it.id
                                },
                                onClaimMission = { mission -> viewModel.claimDailyMission(mission) },
                                onNavigateForMission = navigateForMission,
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )

                            MainTab.WALLET -> WalletAndWithdrawScreen(
                                wallet = wallet,
                                settings = appSettings,
                                transactions = transactions,
                                withdrawals = withdrawals,
                                defaultEmail = userProfile.email,
                                isMutating = isMutating,
                                isAdmin = isAdmin,
                                onOpenAdminPayouts = {
                                    adminInitialTab = 4
                                    showAdminDashboard = true
                                },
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
                                onOpenAdminPanel = {
                                    adminInitialTab = 0
                                    showAdminDashboard = true
                                },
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
            submitError = dialogErrorMessage,
            onDismiss = {
                dialogErrorMessage = null
                activeSurveyId = null
            },
            onSubmitAnswers = { summary ->
                dialogErrorMessage = null
                viewModel.submitSurvey(survey, summary) {
                    dialogErrorMessage = null
                    activeSurveyId = null
                }
            }
        )
    }

    activeGame?.let { game ->
        PlayGameDialog(
            game = game,
            settings = appSettings,
            alreadyClaimedToday = game.id in playedGamesToday,
            isSubmitting = isMutating,
            submitError = dialogErrorMessage,
            onDismiss = {
                dialogErrorMessage = null
                activeGameId = null
            },
            onClaimCoins = { wonCoins ->
                dialogErrorMessage = null
                viewModel.claimGameReward(game.id, game.title, wonCoins) {
                    dialogErrorMessage = null
                    activeGameId = null
                }
            }
        )
    }

    activePlayStoreGame?.let { psGame ->
        PlayStoreGameDialog(
            game = psGame,
            settings = appSettings,
            alreadyClaimedToday = psGame.trackingKey in playedGamesToday,
            isSubmitting = isMutating,
            submitError = dialogErrorMessage,
            onDismiss = {
                dialogErrorMessage = null
                activePlayStoreGameId = null
            },
            onClaimCoins = { wonCoins ->
                dialogErrorMessage = null
                viewModel.claimGameReward(psGame.trackingKey, psGame.title, wonCoins) {
                    dialogErrorMessage = null
                    activePlayStoreGameId = null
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
