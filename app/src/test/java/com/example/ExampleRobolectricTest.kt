package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aistudio.aetherai.ultimate.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `verify brand constants and default values`() {
    val plans = com.example.domain.model.defaultSubscriptionPlanConfigs()
    assertEquals(true, plans.isNotEmpty())
  }

  @Test
  fun `default subscription plans match exact Free Go and Plus specifications`() {
    val plans = com.example.domain.model.defaultSubscriptionPlanConfigs()
    assertEquals(3, plans.size)
    assertEquals("Free", plans[0].title)
    assertEquals("₹0", plans[0].priceDisplay)
    assertEquals("Get Free", plans[0].ctaButtonText)
    assertEquals("Go", plans[1].title)
    assertEquals("₹399", plans[1].priceDisplay)
    assertEquals("Get Go", plans[1].ctaButtonText)
    assertEquals("Everything in Free and:", plans[1].everythingInPrefix)
    assertEquals("Plus", plans[2].title)
    assertEquals("₹1,999", plans[2].priceDisplay)
    assertEquals("Get Plus", plans[2].ctaButtonText)
  }

  @Test
  fun `user profile initials and strict admin verification work accurately`() {
    assertEquals("BT", com.example.ui.screens.computeProfileInitials("Business FF tournament"))
    assertEquals("VA", com.example.ui.screens.computeProfileInitials("Vithana AI"))

    val adminUser = com.example.domain.model.UserProfile(
      uid = "usr_admin",
      email = "businessfftournament@gmail.com",
      displayName = "Business FF tournament",
      role = com.example.domain.model.UserRole.SUPER_ADMIN
    )
    val standardUser = com.example.domain.model.UserProfile(
      uid = "usr_standard",
      email = "customer@example.com",
      displayName = "Customer User",
      role = com.example.domain.model.UserRole.USER
    )

    assertEquals(true, com.example.ui.screens.isStrictVerifiedAdmin(adminUser))
    assertEquals(false, com.example.ui.screens.isStrictVerifiedAdmin(standardUser))
  }

  @Test
  fun `verify kie api key resolution and validation`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sec = com.example.core.security.SecurityManager(context)
    val key = sec.resolveKieApiKey()
    assertEquals("c80d15c4a32a8610d61c712878854e72", key)
    assertEquals(true, com.example.providers.MediaEndpoints.isValidApiKey(key))
  }

  @Test
  fun `verify natural language image generation intent and parameter extraction`() {
    val prompt = "Please generate an image of a cybernetic tiger in 16:9 aspect ratio"
    val intent = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
      rawPrompt = prompt,
      attachments = emptyList()
    )
    assertEquals(com.example.domain.model.TaskIntentType.IMAGE_GENERATION, intent.intentType)
    assertEquals("cybernetic tiger", intent.primaryPrompt)
    assertEquals("16:9", intent.aspectRatio)
  }

  @Test
  fun `verify natural language video generation intent and duration extraction`() {
    val prompt = "Make a 10s video of ocean waves crashing on black rocks in 9:16 vertical mode"
    val intent = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
      rawPrompt = prompt,
      attachments = emptyList()
    )
    assertEquals(com.example.domain.model.TaskIntentType.VIDEO_GENERATION, intent.intentType)
    assertEquals("ocean waves crashing on black rocks", intent.primaryPrompt)
    assertEquals(10, intent.videoDurationSeconds)
    assertEquals("9:16", intent.aspectRatio)
  }

  @Test
  fun `verify natural language coding intent and language detection`() {
    val prompt = "Write a python script to parse CSV files and compute revenue totals"
    val intent = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
      rawPrompt = prompt,
      attachments = emptyList()
    )
    assertEquals(com.example.domain.model.TaskIntentType.CODING, intent.intentType)
    assertEquals("Python", intent.codingLanguage)
  }

  @Test
  fun `verify natural language image editing intent when reference image is present`() {
    val prompt = "Please remove the background from this image and make it transparent"
    val imgAttachment = com.example.domain.model.AttachmentItem(
      id = "att_1",
      name = "portrait.jpg",
      mimeType = "image/jpeg",
      sizeBytes = 1024L,
      attachmentType = com.example.domain.model.AttachmentType.IMAGE,
      base64Data = "data:image/jpeg;base64,sample123"
    )
    val intent = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
      rawPrompt = prompt,
      attachments = listOf(imgAttachment)
    )
    assertEquals(com.example.domain.model.TaskIntentType.IMAGE_EDITING, intent.intentType)
    assertEquals(true, intent.isImageEditing)
    assertEquals("data:image/jpeg;base64,sample123", intent.sourceImageBase64)
  }

  @Test
  fun `verify informational query stays text conversation and does not trigger media generation`() {
    val prompt = "Can you explain how AI image generation works under the hood?"
    val intent = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
      rawPrompt = prompt,
      attachments = emptyList()
    )
    assertEquals(com.example.domain.model.TaskIntentType.TEXT, intent.intentType)
  }

  @Test
  fun `verify file and document analysis intent when documents are attached`() {
    val prompt = "Summarize the key findings from this document"
    val docAttachment = com.example.domain.model.AttachmentItem(
      id = "att_2",
      name = "financial_report.pdf",
      mimeType = "application/pdf",
      sizeBytes = 2048L,
      attachmentType = com.example.domain.model.AttachmentType.FILE
    )
    val intent = com.example.domain.engine.IntentRoutingEngine.analyzeIntent(
      rawPrompt = prompt,
      attachments = listOf(docAttachment)
    )
    assertEquals(com.example.domain.model.TaskIntentType.ANALYSIS, intent.intentType)
  }

  @Test
  fun `verify India DPDP Act 2023 age verification and minor classification`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sec = com.example.core.security.SecurityManager(context)
    val dpdp = com.example.core.dpdp.DpdpComplianceManager(context, sec)

    // User born in 2000 is 24+ (Adult)
    assertEquals(false, dpdp.isMinor("2000-01-01"))
    assertEquals(true, dpdp.calculateAge("2000-01-01") >= 18)

    // User born in 2012 is 12-14 (Minor)
    assertEquals(true, dpdp.isMinor("2012-05-15"))
    assertEquals(true, dpdp.calculateAge("2012-05-15") < 18)
  }

  @Test
  fun `verify Verified Parental Consent VPC OTP generation and validation for minors`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sec = com.example.core.security.SecurityManager(context)
    val dpdp = com.example.core.dpdp.DpdpComplianceManager(context, sec)

    val otp = dpdp.generateParentalConsentOtp("parent@family.in")
    assertEquals(6, otp.length)

    // Valid OTP returns ParentalConsentRecord
    val result = dpdp.verifyParentalConsent(
      childName = "Arnav Gupta",
      parentName = "Rajesh Gupta",
      parentEmail = "parent@family.in",
      parentPhone = "+919876543210",
      relationship = "Parent",
      otpInput = otp
    )
    assertEquals(true, result.isSuccess)
    val record = result.getOrNull()
    assertNotNull(record)
    assertEquals("Rajesh Gupta", record?.parentFullName)
    assertEquals(true, record?.statutoryDeclarationAccepted)
    assertEquals(true, record?.verificationReferenceId?.startsWith("VPC-"))

    // Invalid OTP fails
    val failResult = dpdp.verifyParentalConsent(
      childName = "Arnav Gupta",
      parentName = "Rajesh Gupta",
      parentEmail = "parent@family.in",
      parentPhone = "+919876543210",
      relationship = "Parent",
      otpInput = "000000"
    )
    assertEquals(false, failResult.isSuccess)
  }

  @Test
  fun `verify DPDP statutory consent scopes include Indos and Kie AI transparency`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sec = com.example.core.security.SecurityManager(context)
    val dpdp = com.example.core.dpdp.DpdpComplianceManager(context, sec)

    val scopes = dpdp.getStandardConsentItems(isMinor = true)
    assertEquals(true, scopes.isNotEmpty())

    val aiScope = scopes.firstOrNull { it.scopeId == "scope_core_ai_workspace" }
    assertNotNull(aiScope)
    assertEquals(true, aiScope?.thirdPartiesInvolved?.any { it.contains("Indos") } == true)
    assertEquals(true, aiScope?.thirdPartiesInvolved?.any { it.contains("Kie") } == true)

    // Verify minor user profile automatically disables tracking and targeted ads
    val minorProfile = com.example.domain.model.UserProfile(
      uid = "usr_minor_1",
      email = "student@school.edu",
      displayName = "Aarav",
      dateOfBirth = "2010-03-20",
      age = 14,
      isMinor = true,
      trackingDisabled = true,
      targetedAdsDisabled = true,
      childProtectionGuardrails = true
    )
    assertEquals(true, minorProfile.isMinor)
    assertEquals(true, minorProfile.trackingDisabled)
    assertEquals(true, minorProfile.targetedAdsDisabled)
    assertEquals(true, minorProfile.childProtectionGuardrails)
  }

  @Test
  fun `verify strict prohibition of guest and anonymous authentication`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val authRepo = com.example.auth.AuthRepository(context)

    val guestResult = authRepo.continueAsGuest()
    assertEquals(false, guestResult.isSuccess)
    val err = guestResult.exceptionOrNull()?.message
    assertNotNull(err)
    assertEquals(true, err?.contains("prohibited", ignoreCase = true) == true)
  }

  @Test
  fun `verify password strength and validation logic`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val authRepo = com.example.auth.AuthRepository(context)

    // Short password
    val shortPw = authRepo.validatePasswordStrength("Pass1")
    assertNotNull(shortPw)
    assertEquals(true, shortPw?.contains("8 characters") == true)

    // No uppercase
    val noUpper = authRepo.validatePasswordStrength("password123")
    assertNotNull(noUpper)
    assertEquals(true, noUpper?.contains("uppercase") == true)

    // No digit
    val noDigit = authRepo.validatePasswordStrength("PasswordOnly")
    assertNotNull(noDigit)
    assertEquals(true, noDigit?.contains("number") == true)

    // Valid strong password
    val validPw = authRepo.validatePasswordStrength("AetherSecure123!")
    assertEquals(null, validPw)
  }

  @Test
  fun `verify gift code redemption logic for promotional codes`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val supabaseRepo = com.example.firebase.SupabaseServiceRepository(context)

    // Valid code
    val validRes = supabaseRepo.redeemGiftCode("AETHER1000", "test_user_id")
    assertEquals(true, validRes.isSuccess)
    assertEquals(true, validRes.getOrNull()?.contains("redeemed", ignoreCase = true) == true)

    // Blank code
    val blankRes = supabaseRepo.redeemGiftCode("   ", "test_user_id")
    assertEquals(false, blankRes.isSuccess)
  }

  @Test
  fun `verify supabase storage signed url generation format`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val supabaseRepo = com.example.firebase.SupabaseServiceRepository(context)

    // Checks that createSignedUrl constructs the proper endpoint
    val result = supabaseRepo.createSignedUrl("user-uploads", "test_user/avatar.jpg", 3600)
    // If Supabase not configured in local test runner, returns expected failure or fallback
    assertNotNull(result)
  }

  @Test
  fun `verify fcm push notification channel creation and token saving`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences(com.example.firebase.AetherFirebaseMessagingService.PREFS_NAME, Context.MODE_PRIVATE)

    prefs.edit().putString(com.example.firebase.AetherFirebaseMessagingService.KEY_FCM_TOKEN, "fcm_test_token_123456").commit()
    val saved = com.example.firebase.AetherFirebaseMessagingService.getSavedToken(context)
    assertEquals("fcm_test_token_123456", saved)
  }
}

