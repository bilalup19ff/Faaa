package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.repository.DemoSurveyCatalog
import com.example.data.repository.MiniGameInfo
import com.example.data.repository.PlayStoreGameInfo
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.RewardPePromoBanner
import com.example.ui.theme.RewardPeAccentGold
import com.example.ui.theme.RewardPeError
import com.example.ui.theme.RewardPePrimary
import com.example.ui.theme.RewardPePrimaryDark
import com.example.ui.theme.RewardPeSecondary
import com.example.ui.theme.RewardPeSuccess
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun MiniGameCard(
    game: MiniGameInfo,
    claimedToday: Boolean,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(game.accentHex)
    val icon = when (game.id) {
        "coin_rush" -> Icons.Filled.MonetizationOn
        "math_blitz" -> Icons.Filled.Calculate
        else -> Icons.Filled.GridView
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onPlayClick() }
            .testTag("game_card_${game.id}"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.42f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.1f), Color.Transparent)))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(accent, RewardPeSecondary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = game.title,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = game.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (claimedToday) RewardPeSuccess.copy(alpha = 0.14f) else RewardPeAccentGold.copy(alpha = 0.22f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (claimedToday) Icons.Filled.CheckCircle else Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = if (claimedToday) RewardPeSuccess else Color(0xFFB45309),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (claimedToday) "Claimed Today" else "Win up to ${game.maxRewardCoins} Coins",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (claimedToday) RewardPeSuccess else Color(0xFF92400E)
                            )
                        }
                    }
                    Text(
                        text = game.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (claimedToday) MaterialTheme.colorScheme.secondary else RewardPePrimary
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text(if (claimedToday) "Play" else "Earn", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PlayGameDialog(
    game: MiniGameInfo,
    settings: AppSettings = AppSettings(),
    alreadyClaimedToday: Boolean,
    isSubmitting: Boolean,
    submitError: String? = null,
    onDismiss: () -> Unit,
    onClaimCoins: (Long) -> Unit
) {
    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (alreadyClaimedToday) {
                                "Daily reward already claimed — Practice Mode"
                            } else {
                                "Complete challenge to win up to ${game.maxRewardCoins} Coins!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (alreadyClaimedToday) RewardPeSuccess else RewardPePrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !isSubmitting) {
                        Icon(Icons.Filled.Close, contentDescription = "Close game")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                RewardPePromoBanner(
                    badgeText = "GAME ARENA • +${game.maxRewardCoins} COINS",
                    title = settings.bannerTitle,
                    subtitle = "Redeem game coins via UPI or Gift Cards from ₹${settings.minWithdrawalInr} – ₹1,000",
                    ctaLabel = game.durationLabel,
                    onClick = {},
                    gradientColors = listOf(RewardPePrimaryDark, Color(game.accentHex), RewardPeSecondary),
                    testTag = "game_dialog_banner"
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(modifier = Modifier.weight(1f)) {
                    when (game.id) {
                        "coin_rush" -> CoinCatcherGameArena(
                            maxCoins = game.maxRewardCoins,
                            alreadyClaimedToday = alreadyClaimedToday,
                            isSubmitting = isSubmitting,
                            submitError = submitError,
                            onClaim = onClaimCoins
                        )
                        "math_blitz" -> MathBlitzGameArena(
                            maxCoins = game.maxRewardCoins,
                            alreadyClaimedToday = alreadyClaimedToday,
                            isSubmitting = isSubmitting,
                            submitError = submitError,
                            onClaim = onClaimCoins
                        )
                        else -> MemoryMatchGameArena(
                            maxCoins = game.maxRewardCoins,
                            alreadyClaimedToday = alreadyClaimedToday,
                            isSubmitting = isSubmitting,
                            submitError = submitError,
                            onClaim = onClaimCoins
                        )
                    }
                }
            }
        }
    }
}

private enum class ArenaTileType { EMPTY, COIN, GEM, BOMB }

@Composable
private fun CoinCatcherGameArena(
    maxCoins: Long,
    alreadyClaimedToday: Boolean,
    isSubmitting: Boolean,
    submitError: String?,
    onClaim: (Long) -> Unit
) {
    var timeLeft by remember { mutableIntStateOf(15) }
    var score by remember { mutableIntStateOf(0) }
    var roundKey by remember { mutableIntStateOf(0) }
    var gameFinished by remember { mutableStateOf(false) }
    val tiles = remember { mutableStateListOf<ArenaTileType>().apply { repeat(9) { add(ArenaTileType.EMPTY) } } }

    LaunchedEffect(roundKey) {
        timeLeft = 15
        score = 0
        gameFinished = false
        while (timeLeft > 0) {
            for (i in 0 until 9) tiles[i] = ArenaTileType.EMPTY
            val activeIndices = (0 until 9).shuffled().take(3)
            activeIndices.forEachIndexed { idx, cell ->
                tiles[cell] = when {
                    idx == 0 -> ArenaTileType.COIN
                    Random.nextFloat() < 0.25f -> ArenaTileType.GEM
                    Random.nextFloat() < 0.30f -> ArenaTileType.BOMB
                    else -> ArenaTileType.COIN
                }
            }
            delay(850L)
            timeLeft--
        }
        for (i in 0 until 9) tiles[i] = ArenaTileType.EMPTY
        gameFinished = true
    }

    val wonCoins = remember(gameFinished, score) {
        when {
            score >= 16 -> maxCoins
            score >= 10 -> (maxCoins * 0.7).toLong().coerceAtLeast(15L)
            score >= 5 -> (maxCoins * 0.45).toLong().coerceAtLeast(10L)
            else -> 0L
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = RewardPePrimary.copy(alpha = 0.12f)) {
                Text(
                    text = "Score: $score pts",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RewardPePrimary
                )
            }
            Surface(shape = RoundedCornerShape(12.dp), color = RewardPeAccentGold.copy(alpha = 0.24f)) {
                Text(
                    text = "${timeLeft}s left",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Tap Gold (+1) & Gems (+3) • Avoid Bombs (-2) • Target: 5+ pts",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (!gameFinished) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(RewardPePrimaryDark, RewardPePrimary)))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (col in 0 until 3) {
                            val idx = row * 3 + col
                            val tile = tiles[idx]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable(enabled = tile != ArenaTileType.EMPTY) {
                                        when (tile) {
                                            ArenaTileType.COIN -> score += 1
                                            ArenaTileType.GEM -> score += 3
                                            ArenaTileType.BOMB -> score = (score - 2).coerceAtLeast(0)
                                            ArenaTileType.EMPTY -> Unit
                                        }
                                        tiles[idx] = ArenaTileType.EMPTY
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when (tile) {
                                    ArenaTileType.COIN -> AnimatedGoldenCoin(size = 44.dp, animateSpin = false)
                                    ArenaTileType.GEM -> Icon(
                                        Icons.Filled.Diamond,
                                        contentDescription = "Bonus Gem",
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(42.dp)
                                    )
                                    ArenaTileType.BOMB -> Icon(
                                        Icons.Filled.Warning,
                                        contentDescription = "Avoid Bomb",
                                        tint = RewardPeError,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    ArenaTileType.EMPTY -> Unit
                                }
                            }
                        }
                    }
                }
            }
        } else {
            GameResultCard(
                headline = if (wonCoins > 0) "Awesome Reflexes! Score: $score" else "Time's Up! Score: $score",
                subtext = if (wonCoins > 0) {
                    "You unlocked +$wonCoins RewardPe Coins!"
                } else {
                    "Score at least 5 points to unlock a coin reward."
                },
                wonCoins = wonCoins,
                alreadyClaimedToday = alreadyClaimedToday,
                isSubmitting = isSubmitting,
                submitError = submitError,
                onRetry = { roundKey++ },
                onClaim = { onClaim(wonCoins) }
            )
        }
    }
}

private data class MathPrompt(val text: String, val answer: Int, val options: List<Int>)

private fun buildMathQuestions(): List<MathPrompt> {
    return List(5) { idx ->
        val op = idx % 3
        val a = Random.nextInt(4, 19)
        val b = Random.nextInt(2, 12)
        val (expr, ans) = when (op) {
            0 -> "$a + $b = ?" to (a + b)
            1 -> {
                val big = maxOf(a, b) + 3
                val small = minOf(a, b)
                "$big - $small = ?" to (big - small)
            }
            else -> {
                val x = Random.nextInt(3, 12)
                val y = Random.nextInt(2, 9)
                "$x × $y = ?" to (x * y)
            }
        }
        val distractors = mutableSetOf(ans)
        while (distractors.size < 4) {
            val delta = listOf(-4, -3, -2, -1, 1, 2, 3, 4, 6).random()
            val candidate = (ans + delta).coerceAtLeast(1)
            distractors.add(candidate)
        }
        MathPrompt(expr, ans, distractors.shuffled())
    }
}

@Composable
private fun MathBlitzGameArena(
    maxCoins: Long,
    alreadyClaimedToday: Boolean,
    isSubmitting: Boolean,
    submitError: String?,
    onClaim: (Long) -> Unit
) {
    var roundKey by remember { mutableIntStateOf(0) }
    val questions = remember(roundKey) { buildMathQuestions() }
    var currentIdx by remember(roundKey) { mutableIntStateOf(0) }
    var correctCount by remember(roundKey) { mutableIntStateOf(0) }
    var finished by remember(roundKey) { mutableStateOf(false) }

    if (!finished) {
        val q = questions[currentIdx]
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Question ${currentIdx + 1} of ${questions.size}", style = MaterialTheme.typography.labelLarge)
                Text("Correct: $correctCount", style = MaterialTheme.typography.labelLarge, color = RewardPeSuccess, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (currentIdx + 1).toFloat() / questions.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = RewardPePrimary,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = RewardPePrimary.copy(alpha = 0.08f)),
                border = BorderStroke(1.5.dp, RewardPePrimary.copy(alpha = 0.35f))
            ) {
                Text(
                    text = q.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = RewardPePrimary,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(20.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                q.options.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { opt ->
                            Button(
                                onClick = {
                                    if (opt == q.answer) correctCount++
                                    if (currentIdx < questions.lastIndex) {
                                        currentIdx++
                                    } else {
                                        finished = true
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
                            ) {
                                Text(
                                    text = "$opt",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        val wonCoins = if (correctCount >= 3) {
            ((correctCount.toDouble() / questions.size.toDouble()) * maxCoins).toLong().coerceIn(10L, maxCoins)
        } else {
            0L
        }
        GameResultCard(
            headline = "Quiz Complete! $correctCount / ${questions.size} Correct",
            subtext = if (wonCoins > 0) {
                "Great brainpower! Claim +$wonCoins RewardPe Coins."
            } else {
                "Answer at least 3 of 5 correctly to win coins."
            },
            wonCoins = wonCoins,
            alreadyClaimedToday = alreadyClaimedToday,
            isSubmitting = isSubmitting,
            submitError = submitError,
            onRetry = { roundKey++ },
            onClaim = { onClaim(wonCoins) }
        )
    }
}

private data class MemoryTile(
    val id: Int,
    val symbolId: Int,
    val revealed: Boolean = false,
    val matched: Boolean = false
)

@Composable
private fun MemoryMatchGameArena(
    maxCoins: Long,
    alreadyClaimedToday: Boolean,
    isSubmitting: Boolean,
    submitError: String?,
    onClaim: (Long) -> Unit
) {
    var roundKey by remember { mutableIntStateOf(0) }
    val symbols = listOf(
        Icons.Filled.MonetizationOn to RewardPeAccentGold,
        Icons.Filled.EmojiEvents to Color(0xFFF59E0B),
        Icons.Filled.Diamond to Color(0xFF38BDF8),
        Icons.Filled.Star to Color(0xFFA855F7),
        Icons.Filled.Bolt to Color(0xFF10B981),
        Icons.Filled.CardGiftcard to Color(0xFFEC4899)
    )
    val deck = remember(roundKey) {
        mutableStateListOf<MemoryTile>().apply {
            val pairs = (0 until 6).flatMap { listOf(it, it) }.shuffled()
            pairs.forEachIndexed { idx, sym -> add(MemoryTile(id = idx, symbolId = sym)) }
        }
    }
    var firstIdx by remember(roundKey) { mutableStateOf<Int?>(null) }
    var secondIdx by remember(roundKey) { mutableStateOf<Int?>(null) }
    var moves by remember(roundKey) { mutableIntStateOf(0) }
    var locked by remember(roundKey) { mutableStateOf(false) }

    LaunchedEffect(firstIdx, secondIdx) {
        val a = firstIdx
        val b = secondIdx
        if (a != null && b != null) {
            locked = true
            delay(600L)
            if (deck[a].symbolId == deck[b].symbolId) {
                deck[a] = deck[a].copy(matched = true, revealed = true)
                deck[b] = deck[b].copy(matched = true, revealed = true)
            } else {
                deck[a] = deck[a].copy(revealed = false)
                deck[b] = deck[b].copy(revealed = false)
            }
            firstIdx = null
            secondIdx = null
            locked = false
        }
    }

    val allMatched = deck.all { it.matched }

    if (!allMatched) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pairs: ${deck.count { it.matched } / 2} / 6", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("Moves: $moves", style = MaterialTheme.typography.labelLarge, color = RewardPePrimary, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (col in 0 until 3) {
                            val idx = row * 3 + col
                            val tile = deck[idx]
                            val (icon, tint) = symbols[tile.symbolId]
                            val bg by animateColorAsState(
                                targetValue = when {
                                    tile.matched -> RewardPeSuccess.copy(alpha = 0.16f)
                                    tile.revealed -> RewardPePrimary.copy(alpha = 0.12f)
                                    else -> RewardPePrimary
                                },
                                label = "tileBg"
                            )
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.1f)
                                    .clickable(enabled = !locked && !tile.revealed && !tile.matched) {
                                        deck[idx] = tile.copy(revealed = true)
                                        if (firstIdx == null) {
                                            firstIdx = idx
                                        } else {
                                            secondIdx = idx
                                            moves++
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (tile.matched) 2.dp else 1.dp,
                                    color = if (tile.matched) RewardPeSuccess else RewardPePrimary.copy(alpha = 0.4f)
                                ),
                                colors = CardDefaults.cardColors(containerColor = bg)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    if (tile.revealed || tile.matched) {
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(34.dp))
                                    } else {
                                        Text(
                                            text = "?",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val wonCoins = if (moves <= 12) maxCoins else (maxCoins * 0.65).toLong().coerceAtLeast(20L)
        GameResultCard(
            headline = "All 6 Pairs Matched in $moves Moves!",
            subtext = "You earned +$wonCoins RewardPe Coins!",
            wonCoins = wonCoins,
            alreadyClaimedToday = alreadyClaimedToday,
            isSubmitting = isSubmitting,
            submitError = submitError,
            onRetry = { roundKey++ },
            onClaim = { onClaim(wonCoins) }
        )
    }
}

@Composable
private fun GameResultCard(
    headline: String,
    subtext: String,
    wonCoins: Long,
    alreadyClaimedToday: Boolean,
    isSubmitting: Boolean,
    submitError: String? = null,
    onRetry: () -> Unit,
    onClaim: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(RewardPeAccentGold.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            if (wonCoins > 0) {
                AnimatedGoldenCoin(size = 52.dp)
            } else {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = RewardPePrimary, modifier = Modifier.size(44.dp))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = headline,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtext,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        submitError?.let { err ->
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RewardPeError.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = RewardPeError, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(err, style = MaterialTheme.typography.labelMedium, color = RewardPeError, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(modifier = Modifier.height(22.dp))

        if (wonCoins > 0 && !alreadyClaimedToday) {
            Button(
                onClick = onClaim,
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("claim_game_reward_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Claim +$wonCoins Coins", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedButton(
            onClick = onRetry,
            enabled = !isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Play Again", fontWeight = FontWeight.Bold)
        }
    }
}

private object PlayStoreSessionStore {
    private const val PREF_NAME = "rewardpe_ps_sessions"

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun keyPrefix(gameId: String): String = "${today()}_$gameId"

    data class SessionState(
        val launchedGame: Boolean = false,
        val openedStoreWhileUninstalled: Boolean = false,
        val leftAppAtMs: Long = 0L,
        val playedOutsideSeconds: Int = 0
    )

    fun load(context: Context, gameId: String): SessionState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val p = keyPrefix(gameId)
        return SessionState(
            launchedGame = prefs.getBoolean("${p}_launched", false),
            openedStoreWhileUninstalled = prefs.getBoolean("${p}_store_uninstalled", false),
            leftAppAtMs = prefs.getLong("${p}_left_at", 0L),
            playedOutsideSeconds = prefs.getInt("${p}_played_sec", 0)
        )
    }

    fun save(context: Context, gameId: String, state: SessionState) {
        val p = keyPrefix(gameId)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("${p}_launched", state.launchedGame)
            .putBoolean("${p}_store_uninstalled", state.openedStoreWhileUninstalled)
            .putLong("${p}_left_at", state.leftAppAtMs)
            .putInt("${p}_played_sec", state.playedOutsideSeconds)
            .apply()
    }

    fun clear(context: Context, gameId: String) {
        val p = keyPrefix(gameId)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("${p}_launched")
            .remove("${p}_store_uninstalled")
            .remove("${p}_left_at")
            .remove("${p}_played_sec")
            .apply()
    }
}

fun resolvePlayStoreGameLaunchIntent(context: Context, packageName: String): Intent? {
    val pm = context.packageManager
    pm.getLaunchIntentForPackage(packageName)?.let { return it }
    val fallback = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setPackage(packageName)
    }
    val resolved = pm.resolveActivity(fallback, 0)
    return if (resolved != null) {
        fallback.setClassName(resolved.activityInfo.packageName, resolved.activityInfo.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
        null
    }
}

fun isPlayStoreGameInstalled(context: Context, packageName: String): Boolean {
    val pm = context.packageManager
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, 0)
        }
        true
    }.getOrDefault(false)
}

@Composable
fun PlayStoreGameCard(
    game: PlayStoreGameInfo,
    claimedToday: Boolean,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isInstalled by remember(game.packageName) {
        mutableStateOf(isPlayStoreGameInstalled(context, game.packageName))
    }

    DisposableEffect(lifecycleOwner, game.packageName) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isInstalled = isPlayStoreGameInstalled(context, game.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val accent = Color(game.accentHex)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onPlayClick() }
            .testTag("playstore_game_card_${game.id}"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.42f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.1f), Color.Transparent)))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.1f)))),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_pay_google_play),
                            contentDescription = "Google Play Game",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${game.genre} • Google Play",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = game.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        claimedToday -> RewardPeSuccess.copy(alpha = 0.14f)
                        isInstalled -> RewardPePrimary.copy(alpha = 0.14f)
                        else -> RewardPeAccentGold.copy(alpha = 0.24f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                claimedToday || isInstalled -> Icons.Filled.CheckCircle
                                else -> Icons.Filled.Download
                            },
                            contentDescription = null,
                            tint = when {
                                claimedToday -> RewardPeSuccess
                                isInstalled -> RewardPePrimary
                                else -> Color(0xFFB45309)
                            },
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                claimedToday -> "Claimed Today ✓"
                                isInstalled -> "Installed • Play 25s (+${game.rewardCoins})"
                                else -> game.playTimeLabel
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                claimedToday -> RewardPeSuccess
                                isInstalled -> RewardPePrimary
                                else -> Color(0xFF92400E)
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        claimedToday -> MaterialTheme.colorScheme.secondary
                        isInstalled -> RewardPeSuccess
                        else -> accent
                    }
                )
            ) {
                Text(
                    text = when {
                        claimedToday -> "Open"
                        isInstalled -> "Play"
                        else -> "Install"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PlayStoreGameDialog(
    game: PlayStoreGameInfo,
    settings: AppSettings = AppSettings(),
    alreadyClaimedToday: Boolean,
    isSubmitting: Boolean,
    submitError: String? = null,
    onDismiss: () -> Unit,
    onClaimCoins: (Long) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val requiredSeconds = 25

    val initialSession = remember(game.id) { PlayStoreSessionStore.load(context, game.id) }
    var isInstalled by remember(game.id) {
        mutableStateOf(isPlayStoreGameInstalled(context, game.packageName))
    }
    var launchedInstalledGame by remember(game.id) { mutableStateOf(initialSession.launchedGame) }
    var openedStoreWhileUninstalled by remember(game.id) { mutableStateOf(initialSession.openedStoreWhileUninstalled) }
    var leftAppAtMs by remember(game.id) { mutableLongStateOf(initialSession.leftAppAtMs) }
    var playedOutsideSeconds by remember(game.id) { mutableIntStateOf(initialSession.playedOutsideSeconds) }

    val persistSession: () -> Unit = {
        PlayStoreSessionStore.save(
            context,
            game.id,
            PlayStoreSessionStore.SessionState(
                launchedGame = launchedInstalledGame,
                openedStoreWhileUninstalled = openedStoreWhileUninstalled,
                leftAppAtMs = leftAppAtMs,
                playedOutsideSeconds = playedOutsideSeconds
            )
        )
    }

    val syncSessionOnForeground: () -> Unit = {
        val nowInstalled = isPlayStoreGameInstalled(context, game.packageName)
        isInstalled = nowInstalled
        if (leftAppAtMs > 0L) {
            val sessionSecs = ((System.currentTimeMillis() - leftAppAtMs) / 1000L)
                .toInt()
                .coerceAtLeast(0)
            if (nowInstalled && (launchedInstalledGame || openedStoreWhileUninstalled)) {
                playedOutsideSeconds += sessionSecs
                launchedInstalledGame = true
                openedStoreWhileUninstalled = false
            }
            leftAppAtMs = 0L
            persistSession()
        }
    }

    LaunchedEffect(game.id) {
        syncSessionOnForeground()
    }

    LaunchedEffect(alreadyClaimedToday) {
        if (alreadyClaimedToday) {
            PlayStoreSessionStore.clear(context, game.id)
        }
    }

    // Only count real time spent OUTSIDE RewardPe after installing/launching the game.
    // Sitting inside this dialog NEVER increments the timer, and session state survives Android background kill.
    DisposableEffect(lifecycleOwner, game.id) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if ((launchedInstalledGame || openedStoreWhileUninstalled) && !alreadyClaimedToday && leftAppAtMs == 0L) {
                        leftAppAtMs = System.currentTimeMillis()
                        persistSession()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    syncSessionOnForeground()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openPlayStore: () -> Unit = {
        val currentlyInstalled = isPlayStoreGameInstalled(context, game.packageName)
        isInstalled = currentlyInstalled
        if (!currentlyInstalled && !alreadyClaimedToday) {
            openedStoreWhileUninstalled = true
            leftAppAtMs = System.currentTimeMillis()
            persistSession()
        }
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=${game.packageName}")
        )
        runCatching {
            context.startActivity(marketIntent)
        }.onFailure {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=${game.packageName}")
            )
            runCatching {
                context.startActivity(webIntent)
            }.onFailure {
                openedStoreWhileUninstalled = false
                leftAppAtMs = 0L
                persistSession()
                Toast.makeText(context, "Could not open Google Play Store", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val launchInstalledGame: () -> Unit = {
        val installedNow = isPlayStoreGameInstalled(context, game.packageName)
        isInstalled = installedNow
        if (!installedNow) {
            Toast.makeText(
                context,
                "Please install ${game.title} from Google Play Store first.",
                Toast.LENGTH_SHORT
            ).show()
            openPlayStore()
        } else {
            val launchIntent = resolvePlayStoreGameLaunchIntent(context, game.packageName)
            if (launchIntent != null) {
                launchedInstalledGame = true
                openedStoreWhileUninstalled = false
                leftAppAtMs = System.currentTimeMillis()
                persistSession()
                runCatching {
                    context.startActivity(launchIntent)
                }.onFailure {
                    launchedInstalledGame = false
                    leftAppAtMs = 0L
                    persistSession()
                    Toast.makeText(context, "Could not launch ${game.title}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, "Opening ${game.title} on Google Play Store...", Toast.LENGTH_SHORT).show()
                openPlayStore()
            }
        }
    }

    val readyToClaim = isInstalled &&
        launchedInstalledGame &&
        playedOutsideSeconds >= requiredSeconds &&
        !alreadyClaimedToday
    val accent = Color(game.accentHex)

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_pay_google_play),
                            contentDescription = "Google Play Store",
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(game.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${game.genre} • +${game.rewardCoins} Coins Reward",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, enabled = !isSubmitting) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                RewardPePromoBanner(
                    badgeText = "VERIFIED PLAY STORE TASK • +${game.rewardCoins} COINS",
                    title = "Download & Play ${game.title}",
                    subtitle = "Install from Google Play Store, launch & play ${requiredSeconds}s+ inside the game to unlock +${game.rewardCoins} Coins.",
                    ctaLabel = if (isInstalled) "Installed ✓" else "Install Required",
                    onClick = if (isInstalled) launchInstalledGame else openPlayStore,
                    gradientColors = listOf(RewardPePrimaryDark, accent, RewardPeSecondary),
                    testTag = "playstore_game_banner"
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isInstalled) RewardPeSuccess.copy(alpha = 0.12f) else RewardPeError.copy(alpha = 0.10f),
                    border = BorderStroke(
                        1.dp,
                        if (isInstalled) RewardPeSuccess.copy(alpha = 0.45f) else RewardPeError.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isInstalled) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (isInstalled) RewardPeSuccess else RewardPeError,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isInstalled) {
                                    "${game.title} detected on this device ✓"
                                } else {
                                    "Not installed yet — install from Google Play first"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isInstalled) RewardPeSuccess else RewardPeError
                            )
                        }
                        IconButton(
                            onClick = {
                                val checked = isPlayStoreGameInstalled(context, game.packageName)
                                isInstalled = checked
                                Toast.makeText(
                                    context,
                                    if (checked) "${game.title} is installed!" else "${game.title} not installed yet.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Verify installation",
                                tint = if (isInstalled) RewardPeSuccess else RewardPeError
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Strict Verification Steps", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("1. Download & install ${game.title} from Google Play Store.", style = MaterialTheme.typography.bodyMedium)
                        Text("2. Tap 'Open ${game.title} & Play' below (must play inside the game, not inside RewardPe).", style = MaterialTheme.typography.bodyMedium)
                        Text("3. Play for at least $requiredSeconds seconds and return to claim +${game.rewardCoins} Coins.", style = MaterialTheme.typography.bodyMedium)

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        alreadyClaimedToday -> "Daily Reward Claimed ✓"
                                        !isInstalled -> "Step 1: Install game from Play Store"
                                        readyToClaim -> "Game install & ${requiredSeconds}s play verified ✓"
                                        !launchedInstalledGame -> "Step 2: Launch & play ${game.title}"
                                        else -> "In-game play time: ${playedOutsideSeconds.coerceAtMost(requiredSeconds)}s / ${requiredSeconds}s"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (readyToClaim || alreadyClaimedToday) RewardPeSuccess else accent
                                )
                            }
                            Text(
                                text = "+${game.rewardCoins} Coins",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFB45309)
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                when {
                                    alreadyClaimedToday || readyToClaim -> 1f
                                    !isInstalled || !launchedInstalledGame -> 0f
                                    else -> (playedOutsideSeconds.toFloat() / requiredSeconds.toFloat()).coerceIn(0f, 1f)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (readyToClaim || alreadyClaimedToday) RewardPeSuccess else accent,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                if (!isInstalled) {
                    Button(
                        onClick = openPlayStore,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_playstore_game_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download on Google Play Store", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = launchInstalledGame,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("launch_installed_game_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open ${game.title} & Play (${requiredSeconds}s+)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = openPlayStore,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View on Google Play Store", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (!alreadyClaimedToday) {
                    submitError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RewardPeError.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = RewardPeError, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(err, style = MaterialTheme.typography.labelMedium, color = RewardPeError, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val stillInstalled = isPlayStoreGameInstalled(context, game.packageName)
                            isInstalled = stillInstalled
                            if (!stillInstalled) {
                                Toast.makeText(
                                    context,
                                    "${game.title} is not installed! Please install from Play Store first.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else if (playedOutsideSeconds < requiredSeconds || !launchedInstalledGame) {
                                Toast.makeText(
                                    context,
                                    "Please play ${game.title} for at least $requiredSeconds seconds first.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                onClaimCoins(game.rewardCoins)
                            }
                        },
                        enabled = readyToClaim && !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("claim_playstore_game_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RewardPeSuccess)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = when {
                                    readyToClaim -> "Claim +${game.rewardCoins} Coins"
                                    !isInstalled -> "Install Game from Play Store First"
                                    !launchedInstalledGame -> "Launch & Play ${requiredSeconds}s to Unlock"
                                    else -> "Play ${(requiredSeconds - playedOutsideSeconds).coerceAtLeast(1)}s More in ${game.title}"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Already Claimed Today ✓", fontWeight = FontWeight.Bold, color = RewardPeSuccess)
                    }
                }
            }
        }
    }
}
