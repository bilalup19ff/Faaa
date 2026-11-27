package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.CoinTransaction
import com.example.data.model.Wallet
import com.example.data.model.WithdrawalMethod
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.DemoModeBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.RewardPeAccentGold
import com.example.ui.theme.RewardPeError
import com.example.ui.theme.RewardPePrimary
import com.example.ui.theme.RewardPePrimaryDark
import com.example.ui.theme.RewardPeSecondary
import com.example.ui.theme.RewardPeSuccess
import com.example.ui.theme.RewardPeWarning
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WalletAndWithdrawScreen(
    wallet: Wallet,
    settings: AppSettings,
    transactions: List<CoinTransaction>,
    withdrawals: List<WithdrawalRequest>,
    defaultEmail: String,
    isMutating: Boolean,
    isAdmin: Boolean = false,
    onOpenAdminPayouts: () -> Unit = {},
    onRequestWithdrawal: (WithdrawalMethod, String, Double) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Withdraw, 1 = Transactions, 2 = Payouts
    var selectedMethod by remember { mutableStateOf(WithdrawalMethod.UPI) }
    var destinationInput by remember(selectedMethod) {
        mutableStateOf(
            if (selectedMethod == WithdrawalMethod.UPI || selectedMethod == WithdrawalMethod.PHONEPE) "" else defaultEmail
        )
    }
    val minInr = settings.minWithdrawalInr.coerceIn(10L, 1000L).toInt()
    val presetAmounts = remember(minInr) {
        listOf(minInr, 10, 25, 50, 100, 250, 500, 1000)
            .filter { it in minInr..1000 }
            .distinct()
            .sorted()
    }
    var selectedAmountInr by remember(presetAmounts) { mutableIntStateOf(presetAmounts.first()) }
    var customAmountText by remember(presetAmounts) { mutableStateOf(presetAmounts.first().toString()) }

    val parsedAmountInr = customAmountText.toIntOrNull() ?: selectedAmountInr
    val isAmountInValidRange = parsedAmountInr in minInr..1000
    val coinsPerInr = settings.coinsPerInr.coerceAtLeast(1L)
    val inrBalance = wallet.availableCoins.toDouble() / coinsPerInr.toDouble()
    val progress = (inrBalance / minInr.toDouble()).toFloat().coerceIn(0f, 1f)
    val coinsRequired = parsedAmountInr.toLong() * coinsPerInr

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Wallet & Withdrawals",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Summary Wallet Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(RewardPePrimaryDark, RewardPePrimary, RewardPeSecondary))
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Available Balance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AnimatedGoldenCoin(size = 28.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = String.format(Locale.US, "%,d Coins", wallet.availableCoins),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "Equivalent: ₹%.2f  •  Rate: %d Coins = ₹1", inrBalance, coinsPerInr),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RewardPeAccentGold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = RewardPeAccentGold,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (inrBalance >= minInr) {
                                "Minimum ₹$minInr threshold reached — Ready to withdraw!"
                            } else {
                                String.format(Locale.US, "₹%.2f more needed for minimum ₹%d withdrawal", (minInr - inrBalance).coerceAtLeast(0.0), minInr)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WalletStatBox("Pending", "${wallet.pendingCoins}", Modifier.weight(1f))
                            WalletStatBox("Total Earned", "${wallet.totalEarned}", Modifier.weight(1f))
                            WalletStatBox("Redeemed", "${wallet.totalRedeemed}", Modifier.weight(1f))
                        }
                    }
                }
            }

            // Tabs
            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Withdraw") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Transactions") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Payouts (${withdrawals.size})") })
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        if (settings.demoModeEnabled) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RewardPeWarning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, RewardPeWarning.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Info, contentDescription = null, tint = Color(0xFFB45309))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Demo Mode: Payout requests are queued as 'Pending' for admin verification. Real payouts require live gateway confirmation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Select Payout Method",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            WithdrawalMethod.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { method ->
                                        val isSelected = selectedMethod == method
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedMethod = method }
                                                .testTag("withdraw_method_${method.wireValue}"),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) RewardPePrimary else MaterialTheme.colorScheme.outline
                                            ),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) RewardPePrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                                            )
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = drawableForMethod(method)),
                                                        contentDescription = method.displayName,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Filled.CheckCircle,
                                                            contentDescription = "Selected",
                                                            tint = RewardPePrimary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = method.displayName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = method.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = drawableForMethod(selectedMethod)),
                                        contentDescription = selectedMethod.displayName,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column {
                                        Text(
                                            text = selectedMethod.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = RewardPePrimary
                                        )
                                        Text(
                                            text = "Select Amount (₹$minInr – ₹1,000)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(presetAmounts) { amount ->
                                        FilterChip(
                                            selected = parsedAmountInr == amount,
                                            onClick = {
                                                selectedAmountInr = amount
                                                customAmountText = amount.toString()
                                            },
                                            label = { Text("₹$amount") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RewardPePrimary,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = customAmountText,
                                    onValueChange = { input ->
                                        val digits = input.filter(Char::isDigit).take(4)
                                        customAmountText = digits
                                        digits.toIntOrNull()?.let { selectedAmountInr = it }
                                    },
                                    label = { Text("Custom Amount in ₹ ($minInr – 1000)") },
                                    prefix = { Text("₹ ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    isError = customAmountText.isNotEmpty() && !isAmountInValidRange,
                                    supportingText = {
                                        if (customAmountText.isNotEmpty() && !isAmountInValidRange) {
                                            Text("Enter an amount between ₹$minInr and ₹1,000")
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("withdraw_amount_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = destinationInput,
                                    onValueChange = { destinationInput = it },
                                    label = { Text(selectedMethod.inputLabel) },
                                    placeholder = { Text(selectedMethod.inputHint) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("withdraw_destination_input")
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Coins Required:", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "$coinsRequired Coins",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (wallet.availableCoins >= coinsRequired) RewardPePrimary else RewardPeError
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        onRequestWithdrawal(
                                            selectedMethod,
                                            destinationInput,
                                            parsedAmountInr.toDouble()
                                        )
                                    },
                                    enabled = !isMutating &&
                                        isAmountInValidRange &&
                                        wallet.availableCoins >= coinsRequired &&
                                        destinationInput.trim().length >= 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("confirm_withdrawal_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
                                ) {
                                    if (isMutating) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Text(
                                            text = when {
                                                !isAmountInValidRange -> "Enter Amount ₹$minInr – ₹1,000"
                                                wallet.availableCoins >= coinsRequired -> "Confirm ₹$parsedAmountInr Withdrawal"
                                                else -> "Need ${coinsRequired - wallet.availableCoins} More Coins"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (transactions.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No transactions yet",
                                subtitle = "Claim daily bonuses or complete a survey to see your coin ledger."
                            )
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            TransactionItemCard(tx, coinsPerInr)
                        }
                    }
                }

                2 -> {
                    if (withdrawals.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No payout requests yet",
                                subtitle = "Reach ₹$minInr in available balance and request a withdrawal (₹$minInr–₹1,000) to track it here."
                            )
                        }
                    } else {
                        items(withdrawals, key = { it.id }) { wd ->
                            WithdrawalHistoryCard(
                                wd = wd,
                                isAdmin = isAdmin,
                                onOpenAdminPayouts = onOpenAdminPayouts
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun TransactionItemCard(tx: CoinTransaction, coinsPerInr: Long) {
    val isCredit = tx.coins >= 0
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    val dateStr = tx.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"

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
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            tx.status == "pending" -> RewardPeWarning.copy(alpha = 0.14f)
                            isCredit -> RewardPeSuccess.copy(alpha = 0.14f)
                            else -> RewardPePrimary.copy(alpha = 0.14f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        tx.status == "pending" -> Icons.Filled.HourglassTop
                        isCredit -> Icons.Filled.ArrowDownward
                        else -> Icons.Filled.ArrowUpward
                    },
                    contentDescription = null,
                    tint = when {
                        tx.status == "pending" -> Color(0xFFB45309)
                        isCredit -> RewardPeSuccess
                        else -> RewardPePrimary
                    }
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "${tx.description ?: tx.type} • $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isCredit) "+${tx.coins}" else "${tx.coins}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCredit) RewardPeSuccess else RewardPeError
                )
                StatusPill(status = tx.status)
            }
        }
    }
}

@Composable
private fun WithdrawalHistoryCard(
    wd: WithdrawalRequest,
    isAdmin: Boolean = false,
    onOpenAdminPayouts: () -> Unit = {}
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val dateStr = wd.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Pending sync"
    val isPending = wd.status == "pending" || wd.status == "processing"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val parsedMethod = WithdrawalMethod.fromWire(wd.method)
                    Image(
                        painter = painterResource(id = drawableForMethod(parsedMethod)),
                        contentDescription = parsedMethod.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "${wd.method} • ₹${wd.inrAmount.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (wd.demoMode) {
                        DemoModeBadge(text = "DEMO")
                    }
                }
                StatusPill(status = wd.status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Destination: ${wd.destination}", style = MaterialTheme.typography.bodySmall)
            Text("Request ID: ${wd.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!wd.transactionRef.isNullOrBlank()) {
                Text("Payment Ref: ${wd.transactionRef}", style = MaterialTheme.typography.bodySmall, color = RewardPePrimary, fontWeight = FontWeight.SemiBold)
            }
            if (!wd.adminNote.isNullOrBlank()) {
                Text(wd.adminNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (isPending && isAdmin) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenAdminPayouts,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
                ) {
                    Text("Pay & Complete in Admin Panel", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@DrawableRes
private fun drawableForMethod(method: WithdrawalMethod): Int = when (method) {
    WithdrawalMethod.UPI -> R.drawable.ic_pay_upi
    WithdrawalMethod.GOOGLE_PLAY -> R.drawable.ic_pay_google_play
    WithdrawalMethod.AMAZON -> R.drawable.ic_pay_amazon
    WithdrawalMethod.FLIPKART -> R.drawable.ic_pay_flipkart
    WithdrawalMethod.PHONEPE -> R.drawable.ic_pay_phonepe
    WithdrawalMethod.GIFT_CARD -> R.drawable.ic_pay_gift_card
}
