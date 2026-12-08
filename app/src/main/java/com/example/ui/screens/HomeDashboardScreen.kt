package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyFilter
import com.example.data.model.SurveyItem
import com.example.data.model.SurveyProviderInfo
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.repository.DailyMissionInfo
import com.example.data.repository.DemoSurveyCatalog
import com.example.data.repository.MiniGameInfo
import com.example.data.repository.MissionDestination
import com.example.data.repository.PlayStoreGameInfo
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.DemoModeBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RewardPeBrandMark
import com.example.ui.components.RewardPePromoBanner
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.theme.RewardPeAccentGold
import com.example.ui.theme.RewardPePrimary
import com.example.ui.theme.RewardPePrimaryDark
import com.example.ui.theme.RewardPeSecondary
import com.example.ui.theme.RewardPeSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    userProfile: UserProfile?,
    wallet: Wallet,
    settings: AppSettings,
    surveys: List<SurveyItem>,
    completions: List<SurveyCompletion>,
    playedGamesToday: Set<String>,
    claimedMissionsToday: Set<String> = emptySet(),
    missionProgressMap: Map<String, Int> = emptyMap(),
    unreadNotificationCount: Int,
    isAdmin: Boolean = false,
    selectedFilter: SurveyFilter,
    selectedProvider: String?,
    isRefreshing: Boolean,
    isLoadingSurveys: Boolean,
    isClaimingDailyBonus: Boolean = false,
    onRefresh: () -> Unit,
    onSelectFilter: (SurveyFilter) -> Unit,
    onSelectProvider: (String) -> Unit,
    onStartSurvey: (SurveyItem) -> Unit,
    onPlayGame: (MiniGameInfo) -> Unit,
    onPlayStoreGame: (PlayStoreGameInfo) -> Unit = {},
    onClaimDailyCheckIn: () -> Unit = {},
    onClaimMission: (DailyMissionInfo) -> Unit = {},
    onNavigateForMission: (MissionDestination) -> Unit = {},
    onOpenMissions: () -> Unit = {},
    onOpenGames: () -> Unit,
    onOpenAdminPanel: () -> Unit = {},
    onOpenNotifications: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAllSurveys: () -> Unit
) {
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val claimedDailyToday = userProfile?.lastCheckInDate == todayKey
    val coinsPerInr = settings.coinsPerInr.coerceAtLeast(1L)
    val inrBalance = wallet.availableCoins.toDouble() / coinsPerInr.toDouble()
    val minWithdrawalInr = settings.minWithdrawalInr.coerceAtLeast(1L).toDouble()
    val progress = (inrBalance / minWithdrawalInr).toFloat().coerceIn(0f, 1f)
    val completedMap = completions.associateBy { it.surveyId }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Top Header
                item {
                    HomeTopHeader(
                        userProfile = userProfile,
                        unreadNotificationCount = unreadNotificationCount,
                        isAdmin = isAdmin,
                        onOpenAdminPanel = onOpenAdminPanel,
                        onOpenNotifications = onOpenNotifications,
                        onOpenProfile = onOpenProfile
                    )
                }

                // 2. Wallet Hero Card
                item {
                    WalletHeroCard(
                        wallet = wallet,
                        inrBalance = inrBalance,
                        minWithdrawalInr = settings.minWithdrawalInr,
                        progress = progress,
                        bannerSubtitle = settings.bannerSubtitle,
                        demoModeEnabled = settings.demoModeEnabled,
                        onViewWallet = onOpenWallet
                    )
                }

                // 2a-0. Daily Bonus Card (+50 Coins / day)
                item {
                    val dailyCoins = settings.dailyCheckInCoins
                    val streak = userProfile?.streakDays ?: 0L
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_daily_bonus_card"),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            1.dp,
                            if (claimedDailyToday) RewardPeSuccess.copy(alpha = 0.45f)
                            else RewardPeAccentGold.copy(alpha = 0.7f)
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (claimedDailyToday) {
                                RewardPeSuccess.copy(alpha = 0.08f)
                            } else {
                                RewardPeAccentGold.copy(alpha = 0.14f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (claimedDailyToday) {
                                        RewardPeSuccess.copy(alpha = 0.18f)
                                    } else {
                                        RewardPeAccentGold.copy(alpha = 0.28f)
                                    },
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (claimedDailyToday) Icons.Filled.CheckCircle else Icons.Filled.CardGiftcard,
                                            contentDescription = "Daily Bonus",
                                            tint = if (claimedDailyToday) RewardPeSuccess else Color(0xFFB45309),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Daily Bonus • +$dailyCoins Coins",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (claimedDailyToday) {
                                            "Today's +$dailyCoins Coins credited • $streak-day streak"
                                        } else {
                                            "Claim +$dailyCoins Coins every day • Day 7: +${settings.streakBonusCoins} extra"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = onClaimDailyCheckIn,
                                enabled = !claimedDailyToday && !isClaimingDailyBonus,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (claimedDailyToday) RewardPeSuccess else RewardPePrimary
                                ),
                                modifier = Modifier.testTag("home_claim_daily_bonus_button")
                            ) {
                                Text(
                                    text = if (claimedDailyToday) "Claimed ✓" else "Claim +$dailyCoins",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 2a-1. 10 Daily Missions Section
                item {
                    val missions = DemoSurveyCatalog.dailyMissions
                    val claimedCount = missions.count { it.id in claimedMissionsToday }
                    val readyCount = missions.count {
                        it.id !in claimedMissionsToday && (missionProgressMap[it.id] ?: 0) >= it.targetCount
                    }
                    val totalMissionCoins = missions.sumOf { it.rewardCoins }
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "10 Daily Missions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (readyCount > 0) RewardPeSuccess.copy(alpha = 0.16f) else RewardPePrimary.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = if (readyCount > 0) "$readyCount Ready!" else "$claimedCount/10 Done",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (readyCount > 0) Color(0xFF047857) else RewardPePrimary
                                    )
                                }
                            }
                            TextButton(onClick = onOpenMissions) {
                                Text("View All 10")
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onOpenMissions() }
                                .testTag("home_daily_missions_summary"),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, RewardPePrimary.copy(alpha = 0.35f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                RewardPePrimary.copy(alpha = 0.1f),
                                                RewardPeSecondary.copy(alpha = 0.08f)
                                            )
                                        )
                                    )
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$claimedCount of 10 Missions Claimed Today",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = RewardPeAccentGold.copy(alpha = 0.28f)
                                    ) {
                                        Text(
                                            text = "+$totalMissionCoins Coins Pool",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF92400E)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (claimedCount.toFloat() / 10f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = RewardPePrimary,
                                    trackColor = RewardPePrimary.copy(alpha = 0.16f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(missions, key = { it.id }) { mission ->
                                val progressCount = (missionProgressMap[mission.id] ?: 0).coerceAtMost(mission.targetCount)
                                val isClaimed = mission.id in claimedMissionsToday
                                val isReady = !isClaimed && progressCount >= mission.targetCount
                                val accent = Color(mission.accentHex)
                                Card(
                                    modifier = Modifier
                                        .width(220.dp)
                                        .testTag("home_mission_card_${mission.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(
                                        width = if (isReady) 1.6.dp else 1.2.dp,
                                        color = when {
                                            isClaimed -> RewardPeSuccess.copy(alpha = 0.45f)
                                            isReady -> RewardPeSuccess
                                            else -> accent.copy(alpha = 0.4f)
                                        }
                                    ),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.background(
                                            Brush.verticalGradient(
                                                listOf(accent.copy(alpha = 0.11f), Color.Transparent)
                                            )
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .background(Brush.horizontalGradient(listOf(accent, RewardPeSecondary)))
                                        )
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = accent.copy(alpha = 0.15f)
                                                ) {
                                                    Text(
                                                        text = "${progressCount}/${mission.targetCount}",
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = accent
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = RewardPeAccentGold.copy(alpha = 0.25f)
                                                ) {
                                                    Text(
                                                        text = "+${mission.rewardCoins} Coins",
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color(0xFF92400E)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = mission.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = mission.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            LinearProgressIndicator(
                                                progress = { (progressCount.toFloat() / mission.targetCount.toFloat()).coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = if (isClaimed || isReady) RewardPeSuccess else accent,
                                                trackColor = accent.copy(alpha = 0.16f),
                                                strokeCap = StrokeCap.Round
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = {
                                                    if (isReady) onClaimMission(mission)
                                                    else if (!isClaimed) onNavigateForMission(mission.destination)
                                                },
                                                enabled = !isClaimed && !(isReady && isClaimingDailyBonus),
                                                modifier = Modifier.fillMaxWidth(),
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
                                                        isClaimed -> "Claimed ✓"
                                                        isReady -> "Claim +${mission.rewardCoins}"
                                                        else -> "Do Mission"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2a. Featured Promo Banner (Admin Controlled)
                item {
                    RewardPePromoBanner(
                        badgeText = "LIVE TASKS & BONUS",
                        title = settings.bannerTitle,
                        subtitle = settings.bannerSubtitle,
                        ctaLabel = "Explore Surveys & Tasks",
                        onClick = onOpenAllSurveys,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        testTag = "home_promo_banner"
                    )
                }

                // 2b. Play Games & Earn Coins Carousel
                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Play Games & Earn Coins",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onOpenGames) {
                                Text("Play All")
                            }
                        }
                        RewardPePromoBanner(
                            badgeText = "GAME ZONE • DAILY BONUS",
                            title = "Play Mini-Games & Win Bonus Coins!",
                            subtitle = "Win up to 105 extra coins daily in Coin Catcher, Math Blitz & Memory Flip",
                            ctaLabel = "Open Game Hub",
                            onClick = onOpenGames,
                            gradientColors = listOf(Color(0xFF311068), RewardPeSecondary, Color(0xFFDB2777)),
                            backgroundImageRes = R.drawable.img_play_games_banner,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            testTag = "home_games_banner"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(DemoSurveyCatalog.miniGames, key = { it.id }) { game ->
                                val claimed = game.id in playedGamesToday
                                val accent = Color(game.accentHex)
                                Card(
                                    modifier = Modifier
                                        .width(214.dp)
                                        .clickable { onPlayGame(game) },
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.background(
                                            Brush.verticalGradient(
                                                listOf(accent.copy(alpha = 0.11f), Color.Transparent)
                                            )
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .background(Brush.horizontalGradient(listOf(accent, RewardPeSecondary)))
                                        )
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = accent.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = game.durationLabel,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                AnimatedGoldenCoin(size = 20.dp, animateSpin = false)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = game.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = game.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = { onPlayGame(game) },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (claimed) RewardPeSuccess else accent
                                                )
                                            ) {
                                                Text(
                                                    text = if (claimed) "Played Today ✓" else "Play • +${game.maxRewardCoins} Coins",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Download & Play from Play Store",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onOpenGames) {
                                Text("See All")
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(DemoSurveyCatalog.playStoreGames, key = { it.id }) { psGame ->
                                val claimed = psGame.trackingKey in playedGamesToday
                                val context = LocalContext.current
                                val lifecycleOwner = LocalLifecycleOwner.current
                                var isInstalled by remember(psGame.packageName) {
                                    mutableStateOf(isPlayStoreGameInstalled(context, psGame.packageName))
                                }
                                DisposableEffect(lifecycleOwner, psGame.packageName) {
                                    val obs = LifecycleEventObserver { _, event ->
                                        if (event == Lifecycle.Event.ON_RESUME) {
                                            isInstalled = isPlayStoreGameInstalled(context, psGame.packageName)
                                        }
                                    }
                                    lifecycleOwner.lifecycle.addObserver(obs)
                                    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                                }
                                val psAccent = Color(psGame.accentHex)
                                Card(
                                    modifier = Modifier
                                        .width(218.dp)
                                        .clickable { onPlayStoreGame(psGame) }
                                        .testTag("home_playstore_card_${psGame.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.2.dp, psAccent.copy(alpha = 0.45f)),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.background(
                                            Brush.verticalGradient(
                                                listOf(psAccent.copy(alpha = 0.12f), Color.Transparent)
                                            )
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(psAccent, psAccent.copy(alpha = 0.78f))
                                                    )
                                                )
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.White,
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.ic_pay_google_play),
                                                            contentDescription = "Google Play",
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isInstalled) "Installed ✓" else "Play Store",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                            AnimatedGoldenCoin(size = 20.dp, animateSpin = false)
                                        }
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                text = psGame.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = psGame.genre,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = psAccent,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = psGame.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = { onPlayStoreGame(psGame) },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = when {
                                                        claimed -> RewardPeSuccess
                                                        isInstalled -> RewardPePrimary
                                                        else -> psAccent
                                                    }
                                                )
                                            ) {
                                                Text(
                                                    text = when {
                                                        claimed -> "Claimed Today ✓"
                                                        isInstalled -> "Play • +${psGame.rewardCoins} Coins"
                                                        else -> "Install • +${psGame.rewardCoins} Coins"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Survey Provider Cards
                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Survey Partners",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            DemoModeBadge(text = "DEMO WALLS")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(DemoSurveyCatalog.providers, key = { it.id }) { provider ->
                                SurveyProviderCard(
                                    provider = provider,
                                    isSelected = selectedProvider.equals(provider.name, ignoreCase = true),
                                    onClick = { onSelectProvider(provider.name) }
                                )
                            }
                        }
                    }
                }

                // 4. Top Surveys Banner + Filters
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (selectedProvider != null) "$selectedProvider Surveys" else "Top & Available Surveys",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = RewardPeSuccess.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, RewardPeSuccess.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "DAILY ON",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF047857)
                                    )
                                }
                            }
                            TextButton(onClick = onOpenAllSurveys) {
                                Text("See All")
                            }
                        }
                        RewardPePromoBanner(
                            badgeText = "DAILY SURVEYS ON • 3 FRESH TODAY",
                            title = "Daily & Top Surveys Ready Now!",
                            subtitle = "3 Daily Surveys reset every day + top paying tasks with instant coins",
                            ctaLabel = "Open Survey Hub",
                            onClick = onOpenAllSurveys,
                            gradientColors = listOf(Color(0xFF4C1D95), RewardPePrimary, Color(0xFF0EA5E9)),
                            backgroundImageRes = R.drawable.img_top_surveys_banner,
                            modifier = Modifier.padding(bottom = 10.dp),
                            testTag = "home_top_surveys_banner"
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(SurveyFilter.entries) { filter ->
                                val selected = selectedFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectFilter(filter) },
                                    label = { Text(filter.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RewardPePrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // 5. Survey Cards List
                if (isLoadingSurveys) {
                    items(3) {
                        ShimmerLoadingCard(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                } else if (surveys.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "No matching surveys",
                            subtitle = "Try clearing your provider filter or check back soon for new research studies.",
                            actionLabel = if (selectedProvider != null) "Show All Partners" else null,
                            onAction = if (selectedProvider != null) {
                                { onSelectProvider(selectedProvider) }
                            } else null
                        )
                    }
                } else {
                    items(surveys, key = { it.id }) { survey ->
                        SurveyCard(
                            survey = survey,
                            coinsPerInr = coinsPerInr,
                            completion = completedMap[survey.id],
                            onStartSurvey = { onStartSurvey(survey) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    userProfile: UserProfile?,
    unreadNotificationCount: Int,
    isAdmin: Boolean,
    onOpenAdminPanel: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RewardPeBrandMark(iconSize = 34.dp)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isAdmin) {
                    Surface(
                        onClick = onOpenAdminPanel,
                        shape = RoundedCornerShape(50),
                        color = RewardPePrimary,
                        modifier = Modifier.testTag("home_admin_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin Panel",
                                tint = RewardPeAccentGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Admin",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Streak pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFF3E0)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Daily Streak",
                            tint = Color(0xFFEA580C),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${userProfile?.streakDays ?: 0}d",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9A3412)
                        )
                    }
                }

                // XP pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = RewardPePrimary.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "XP Points",
                            tint = RewardPePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${userProfile?.xpPoints ?: 0} XP",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = RewardPePrimary
                        )
                    }
                }

                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotificationCount > 0) {
                                Badge { Text(unreadNotificationCount.coerceAtMost(99).toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Notifications"
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(RewardPePrimary.copy(alpha = 0.15f))
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_avatar"),
                    contentAlignment = Alignment.Center
                ) {
                    if (!userProfile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userProfile?.photoUrl,
                            contentDescription = "Profile Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        val initial = userProfile?.fullName?.firstOrNull()?.uppercaseChar() ?: 'R'
                        Text(
                            text = initial.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RewardPePrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletHeroCard(
    wallet: Wallet,
    inrBalance: Double,
    minWithdrawalInr: Long,
    progress: Float,
    bannerSubtitle: String,
    demoModeEnabled: Boolean,
    onViewWallet: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(RewardPePrimaryDark, RewardPePrimary, RewardPeSecondary)
                    )
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_rewardpe_hero),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.18f
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedGoldenCoin(size = 34.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "RewardPe Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = String.format(Locale.US, "%,d Coins", wallet.availableCoins),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = String.format(Locale.US, "₹%.2f", inrBalance),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = RewardPeAccentGold
                            )
                            if (wallet.pendingCoins > 0) {
                                Text(
                                    text = "${wallet.pendingCoins} pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Next Payout: ₹$minWithdrawalInr",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${(progress * 100).toInt()}% reached",
                        style = MaterialTheme.typography.labelSmall,
                        color = RewardPeAccentGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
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

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (demoModeEnabled) "Demo mode active • $bannerSubtitle" else bannerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onViewWallet,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("home_view_wallet_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = RewardPePrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text("View Wallet", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyProviderCard(
    provider: SurveyProviderInfo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(provider.accentHex)
    Card(
        onClick = onClick,
        modifier = Modifier
            .width(206.dp)
            .testTag("provider_card_${provider.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.2.dp,
            color = if (isSelected) accent else accent.copy(alpha = 0.42f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = if (isSelected) 0.16f else 0.08f),
                        Color.Transparent
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(Brush.horizontalGradient(listOf(accent, RewardPeSecondary)))
            )
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(accent, RewardPeSecondary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = provider.name.take(2).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RewardPeAccentGold.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = provider.estimatedRewardRange,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF92400E)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = provider.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = provider.availabilityLabel,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) accent else accent.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (isSelected) "Filtering ✓" else "Start Survey",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else accent
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Start ${provider.name}",
                            tint = if (isSelected) Color.White else accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class SurveyCardVisual(
    @DrawableRes val thumbnailRes: Int,
    val accent: Color,
    val gradient: List<Color>
)

private fun surveyCardVisual(survey: SurveyItem): SurveyCardVisual {
    val category = survey.category.lowercase()
    return when {
        DemoSurveyCatalog.isVideoSurvey(survey) ||
            category.contains("media") ||
            category.contains("health") ||
            category.contains("travel") ||
            category.contains("social") ||
            category.contains("education") -> SurveyCardVisual(
            thumbnailRes = R.drawable.img_survey_lifestyle,
            accent = Color(0xFFDB2777),
            gradient = listOf(Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFF59E0B))
        )

        category.contains("tech") ||
            category.contains("elec") ||
            category.contains("gaming") ||
            category.contains("telecom") ||
            category.contains("mobil") -> SurveyCardVisual(
            thumbnailRes = R.drawable.img_survey_tech,
            accent = Color(0xFF0284C7),
            gradient = listOf(Color(0xFF4F46E5), Color(0xFF0EA5E9), Color(0xFF06B6D4))
        )

        category.contains("fin") ||
            category.contains("shop") ||
            category.contains("food") ||
            category.contains("bank") -> SurveyCardVisual(
            thumbnailRes = R.drawable.img_survey_finance,
            accent = Color(0xFF059669),
            gradient = listOf(Color(0xFF7028D9), Color(0xFF10B981), Color(0xFFF59E0B))
        )

        else -> SurveyCardVisual(
            thumbnailRes = R.drawable.img_onboarding_rewards,
            accent = RewardPePrimary,
            gradient = listOf(RewardPePrimaryDark, RewardPePrimary, RewardPeSecondary)
        )
    }
}

@Composable
fun SurveyCard(
    survey: SurveyItem,
    coinsPerInr: Long,
    completion: SurveyCompletion?,
    onStartSurvey: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inrValue = survey.rewardCoins.toDouble() / coinsPerInr.coerceAtLeast(1L).toDouble()
    val visual = remember(survey.id, survey.category, survey.providerName) {
        surveyCardVisual(survey)
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("survey_card_${survey.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, visual.accent.copy(alpha = 0.36f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(visual.accent.copy(alpha = 0.08f), Color.Transparent)
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(Brush.horizontalGradient(visual.gradient))
            )

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isVideoSurvey = DemoSurveyCatalog.isVideoSurvey(survey)
                    val isDailySurvey = DemoSurveyCatalog.isDailySurvey(survey)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = visual.accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = survey.providerName,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = visual.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isDailySurvey) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RewardPeSuccess.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, RewardPeSuccess.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "DAILY • ON",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF047857)
                                )
                            }
                        }
                        if (isVideoSurvey) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RewardPeSecondary.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayCircle,
                                        contentDescription = "Video Survey",
                                        tint = RewardPeSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "VIDEO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RewardPeSecondary
                                    )
                                }
                            }
                        } else if (!isDailySurvey) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = survey.category,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!isDailySurvey && survey.matchScore != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RewardPeSuccess.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${survey.matchScore}% Match",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF047857)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RewardPeAccentGold.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, RewardPeAccentGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedGoldenCoin(size = 16.dp, animateSpin = false)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${survey.rewardCoins}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF92400E)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = visual.thumbnailRes),
                        contentDescription = survey.category,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, visual.accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = survey.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = survey.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = "Duration",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${survey.estimatedMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (survey.rating != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Rating",
                                    modifier = Modifier.size(14.dp),
                                    tint = RewardPeAccentGold
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", survey.rating),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = survey.difficulty,
                            style = MaterialTheme.typography.labelSmall,
                            color = visual.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(Locale.US, "≈ ₹%.2f", inrValue),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF047857)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (completion != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (completion.status == "completed") Icons.Filled.Verified else Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (completion.status == "rejected") Color(0xFFDC2626) else RewardPeSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (completion.status) {
                                    "completed" -> "Verified • Coins Credited"
                                    "rejected" -> "Submission Rejected"
                                    else -> "Submitted • Pending Verification"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onStartSurvey,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_survey_${survey.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = visual.accent)
                    ) {
                        Text(
                            text = when {
                                DemoSurveyCatalog.isVideoSurvey(survey) -> "Watch Video & Earn +${survey.rewardCoins}"
                                survey.surveyUrl.isNullOrBlank() -> "Start Survey • +${survey.rewardCoins} Coins"
                                else -> "Start Survey • +${survey.rewardCoins} Coins"
                            },
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
