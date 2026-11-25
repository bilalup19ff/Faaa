package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ReferralRecord
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.StatusPill
import com.example.ui.theme.RewardPeAccentGold
import com.example.ui.theme.RewardPePrimary
import com.example.ui.theme.RewardPePrimaryDark
import com.example.ui.theme.RewardPeSecondary
import com.example.ui.theme.RewardPeSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

@Composable
fun RewardsAndReferralScreen(
    userProfile: UserProfile?,
    settings: AppSettings,
    referrals: List<ReferralRecord>,
    isMutating: Boolean,
    onClaimCheckIn: () -> Unit,
    onClaimSpin: (Long) -> Unit,
    onClaimScratch: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val checkedInToday = userProfile?.lastCheckInDate == todayKey
    val spunToday = userProfile?.lastSpinDate == todayKey
    val scratchedToday = userProfile?.lastScratchDate == todayKey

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
                    text = "Daily Rewards & Referrals",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // 1. Daily Check-In Card
            item {
                DailyCheckInCard(
                    streakDays = userProfile?.streakDays ?: 0L,
                    dailyCoins = settings.dailyCheckInCoins,
                    streakBonusCoins = settings.streakBonusCoins,
                    claimedToday = checkedInToday,
                    isBusy = isMutating,
                    onClaim = onClaimCheckIn
                )
            }

            // 2. Spin Wheel Card
            item {
                SpinWheelCard(
                    maxCoins = settings.spinMaxCoins,
                    alreadySpunToday = spunToday,
                    isBusy = isMutating,
                    onSpinWon = onClaimSpin
                )
            }

            // 3. Scratch Card
            item {
                ScratchCardSection(
                    maxCoins = settings.scratchMaxCoins,
                    alreadyScratchedToday = scratchedToday,
                    isBusy = isMutating,
                    onScratchRevealed = onClaimScratch
                )
            }

            // 4. Referral Program Card
            item {
                ReferralCard(
                    referralCode = userProfile?.referralCode ?: "RP000000",
                    bonusCoins = settings.referralBonusCoins,
                    referrals = referrals,
                    onCopy = { code ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("RewardPe Referral Code", code))
                        onShowMessage("Referral code $code copied!")
                    },
                    onShareWhatsApp = { code ->
                        val msg = "Join RewardPe and earn ₹50+ via UPI & Gift Cards! Use my referral code $code when setting up your profile: https://rewardpe.app/invite/$code"
                        val waIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            setPackage("com.whatsapp")
                            putExtra(Intent.EXTRA_TEXT, msg)
                        }
                        runCatching {
                            context.startActivity(waIntent)
                        }.onFailure {
                            val fallback = Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, msg)
                                },
                                "Invite Friends via"
                            )
                            context.startActivity(fallback)
                        }
                    },
                    onShareGeneral = { code ->
                        val msg = "Earn rewards for sharing your opinion on RewardPe! Use my referral code: $code"
                        val intent = Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg)
                            },
                            "Share Referral Code"
                        )
                        context.startActivity(intent)
                    }
                )
            }

            if (referrals.isNotEmpty()) {
                item {
                    Text(
                        text = "Referred Friends (${referrals.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(referrals, key = { it.id }) { ref ->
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
                            Column {
                                Text(ref.referredName, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "+${ref.rewardCoins} Coins upon qualifying activity",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(status = ref.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyCheckInCard(
    streakDays: Long,
    dailyCoins: Long,
    streakBonusCoins: Long,
    claimedToday: Boolean,
    isBusy: Boolean,
    onClaim: () -> Unit
) {
    val activeCycleDay = (streakDays % 7L).toInt()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = RewardPePrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Daily Check-In",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$streakDays-day streak • Day 7 bonus: +$streakBonusCoins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                AnimatedGoldenCoin(size = 28.dp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (day in 1..7) {
                    val isDone = day <= activeCycleDay || (claimedToday && activeCycleDay == 0 && streakDays > 0)
                    val isCurrent = !claimedToday && day == activeCycleDay + 1
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isDone -> RewardPeSuccess.copy(alpha = 0.16f)
                            isCurrent -> RewardPePrimary.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (isCurrent) BorderStroke(1.5.dp, RewardPePrimary) else null
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "D$day",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Claimed",
                                    tint = RewardPeSuccess,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text(
                                    text = "+${if (day == 7) dailyCoins + streakBonusCoins else dailyCoins}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) RewardPePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onClaim,
                enabled = !claimedToday && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("claim_daily_checkin_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
            ) {
                Text(
                    text = if (claimedToday) "Checked In Today ✓" else "Claim +$dailyCoins Coins",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SpinWheelCard(
    maxCoins: Long,
    alreadySpunToday: Boolean,
    isBusy: Boolean,
    onSpinWon: (Long) -> Unit
) {
    val segments = remember(maxCoins) {
        val base = (maxCoins / 6L).coerceAtLeast(5L)
        listOf(base, base * 2, base * 3, base * 4, base * 5, maxCoins.coerceAtLeast(10L))
    }
    var targetAngle by remember { mutableFloatStateOf(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
        label = "wheelSpin"
    )
    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Casino, contentDescription = null, tint = RewardPeSecondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Lucky Spin Wheel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Win up to $maxCoins Coins daily",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier.size(170.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(160.dp)) {
                    val sliceAngle = 360f / segments.size
                    val colors = listOf(
                        RewardPePrimary,
                        RewardPeAccentGold,
                        RewardPeSecondary,
                        Color(0xFF8B5CF6),
                        Color(0xFFF59E0B),
                        Color(0xFF6D28D9)
                    )
                    rotate(degrees = animatedAngle) {
                        segments.forEachIndexed { idx, _ ->
                            drawArc(
                                color = colors[idx % colors.size],
                                startAngle = idx * sliceAngle,
                                sweepAngle = sliceAngle,
                                useCenter = true,
                                size = Size(size.width, size.height)
                            )
                        }
                    }
                    drawCircle(
                        color = Color.White,
                        radius = size.minDimension * 0.16f,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }
                // Top pointer triangle
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(20.dp)
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, size.height)
                        lineTo(0f, 0f)
                        lineTo(size.width, 0f)
                        close()
                    }
                    drawPath(path, color = RewardPeAccentGold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (!isSpinning && !alreadySpunToday) {
                        isSpinning = true
                        val chosenIdx = Random.nextInt(segments.size)
                        val extraSpins = 360f * 4f
                        val slice = 360f / segments.size
                        targetAngle += extraSpins + (chosenIdx * slice) + (slice / 2f)
                        scope.launch {
                            delay(2300L)
                            isSpinning = false
                            onSpinWon(segments[chosenIdx])
                        }
                    }
                },
                enabled = !alreadySpunToday && !isSpinning && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("spin_wheel_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RewardPeSecondary)
            ) {
                Text(
                    text = when {
                        alreadySpunToday -> "Spin Used Today ✓"
                        isSpinning -> "Spinning..."
                        else -> "Spin & Win Coins"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ScratchCardSection(
    maxCoins: Long,
    alreadyScratchedToday: Boolean,
    isBusy: Boolean,
    onScratchRevealed: (Long) -> Unit
) {
    var revealedCoins by remember { mutableStateOf<Long?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = RewardPeAccentGold)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Daily Scratch Card", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Tap to reveal up to $maxCoins bonus coins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (alreadyScratchedToday || revealedCoins != null) {
                            Brush.linearGradient(listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A)))
                        } else {
                            Brush.linearGradient(listOf(RewardPePrimaryDark, RewardPePrimary))
                        }
                    )
                    .clickable(enabled = !alreadyScratchedToday && !isBusy && revealedCoins == null) {
                        val won = Random.nextLong(10L, maxCoins.coerceAtLeast(15L) + 1L)
                        revealedCoins = won
                        onScratchRevealed(won)
                    }
                    .testTag("scratch_card_box"),
                contentAlignment = Alignment.Center
            ) {
                if (alreadyScratchedToday) {
                    Text(
                        text = if (revealedCoins != null) "You won +$revealedCoins Coins!" else "Today's Scratch Card Claimed ✓",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E)
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.TouchApp,
                            contentDescription = "Scratch card",
                            tint = RewardPeAccentGold,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Tap to Scratch & Reveal Reward",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferralCard(
    referralCode: String,
    bonusCoins: Long,
    referrals: List<ReferralRecord>,
    onCopy: (String) -> Unit,
    onShareWhatsApp: (String) -> Unit,
    onShareGeneral: (String) -> Unit
) {
    val totalRefEarnings = referrals.filter { it.status == "rewarded" }.sumOf { it.rewardCoins }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, RewardPePrimary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = RewardPePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Invite Friends & Earn", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Earn +$bonusCoins Coins after each friend's verified qualifying activity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RewardPePrimary.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Your Referral Code", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = referralCode,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = RewardPePrimary
                        )
                    }
                    IconButton(
                        onClick = { onCopy(referralCode) },
                        modifier = Modifier.testTag("copy_referral_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy code", tint = RewardPePrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Total Referral Earnings: $totalRefEarnings Coins (${referrals.size} invites)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onShareWhatsApp(referralCode) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_whatsapp_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onShareGeneral(referralCode) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_invite_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Invite Link", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
