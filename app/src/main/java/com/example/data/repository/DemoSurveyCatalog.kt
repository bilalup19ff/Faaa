package com.example.data.repository

import com.example.data.model.DemoQuestion
import com.example.data.model.SurveyItem
import com.example.data.model.SurveyProviderInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MiniGameInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val maxRewardCoins: Long,
    val durationLabel: String,
    val accentHex: Long
)

data class PlayStoreGameInfo(
    val id: String,
    val title: String,
    val genre: String,
    val subtitle: String,
    val packageName: String,
    val rewardCoins: Long,
    val playTimeLabel: String,
    val accentHex: Long
) {
    val trackingKey: String get() = "play_$id"
}

enum class MissionDestination {
    DAILY_BONUS,
    SPIN_SCRATCH,
    SURVEYS,
    MINI_GAMES,
    PLAY_STORE_GAMES
}

data class DailyMissionInfo(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Long,
    val targetCount: Int,
    val accentHex: Long,
    val destination: MissionDestination
)

object DemoSurveyCatalog {
    val dailyMissions: List<DailyMissionInfo> = listOf(
        DailyMissionInfo(
            id = "mission_checkin",
            title = "Daily Bonus Check-In",
            description = "Claim your +50 Coins Daily Bonus check-in today",
            rewardCoins = 15L,
            targetCount = 1,
            accentHex = 0xFF7028D9,
            destination = MissionDestination.DAILY_BONUS
        ),
        DailyMissionInfo(
            id = "mission_spin",
            title = "Lucky Spin Explorer",
            description = "Spin the Lucky Spin Wheel 1 time today",
            rewardCoins = 15L,
            targetCount = 1,
            accentHex = 0xFF9333EA,
            destination = MissionDestination.SPIN_SCRATCH
        ),
        DailyMissionInfo(
            id = "mission_scratch",
            title = "Scratch Card Hunter",
            description = "Scratch today's Daily Scratch Card to reveal coins",
            rewardCoins = 15L,
            targetCount = 1,
            accentHex = 0xFFF59E0B,
            destination = MissionDestination.SPIN_SCRATCH
        ),
        DailyMissionInfo(
            id = "mission_survey_1",
            title = "First Opinion Task",
            description = "Complete 1 survey or daily poll today",
            rewardCoins = 25L,
            targetCount = 1,
            accentHex = 0xFF0EA5E9,
            destination = MissionDestination.SURVEYS
        ),
        DailyMissionInfo(
            id = "mission_survey_2",
            title = "Survey Streak Pro",
            description = "Complete 2 surveys today for extra bonus coins",
            rewardCoins = 40L,
            targetCount = 2,
            accentHex = 0xFF059669,
            destination = MissionDestination.SURVEYS
        ),
        DailyMissionInfo(
            id = "mission_survey_3",
            title = "Top Researcher Goal",
            description = "Complete 3 surveys in a single day",
            rewardCoins = 60L,
            targetCount = 3,
            accentHex = 0xFFDB2777,
            destination = MissionDestination.SURVEYS
        ),
        DailyMissionInfo(
            id = "mission_minigame",
            title = "Arcade Mini-Gamer",
            description = "Play 1 instant arcade mini-game today",
            rewardCoins = 20L,
            targetCount = 1,
            accentHex = 0xFF6366F1,
            destination = MissionDestination.MINI_GAMES
        ),
        DailyMissionInfo(
            id = "mission_playstore",
            title = "Play Store Gamer",
            description = "Install & play 1 Google Play Store game today",
            rewardCoins = 30L,
            targetCount = 1,
            accentHex = 0xFF10B981,
            destination = MissionDestination.PLAY_STORE_GAMES
        ),
        DailyMissionInfo(
            id = "mission_games_2",
            title = "Gaming Champion",
            description = "Claim rewards from any 2 games today",
            rewardCoins = 45L,
            targetCount = 2,
            accentHex = 0xFFF97316,
            destination = MissionDestination.MINI_GAMES
        ),
        DailyMissionInfo(
            id = "mission_milestone",
            title = "Daily Master Legend",
            description = "Complete 5 total earning tasks (surveys, games or bonuses) today",
            rewardCoins = 75L,
            targetCount = 5,
            accentHex = 0xFF7C3AED,
            destination = MissionDestination.SURVEYS
        )
    )

    val playStoreGames: List<PlayStoreGameInfo> = listOf(
        PlayStoreGameInfo(
            id = "ludo_king",
            title = "Ludo King",
            genre = "Board • Multiplayer",
            subtitle = "Download / open from Play Store & play 1 quick match",
            packageName = "com.ludo.king",
            rewardCoins = 25L,
            playTimeLabel = "Play 25s+ • +25 Coins",
            accentHex = 0xFF0EA5E9
        ),
        PlayStoreGameInfo(
            id = "subway_surfers",
            title = "Subway Surfers",
            genre = "Arcade • Runner",
            subtitle = "Download / open on Play Store & complete 1 run",
            packageName = "com.kiloo.subwaysurf",
            rewardCoins = 20L,
            playTimeLabel = "Play 25s+ • +20 Coins",
            accentHex = 0xFF10B981
        ),
        PlayStoreGameInfo(
            id = "eight_ball_pool",
            title = "8 Ball Pool",
            genre = "Sports • Billiards",
            subtitle = "Install or open via Play Store & play 1 table round",
            packageName = "com.miniclip.eightballpool",
            rewardCoins = 30L,
            playTimeLabel = "Play 25s+ • +30 Coins",
            accentHex = 0xFF6366F1
        ),
        PlayStoreGameInfo(
            id = "candy_crush",
            title = "Candy Crush Saga",
            genre = "Puzzle • Casual",
            subtitle = "Download from Google Play & play 1 puzzle level",
            packageName = "com.king.candycrushsaga",
            rewardCoins = 15L,
            playTimeLabel = "Play 25s+ • +15 Coins",
            accentHex = 0xFFEC4899
        ),
        PlayStoreGameInfo(
            id = "free_fire_max",
            title = "Free Fire MAX",
            genre = "Action • Battle",
            subtitle = "Download / launch from Play Store & play 1 match",
            packageName = "com.dts.freefiremax",
            rewardCoins = 35L,
            playTimeLabel = "Play 25s+ • +35 Coins",
            accentHex = 0xFFF59E0B
        ),
        PlayStoreGameInfo(
            id = "hill_climb_racing",
            title = "Hill Climb Racing",
            genre = "Racing • Offline",
            subtitle = "Download via Play Store & drive 1 hill stage",
            packageName = "com.fingersoft.hillclimb",
            rewardCoins = 20L,
            playTimeLabel = "Play 25s+ • +20 Coins",
            accentHex = 0xFF7028D9
        ),
        PlayStoreGameInfo(
            id = "carrom_pool",
            title = "Carrom Pool: Disc Game",
            genre = "Board • Arcade",
            subtitle = "Download from Google Play & pot discs in 1 quick match",
            packageName = "com.miniclip.carrom",
            rewardCoins = 25L,
            playTimeLabel = "Play 25s+ • +25 Coins",
            accentHex = 0xFF14B8A6
        ),
        PlayStoreGameInfo(
            id = "temple_run_2",
            title = "Temple Run 2",
            genre = "Action • Runner",
            subtitle = "Install from Google Play Store & complete 1 escape run",
            packageName = "com.imangi.templerun2",
            rewardCoins = 20L,
            playTimeLabel = "Play 25s+ • +20 Coins",
            accentHex = 0xFFF97316
        )
    )

    val miniGames: List<MiniGameInfo> = listOf(
        MiniGameInfo(
            id = "coin_rush",
            title = "Coin Catcher Blitz",
            subtitle = "Tap golden coins & gems in 15s, dodge bombs!",
            maxRewardCoins = 25L,
            durationLabel = "15 sec • Reflex",
            accentHex = 0xFF7028D9
        ),
        MiniGameInfo(
            id = "math_blitz",
            title = "Brain Math Sprint",
            subtitle = "Solve 5 rapid math challenges to win coins",
            maxRewardCoins = 20L,
            durationLabel = "30 sec • Quiz",
            accentHex = 0xFF9333EA
        ),
        MiniGameInfo(
            id = "memory_match",
            title = "Reward Memory Flip",
            subtitle = "Match all 6 reward pairs in minimum moves",
            maxRewardCoins = 30L,
            durationLabel = "45 sec • Puzzle",
            accentHex = 0xFF0EA5E9
        )
    )

    val providers: List<SurveyProviderInfo> = listOf(
        SurveyProviderInfo(
            id = "bitlabs",
            name = "BitLabs",
            subtitle = "High-paying consumer insights",
            availabilityLabel = "Demo Mode • API key not set",
            estimatedRewardRange = "35 - 95 Coins",
            accentHex = 0xFF7028D9,
            apiConfigured = false
        ),
        SurveyProviderInfo(
            id = "cpx_research",
            name = "CPX Research",
            subtitle = "Quick daily opinion polls",
            availabilityLabel = "Demo Mode • API key not set",
            estimatedRewardRange = "25 - 45 Coins",
            accentHex = 0xFF9333EA,
            apiConfigured = false
        ),
        SurveyProviderInfo(
            id = "theorem_reach",
            name = "TheoremReach",
            subtitle = "Instant match & partial rewards",
            availabilityLabel = "Demo Mode • API key not set",
            estimatedRewardRange = "30 - 70 Coins",
            accentHex = 0xFF6366F1,
            apiConfigured = false
        ),
        SurveyProviderInfo(
            id = "offerwall",
            name = "RewardPe Offerwall",
            subtitle = "Featured brand studies & tasks",
            availabilityLabel = "Demo Mode • Verified preview",
            estimatedRewardRange = "75 - 110 Coins",
            accentHex = 0xFFF59E0B,
            apiConfigured = false
        )
    )

    fun todaySurveyDateKey(): String =
        SimpleDateFormat("yyyy_MM_dd", Locale.US).format(Date())

    fun dailySurveysForToday(dateKey: String = todaySurveyDateKey()): List<SurveyItem> = listOf(
        SurveyItem(
            id = "demo_daily_shopping_$dateKey",
            title = "Daily Shopping & UPI Cashback Pulse",
            description = "Today's quick daily check-in on online shopping deals, UPI scan rewards & wallet offers.",
            providerName = "BitLabs",
            providerType = "BitLabs",
            rewardCoins = 35L,
            estimatedMinutes = 3L,
            rating = 4.9,
            difficulty = "Easy",
            category = "Fintech",
            surveyUrl = null,
            matchScore = 97L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_daily_video_$dateKey",
            title = "Daily Video Poll: New App & Ad Spotlight",
            description = "Watch today's 10-second spotlight video clip and share quick feedback to earn daily coins.",
            providerName = "CPX Research",
            providerType = "CPX Research",
            rewardCoins = 45L,
            estimatedMinutes = 3L,
            rating = 4.9,
            difficulty = "Easy",
            category = "Video Ad",
            surveyUrl = null,
            matchScore = 96L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_daily_tech_$dateKey",
            title = "Daily Mobile & Entertainment Check-In",
            description = "Today's short survey on mobile apps, gaming habits, and digital subscriptions.",
            providerName = "TheoremReach",
            providerType = "TheoremReach",
            rewardCoins = 40L,
            estimatedMinutes = 3L,
            rating = 4.8,
            difficulty = "Easy",
            category = "Technology",
            surveyUrl = null,
            matchScore = 95L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        )
    )

    val demoSurveys: List<SurveyItem> = listOf(
        SurveyItem(
            id = "demo_bitlabs_shopping",
            title = "Online Shopping & UPI Habits 2026",
            description = "Share how you compare prices, use UPI apps, and shop online across India.",
            providerName = "BitLabs",
            providerType = "BitLabs",
            rewardCoins = 35L,
            estimatedMinutes = 4L,
            rating = 4.8,
            difficulty = "Easy",
            category = "Fintech",
            surveyUrl = null,
            matchScore = 92L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_cpx_streaming",
            title = "Mobile Entertainment & OTT Preferences",
            description = "Quick 3-minute poll on video streaming plans, short-form content, and mobile gaming.",
            providerName = "CPX Research",
            providerType = "CPX Research",
            rewardCoins = 25L,
            estimatedMinutes = 3L,
            rating = 4.6,
            difficulty = "Easy",
            category = "Media",
            surveyUrl = null,
            matchScore = 90L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_theorem_smartphone",
            title = "Next-Gen Smartphone Battery & Camera Study",
            description = "Evaluate features that matter most when upgrading your Android device this year.",
            providerName = "TheoremReach",
            providerType = "TheoremReach",
            rewardCoins = 65L,
            estimatedMinutes = 7L,
            rating = 4.9,
            difficulty = "Medium",
            category = "Technology",
            surveyUrl = null,
            matchScore = 93L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_offerwall_food",
            title = "Quick Commerce & Grocery Delivery Study",
            description = "Tell us about 10-minute delivery apps, packaging quality, and weekly grocery budgets.",
            providerName = "RewardPe Offerwall",
            providerType = "Offerwall",
            rewardCoins = 75L,
            estimatedMinutes = 8L,
            rating = 4.7,
            difficulty = "Medium",
            category = "Food",
            surveyUrl = null,
            matchScore = 91L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_video_fintech_ad",
            title = "Video Ad Feedback: Instant UPI AutoPay",
            description = "Watch the 10-second product promo clip inside the survey and rate clarity, trust & cashback appeal.",
            providerName = "BitLabs",
            providerType = "BitLabs",
            rewardCoins = 55L,
            estimatedMinutes = 3L,
            rating = 4.9,
            difficulty = "Easy",
            category = "Video Ad",
            surveyUrl = null,
            matchScore = 96L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_offerwall_credit_score",
            title = "Credit Score Tracking & Zero-Fee UPI Credit",
            description = "Help fintech apps design clearer credit reports, bill reminders, and EMI calculators.",
            providerName = "RewardPe Offerwall",
            providerType = "Offerwall",
            rewardCoins = 110L,
            estimatedMinutes = 9L,
            rating = 4.9,
            difficulty = "Hard",
            category = "Finance",
            surveyUrl = null,
            matchScore = 95L,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        )
    )

    val keptCatalogIds: Set<String> = demoSurveys.map { it.id }.toSet()

    fun isDailySurvey(survey: SurveyItem): Boolean =
        survey.id.startsWith("demo_daily_", ignoreCase = true)

    fun findSurveyById(surveyId: String, dateKey: String = todaySurveyDateKey()): SurveyItem? =
        dailySurveysForToday(dateKey).firstOrNull { it.id == surveyId }
            ?: demoSurveys.firstOrNull { it.id == surveyId }

    fun isVideoSurvey(survey: SurveyItem): Boolean =
        survey.id.contains("video", ignoreCase = true) ||
            survey.category.contains("video", ignoreCase = true) ||
            survey.title.contains("video", ignoreCase = true)

    fun questionsForSurvey(survey: SurveyItem): List<DemoQuestion> {
        if (isVideoSurvey(survey)) {
            return listOf(
                DemoQuestion(
                    id = "q1",
                    prompt = "After watching the video preview, how clear was the main product message?",
                    options = listOf("Crystal Clear & Engaging", "Clear & Informative", "Somewhat Unclear", "Too Fast")
                ),
                DemoQuestion(
                    id = "q2",
                    prompt = "Which part of the video highlight caught your attention most?",
                    options = listOf("Cashback & Offers", "Visuals & Speed", "Trust & Security Badge", "Product Features")
                ),
                DemoQuestion(
                    id = "q3",
                    prompt = "How likely are you to try or search for this brand after watching?",
                    options = listOf("Definitely Will Try", "Likely This Week", "Maybe Later", "Not Interested")
                ),
                DemoQuestion(
                    id = "q4",
                    prompt = "Would you like more rewarded video surveys like this in RewardPe?",
                    options = listOf("Yes, Daily!", "Yes, Twice a Week", "Occasionally", "Prefer Text Polls")
                )
            )
        }
        if (isDailySurvey(survey)) {
            return listOf(
                DemoQuestion(
                    id = "q1",
                    prompt = "Which app category did you use most in the last 24 hours?",
                    options = listOf("UPI & Payments", "Shopping & Grocery", "Entertainment & Video", "Games & Social")
                ),
                DemoQuestion(
                    id = "q2",
                    prompt = "What kind of daily reward offer motivates you most today?",
                    options = listOf("Instant Cashback Coins", "Bonus Spin & Streak", "Gift Voucher Discounts", "Quick 3-Min Polls")
                ),
                DemoQuestion(
                    id = "q3",
                    prompt = "How satisfied are you with mobile app speed and checkout experience today?",
                    options = listOf("Very Satisfied", "Good", "Average", "Needs Improvement")
                ),
                DemoQuestion(
                    id = "q4",
                    prompt = "Would you like fresh Daily Surveys like this unlocked every morning?",
                    options = listOf("Yes, Every Day!", "Yes, 3–5 Times a Week", "Occasionally", "Only High-Reward Ones")
                )
            )
        }
        val cat = survey.category.lowercase()
        val firstPrompt = when (cat) {
            "gaming" -> "How many hours per day do you usually play mobile games?"
            "travel" -> "How often do you book trains, flights, or hotels using mobile apps?"
            "food" -> "How frequently do you order food or groceries through quick-delivery apps?"
            "telecom" -> "Which mobile data plan type do you use most often?"
            "education" -> "What type of online learning content helps you most?"
            "mobility" -> "What is your primary mode of daily commute?"
            else -> "How often do you engage with $cat apps or services each week?"
        }
        val firstOptions = when (cat) {
            "gaming" -> listOf("Under 30 mins", "1-2 hours daily", "2-4 hours daily", "Weekends only")
            "travel" -> listOf("Monthly", "Every 2-3 months", "Once or twice a year", "Rarely")
            "food" -> listOf("Almost daily", "2-3 times a week", "A few times a month", "Rarely")
            "telecom" -> listOf("Prepaid 5G Unlimited", "Monthly Data Pack", "Postpaid Family Plan", "Wi-Fi + Basic Plan")
            "education" -> listOf("Interactive quizzes", "Short video lessons", "Live workshops", "Reading guides")
            "mobility" -> listOf("Two-wheeler / EV", "Metro / Public Transit", "Cab / Auto Apps", "Walking / Car")
            else -> listOf("Daily", "3-4 times a week", "Once a week", "Rarely")
        }
        return listOf(
            DemoQuestion(id = "q1", prompt = firstPrompt, options = firstOptions),
            DemoQuestion(
                id = "q2",
                prompt = "What matters most to you when choosing a product in ${survey.category}?",
                options = listOf("Value & Cashback", "Speed & Convenience", "Security & Trust", "Design & Ease of Use")
            ),
            DemoQuestion(
                id = "q3",
                prompt = "Which payment method do you prefer for digital purchases?",
                options = listOf("UPI (PhonePe / GPay)", "Debit / Credit Card", "Gift Cards & Wallets", "Net Banking")
            ),
            DemoQuestion(
                id = "q4",
                prompt = "How likely are you to recommend top-rated $cat brands to friends?",
                options = listOf("Very Likely", "Somewhat Likely", "Neutral", "Unlikely")
            )
        )
    }
}
