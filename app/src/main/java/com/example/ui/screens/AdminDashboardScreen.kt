package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.ReferralRecord
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.StatusPill
import com.example.ui.theme.RewardPeError
import com.example.ui.theme.RewardPePrimary
import com.example.ui.theme.RewardPeSuccess
import com.example.ui.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    currentSettings: AppSettings,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val usersState by adminViewModel.usersState.collectAsStateWithLifecycle()
    val surveysState by adminViewModel.surveysState.collectAsStateWithLifecycle()
    val withdrawalsState by adminViewModel.withdrawalsState.collectAsStateWithLifecycle()
    val completionsState by adminViewModel.completionsState.collectAsStateWithLifecycle()
    val referralsState by adminViewModel.referralsState.collectAsStateWithLifecycle()
    val totalDistributedCoins by adminViewModel.totalDistributedCoins.collectAsStateWithLifecycle()
    val adminMessage by adminViewModel.adminMessage.collectAsStateWithLifecycle()
    val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val surveys = (surveysState as? UiState.Success)?.data.orEmpty()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data.orEmpty()
    val completions = (completionsState as? UiState.Success)?.data.orEmpty()
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddSurveyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(adminMessage) {
        val msg = adminMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        adminViewModel.clearMessage()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard", fontWeight = FontWeight.Bold) },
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
                    .widthIn(max = 800.dp)
            ) {
                val tabs = listOf("Overview", "Users", "Surveys", "Verify", "Payouts", "Settings")
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> AdminOverviewTab(
                        users = users,
                        surveys = surveys,
                        completions = completions,
                        withdrawals = withdrawals,
                        totalDistributedCoins = totalDistributedCoins,
                        isBusy = isBusy,
                        onSeedCatalog = { adminViewModel.seedDemoCatalog() }
                    )
                    1 -> AdminUsersTab(
                        users = users,
                        onToggleSuspend = { adminViewModel.toggleUserSuspended(it) }
                    )
                    2 -> AdminSurveysTab(
                        surveys = surveys,
                        onAddSurvey = { showAddSurveyDialog = true },
                        onToggleActive = { srv -> adminViewModel.saveSurvey(srv.copy(active = !srv.active)) },
                        onDeleteSurvey = { adminViewModel.deleteSurvey(it) }
                    )
                    3 -> AdminVerifyTab(
                        completions = completions,
                        referrals = referrals,
                        coinsPerInr = currentSettings.coinsPerInr,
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
                        withdrawals = withdrawals,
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

    if (showAddSurveyDialog) {
        AddSurveyDialog(
            onDismiss = { showAddSurveyDialog = false },
            onSave = { survey ->
                adminViewModel.saveSurvey(survey)
                showAddSurveyDialog = false
            }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    users: List<UserProfile>,
    surveys: List<SurveyItem>,
    completions: List<SurveyCompletion>,
    withdrawals: List<WithdrawalRequest>,
    totalDistributedCoins: Long,
    isBusy: Boolean,
    onSeedCatalog: () -> Unit
) {
    val activeUsers = users.count { !it.suspended }
    val completedSurveys = completions.count { it.status == "completed" }
    val pendingWithdrawals = withdrawals.count { it.status == "pending" || it.status == "processing" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onSeedCatalog,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_seed_catalog_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
            ) {
                Text("Seed Demo Surveys & Global Settings", fontWeight = FontWeight.Bold)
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
                KpiCard("Total Surveys", "${surveys.size}", Modifier.weight(1f))
                KpiCard("Completed Surveys", "$completedSurveys", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Coins Distributed", "$totalDistributedCoins", Modifier.weight(1f))
                KpiCard("Pending Payouts", "$pendingWithdrawals / ${withdrawals.size}", Modifier.weight(1f))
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
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = RewardPePrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminUsersTab(
    users: List<UserProfile>,
    onToggleSuspend: (UserProfile) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = users.filter {
        query.isBlank() ||
            it.fullName.contains(query, ignoreCase = true) ||
            it.email.contains(query, ignoreCase = true)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search users by name or email") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }
        items(filtered, key = { it.userId }) { user ->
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
                        Text(user.fullName, fontWeight = FontWeight.Bold)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Surveys: ${user.surveysCompletedCount} • Streak: ${user.streakDays}d • XP: ${user.xpPoints}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(
                        onClick = { onToggleSuspend(user) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (user.suspended) RewardPeSuccess else RewardPeError
                        )
                    ) {
                        Text(if (user.suspended) "Restore" else "Suspend")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSurveysTab(
    surveys: List<SurveyItem>,
    onAddSurvey: () -> Unit,
    onToggleActive: (SurveyItem) -> Unit,
    onDeleteSurvey: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = onAddSurvey,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_add_survey_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add New Survey", fontWeight = FontWeight.Bold)
            }
        }
        items(surveys, key = { it.id }) { srv ->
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
                        Text(srv.title, fontWeight = FontWeight.Bold)
                        Text("${srv.providerName} • ${srv.rewardCoins} Coins • ${srv.estimatedMinutes}m", style = MaterialTheme.typography.bodySmall)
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
    coinsPerInr: Long,
    onVerifyCompletion: (SurveyCompletion, Boolean) -> Unit,
    onRewardReferral: (ReferralRecord) -> Unit
) {
    val pendingCompletions = completions.filter { it.status == "pending" }
    val pendingReferrals = referrals.filter { it.status == "pending" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Pending Survey Completions (${pendingCompletions.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (pendingCompletions.isEmpty()) {
            item {
                Text("No pending survey completions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(pendingCompletions, key = { it.id }) { comp ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(comp.surveyTitle, fontWeight = FontWeight.Bold)
                        Text("User: ${comp.userId.take(12)} • +${comp.rewardCoins} Coins", style = MaterialTheme.typography.bodySmall)
                        if (!comp.answersSummary.isNullOrBlank()) {
                            Text("Answers: ${comp.answersSummary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Pending Referrals (${pendingReferrals.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(pendingReferrals, key = { it.id }) { ref ->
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
                    Button(onClick = { onRewardReferral(ref) }) {
                        Text("Credit Bonus")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPayoutsTab(
    withdrawals: List<WithdrawalRequest>,
    onUpdateWithdrawal: (WithdrawalRequest, String, String, String) -> Unit
) {
    var selectedForReview by remember { mutableStateOf<WithdrawalRequest?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(withdrawals, key = { it.id }) { wd ->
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
                        Text("${wd.method} • ₹${wd.inrAmount.toInt()}", fontWeight = FontWeight.Bold)
                        StatusPill(status = wd.status)
                    }
                    Text("User: ${wd.userEmail}", style = MaterialTheme.typography.bodySmall)
                    Text("Destination: ${wd.destination}", style = MaterialTheme.typography.bodySmall)
                    if (wd.status == "pending" || wd.status == "processing") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { selectedForReview = wd },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Review & Update Payout")
                        }
                    }
                }
            }
        }
    }

    selectedForReview?.let { wd ->
        var txRef by remember(wd.id) { mutableStateOf(wd.transactionRef.orEmpty()) }
        var note by remember(wd.id) { mutableStateOf(wd.adminNote.orEmpty()) }
        AlertDialog(
            onDismissRequest = { selectedForReview = null },
            title = { Text("Update Withdrawal", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${wd.method} • ₹${wd.inrAmount.toInt()} to ${wd.destination}")
                    OutlinedTextField(
                        value = txRef,
                        onValueChange = { txRef = it },
                        label = { Text("Transaction Reference ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Admin Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onUpdateWithdrawal(wd, "processing", txRef, note)
                        selectedForReview = null
                    }) { Text("Processing") }
                    TextButton(onClick = {
                        onUpdateWithdrawal(wd, "rejected", txRef, note)
                        selectedForReview = null
                    }) { Text("Reject", color = RewardPeError) }
                    Button(onClick = {
                        onUpdateWithdrawal(wd, "completed", txRef, note)
                        selectedForReview = null
                    }) { Text("Complete") }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedForReview = null }) { Text("Cancel") }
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
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Conversion & Payout Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        label = { Text("Minimum Withdrawal (₹)") },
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
                        label = { Text("Banner Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bannerSubtitle,
                        onValueChange = { bannerSubtitle = it },
                        label = { Text("Banner Subtitle") },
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
                                    coinsPerInr = coinsPerInr.toLongOrNull() ?: 100L,
                                    minWithdrawalInr = minWithdrawalInr.toLongOrNull() ?: 50L,
                                    dailyCheckInCoins = dailyCheckIn.toLongOrNull() ?: 25L,
                                    streakBonusCoins = streakBonus.toLongOrNull() ?: 50L,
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
                        Text("Save Global Settings", fontWeight = FontWeight.Bold)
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
private fun AddSurveyDialog(
    onDismiss: () -> Unit,
    onSave: (SurveyItem) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf("BitLabs") }
    var rewardCoins by remember { mutableStateOf("350") }
    var minutes by remember { mutableStateOf("5") }
    var category by remember { mutableStateOf("Consumer") }
    var surveyUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Survey", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        else -> "Direct"
                    }
                    onSave(
                        SurveyItem(
                            title = title,
                            description = description.ifBlank { "Verified partner survey" },
                            providerName = providerName.ifBlank { "Direct" },
                            providerType = providerType,
                            rewardCoins = rewardCoins.toLongOrNull() ?: 250L,
                            estimatedMinutes = minutes.toLongOrNull() ?: 5L,
                            difficulty = "Medium",
                            category = category.ifBlank { "General" },
                            surveyUrl = surveyUrl.takeIf { it.isNotBlank() },
                            active = true,
                            demoSurvey = surveyUrl.isBlank(),
                            questionsCount = 4L
                        )
                    )
                },
                enabled = title.trim().length >= 3
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
