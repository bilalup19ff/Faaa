package com.example.data.repository

import com.example.data.model.DemoQuestion
import com.example.data.model.SurveyItem
import com.example.data.model.SurveyProviderInfo

object DemoSurveyCatalog {
    val providers: List<SurveyProviderInfo> = listOf(
        SurveyProviderInfo(
            id = "bitlabs",
            name = "BitLabs",
            subtitle = "High-paying consumer insights",
            availabilityLabel = "Demo Mode • API key not set",
            estimatedRewardRange = "150 - 850 Coins",
            accentHex = 0xFF7028D9,
            apiConfigured = false
        ),
        SurveyProviderInfo(
            id = "cpx_research",
            name = "CPX Research",
            subtitle = "Quick daily opinion polls",
            availabilityLabel = "Demo Mode • API key not set",
            estimatedRewardRange = "100 - 600 Coins",
            accentHex = 0xFF9333EA,
            apiConfigured = false
        ),
        SurveyProviderInfo(
            id = "theorem_reach",
            name = "TheoremReach",
            subtitle = "Instant match & partial rewards",
            availabilityLabel = "Demo Mode • API key not set",
            estimatedRewardRange = "120 - 700 Coins",
            accentHex = 0xFF6366F1,
            apiConfigured = false
        ),
        SurveyProviderInfo(
            id = "offerwall",
            name = "RewardPe Offerwall",
            subtitle = "Featured brand studies & tasks",
            availabilityLabel = "Demo Mode • Verified preview",
            estimatedRewardRange = "200 - 1,200 Coins",
            accentHex = 0xFFF59E0B,
            apiConfigured = false
        )
    )

    val demoSurveys: List<SurveyItem> = listOf(
        SurveyItem(
            id = "demo_bitlabs_shopping",
            title = "Online Shopping & UPI Habits 2026",
            description = "Share how you compare prices, use UPI apps, and shop online across India. Clearly labeled demo survey.",
            providerName = "BitLabs",
            providerType = "BitLabs",
            rewardCoins = 450L,
            estimatedMinutes = 4L,
            rating = 4.8,
            difficulty = "Easy",
            category = "Fintech",
            surveyUrl = null,
            matchScore = null,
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
            rewardCoins = 320L,
            estimatedMinutes = 3L,
            rating = 4.6,
            difficulty = "Easy",
            category = "Media",
            surveyUrl = null,
            matchScore = null,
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
            rewardCoins = 680L,
            estimatedMinutes = 7L,
            rating = 4.9,
            difficulty = "Medium",
            category = "Technology",
            surveyUrl = null,
            matchScore = null,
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
            rewardCoins = 800L,
            estimatedMinutes = 8L,
            rating = 4.7,
            difficulty = "Medium",
            category = "Lifestyle",
            surveyUrl = null,
            matchScore = null,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_direct_wellness",
            title = "Daily Wellness & Fitness Tracker Pulse",
            description = "A fast 2-minute check on sleep habits, hydration reminders, and step tracking apps.",
            providerName = "RewardPe Demo",
            providerType = "RewardPe Demo",
            rewardCoins = 200L,
            estimatedMinutes = 2L,
            rating = 4.5,
            difficulty = "Easy",
            category = "Health",
            surveyUrl = null,
            matchScore = null,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        ),
        SurveyItem(
            id = "demo_bitlabs_banking",
            title = "Digital Banking & Rewards Card Feedback",
            description = "In-depth feedback on cashback cards, savings goals, and mobile banking security.",
            providerName = "BitLabs",
            providerType = "BitLabs",
            rewardCoins = 950L,
            estimatedMinutes = 10L,
            rating = 4.9,
            difficulty = "Hard",
            category = "Finance",
            surveyUrl = null,
            matchScore = null,
            active = true,
            demoSurvey = true,
            questionsCount = 4L
        )
    )

    fun questionsForSurvey(survey: SurveyItem): List<DemoQuestion> {
        return listOf(
            DemoQuestion(
                id = "q1",
                prompt = "How often do you engage with ${survey.category.lowercase()} apps or services each week?",
                options = listOf("Daily", "3-4 times a week", "Once a week", "Rarely")
            ),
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
                prompt = "How likely are you to recommend top-rated ${survey.category.lowercase()} brands to friends?",
                options = listOf("Very Likely", "Somewhat Likely", "Neutral", "Unlikely")
            )
        )
    }
}
