package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthRepository
import com.example.domain.model.QuotaReservationResult
import com.example.domain.model.ServerUserEntitlements
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.firebase.SupabaseServiceRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ServerControlledSubscriptionTestSuite {

    private lateinit var context: Context
    private lateinit var authRepository: AuthRepository
    private lateinit var supabaseRepo: SupabaseServiceRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        authRepository = AuthRepository(context)
        supabaseRepo = SupabaseServiceRepository(context)
    }

    @Test
    fun `test zero client authority - server quota reservation fails closed when backend unavailable or invalid`() = runBlocking {
        // When unconfigured or user id blank, rpcVerifyAndReserveQuota MUST fail closed (allowed = false)
        val result = supabaseRepo.rpcVerifyAndReserveQuota(
            userId = "",
            featureType = "CHAT",
            modelId = "moonshotai/kimi-k2.6",
            requestId = "req_${UUID.randomUUID()}",
            estimatedCredits = 1
        )
        assertFalse("Verification without valid user must fail closed", result.allowed)
        assertNotNull("Must return an error code", result.errorCode)
    }

    @Test
    fun `test server user entitlements model fields and default constraints`() {
        val entitlements = ServerUserEntitlements(
            userId = "usr_test_123",
            planId = "PLUS",
            planName = "Aether Plus",
            subscriptionStatus = "active",
            isExpired = false,
            subscriptionStartAt = "2026-11-01T00:00:00Z",
            subscriptionEndAt = "2026-12-01T00:00:00Z",
            dailyCreditsLimit = 250,
            monthlyCreditsLimit = 7500,
            remainingCredits = 180,
            dailyChatQuota = 250,
            dailyChatUsed = 70,
            imageGenerationQuota = 30,
            imageGenerationUsed = 5,
            videoGenerationQuota = 10,
            videoGenerationUsed = 1,
            webResearchQuota = 100,
            webResearchUsed = 12,
            fileProcessingQuota = 50,
            fileProcessingUsed = 3,
            tokensUsedMonth = 45000,
            monthlyTokenLimit = 2000000,
            maxFileSizeMb = 50,
            allowedModels = listOf("auto", "moonshotai/kimi-k2.6", "openai/gpt-4o", "gemini-2.0-flash"),
            serverTimestamp = System.currentTimeMillis()
        )

        assertEquals("usr_test_123", entitlements.userId)
        assertEquals("PLUS", entitlements.planId)
        assertFalse(entitlements.isExpired)
        assertEquals(180, entitlements.remainingCredits)
        assertEquals(30, entitlements.imageGenerationQuota)
        assertEquals(10, entitlements.videoGenerationQuota)
        assertTrue(entitlements.allowedModels.contains("moonshotai/kimi-k2.6"))
    }

    @Test
    fun `test quota reservation rejection model reflects exhausted limit`() {
        val rejection = QuotaReservationResult(
            allowed = false,
            errorCode = "QUOTA_EXHAUSTED",
            reason = "Daily quota of 50 credits exhausted for plan FREE. Resets at 00:00 UTC.",
            planId = "FREE",
            remainingCredits = 0,
            requestId = "req_exhausted_001",
            status = "rejected"
        )

        assertFalse(rejection.allowed)
        assertEquals("QUOTA_EXHAUSTED", rejection.errorCode)
        assertEquals(0, rejection.remainingCredits)
        assertTrue(rejection.reason?.contains("exhausted") == true)
    }

    @Test
    fun `test server payment verification fails closed with empty parameters`() = runBlocking {
        val verified = supabaseRepo.rpcServerVerifyPaymentAndActivateSubscription(
            userId = "",
            orderId = ""
        )
        assertFalse("Empty order verification must fail closed", verified)
    }

    @Test
    fun `test usage deduction rpc fails closed without valid request id`() = runBlocking {
        val finalized = supabaseRepo.rpcFinalizeUsageDeduction(
            userId = "usr_123",
            requestId = "",
            promptTokens = 100,
            completionTokens = 200,
            creditsCost = 2,
            success = true
        )
        assertFalse("Usage deduction without request ID must fail closed", finalized)
    }

    @Test
    fun `test syncAuthoritativeSubscriptionFromServer fails gracefully when unauthenticated`() = runBlocking {
        authRepository.logout()
        val result = authRepository.syncAuthoritativeSubscriptionFromServer()
        assertTrue(result.isFailure)
    }
}
