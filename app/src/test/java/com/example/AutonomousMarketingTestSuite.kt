package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.marketing.AutonomousMarketingEngine
import com.example.domain.marketing.BusinessDirectoryItem
import com.example.domain.marketing.CompetitorInsight
import com.example.domain.marketing.MarketingContentItem
import com.example.domain.marketing.MarketingStep
import com.example.domain.marketing.MarketingStepStatus
import com.example.domain.marketing.MarketingStepType
import com.example.domain.marketing.MarketingStrategyData
import com.example.domain.marketing.MarketingTaskState
import com.example.domain.marketing.MarketingTaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutonomousMarketingTestSuite {

    @Test
    fun testMarketingIntentDetection_standardPrompts() {
        val prompt1 = "Start marketing for my company."
        val prompt2 = "Find 100 business directories for my software company."
        val prompt3 = "Research my competitors and create a marketing strategy."
        val prompt4 = "Promote my services across suitable platforms."

        assertTrue("Prompt 1 should be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(prompt1))
        assertTrue("Prompt 2 should be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(prompt2))
        assertTrue("Prompt 3 should be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(prompt3))
        assertTrue("Prompt 4 should be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(prompt4))
    }

    @Test
    fun testMarketingIntentDetection_hindiAndHinglishPrompts() {
        val hindi1 = "meri company ke liye marketing shuru karo"
        val hindi2 = "business promote karo aur leads lao"
        val hindi3 = "competitor analyze karke marketing strategy banao"

        assertTrue("Hindi 1 should be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(hindi1))
        assertTrue("Hindi 2 should be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(hindi2))
        assertTrue("Hindi 3 should be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(hindi3))
    }

    @Test
    fun testMarketingIntentDetection_nonMarketingPrompts() {
        val nonMarketing1 = "Explain quantum computing in simple terms."
        val nonMarketing2 = "Write a python function to sort an array."
        val nonMarketing3 = "What is the capital of France?"

        assertFalse("General question should not be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(nonMarketing1))
        assertFalse("Coding question should not be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(nonMarketing2))
        assertFalse("Trivia question should not be detected as marketing", AutonomousMarketingEngine.isMarketingIntent(nonMarketing3))
    }

    @Test
    fun testExtractCompanyAndGoal() {
        val prompt = "Find 100 business directories for my software company."
        val (company, goal) = AutonomousMarketingEngine.extractCompanyAndGoal(prompt)

        assertNotNull(company)
        assertTrue(goal.contains("Business Directories", ignoreCase = true))

        val prompt2 = "Research my competitors and create a marketing strategy."
        val (_, goal2) = AutonomousMarketingEngine.extractCompanyAndGoal(prompt2)
        assertTrue(goal2.contains("Competitor", ignoreCase = true))
    }

    @Test
    fun testMarketingTaskStateSerialization() {
        val taskId = UUID.randomUUID().toString()
        val step1 = MarketingStep(
            type = MarketingStepType.REQUIREMENTS_ANALYSIS,
            title = "Analyze Requirements",
            description = "Analyzing company offerings",
            status = MarketingStepStatus.COMPLETED
        )
        val step2 = MarketingStep(
            type = MarketingStepType.DIRECTORY_DISCOVERY,
            title = "Discover Directories",
            description = "Finding DA 80+ listings",
            status = MarketingStepStatus.RUNNING
        )

        val strategy = MarketingStrategyData(
            executiveSummary = "High-growth omnichannel digital campaign.",
            targetAudience = "Founders and tech executives",
            valueProposition = "Fastest AI-driven solutions",
            recommendedChannels = listOf("LinkedIn", "Google Business", "Clutch"),
            budgetAllocation = "70% Organic / 30% Outreach",
            competitiveAdvantage = "24/7 autonomous marketing engine",
            targetKeywords = listOf("best AI tools 2026", "growth platform"),
            kpiGoals = listOf("100+ directory citations", "50% lead lift")
        )

        val contentItem = MarketingContentItem(
            type = "SOCIAL_POST",
            platform = "LinkedIn",
            title = "Thought Leadership Post",
            body = "We are transforming autonomous business marketing.",
            callToAction = "Learn More",
            targetUrl = "https://aetherai.pro"
        )

        val state = MarketingTaskState(
            taskId = taskId,
            conversationId = "conv_123",
            companyName = "Aether Tech",
            goalDescription = "Directory discovery and SEO dominance",
            status = MarketingTaskStatus.WAITING_APPROVAL,
            steps = listOf(step1, step2),
            strategy = strategy,
            contentItems = listOf(contentItem),
            requiresUserApproval = true,
            modelId = AutonomousMarketingEngine.PRIMARY_MARKETING_MODEL,
            providerId = AutonomousMarketingEngine.MARKETING_PROVIDER_ID
        )

        val jsonStr = state.toJson()
        assertNotNull(jsonStr)
        assertTrue(jsonStr.contains(taskId))
        assertTrue(jsonStr.contains("Aether Tech"))
        assertTrue(jsonStr.contains("kimi-k2.6"))

        val restored = MarketingTaskState.fromJson(jsonStr)
        assertNotNull(restored)
        assertEquals(taskId, restored?.taskId)
        assertEquals("Novita/moonshotai/kimi-k2.6", restored?.modelId)
        assertEquals("Aether Tech", restored?.companyName)
        assertEquals(2, restored?.steps?.size)
        assertEquals(MarketingStepStatus.COMPLETED, restored?.steps?.get(0)?.status)
        assertEquals(MarketingStepStatus.RUNNING, restored?.steps?.get(1)?.status)
        assertEquals("High-growth omnichannel digital campaign.", restored?.strategy?.executiveSummary)
        assertEquals(1, restored?.contentItems?.size)
        assertTrue(restored?.requiresUserApproval == true)
    }

    @Test
    fun testHumanInTheLoopVerificationChallengeState() {
        val state = MarketingTaskState(
            taskId = "task_auth_test",
            conversationId = "conv_auth",
            companyName = "Test Firm",
            goalDescription = "Directory listing",
            status = MarketingTaskStatus.WAITING_HUMAN_AUTH,
            requiresHumanAuth = true,
            authType = "OTP",
            authPrompt = "Enter 6-digit confirmation code sent to your phone."
        )

        val json = state.toJson()
        val parsed = MarketingTaskState.fromJson(json)

        assertNotNull(parsed)
        assertTrue(parsed?.requiresHumanAuth == true)
        assertEquals("OTP", parsed?.authType)
        assertEquals("Enter 6-digit confirmation code sent to your phone.", parsed?.authPrompt)
        assertEquals(MarketingTaskStatus.WAITING_HUMAN_AUTH, parsed?.status)
    }

    @Test
    fun testPrimaryModelIsKimiK26() {
        assertEquals("Novita/moonshotai/kimi-k2.6", AutonomousMarketingEngine.PRIMARY_MARKETING_MODEL)
        assertEquals("provider_indos", AutonomousMarketingEngine.MARKETING_PROVIDER_ID)
    }
}
