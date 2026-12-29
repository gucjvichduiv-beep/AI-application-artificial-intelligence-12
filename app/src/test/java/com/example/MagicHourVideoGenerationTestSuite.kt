package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.security.SecurityManager
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AIProviderConfig
import com.example.domain.model.ModelCapability
import com.example.domain.model.ProviderType
import com.example.providers.CompatibleRestAIProvider
import com.example.providers.MediaEndpoints
import com.example.providers.ProviderManager
import com.example.providers.network.MagicHourApiClient
import com.example.providers.network.MagicHourApiService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MagicHourVideoGenerationTestSuite {

    private lateinit var context: Context
    private lateinit var securityManager: SecurityManager
    private lateinit var client: MagicHourApiClient

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        securityManager = SecurityManager(context)
        client = MagicHourApiClient(securityManager, context)
    }

    @Test
    fun testMagicHourConfigurationAndConstants() {
        assertEquals("https://api.magichour.ai/", MagicHourApiClient.DEFAULT_BASE_URL)
        assertEquals("video-v2", MagicHourApiClient.MODEL_TEXT_TO_VIDEO)
        assertEquals("image-to-video-v2", MagicHourApiClient.MODEL_IMAGE_TO_VIDEO)
        assertEquals(5, MagicHourApiClient.DEFAULT_DURATION)
    }

    @Test
    fun testProviderTypeMagicHourProperties() {
        val type = ProviderType.MAGIC_HOUR
        assertEquals("Magic Hour AI", type.label)
        assertEquals("https://api.magichour.ai", type.defaultBaseUrl)
        assertEquals("MAGICHOUR_VIDEO", type.defaultRequestFormat)
    }

    @Test
    fun testCuratedMagicHourCatalog() {
        val helper = CompatibleRestAIProvider("provider_magichour", "Magic Hour AI", securityManager)
        val prov = AIProviderConfig("provider_magichour", "Magic Hour AI", ProviderType.MAGIC_HOUR, "https://api.magichour.ai")
        val catalog = helper.curatedMagicHourCatalog(prov)
        
        assertNotNull(catalog)
        assertEquals(2, catalog.size)
        
        val videoV2 = catalog.firstOrNull { it.modelIdentifier == "video-v2" }
        assertNotNull(videoV2)
        assertTrue(videoV2!!.isDefault)
        assertEquals(ModelCapability.VIDEO_GENERATION, videoV2.capability)
        assertEquals("/v1/text-to-video", videoV2.apiEndpoint)

        val i2v = catalog.firstOrNull { it.modelIdentifier == "image-to-video-v2" }
        assertNotNull(i2v)
        assertFalse(i2v!!.isDefault)
        assertEquals("/v1/image-to-video", i2v.apiEndpoint)
    }

    @Test
    fun testProviderManagerRegistersMagicHourAndRouting() {
        val pm = ProviderManager(securityManager, context)
        val provider = pm.providers.value.firstOrNull { it.id == "provider_magichour" }
        assertNotNull(provider)

        val route = pm.routingConfig.value[ModelCapability.VIDEO_GENERATION]
        assertNotNull(route)
        assertEquals("provider_kie", route?.providerId)
        assertEquals("model_provider_kie_seedance_2_5", route?.modelId)
    }

    @Test
    fun testSecurityManagerMagicHourKeyHandling() {
        securityManager.saveMagicHourApiKey("magichour_sk_test_123456789")
        val resolved = securityManager.resolveMagicHourApiKey()
        assertEquals("magichour_sk_test_123456789", resolved)
    }

    @Test
    fun testApiServiceCreation() {
        val service = client.getService()
        assertNotNull(service)
    }
}
