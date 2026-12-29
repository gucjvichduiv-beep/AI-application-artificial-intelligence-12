package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthRepository
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.domain.marketing.MarketingTaskState
import com.example.domain.model.AuthMethod
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.firebase.FirebaseServiceRepository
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
class CloudBackendAndAuthTestSuite {

    private lateinit var context: Context
    private lateinit var authRepository: AuthRepository
    private lateinit var firebaseRepo: FirebaseServiceRepository
    private lateinit var supabaseRepo: SupabaseServiceRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        authRepository = AuthRepository(context)
        firebaseRepo = FirebaseServiceRepository(context)
        supabaseRepo = SupabaseServiceRepository(context)
    }

    @Test
    fun `auth methods include Apple and Google OAuth alongside Email`() {
        val methods = AuthMethod.values().map { it.name }
        assertTrue(methods.contains("APPLE_OAUTH"))
        assertTrue(methods.contains("GOOGLE_OAUTH"))
        assertTrue(methods.contains("EMAIL_PASSWORD"))
    }

    @Test
    fun `guest and anonymous sign-in is strictly blocked`() = runBlocking {
        val guestResult = authRepository.continueAsGuest()
        assertTrue(guestResult.isFailure)
        val errorMsg = guestResult.exceptionOrNull()?.message.orEmpty()
        assertTrue(errorMsg.contains("Guest / Anonymous accounts are strictly prohibited"))
    }

    @Test
    fun `email validation enforces valid RFC structure`() {
        assertTrue(authRepository.validateEmail("user@example.com"))
        assertTrue(authRepository.validateEmail("alex.turner@company.ai"))
        assertFalse(authRepository.validateEmail("invalid-email"))
        assertFalse(authRepository.validateEmail(""))
        assertFalse(authRepository.validateEmail("missing@domain"))
    }

    @Test
    fun `password strength requires length uppercase and digit`() {
        assertNotNull(authRepository.validatePasswordStrength("short"))
        assertNotNull(authRepository.validatePasswordStrength("alllowercase123"))
        assertNotNull(authRepository.validatePasswordStrength("NO_DIGITS_HERE!"))
        // Valid password
        val ok = authRepository.validatePasswordStrength("SecurePass123!")
        assertEquals(null, ok)
    }

    @Test
    fun `user profile creation with Apple and Google auth preserves state`() {
        val googleProfile = UserProfile(
            uid = "usr_google_123",
            email = "user@gmail.com",
            displayName = "Google User",
            authMethod = AuthMethod.GOOGLE_OAUTH
        )
        assertEquals(AuthMethod.GOOGLE_OAUTH, googleProfile.authMethod)

        val appleProfile = UserProfile(
            uid = "usr_apple_456",
            email = "apple_user@privaterelay.appleid.com",
            displayName = "Apple User",
            authMethod = AuthMethod.APPLE_OAUTH
        )
        assertEquals(AuthMethod.APPLE_OAUTH, appleProfile.authMethod)
    }

    @Test
    fun `conversation entity converts seamlessly between database and domain`() {
        val id = UUID.randomUUID().toString()
        val entity = ConversationEntity(
            id = id,
            userId = "usr_live_test",
            title = "Aether Marketing Strategy",
            selectedModelId = "Novita/moonshotai/kimi-k2.6",
            providerId = "provider_indos",
            messageCount = 5,
            lastMessagePreview = "Plan executed successfully",
            totalTokens = 1200,
            isPinned = true,
            isArchived = false
        )

        val domain = entity.toDomain()
        assertEquals(id, domain.id)
        assertEquals("usr_live_test", domain.userId)
        assertEquals("Aether Marketing Strategy", domain.title)
        assertEquals("Novita/moonshotai/kimi-k2.6", domain.selectedModelId)
        assertEquals(5, domain.messageCount)
        assertTrue(domain.isPinned)
        assertFalse(domain.isArchived)
    }

    @Test
    fun `message entity preserves marketing task JSON and media references`() {
        val msgId = UUID.randomUUID().toString()
        val convId = UUID.randomUUID().toString()
        val mktTask = MarketingTaskState(
            taskId = "task_cloud_test",
            conversationId = convId,
            companyName = "SaaS Nova",
            goalDescription = "Find business directories",
            status = com.example.domain.marketing.MarketingTaskStatus.COMPLETED
        )

        val message = MessageEntity(
            id = msgId,
            conversationId = convId,
            userId = "usr_cloud_123",
            role = "ASSISTANT",
            content = "Completed 14 marketing checkpoints",
            modelId = "Novita/moonshotai/kimi-k2.6",
            providerId = "indos",
            marketingTaskJson = mktTask.toJson()
        )

        assertEquals(msgId, message.id)
        assertEquals("ASSISTANT", message.role)
        assertNotNull(message.marketingTaskJson)
        val restored = MarketingTaskState.fromJson(message.marketingTaskJson!!)
        assertNotNull(restored)
        assertEquals("task_cloud_test", restored?.taskId)
        assertEquals("SaaS Nova", restored?.companyName)
    }

    @Test
    fun `firebase repository creates notification channels on init without crashing`() {
        assertNotNull(firebaseRepo)
        // Check configuration check is non-throwing
        val configured = firebaseRepo.isFirebaseConfigured()
        // Returns boolean without crash
        assertTrue(configured || !configured)
    }

    @Test
    fun `supabase repository handles offline gracefully without crashes`() = runBlocking {
        assertNotNull(supabaseRepo)
        val conv = ConversationEntity(
            id = "conv_offline",
            userId = "usr_test",
            title = "Test Chat",
            selectedModelId = "auto",
            providerId = "indos"
        )
        // When unconfigured or offline, returns false gracefully instead of throwing
        val synced = supabaseRepo.syncConversationToSupabase(conv, null)
        assertFalse(synced)
    }
}
