package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.DemoQuestion
import kotlinx.coroutines.delay
import com.example.data.model.SurveyCompletion
import com.example.data.model.SurveyFilter
import com.example.data.model.SurveyItem
import com.example.data.repository.DemoSurveyCatalog
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.components.DemoModeBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.RewardPePromoBanner
import com.example.ui.components.ShimmerLoadingCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.RewardPePrimary
import com.example.ui.theme.RewardPeSuccess

@Composable
fun SurveysScreen(
    surveys: List<SurveyItem>,
    completions: List<SurveyCompletion>,
    coinsPerInr: Long,
    bannerTitle: String = "Earn Rewards for Your Opinion",
    bannerSubtitle: String = "Complete verified surveys & redeem ₹10 – ₹1,000 via UPI or Gift Cards",
    searchQuery: String,
    selectedFilter: SurveyFilter,
    isLoading: Boolean,
    onSearchChange: (String) -> Unit,
    onFilterChange: (SurveyFilter) -> Unit,
    onStartSurvey: (SurveyItem) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Available, 1 = History
    val completedMap = completions.associateBy { it.surveyId }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Survey Hub",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RewardPeSuccess.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, RewardPeSuccess.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "DAILY SURVEYS ON",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF047857)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Available (${surveys.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("My History (${completions.size})") }
                    )
                }
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search surveys, providers, categories...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("survey_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SurveyFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RewardPePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isLoading && surveys.isNotEmpty()) {
                        item {
                            val totalPool = surveys.sumOf { it.rewardCoins }
                            RewardPePromoBanner(
                                badgeText = "DAILY + TOP SURVEYS • ${surveys.size} LIVE • $totalPool COINS",
                                title = bannerTitle,
                                subtitle = bannerSubtitle,
                                ctaLabel = "Daily Surveys",
                                onClick = { onFilterChange(SurveyFilter.DAILY) },
                                gradientColors = listOf(Color(0xFF4C1D95), RewardPePrimary, Color(0xFF0EA5E9)),
                                backgroundImageRes = R.drawable.img_top_surveys_banner,
                                testTag = "surveys_promo_banner"
                            )
                        }
                    }
                    if (isLoading) {
                        items(3) { ShimmerLoadingCard() }
                    } else if (surveys.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No surveys found",
                                subtitle = "Adjust your search or filter to explore available studies.",
                                actionLabel = "Reset Filters",
                                onAction = {
                                    onSearchChange("")
                                    onFilterChange(SurveyFilter.ALL)
                                }
                            )
                        }
                    } else {
                        items(surveys, key = { it.id }) { survey ->
                            SurveyCard(
                                survey = survey,
                                coinsPerInr = coinsPerInr,
                                completion = completedMap[survey.id],
                                onStartSurvey = { onStartSurvey(survey) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (completions.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "No survey submissions yet",
                                subtitle = "Complete your first survey to track pending, verified, and rejected rewards here.",
                                actionLabel = "Browse Surveys",
                                onAction = { selectedTab = 0 }
                            )
                        }
                    } else {
                        items(completions, key = { it.id }) { item ->
                            SurveyCompletionHistoryCard(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurveyCompletionHistoryCard(item: SurveyCompletion) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.providerName,
                    style = MaterialTheme.typography.labelMedium,
                    color = RewardPePrimary,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(status = item.status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.surveyTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.verificationNote ?: "Verification status tracked",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedGoldenCoin(size = 16.dp, animateSpin = false)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${item.rewardCoins} Coins",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun InteractiveSurveyDialog(
    survey: SurveyItem,
    isSubmitting: Boolean,
    submitError: String? = null,
    onDismiss: () -> Unit,
    onSubmitAnswers: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val expectedVerifyAnswer = remember(survey.id) { "Confirm ${survey.category} Survey" }
    val questions = remember(survey.id) {
        val base = DemoSurveyCatalog.questionsForSurvey(survey)
        val distractors = listOf(
            "Skip This Question",
            "Unrelated Option",
            "Prefer Not To Verify"
        )
        val verifyOptions = (distractors + expectedVerifyAnswer).shuffled()
        base + DemoQuestion(
            id = "q_verify",
            prompt = "Quality Verification: To prove you read this survey, select \"$expectedVerifyAnswer\" below.",
            options = verifyOptions
        )
    }

    val isVideoSurvey = remember(survey.id) { DemoSurveyCatalog.isVideoSurvey(survey) }
    val hasExternalUrl = !survey.surveyUrl.isNullOrBlank()
    val requiredExternalSeconds = 25
    val minSurveySeconds = 15

    var showVideoPlayer by remember(survey.id) { mutableStateOf(isVideoSurvey) }
    var videoElapsedSeconds by remember(survey.id) { mutableIntStateOf(0) }
    val videoDurationSeconds = 10
    val videoWatched = !isVideoSurvey || videoElapsedSeconds >= videoDurationSeconds

    var surveyElapsedSeconds by remember(survey.id) { mutableIntStateOf(0) }
    var externalOpened by remember(survey.id) { mutableStateOf(false) }
    var externalLeftAtMs by remember(survey.id) { mutableLongStateOf(0L) }
    var externalSpentSeconds by remember(survey.id) { mutableIntStateOf(0) }
    var verificationError by remember(survey.id) { mutableStateOf<String?>(null) }

    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<String, String>() }

    LaunchedEffect(survey.id) {
        while (surveyElapsedSeconds < minSurveySeconds) {
            delay(1000L)
            surveyElapsedSeconds++
        }
    }

    DisposableEffect(lifecycleOwner, survey.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (!hasExternalUrl) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (externalOpened && externalLeftAtMs == 0L) {
                        externalLeftAtMs = System.currentTimeMillis()
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (externalOpened && externalLeftAtMs > 0L) {
                        val secs = ((System.currentTimeMillis() - externalLeftAtMs) / 1000L)
                            .toInt()
                            .coerceAtLeast(0)
                        externalSpentSeconds += secs
                        externalLeftAtMs = 0L
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val externalReady = !hasExternalUrl || (externalOpened && externalSpentSeconds >= requiredExternalSeconds)
    val timeReady = surveyElapsedSeconds >= minSurveySeconds
    val allQuestionsAnswered = questions.all { selectedAnswers[it.id] != null }
    val attentionPassed = selectedAnswers["q_verify"] == expectedVerifyAnswer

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
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = survey.providerName,
                                style = MaterialTheme.typography.labelLarge,
                                color = RewardPePrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (survey.demoSurvey) {
                                DemoModeBadge(text = if (isVideoSurvey) "VIDEO SURVEY" else "VERIFIED SURVEY")
                            }
                        }
                        Text(
                            text = survey.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !isSubmitting) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Survey")
                    }
                }

                if (hasExternalUrl) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                externalOpened = true
                                externalLeftAtMs = System.currentTimeMillis()
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(survey.surveyUrl))
                                context.startActivity(intent)
                            }.onFailure {
                                externalLeftAtMs = 0L
                                Toast.makeText(context, "Could not open survey link", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (externalReady) {
                                "External Survey Completed (${externalSpentSeconds}s) ✓"
                            } else if (externalOpened) {
                                "Open Survey Link (${externalSpentSeconds}s / ${requiredExternalSeconds}s)"
                            } else {
                                "Step 1: Open & Complete Survey Link (${requiredExternalSeconds}s+)"
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                if (showVideoPlayer) {
                    InteractiveSurveyVideoCard(
                        survey = survey,
                        totalSeconds = videoDurationSeconds,
                        elapsedSeconds = videoElapsedSeconds,
                        onTickSecond = { if (videoElapsedSeconds < videoDurationSeconds) videoElapsedSeconds++ }
                    )
                } else {
                    OutlinedButton(
                        onClick = { showVideoPlayer = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Watch Quick Survey Video Guide")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                val progress = (currentIndex + 1).toFloat() / questions.size.toFloat()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Question ${currentIndex + 1} of ${questions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (survey.rewardCoins <= 250L) {
                            "+${survey.rewardCoins} Coins (Instant Verified Credit)"
                        } else {
                            "+${survey.rewardCoins} Pending Coins (Review Required)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = RewardPePrimary,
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
                    color = RewardPePrimary,
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(14.dp))
                val q = questions[currentIndex]
                Text(
                    text = q.prompt,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    q.options.forEach { option ->
                        val isChosen = selectedAnswers[q.id] == option
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAnswers[q.id] = option
                                    verificationError = null
                                },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (isChosen) 2.dp else 1.dp,
                                color = if (isChosen) RewardPePrimary else MaterialTheme.colorScheme.outline
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isChosen) {
                                    RewardPePrimary.copy(alpha = 0.1f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isChosen) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isChosen) RewardPePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                val activeError = verificationError ?: submitError
                activeError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(err, style = MaterialTheme.typography.labelMedium, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (currentIndex == questions.lastIndex) {
                    val blockerMsg = when {
                        !videoWatched -> "Watch the ${videoDurationSeconds}s video clip completely (${videoDurationSeconds - videoElapsedSeconds}s left)."
                        !externalReady -> "Open & complete the official survey link above (${(requiredExternalSeconds - externalSpentSeconds).coerceAtLeast(1)}s remaining)."
                        !timeReady -> "Please complete carefully — submission unlocks in ${(minSurveySeconds - surveyElapsedSeconds).coerceAtLeast(1)}s."
                        selectedAnswers[q.id] != null && !attentionPassed -> "Verification answer incorrect — select \"$expectedVerifyAnswer\" above."
                        else -> null
                    }
                    if (blockerMsg != null) {
                        Text(
                            text = blockerMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedAnswers[q.id] != null && !attentionPassed) Color(0xFFDC2626) else RewardPePrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentIndex > 0) {
                        OutlinedButton(
                            onClick = { currentIndex-- },
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Previous")
                        }
                    }
                    val canAdvanceOrSubmit = if (currentIndex < questions.lastIndex) {
                        selectedAnswers[q.id] != null
                    } else {
                        allQuestionsAnswered && videoWatched && externalReady && timeReady
                    }
                    Button(
                        onClick = {
                            if (currentIndex < questions.lastIndex) {
                                currentIndex++
                            } else if (!attentionPassed) {
                                verificationError = "Quality check failed! Please select \"$expectedVerifyAnswer\"."
                            } else {
                                verificationError = null
                                val summary = questions.joinToString("; ") { item ->
                                    "${item.id}=${selectedAnswers[item.id] ?: "N/A"}"
                                } + "; timeSec=$surveyElapsedSeconds" +
                                    (if (hasExternalUrl) "; extSec=$externalSpentSeconds" else "") +
                                    "; verified=true"
                                onSubmitAnswers(summary)
                            }
                        },
                        enabled = !isSubmitting && canAdvanceOrSubmit,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("survey_next_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RewardPePrimary)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = when {
                                    currentIndex < questions.lastIndex -> "Next Question"
                                    !timeReady -> "Wait ${(minSurveySeconds - surveyElapsedSeconds).coerceAtLeast(1)}s..."
                                    !videoWatched -> "Watch Video (${videoDurationSeconds - videoElapsedSeconds}s)"
                                    !externalReady -> "Complete Link First"
                                    else -> "Submit Verified Survey"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveSurveyVideoCard(
    survey: SurveyItem,
    totalSeconds: Int,
    elapsedSeconds: Int,
    onTickSecond: () -> Unit
) {
    var isPlaying by remember(survey.id) { mutableStateOf(true) }
    var isMuted by remember(survey.id) { mutableStateOf(false) }
    val completed = elapsedSeconds >= totalSeconds

    LaunchedEffect(survey.id, isPlaying, elapsedSeconds) {
        if (isPlaying && elapsedSeconds < totalSeconds) {
            delay(1000L)
            onTickSecond()
        }
    }

    val sceneCaption = when {
        completed -> "Clip Complete • Ready for Survey Rewards ✓"
        elapsedSeconds >= 4 -> "Scene 3/3: Instant UPI & Gift Card Redemptions"
        elapsedSeconds >= 2 -> "Scene 2/3: Verified Product Highlights (${survey.category})"
        else -> "Scene 1/3: ${survey.providerName} Sponsored Preview"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("survey_video_player_card"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (completed) Color(0xFF10B981) else RewardPePrimary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF17132E), Color(0xFF311068), RewardPePrimary)
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { isPlaying = !isPlaying },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    completed -> Icons.Filled.CheckCircle
                                    isPlaying -> Icons.Filled.Pause
                                    else -> Icons.Filled.PlayArrow
                                },
                                contentDescription = if (isPlaying) "Pause Video" else "Play Video",
                                tint = if (completed) Color(0xFF34D399) else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (completed) "VIDEO VERIFIED" else if (isPlaying) "PLAYING VIDEO AD PREVIEW" else "VIDEO PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (completed) Color(0xFF34D399) else Color(0xFFFDE047)
                        )
                        Text(
                            text = sceneCaption,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                IconButton(onClick = { isMuted = !isMuted }) {
                    Icon(
                        imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (elapsedSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (completed) Color(0xFF34D399) else Color(0xFFFDE047),
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "00:${elapsedSeconds.toString().padStart(2, '0')} / 00:${totalSeconds.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = if (completed) "Watched ✓" else "Auto-playing...",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (completed) Color(0xFF34D399) else Color.White
                )
            }
        }
    }
}
