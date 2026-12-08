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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ReferralRecord
import com.example.data.model.UserProfile
import com.example.data.repository.DailyMissionInfo
import com.example.data.repository.DemoSurveyCatalog
import com.example.data.repository.MiniGameInfo
import com.example.data.repository.MissionDestination
import com.example.data.repository.PlayStoreGameInfo
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.RewardPePromoBanner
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
    playedGamesToday: Set<String>,
    claimedMissionsToday: Set<String> = emptySet(),
    missionProgressMap: Map<String, Int> = emptyMap(),
    initialSection: Int = 0,
    isMutating: Boolean,
    onClaimCheckIn: () -> Unit,
    onClaimSpin: (Long) -> Unit,
    onClaimScratch: (Long) -> Unit,
    onPlayGame: (MiniGameInfo) -> Unit,
    onPlayStoreGame: (PlayStoreGameInfo) -> Unit = {},
    onClaimMission: (DailyMissionInfo) -> Unit = {},
    onNavigateForMission: (MissionDestination) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val checkedInToday = userProfile?.lastCheckInDate == todayKey
    val spunToday = userProfile?.lastSpinDate == todayKey
    val scratchedToday = userProfile?.lastScratchDate == todayKey
    var selectedSection by remember(initialSection) { mutableIntStateOf(initialSection) }
    val claimedMissionsCount = DemoSurveyCatalog.dailyMissions.count { it.id in claimedMissionsToday }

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
                    text = "Play Games, Missions & Rewards",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                RewardPePromoBanner(
                    badgeText = "10 DAILY MISSIONS + PLAY & WIN",
                    title = if (selectedSection == 1) "Complete 10 Daily Missions Today!" else settings.bannerTitle,
                    subtitle = if (selectedSection == 1) {
                        "Finish daily tasks & earn up to +${DemoSurveyCatalog.dailyMissions.sumOf { it.rewardCoins }} extra bonus coins every day!"
                    } else {
                        "Play Google Play games, mini-games & finish 10 Daily Missions for extra coins!"
                    },
                    ctaLabel = if (selectedSection == 1) "Daily & Spin" else "Open 10 Missions",
                    onClick = { selectedSection = if (selectedSection == 1) 2 else 1 },
                    gradientColors = listOf(Color(0xFF311068), RewardPeSecondary, Color(0xFFDB2777)),
                    backgroundImageRes = R.drawable.img_play_games_banner,
                    testTag = "rewards_promo_banner"
                )
                Spacer(modifier = Modifier.height(12.dp))
                TabRow(selectedTabIndex = selectedSection) {
                    Tab(
                        selected = selectedSection == 0,
                        onClick = { selectedSection = 0 },
                        text = { Text("Games (${DemoSurveyCatalog.playStoreGames.size + DemoSurveyCatalog.miniGames.size})") }
                    )
                    Tab(
                        selected = selectedSection == 1,
                        onClick = { selectedSection = 1 },
                        text = { Text("Missions ($claimedMissionsCount/10)") }
                    )
                    Tab(
                        selected = selectedSection == 2,
                        onClick = { selectedSection = 2 },
                        text = { Text("Daily & Spin") }
                    )
                }
            }

            if (selectedSection == 0) {
                item {
                    Text(
                        text = "Google Play Store Games (15 – 35 Coins)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(DemoSurveyCatalog.playStoreGames, key = { "ps_${it.id}" }) { psGame ->
                    PlayStoreGameCard(
                        game = psGame,
                        claimedToday = psGame.trackingKey in playedGamesToday,
                        onPlayClick = { onPlayStoreGame(psGame) }
                    )
                }
                item {
                    Text(
                        text = "Instant Arcade Mini-Games",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(DemoSurveyCatalog.miniGames, key = { it.id }) { game ->
                    MiniGameCard(
                        game = game,
                        claimedToday = game.id in playedGamesToday,
                        onPlayClick = { onPlayGame(game) }
                    )
                }
            } else if (selectedSection == 1) {
                item {
                    val totalPool = DemoSurveyCatalog.dailyMissions.sumOf { it.rewardCoins }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.2.dp, RewardPePrimary.copy(alpha = 0.4f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(RewardPePrimary.copy(alpha = 0.1f), RewardPeSecondary.copy(alpha = 0.08f))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Today's 10 Daily Missions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = RewardPeAccentGold.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "$claimedMissionsCount / 10 • +$totalPool Coins",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF92400E)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { (claimedMissionsCount.toFloat() / 10f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = RewardPePrimary,
                                trackColor = RewardPePrimary.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
                items(DemoSurveyCatalog.dailyMissions.withIndex().toList(), key = { it.value.id }) { (idx, mission) ->
                    val progressCount = (missionProgressMap[mission.id] ?: 0).coerceAtMost(mission.targetCount)
                    val isClaimed = mission.id in claimedMissionsToday
                    val isReady = !isClaimed && progressCount >= mission.targetCount
                    val accent = Color(mission.accentHex)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mission_full_card_${mission.id}"),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            width = if (isReady) 1.8.dp else 1.2.dp,
                            color = when {
                                isClaimed -> RewardPeSuccess.copy(alpha = 0.45f)
                                isReady -> RewardPeSuccess
                                else -> accent.copy(alpha = 0.42f)
                            }
                        ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier.background(
                                Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = 0.1f), Color.Transparent)
                                )
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(Brush.horizontalGradient(listOf(accent, RewardPeSecondary)))
                            )
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = accent
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = mission.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = mission.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = RewardPeAccentGold.copy(alpha = 0.25f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AnimatedGoldenCoin(size = 16.dp, animateSpin = false)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "+${mission.rewardCoins}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF92400E)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { (progressCount.toFloat() / mission.targetCount.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (isClaimed || isReady) RewardPeSuccess else accent,
                                        trackColor = accent.copy(alpha = 0.16f),
                                        strokeCap = StrokeCap.Round
                                    )
                                    Text(
                                        text = "$progressCount / ${mission.targetCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isClaimed || isReady) Color(0xFF047857) else accent
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        if (isReady) onClaimMission(mission)
                                        else if (!isClaimed) {
                                            when (mission.destination) {
                                                MissionDestination.SPIN_SCRATCH -> selectedSection = 2
                                                MissionDestination.MINI_GAMES,
                                                MissionDestination.PLAY_STORE_GAMES -> selectedSection = 0
                                                else -> onNavigateForMission(mission.destination)
                                            }
                                        }
                                    },
                                    enabled = !isClaimed && !(isReady && isMutating),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            isClaimed -> RewardPeSuccess
                                            isReady -> RewardPeSuccess
                                            else -> accent
                                        }
                                    )
                                ) {
                                    Text(
                                        text = when {
                                            isClaimed -> "Claimed Today ✓"
                                            isReady -> "Claim +${mission.rewardCoins} Bonus Coins"
                                            else -> "Complete Task Now"
                                        },
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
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
                        val msg = "Join RewardPe and earn ₹10 – ₹1,000 via UPI & Gift Cards! Use my referral code $code when setting up your profile: https://rewardpe.app/invite/$code"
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
                            text = "Daily Bonus (+$dailyCoins Coins)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$streakDays-day streak • +$dailyCoins daily • Day 7: +$streakBonusCoins bonus",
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
    val effectiveMax = maxCoins.coerceIn(10L, 250L)
    val segments = remember(effectiveMax) {
        listOf(
            (effectiveMax * 0.15).toLong().coerceAtLeast(5L),
            (effectiveMax * 0.30).toLong().coerceAtLeast(10L),
            (effectiveMax * 0.50).toLong().coerceAtLeast(15L),
            (effectiveMax * 0.65).toLong().coerceAtLeast(20L),
            (effectiveMax * 0.80).toLong().coerceAtLeast(25L),
            effectiveMax
        ).distinct().let { list ->
            if (list.size == 6) list
            else List(6) { idx -> ((effectiveMax * (idx + 1)) / 6L).coerceAtLeast(5L) }
        }
    }
    var targetAngle by remember { mutableFloatStateOf(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWonCoins by remember { mutableStateOf<Long?>(null) }
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
        label = "wheelSpin"
    )
    val textMeasurer = rememberTextMeasurer()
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
                            text = "Win up to $effectiveMax Coins daily",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                AnimatedGoldenCoin(size = 26.dp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.size(236.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(220.dp)) {
                    val sliceAngle = 360f / segments.size
                    val sliceColors = listOf(
                        RewardPePrimary,
                        RewardPeAccentGold,
                        RewardPeSecondary,
                        Color(0xFFFDE047),
                        Color(0xFF5B21B6),
                        Color(0xFFF59E0B)
                    )
                    val lightSlices = setOf(1, 3, 5)
                    val radius = size.minDimension / 2f

                    // Outer golden ring
                    drawCircle(
                        color = RewardPeAccentGold,
                        radius = radius,
                        center = center
                    )

                    val wheelInset = 6.dp.toPx()
                    val wheelSize = Size(size.width - wheelInset * 2f, size.height - wheelInset * 2f)
                    val wheelTopLeft = Offset(wheelInset, wheelInset)

                    rotate(degrees = animatedAngle, pivot = center) {
                        segments.forEachIndexed { idx, coins ->
                            val startAngle = idx * sliceAngle
                            val midAngle = startAngle + sliceAngle / 2f
                            drawArc(
                                color = sliceColors[idx % sliceColors.size],
                                startAngle = startAngle,
                                sweepAngle = sliceAngle,
                                useCenter = true,
                                topLeft = wheelTopLeft,
                                size = wheelSize
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.7f),
                                startAngle = startAngle,
                                sweepAngle = sliceAngle,
                                useCenter = true,
                                topLeft = wheelTopLeft,
                                size = wheelSize,
                                style = Stroke(width = 1.5.dp.toPx())
                            )

                            val isLight = idx in lightSlices
                            val textColor = if (isLight) Color(0xFF17132E) else Color.White
                            val badgeColor = if (isLight) Color(0xFF17132E).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.18f)

                            rotate(degrees = midAngle + 90f, pivot = center) {
                                // Small golden/contrast coin dot near outer edge
                                val dotCenter = Offset(center.x, center.y - radius * 0.76f)
                                drawCircle(
                                    color = badgeColor,
                                    radius = 16.dp.toPx(),
                                    center = dotCenter
                                )
                                drawCircle(
                                    color = if (isLight) Color(0xFFF59E0B) else RewardPeAccentGold,
                                    radius = 5.dp.toPx(),
                                    center = Offset(center.x, center.y - radius * 0.50f)
                                )

                                val valueResult = textMeasurer.measure(
                                    text = "$coins",
                                    style = TextStyle(
                                        color = textColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                drawText(
                                    textLayoutResult = valueResult,
                                    topLeft = Offset(
                                        center.x - valueResult.size.width / 2f,
                                        center.y - radius * 0.78f - valueResult.size.height / 2f
                                    )
                                )

                                val unitResult = textMeasurer.measure(
                                    text = "COINS",
                                    style = TextStyle(
                                        color = textColor.copy(alpha = 0.9f),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                drawText(
                                    textLayoutResult = unitResult,
                                    topLeft = Offset(
                                        center.x - unitResult.size.width / 2f,
                                        center.y - radius * 0.64f - unitResult.size.height / 2f
                                    )
                                )
                            }
                        }
                    }

                    // Center hub
                    drawCircle(
                        color = Color.White,
                        radius = radius * 0.22f,
                        center = center
                    )
                    drawCircle(
                        color = RewardPePrimary,
                        radius = radius * 0.22f,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    val hubText = textMeasurer.measure(
                        text = "SPIN",
                        style = TextStyle(
                            color = RewardPePrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    drawText(
                        textLayoutResult = hubText,
                        topLeft = Offset(
                            center.x - hubText.size.width / 2f,
                            center.y - hubText.size.height / 2f
                        )
                    )
                }

                // Top pointer triangle (points straight down at 270 degrees on the wheel)
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .size(26.dp)
                ) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, size.height)
                        lineTo(2.dp.toPx(), 2.dp.toPx())
                        lineTo(size.width - 2.dp.toPx(), 2.dp.toPx())
                        close()
                    }
                    drawPath(path, color = RewardPePrimaryDark)
                    drawPath(path, color = RewardPeAccentGold, style = Stroke(width = 2.dp.toPx()))
                }
            }

            if (lastWonCoins != null && !isSpinning) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RewardPeAccentGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, RewardPeAccentGold)
                ) {
                    Text(
                        text = "Stopped on +$lastWonCoins Coins!",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (!isSpinning && !alreadySpunToday) {
                        isSpinning = true
                        val chosenIdx = Random.nextInt(segments.size)
                        val slice = 360f / segments.size
                        val sliceCenter = (chosenIdx * slice) + (slice / 2f)
                        // Top pointer is at 270 degrees in Canvas coordinates
                        val desiredMod = ((270f - sliceCenter) % 360f + 360f) % 360f
                        val currentMod = ((targetAngle % 360f) + 360f) % 360f
                        val deltaMod = ((desiredMod - currentMod) % 360f + 360f) % 360f
                        val extraSpins = 360f * 5f
                        targetAngle += extraSpins + deltaMod

                        val wonAmount = segments[chosenIdx]
                        scope.launch {
                            delay(2500L)
                            isSpinning = false
                            lastWonCoins = wonAmount
                            onSpinWon(wonAmount)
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
                    .clickable(enabled = !alreadyScratchedToday && !isBusy) {
                        val won = revealedCoins ?: Random.nextLong(10L, maxCoins.coerceAtLeast(15L) + 1L)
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
                } else if (revealedCoins != null) {
                    Text(
                        text = "Tap to Claim +$revealedCoins Coins!",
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
