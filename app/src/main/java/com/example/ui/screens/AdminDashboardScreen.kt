package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppSettings
import com.example.data.model.ReferralRecord
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.DemoSurveyCatalog
import com.example.ui.components.StatusPill
import com.example.ui.theme.RewardPeError
import com.example.ui.theme.RewardPePrimary
import com.example.ui.theme.RewardPeSecondary
import com.example.ui.theme.RewardPeSuccess
import com.example.ui.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    currentSettings: AppSettings,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val usersState by adminViewModel.usersState.collectAsStateWithLifecycle()
    val surveysState by adminViewModel.surveysState.collectAsStateWithLifecycle()
    val withdrawalsState by adminViewModel.withdrawalsState.collectAsStateWithLifecycle()
    val completionsState by adminViewModel.completionsState.collectAsStateWithLifecycle()
    val referralsState by adminViewModel.referralsState.collectAsStateWithLifecycle()
    val walletsState by adminViewModel.walletsState.collectAsStateWithLifecycle()
    val adminUsersState by adminViewModel.adminUsersState.collectAsStateWithLifecycle()
    val totalDistributedCoins by adminViewModel.totalDistributedCoins.collectAsStateWithLifecycle()
    val adminMessage by adminViewModel.adminMessage.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val surveys = (surveysState as? UiState.Success)?.data.orEmpty()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data.orEmpty()
    val completions = (completionsState as? UiState.Success)?.data.orEmpty()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()
    val walletsList = (walletsState as? UiState.Success)?.data.orEmpty()
    val walletsMap = walletsList.associateBy { it.userId }
    val adminUsersList = (adminUsersState as? UiState.Success)?.data.orEmpty().filter { it.active }
    val adminRolesMap = adminUsersList.associateBy({ it.userId }, { it.role })
    val adminUserIds = adminUsersList.map { it.userId }.toSet()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    val snackbarHostState = remember { SnackbarHostState() }
    var editingSurvey by remember { mutableStateOf<SurveyItem?>(null) }
    var showCreateSurveyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(adminMessage) {
        val msg = adminMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        adminViewModel.clearMessage()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Control Center", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
            ) {
                val pendingReviewsCount = completions.count { it.status == "pending" } +
                    referrals.count { it.status == "pending" }
                val pendingPayoutsCount = withdrawals.count { it.status == "pending" || it.status == "processing" }
                val tabs = listOf(
                    "Firebase & DB",
                    "Permissions (${users.size})",
                    "Tasks & Rewards",
                    "Verify ($pendingReviewsCount)",
                    "Wallet & Payouts ($pendingPayoutsCount)",
                    "API & Server"
                )
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> AdminOverviewTab(
                        users = users,
                        surveys = surveys,
                        completions = completions,
                        withdrawals = withdrawals,
                        referrals = referrals,
                        walletsCount = walletsList.size,
                        adminCount = adminUserIds.size + 1,
                        totalDistributedCoins = totalDistributedCoins,
                        isBusy = isBusy,
                        onVerifyCloudHealth = { adminViewModel.verifyCloudHealth() },
                        onSeedCatalog = { adminViewModel.seedDemoCatalog() },
                        onNavigateTab = { selectedTab = it }
                    )
                    1 -> AdminUsersTab(
                        users = users,
                        walletsMap = walletsMap,
                        adminRolesMap = adminRolesMap,
                        isBusy = isBusy,
                        onToggleSuspend = { adminViewModel.toggleUserSuspended(it) },
                        onAdjustCoins = { user, delta, reason ->
                            adminViewModel.adjustUserCoins(user, delta, reason, currentSettings.coinsPerInr)
                        },
                        onSetAdminRole = { user, makeAdmin, role ->
                            adminViewModel.toggleUserAdmin(user, makeAdmin, role)
                        }
                    )
                    2 -> AdminSurveysTab(
                        surveys = surveys,
                        currentSettings = currentSettings,
                        isBusy = isBusy,
                        onSaveTaskSettings = { adminViewModel.saveSettings(it) },
                        onAddSurvey = { showCreateSurveyDialog = true },
                        onEditSurvey = { editingSurvey = it },
                        onSyncCatalog = { adminViewModel.seedDemoCatalog() },
                        onToggleActive = { srv -> adminViewModel.saveSurvey(srv.copy(active = !srv.active)) },
                        onDeleteSurvey = { adminViewModel.deleteSurvey(it) }
                    )
                    3 -> AdminVerifyTab(
                        completions = completions,
                        referrals = referrals,
                        onVerifyCompletion = { comp, approve ->
                            adminViewModel.verifyCompletion(
                                comp,
                                approve,
                                if (approve) "Verified by Admin" else "Rejected by Admin",
                                currentSettings.coinsPerInr
                            )
                        },
                        onRewardReferral = { ref ->
                            adminViewModel.rewardReferral(ref, currentSettings.coinsPerInr)
                        }
                    )
                    4 -> AdminPayoutsTab(
                        wallets = walletsList,
                        withdrawals = withdrawals,
                        totalDistributedCoins = totalDistributedCoins,
                        onRefreshTotals = { adminViewModel.refreshDistributedCoins() },
                        onUpdateWithdrawal = { wd, status, ref, note ->
                            adminViewModel.updateWithdrawal(wd, status, ref, note)
                        }
                    )
                    5 -> AdminSettingsTab(
                        currentSettings = currentSettings,
                        isBusy = isBusy,
                        onSaveSettings = { adminViewModel.saveSettings(it) },
                        onSendBroadcast = { title, body -> adminViewModel.sendBroadcast(title, body) }
                    )
                }
            }
        }
    }

    if (showCreateSurveyDialog) {
        SurveyEditorDialog(
            existing = null,
            onDismiss = { showCreateSurveyDialog = false },
            onSave = { survey ->
                adminViewModel.saveSurvey(survey)
                showCreateSurveyDialog = false
            }
        )
    }

    editingSurvey?.let { existing ->
        SurveyEditorDialog(
            existing = existing,
            onDismiss = { editingSurvey = null },
            onSave = { updated ->
                adminViewModel.saveSurvey(updated)
                editingSurvey = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOverviewTab(
    users: List<UserProfile>,
    surveys: List<SurveyItem>,
    completions: List<SurveyCompletion>,
    withdrawals: List<WithdrawalRequest>,
    referrals: List<ReferralRecord>,
    walletsCount: Int,
    adminCount: Int,
    totalDistributedCoins: Long,
    isBusy: Boolean,
    onVerifyCloudHealth: () -> Unit,
    onSeedCatalog: () -> Unit,
    onNavigateTab: (Int) -> Unit
) {
    val activeUsers = users.count { !it.suspended }
    val completedSurveys = completions.count { it.status == "completed" }
    val pendingCompletions = completions.count { it.status == "pending" }
    val pendingWithdrawals = withdrawals.count { it.status == "pending" || it.status == "processing" }
    val pendingReferrals = referrals.count { it.status == "pending" }
    val dbId = stringResource(R.string.firestore_database_id)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RewardPePrimary.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, RewardPePrimary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = RewardPePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Full Admin Control Enabled", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RewardPePrimary)
                    }
                    Text(
                        text = "Direct control over Firebase / Database Settings, User Permissions, Task Reward Settings, Coin Wallet Management, UPI Payouts, and API / Server Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onSeedCatalog,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_seed_catalog_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync All ${DemoSurveyCatalog.demoSurveys.size} Surveys & Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(onClick = { onNavigateTab(1) }, label = { Text("User Permissions") })
                AssistChip(onClick = { onNavigateTab(2) }, label = { Text("Task Reward Settings") })
                AssistChip(onClick = { onNavigateTab(3) }, label = { Text("Verify Queue (${pendingCompletions + pendingReferrals})") })
                AssistChip(onClick = { onNavigateTab(4) }, label = { Text("Coin Wallet & Payouts ($pendingWithdrawals)") })
                AssistChip(onClick = { onNavigateTab(5) }, label = { Text("API & Server Settings") })
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_firebase_db_card"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Storage, contentDescription = null, tint = RewardPePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Firebase / Database Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Project ID: gen-lang-client-0082933221",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Firestore DB: $dbId",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Collections: users (${users.size}) • wallets ($walletsCount) • surveys (${surveys.size}) • completions (${completions.size}) • withdrawals (${withdrawals.size}) • referrals (${referrals.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = RewardPeSecondary
                    )
                    OutlinedButton(
                        onClick = onVerifyCloudHealth,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verify Cloud Firestore & Rules Health", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Total Users", "${users.size}", Modifier.weight(1f))
                KpiCard("Active Users", "$activeUsers", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Cloud Surveys", "${surveys.size}", Modifier.weight(1f))
                KpiCard("Verified Surveys", "$completedSurveys / ${completions.size}", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Coins Distributed", "$totalDistributedCoins", Modifier.weight(1f))
                KpiCard("Pending Payouts", "$pendingWithdrawals / ${withdrawals.size}", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Pending Reviews", "$pendingCompletions Surveys", Modifier.weight(1f))
                KpiCard("Admin Accounts", "$adminCount Active", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = RewardPePrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminUsersTab(
    users: List<UserProfile>,
    walletsMap: Map<String, Wallet>,
    adminRolesMap: Map<String, String>,
    isBusy: Boolean,
    onToggleSuspend: (UserProfile) -> Unit,
    onAdjustCoins: (UserProfile, Long, String) -> Unit,
    onSetAdminRole: (UserProfile, Boolean, String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var coinTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var roleTargetUser by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = users.filter {
        query.isBlank() ||
            it.fullName.contains(query, ignoreCase = true) ||
            it.email.contains(query, ignoreCase = true) ||
            it.userId.contains(query, ignoreCase = true)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RewardPePrimary.copy(alpha = 0.06f)),
                border = BorderStroke(1.dp, RewardPePrimary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = RewardPePrimary)
                    Column {
                        Text("User Permissions & Access Control", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Assign Super Admin, Moderator, or Standard User roles, adjust coin wallets, or suspend accounts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search users by name, email or UID") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }
        items(filtered, key = { it.userId }) { user ->
            val wallet = walletsMap[user.userId]
            val isOwnerEmail = user.email.equals("badmashjihabadmash@gmail.com", ignoreCase = true)
            val assignedRole = adminRolesMap[user.userId]
            val isUserAdmin = isOwnerEmail || assignedRole != null

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, fontWeight = FontWeight.Bold)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isUserAdmin) {
                                Surface(shape = RoundedCornerShape(50), color = RewardPePrimary.copy(alpha = 0.14f)) {
                                    Text(
                                        text = when {
                                            isOwnerEmail -> "OWNER ADMIN"
                                            assignedRole == "moderator" -> "MODERATOR"
                                            else -> "SUPER ADMIN"
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = RewardPePrimary
                                    )
                                }
                            }
                            if (user.suspended) {
                                StatusPill(status = "suspended")
                            }
                        }
                    }

                    Text(
                        text = "Balance: ${wallet?.availableCoins ?: 0} Coins • Pending: ${wallet?.pendingCoins ?: 0} • Earned: ${wallet?.totalEarned ?: 0}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = RewardPeSecondary
                    )
                    Text(
                        text = "Surveys: ${user.surveysCompletedCount} • Streak: ${user.streakDays}d • XP: ${user.xpPoints} • Ref: ${user.referralCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { coinTargetUser = user },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Coins", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { roleTargetUser = user },
                            enabled = !isBusy && !isOwnerEmail,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = when {
                                    isOwnerEmail -> "Owner"
                                    isUserAdmin -> "Role"
                                    else -> "Permissions"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = { onToggleSuspend(user) },
                            enabled = !isBusy && !isOwnerEmail,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (user.suspended) RewardPeSuccess else RewardPeError
                            )
                        ) {
                            Text(if (user.suspended) "Restore" else "Suspend", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    coinTargetUser?.let { target ->
        AdjustCoinsDialog(
            user = target,
            currentAvailable = walletsMap[target.userId]?.availableCoins ?: 0L,
            onDismiss = { coinTargetUser = null },
            onConfirm = { delta, reason ->
                onAdjustCoins(target, delta, reason)
                coinTargetUser = null
            }
        )
    }

    roleTargetUser?.let { target ->
        val currentRole = adminRolesMap[target.userId] ?: "user"
        AlertDialog(
            onDismissRequest = { roleTargetUser = null },
            title = { Text("Permissions: ${target.fullName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select account access role for ${target.email}:", style = MaterialTheme.typography.bodySmall)
                    val roles = listOf(
                        Triple("super_admin", "Super Admin", "Full access to Settings, Payouts, Wallets & Permissions"),
                        Triple("moderator", "Moderator", "Review surveys, approve completions & check queues"),
                        Triple("user", "Standard User", "Remove admin permissions (standard earner access)")
                    )
                    roles.forEach { (key, label, desc) ->
                        val isChosen = currentRole == key
                        Card(
                            onClick = {
                                if (key == "user") {
                                    onSetAdminRole(target, false, "user")
                                } else {
                                    onSetAdminRole(target, true, key)
                                }
                                roleTargetUser = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isChosen) 2.dp else 1.dp,
                                color = if (isChosen) RewardPePrimary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(label, fontWeight = FontWeight.Bold, color = if (isChosen) RewardPePrimary else MaterialTheme.colorScheme.onSurface)
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { roleTargetUser = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AdjustCoinsDialog(
    user: UserProfile,
    currentAvailable: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    var isCredit by remember { mutableStateOf(true) }
    var amountText by remember { mutableStateOf("250") }
    var reason by remember { mutableStateOf("Admin bonus credit") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Coins: ${user.fullName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current Available Balance: $currentAvailable Coins", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isCredit,
                        onClick = {
                            isCredit = true
                            if (reason == "Admin balance correction") reason = "Admin bonus credit"
                        },
                        label = { Text("+ Credit Coins") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RewardPeSuccess,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = !isCredit,
                        onClick = {
                            isCredit = false
                            if (reason == "Admin bonus credit") reason = "Admin balance correction"
                        },
                        label = { Text("- Deduct Coins") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RewardPeError,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("100", "250", "500", "1000").forEach { preset ->
                        AssistChip(
                            onClick = { amountText = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Coin Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason / Note to User") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val rawAmount = amountText.toLongOrNull() ?: 0L
            Button(
                onClick = {
                    val signed = if (isCredit) rawAmount else -rawAmount
                    onConfirm(signed, reason)
                },
                enabled = rawAmount > 0L && (isCredit || rawAmount <= currentAvailable),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCredit) RewardPeSuccess else RewardPeError
                )
            ) {
                Text(if (isCredit) "Credit +$rawAmount" else "Deduct -$rawAmount")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AdminSurveysTab(
    surveys: List<SurveyItem>,
    currentSettings: AppSettings,
    isBusy: Boolean,
    onSaveTaskSettings: (AppSettings) -> Unit,
    onAddSurvey: () -> Unit,
    onEditSurvey: (SurveyItem) -> Unit,
    onSyncCatalog: () -> Unit,
    onToggleActive: (SurveyItem) -> Unit,
    onDeleteSurvey: (String) -> Unit
) {
    var dailyCheckIn by remember(currentSettings) { mutableStateOf(currentSettings.dailyCheckInCoins.toString()) }
    var streakBonus by remember(currentSettings) { mutableStateOf(currentSettings.streakBonusCoins.toString()) }
    var spinMax by remember(currentSettings) { mutableStateOf(currentSettings.spinMaxCoins.toString()) }
    var scratchMax by remember(currentSettings) { mutableStateOf(currentSettings.scratchMaxCoins.toString()) }
    var referralBonus by remember(currentSettings) { mutableStateOf(currentSettings.referralBonusCoins.toString()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_task_reward_settings_card"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, RewardPePrimary.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = RewardPePrimary.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = RewardPePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Task Reward Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dailyCheckIn,
                            onValueChange = { dailyCheckIn = it.filter(Char::isDigit) },
                            label = { Text("Daily Check-In") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = streakBonus,
                            onValueChange = { streakBonus = it.filter(Char::isDigit) },
                            label = { Text("7d Streak") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = spinMax,
                            onValueChange = { spinMax = it.filter(Char::isDigit) },
                            label = { Text("Spin Max") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = scratchMax,
                            onValueChange = { scratchMax = it.filter(Char::isDigit) },
                            label = { Text("Scratch Max") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = referralBonus,
                        onValueChange = { referralBonus = it.filter(Char::isDigit) },
                        label = { Text("Referral Reward Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            onSaveTaskSettings(
                                currentSettings.copy(
                                    dailyCheckInCoins = dailyCheckIn.toLongOrNull() ?: currentSettings.dailyCheckInCoins,
                                    streakBonusCoins = streakBonus.toLongOrNull() ?: currentSettings.streakBonusCoins,
                                    spinMaxCoins = spinMax.toLongOrNull() ?: currentSettings.spinMaxCoins,
                                    scratchMaxCoins = scratchMax.toLongOrNull() ?: currentSettings.scratchMaxCoins,
                                    referralBonusCoins = referralBonus.toLongOrNull() ?: currentSettings.referralBonusCoins
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Task Reward Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddSurvey,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_add_survey_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Survey", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSyncCatalog,
                    enabled = !isBusy,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync ${DemoSurveyCatalog.demoSurveys.size}", fontWeight = FontWeight.Bold)
                }
            }
        }
        items(surveys, key = { it.id }) { srv ->
            val isVideo = DemoSurveyCatalog.isVideoSurvey(srv)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(srv.title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                            if (isVideo) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = "Video Survey", tint = RewardPeSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "${srv.providerName} • ${srv.rewardCoins} Coins • ${srv.estimatedMinutes}m • ${srv.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onEditSurvey(srv) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit survey", tint = RewardPePrimary)
                    }
                    Switch(checked = srv.active, onCheckedChange = { onToggleActive(srv) })
                    IconButton(onClick = { onDeleteSurvey(srv.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete survey", tint = RewardPeError)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminVerifyTab(
    completions: List<SurveyCompletion>,
    referrals: List<ReferralRecord>,
    onVerifyCompletion: (SurveyCompletion, Boolean) -> Unit,
    onRewardReferral: (ReferralRecord) -> Unit
) {
    var showAllHistory by remember { mutableStateOf(false) }
    val displayCompletions = if (showAllHistory) completions else completions.filter { it.status == "pending" }
    val displayReferrals = if (showAllHistory) referrals else referrals.filter { it.status == "pending" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showAllHistory,
                    onClick = { showAllHistory = false },
                    label = { Text("Pending Only") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RewardPePrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = showAllHistory,
                    onClick = { showAllHistory = true },
                    label = { Text("All Submissions (${completions.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RewardPePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        item {
            Text(
                text = if (showAllHistory) "All Survey Completions (${displayCompletions.size})" else "Pending Survey Completions (${displayCompletions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (displayCompletions.isEmpty()) {
            item {
                Text("No survey completions in this view.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(displayCompletions, key = { it.id }) { comp ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(comp.surveyTitle, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill(status = comp.status)
                        }
                        Text("User: ${comp.userId.take(16)} • +${comp.rewardCoins} Coins", style = MaterialTheme.typography.bodySmall)
                        if (!comp.answersSummary.isNullOrBlank()) {
                            Text("Answers: ${comp.answersSummary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (comp.status == "pending") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onVerifyCompletion(comp, true) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = RewardPeSuccess)
                                ) {
                                    Text("Verify & Credit")
                                }
                                OutlinedButton(
                                    onClick = { onVerifyCompletion(comp, false) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RewardPeError)
                                ) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (showAllHistory) "All Referrals (${displayReferrals.size})" else "Pending Referrals (${displayReferrals.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(displayReferrals, key = { it.id }) { ref ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Invited: ${ref.referredName}", fontWeight = FontWeight.Bold)
                        Text("Bonus: ${ref.rewardCoins} Coins • Code: ${ref.referralCode}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (ref.status == "pending") {
                        Button(onClick = { onRewardReferral(ref) }) {
                            Text("Credit Bonus")
                        }
                    } else {
                        StatusPill(status = ref.status)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPayoutsTab(
    wallets: List<Wallet>,
    withdrawals: List<WithdrawalRequest>,
    totalDistributedCoins: Long,
    onRefreshTotals: () -> Unit,
    onUpdateWithdrawal: (WithdrawalRequest, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf("all") }
    var selectedForReview by remember { mutableStateOf<WithdrawalRequest?>(null) }
    val filtered = remember(withdrawals, statusFilter) {
        if (statusFilter == "all") withdrawals else withdrawals.filter { it.status == statusFilter }
    }
    val totalAvailableCoins = remember(wallets) { wallets.sumOf { it.availableCoins } }
    val totalPendingCoins = remember(wallets) { wallets.sumOf { it.pendingCoins } }
    val totalRedeemedCoins = remember(wallets) { wallets.sumOf { it.totalRedeemed } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_coin_wallet_management_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RewardPePrimary.copy(alpha = 0.07f)),
                border = BorderStroke(1.dp, RewardPePrimary.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = RewardPePrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Coin Wallet Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onRefreshTotals) { Text("Refresh") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard("Available", "$totalAvailableCoins", Modifier.weight(1f))
                        KpiCard("Pending", "$totalPendingCoins", Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard("Redeemed", "$totalRedeemedCoins", Modifier.weight(1f))
                        KpiCard("Total Credited", "$totalDistributedCoins", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("all", "pending", "processing", "completed", "rejected")) { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = status },
                        label = { Text(status.replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RewardPePrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { wd ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${wd.method} • ₹${wd.inrAmount.toInt()} (${wd.coinsAmount} Coins)", fontWeight = FontWeight.Bold)
                        StatusPill(status = wd.status)
                    }
                    Text("User: ${wd.userEmail}", style = MaterialTheme.typography.bodySmall)
                    Text("Destination: ${wd.destination}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("Request Ref: ${wd.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!wd.transactionRef.isNullOrBlank()) {
                        Text("Payment Ref: ${wd.transactionRef}", style = MaterialTheme.typography.labelSmall, color = RewardPePrimary)
                    }
                    if (wd.status == "pending" || wd.status == "processing") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { selectedForReview = wd },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_review_payout_${wd.id}")
                        ) {
                            Text("Pay & Complete Payout", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    selectedForReview?.let { wd ->
        val defaultRef = remember(wd.id) {
            wd.transactionRef?.takeIf { it.isNotBlank() }
                ?: "RWP${wd.id.takeLast(6).uppercase()}"
        }
        var txRef by remember(wd.id) { mutableStateOf(defaultRef) }
        var note by remember(wd.id) { mutableStateOf(wd.adminNote?.takeIf { it.isNotBlank() } ?: "Paid via RewardPe Admin") }
        val canLaunchUpi = wd.destination.contains("@") ||
            wd.method.contains("UPI", ignoreCase = true) ||
            wd.method.contains("PhonePe", ignoreCase = true)

        AlertDialog(
            onDismissRequest = { selectedForReview = null },
            title = { Text("Process ₹${wd.inrAmount.toInt()} Payout", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${wd.method} • ₹${wd.inrAmount.toInt()} (${wd.coinsAmount} Coins)", fontWeight = FontWeight.SemiBold)
                    Text("To: ${wd.destination}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("RewardPe Payout Destination", wd.destination))
                                Toast.makeText(context, "Copied: ${wd.destination}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy ID")
                        }
                        if (canLaunchUpi) {
                            Button(
                                onClick = {
                                    val pa = Uri.encode(wd.destination.trim())
                                    val tn = Uri.encode("RewardPe Payout ${wd.id}")
                                    val upiUri = Uri.parse("upi://pay?pa=$pa&pn=RewardPe&tn=$tn&am=${wd.inrAmount.toInt()}&cu=INR")
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, upiUri))
                                    }.onFailure {
                                        Toast.makeText(context, "No UPI app found on this device. Pay manually & tap Mark Paid.", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = RewardPeSecondary)
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pay UPI App")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = txRef,
                        onValueChange = { txRef = it },
                        label = { Text("Payment / UTR Reference ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Admin Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onUpdateWithdrawal(wd, "completed", txRef, note)
                            selectedForReview = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = RewardPeSuccess)
                    ) {
                        Text("Mark Paid & Completed", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateWithdrawal(wd, "processing", txRef, note)
                            selectedForReview = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mark Processing")
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateWithdrawal(wd, "rejected", txRef, note)
                            selectedForReview = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RewardPeError)
                    ) {
                        Text("Reject & Refund ${wd.coinsAmount} Coins")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedForReview = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AdminSettingsTab(
    currentSettings: AppSettings,
    isBusy: Boolean,
    onSaveSettings: (AppSettings) -> Unit,
    onSendBroadcast: (String, String) -> Unit
) {
    var coinsPerInr by remember(currentSettings) { mutableStateOf(currentSettings.coinsPerInr.toString()) }
    var minWithdrawalInr by remember(currentSettings) { mutableStateOf(currentSettings.minWithdrawalInr.toString()) }
    var dailyCheckIn by remember(currentSettings) { mutableStateOf(currentSettings.dailyCheckInCoins.toString()) }
    var streakBonus by remember(currentSettings) { mutableStateOf(currentSettings.streakBonusCoins.toString()) }
    var spinMaxCoins by remember(currentSettings) { mutableStateOf(currentSettings.spinMaxCoins.toString()) }
    var scratchMaxCoins by remember(currentSettings) { mutableStateOf(currentSettings.scratchMaxCoins.toString()) }
    var referralBonus by remember(currentSettings) { mutableStateOf(currentSettings.referralBonusCoins.toString()) }
    var bannerTitle by remember(currentSettings) { mutableStateOf(currentSettings.bannerTitle) }
    var bannerSubtitle by remember(currentSettings) { mutableStateOf(currentSettings.bannerSubtitle) }
    var demoMode by remember(currentSettings) { mutableStateOf(currentSettings.demoModeEnabled) }

    var bcTitle by remember { mutableStateOf("") }
    var bcBody by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_api_server_settings_card"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Api, contentDescription = null, tint = RewardPePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("API / Server Settings & Global Rules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RewardPePrimary.copy(alpha = 0.06f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Survey Partner Integrations", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = RewardPePrimary)
                            DemoSurveyCatalog.providers.forEach { provider ->
                                Text(
                                    text = "• ${provider.name}: ${if (provider.apiConfigured) "Live Key Active" else "Demo Cloud Catalog Active"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = coinsPerInr,
                        onValueChange = { coinsPerInr = it.filter(Char::isDigit) },
                        label = { Text("Coins per ₹1 (e.g. 100 => 1000 Coins = ₹10)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = minWithdrawalInr,
                        onValueChange = { minWithdrawalInr = it.filter(Char::isDigit) },
                        label = { Text("Minimum Withdrawal ₹ (10 – 1000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dailyCheckIn,
                            onValueChange = { dailyCheckIn = it.filter(Char::isDigit) },
                            label = { Text("Daily Coins") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = streakBonus,
                            onValueChange = { streakBonus = it.filter(Char::isDigit) },
                            label = { Text("7d Streak Bonus") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = spinMaxCoins,
                            onValueChange = { spinMaxCoins = it.filter(Char::isDigit) },
                            label = { Text("Spin Max Coins") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = scratchMaxCoins,
                            onValueChange = { scratchMaxCoins = it.filter(Char::isDigit) },
                            label = { Text("Scratch Max Coins") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = referralBonus,
                        onValueChange = { referralBonus = it.filter(Char::isDigit) },
                        label = { Text("Referral Reward Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bannerTitle,
                        onValueChange = { bannerTitle = it },
                        label = { Text("Promo Banner Title (Home, Tasks & Games)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bannerSubtitle,
                        onValueChange = { bannerSubtitle = it },
                        label = { Text("Promo Banner Subtitle") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Demo Mode Enabled")
                        Switch(checked = demoMode, onCheckedChange = { demoMode = it })
                    }
                    Button(
                        onClick = {
                            onSaveSettings(
                                currentSettings.copy(
                                    coinsPerInr = (coinsPerInr.toLongOrNull() ?: 100L).coerceAtLeast(1L),
                                    minWithdrawalInr = (minWithdrawalInr.toLongOrNull() ?: 10L).coerceIn(10L, 1000L),
                                    dailyCheckInCoins = dailyCheckIn.toLongOrNull() ?: 50L,
                                    streakBonusCoins = streakBonus.toLongOrNull() ?: 50L,
                                    spinMaxCoins = spinMaxCoins.toLongOrNull() ?: 100L,
                                    scratchMaxCoins = scratchMaxCoins.toLongOrNull() ?: 75L,
                                    referralBonusCoins = referralBonus.toLongOrNull() ?: 250L,
                                    bannerTitle = bannerTitle.ifBlank { currentSettings.bannerTitle },
                                    bannerSubtitle = bannerSubtitle.ifBlank { currentSettings.bannerSubtitle },
                                    demoModeEnabled = demoMode
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save API & Server Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = RewardPePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Broadcast Notification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = bcTitle,
                        onValueChange = { bcTitle = it },
                        label = { Text("Announcement Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bcBody,
                        onValueChange = { bcBody = it },
                        label = { Text("Message Body") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSendBroadcast(bcTitle, bcBody)
                            bcTitle = ""
                            bcBody = ""
                        },
                        enabled = !isBusy && bcTitle.isNotBlank() && bcBody.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send to All Users", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyEditorDialog(
    existing: SurveyItem?,
    onDismiss: () -> Unit,
    onSave: (SurveyItem) -> Unit
) {
    val isEdit = existing != null
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var providerName by remember(existing) { mutableStateOf(existing?.providerName ?: "BitLabs") }
    var rewardCoins by remember(existing) { mutableStateOf((existing?.rewardCoins ?: 45L).toString()) }
    var minutes by remember(existing) { mutableStateOf((existing?.estimatedMinutes ?: 5L).toString()) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "Consumer") }
    var difficulty by remember(existing) { mutableStateOf(existing?.difficulty ?: "Easy") }
    var surveyUrl by remember(existing) { mutableStateOf(existing?.surveyUrl.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Survey" else "Add Survey", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Survey Title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                OutlinedTextField(value = providerName, onValueChange = { providerName = it }, label = { Text("Provider (BitLabs / CPX Research)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rewardCoins,
                        onValueChange = { rewardCoins = it.filter(Char::isDigit) },
                        label = { Text("Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { minutes = it.filter(Char::isDigit) },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Easy", "Medium", "Hard").forEach { diff ->
                        FilterChip(
                            selected = difficulty == diff,
                            onClick = { difficulty = diff },
                            label = { Text(diff) }
                        )
                    }
                }
                OutlinedTextField(value = surveyUrl, onValueChange = { surveyUrl = it }, label = { Text("Provider URL (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val providerType = when {
                        providerName.contains("BitLabs", true) -> "BitLabs"
                        providerName.contains("CPX", true) -> "CPX Research"
                        providerName.contains("Theorem", true) -> "TheoremReach"
                        providerName.contains("Offerwall", true) -> "Offerwall"
                        providerName.contains("RewardPe", true) -> "RewardPe Demo"
                        else -> "Direct"
                    }
                    onSave(
                        SurveyItem(
                            id = existing?.id.orEmpty(),
                            title = title,
                            description = description.ifBlank { "Verified partner survey" },
                            providerName = providerName.ifBlank { "Direct" },
                            providerType = providerType,
                            rewardCoins = rewardCoins.toLongOrNull() ?: 45L,
                            estimatedMinutes = minutes.toLongOrNull() ?: 5L,
                            rating = existing?.rating ?: 4.7,
                            difficulty = difficulty,
                            category = category.ifBlank { "General" },
                            surveyUrl = surveyUrl.takeIf { it.isNotBlank() },
                            matchScore = existing?.matchScore,
                            active = existing?.active ?: true,
                            demoSurvey = surveyUrl.isBlank(),
                            questionsCount = existing?.questionsCount ?: 4L
                        )
                    )
                },
                enabled = title.trim().length >= 3
            ) {
                Text(if (isEdit) "Save Changes" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
