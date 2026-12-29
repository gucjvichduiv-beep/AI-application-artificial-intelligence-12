package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AppDestination
import com.example.domain.model.ChatDensity
import com.example.domain.model.ExternalApiIntegrationConfig
import com.example.domain.model.ModelCapability
import com.example.domain.model.ModelTier
import com.example.domain.model.PluginCategory
import com.example.domain.model.PluginDefinition
import com.example.domain.model.ProviderType
import com.example.domain.model.ShowcaseImageItem
import com.example.domain.model.ShowcaseTapAction
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionPlanConfig
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserRole
import com.example.domain.model.UserStorageQuotaInfo
import com.example.ui.MainViewModel
import com.example.ui.components.AetherBrandHeader
import com.example.ui.components.AetherBrandHero
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val models by viewModel.models.collectAsStateWithLifecycle()
    val isBrainMemoryEnabled by viewModel.isBrainMemoryEnabled.collectAsStateWithLifecycle()
    val userBrainInstruction by viewModel.userBrainInstruction.collectAsStateWithLifecycle()
    val brainMemories by viewModel.brainMemories.collectAsStateWithLifecycle()
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 52.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = { AetherBrandHeader(logoSize = 26.dp, suffix = "Settings") }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 0. Indos API Key Configuration
            item {
                val isIndosConfigured by viewModel.isIndosKeyConfigured.collectAsStateWithLifecycle()
                val maskedKey by viewModel.indosApiKeyMasked.collectAsStateWithLifecycle()
                var apiKeyInput by remember { mutableStateOf("") }
                var showKeyInput by remember { mutableStateOf(false) }

                SettingsSectionCard(title = "🔑 Indos API Connection") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isIndosConfigured) "Indos AI Gateway (Connected)" else "Indos AI Gateway (Key Required)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isIndosConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = if (isIndosConfigured) "Active Key: $maskedKey" else "Please paste your key from indos.tech/keys",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (isIndosConfigured) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = if (isIndosConfigured) "Connected" else "Key Missing",
                            tint = if (isIndosConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }

                    if (showKeyInput || !isIndosConfigured) {
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("Indos API Key (starts with inds_sk_...)") },
                            placeholder = { Text("inds_sk_...") },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            singleLine = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (apiKeyInput.isNotBlank()) {
                                        viewModel.updateIndosApiKey(apiKeyInput)
                                        apiKeyInput = ""
                                        showKeyInput = false
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = apiKeyInput.isNotBlank()
                            ) {
                                Text("Save & Connect Key")
                            }

                            if (isIndosConfigured) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateIndosApiKey("")
                                        apiKeyInput = ""
                                    }
                                ) {
                                    Text("Remove")
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = { showKeyInput = true },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            Text("Change Indos API Key")
                        }
                    }

                    Text(
                        text = "• Required for Image Generation (openai/gpt-image-1), Video Rendering (xai/grok-imagine-video-1.5), and Chat models.\n• Get your API key anytime from indos.tech/keys.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // 1. Appearance Settings
            item {
                SettingsSectionCard(title = "1. Appearance & Theme") {
                    Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Material You Dynamic Colors",
                        subtitle = "Adapt palette to Android 12+ system wallpaper",
                        checked = settings.dynamicColor,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(dynamicColor = enabled) }
                        }
                    )

                    Text(
                        text = "Typography Scale (${String.format(Locale.US, "%.2f", settings.fontScale)}x)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = settings.fontScale,
                        onValueChange = { scale -> viewModel.updateSettings { it.copy(fontScale = scale) } },
                        valueRange = 0.85f..1.25f
                    )

                    Text("Chat Message Density", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChatDensity.entries.forEach { density ->
                            FilterChip(
                                selected = settings.chatDensity == density,
                                onClick = { viewModel.updateSettings { it.copy(chatDensity = density) } },
                                label = { Text(density.label) }
                            )
                        }
                    }
                }
            }

            // 2. Chat Settings
            item {
                SettingsSectionCard(title = "2. Chat & Conversation Behavior") {
                    Text("Default AI Model", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(models, key = { it.id }) { m ->
                            FilterChip(
                                selected = settings.defaultModelId == m.id,
                                onClick = {
                                    viewModel.updateSettings {
                                        it.copy(defaultModelId = m.id, defaultProviderId = m.providerId)
                                    }
                                    viewModel.selectModel(m)
                                },
                                label = { Text(m.displayName) }
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Stream Responses in Real Time",
                        subtitle = "Display SSE token chunks progressively as they arrive",
                        checked = settings.streamingEnabled,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(streamingEnabled = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Auto-Scroll During Generation",
                        subtitle = "Keep newest tokens in view unless scrolled up manually",
                        checked = settings.autoScroll,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(autoScroll = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Show Message Timestamps",
                        subtitle = "Display time and token metrics on chat bubbles",
                        checked = settings.showTimestamps,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(showTimestamps = v) } }
                    )

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "⚡ Low-Cost Smart API Token Engine (सक्रिय)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "• पुरानी भारी फाइलों को दोबारा रिक्वेस्ट में नहीं भेजा जाता (90%+ API कॉस्ट बचत)।\n• स्मार्ट 8-मैसेज स्लाइडिंग हिस्ट्री से टोकन खर्च न्यूनतम रहता है।\n• सिस्टम प्रॉम्प्ट को टोकन-ऑप्टिमाइज़्ड और संक्षिप्त रखा गया है।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. AI Model Generation Parameters
            item {
                SettingsSectionCard(title = "3. AI Generation Parameters") {
                    Text(
                        text = "Temperature: ${String.format(Locale.US, "%.2f", settings.temperature)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = settings.temperature,
                        onValueChange = { temp -> viewModel.updateSettings { it.copy(temperature = temp) } },
                        valueRange = 0.0f..1.5f
                    )
                    Text("Controls output creativity and variance (0.0 = deterministic, 1.5 = creative).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Max Tokens: ${settings.maxOutputTokens}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = settings.maxOutputTokens.toFloat(),
                        onValueChange = { tok -> viewModel.updateSettings { it.copy(maxOutputTokens = tok.toInt()) } },
                        valueRange = 512f..8192f,
                        steps = 15
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text("System Prompt & AI Personality", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = settings.systemPrompt,
                        onValueChange = { prompt -> viewModel.updateSettings { it.copy(systemPrompt = prompt) } },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    SettingsSwitchRow(
                        title = "Global Cross-Chat AI Brain (दिमाग)",
                        subtitle = "All-rounder Bharat & Global human-like intelligence across all chats, websites, and files",
                        checked = isBrainMemoryEnabled,
                        onCheckedChange = { viewModel.setBrainMemoryEnabled(it) }
                    )

                    var brainInstrDraft by remember(userBrainInstruction) { mutableStateOf(userBrainInstruction.take(500)) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Single Custom Brain Instruction (Max 1 Limit)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${brainInstrDraft.length}/500 chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = brainInstrDraft,
                        onValueChange = {
                            val capped = it.take(500)
                            brainInstrDraft = capped
                            viewModel.updateUserBrainInstruction(capped)
                        },
                        label = { Text("Single Custom Brain Directive (Server-Load Optimized)") },
                        placeholder = { Text("Enter 1 unified instruction for your AI Brain (max 500 chars)...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_brain_instruction_input"),
                        minLines = 2,
                        maxLines = 4
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Verified Brain & Locality Memories: ${brainMemories.count { it.isEnabled }}/20 active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { viewModel.resetUserBrainInstructionToDefault() }) {
                            Text("Reset Brain Directive")
                        }
                    }

                    SettingsSwitchRow(
                        title = "Deep Reasoning / Thinking Steps",
                        subtitle = "Allow capable models to emit chain-of-thought blocks before answering",
                        checked = settings.thinkingEnabled,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(thinkingEnabled = v) } }
                    )
                }
            }

            // 4. Notifications & Voice Control
            item {
                val isAutoSpeakTts by viewModel.isAutoSpeakTtsEnabled.collectAsStateWithLifecycle()
                val autoSendVoice by viewModel.autoSendVoiceOnSpeechComplete.collectAsStateWithLifecycle()
                val ttsPresets by viewModel.ttsVoicePresets.collectAsStateWithLifecycle()
                val selectedTtsVoiceId by viewModel.selectedTtsVoiceId.collectAsStateWithLifecycle()

                SettingsSectionCard(title = "4. Audio, Voice & TTS Controls") {
                    SettingsSwitchRow(
                        title = "Automatic TTS Speaking (Auto-Read Aloud)",
                        subtitle = "Default is OFF. When OFF, the assistant never speaks automatically and immediately silences speech.",
                        checked = isAutoSpeakTts,
                        onCheckedChange = { v -> viewModel.toggleAutoSpeakTts(v) }
                    )

                    SettingsSwitchRow(
                        title = "Auto-Send on Voice Pause (Live Call Mode)",
                        subtitle = "Automatically sends your query as soon as you finish speaking, without needing to press the send button.",
                        checked = autoSendVoice,
                        onCheckedChange = { v -> viewModel.toggleAutoSendVoice(v) }
                    )

                    SettingsSwitchRow(
                        title = "Push & System Notifications",
                        subtitle = "Receive AI completion and sync alerts",
                        checked = settings.notificationsEnabled,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(notificationsEnabled = v) } }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "AI Voice Persona Selection",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Choose the voice persona configured by Admin for spoken responses:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ttsPresets.forEach { preset ->
                        val isSelected = preset.id == selectedTtsVoiceId
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = preset.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.testTtsVoicePreview(preset) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Test Voice")
                                    }

                                    if (!isSelected) {
                                        Button(
                                            onClick = { viewModel.selectTtsVoicePreset(preset.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Set Active")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Cloud Sync & Storage Quota Dashboard
            item {
                val storageQuota by viewModel.userStorageQuotaInfo.collectAsStateWithLifecycle()

                SettingsSectionCard(title = "5. Storage Quota & Limits Dashboard") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Plan: ${storageQuota.currentPlanTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", storageQuota.usagePercentage)}% Used",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (storageQuota.usagePercentage / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = if (storageQuota.usagePercentage > 85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )

                            Text(
                                text = "💾 Storage: ${storageQuota.usedMb} MB used / ${storageQuota.monthlyLimitMb} MB total (${storageQuota.remainingMb} MB remaining)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Text("📊 Your Daily & Monthly Quota Remaining:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Files Uploaded Today:", style = MaterialTheme.typography.bodySmall)
                                Text("${storageQuota.dailyUploadsCount} / ${if (storageQuota.dailyUploadsLimit > 0) storageQuota.dailyUploadsLimit else "Unlimited"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Total Uploaded Files:", style = MaterialTheme.typography.bodySmall)
                                Text("${storageQuota.monthlyUploadsCount} files", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Images Generated Today:", style = MaterialTheme.typography.bodySmall)
                                Text("${storageQuota.dailyImagesCount} / ${if (storageQuota.dailyImagesLimit > 0) storageQuota.dailyImagesLimit else "Unlimited"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Videos Generated Today:", style = MaterialTheme.typography.bodySmall)
                                Text("${storageQuota.dailyVideosCount} / ${if (storageQuota.dailyVideosLimit > 0) storageQuota.dailyVideosLimit else "Unlimited"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• Chats Daily Limit:", style = MaterialTheme.typography.bodySmall)
                                Text(if (storageQuota.dailyChatsLimit > 0) "${storageQuota.dailyChatsLimit} msgs" else "Unlimited", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSwitchRow(
                        title = "Cloud Sync via Supabase",
                        subtitle = "Synchronize conversations, settings, and media to your cloud account",
                        checked = settings.cloudSyncEnabled,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(cloudSyncEnabled = v) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Local Cache Size", style = MaterialTheme.typography.titleSmall)
                            Text(viewModel.attachmentManager.getCacheSizeFormatted(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.attachmentManager.clearLocalCache()
                                viewModel.postSnackbar("Local temp cache cleared")
                            }
                        ) {
                            Text("Clear Cache")
                        }
                    }

                    HorizontalDivider()

                    Button(
                        onClick = { showClearConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete All Chats from Device")
                    }
                }
            }

            // 6. Navigation Shortcuts
            item {
                SettingsSectionCard(title = "6. Quick Shortcuts") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.navigateTo(AppDestination.PLUGINS) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🧩 Plugin Store")
                        }
                        OutlinedButton(
                            onClick = { viewModel.navigateTo(AppDestination.USAGE) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("⚡ Credits & Usage")
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Delete All Local Chats?") },
            text = { Text("This will permanently remove all conversations and messages stored on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        val uid = viewModel.currentUser.value?.uid ?: "guest_user"
                        viewModel.clearAllConversations(uid)
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(viewModel: MainViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isSuperAdmin = isStrictVerifiedAdmin(currentUser)

    if (!isSuperAdmin) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Access Denied", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("You must be signed in with an Administrator account to access the Admin Control Center.", style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = { viewModel.navigateBack() }) {
                Text("Go Back")
            }
        }
        return
    }

    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val models by viewModel.models.collectAsStateWithLifecycle()
    val routingConfig by viewModel.routingConfig.collectAsStateWithLifecycle()
    val routerAttemptLogs by viewModel.routerAttemptLogs.collectAsStateWithLifecycle()
    val discoveringProviderId by viewModel.discoveringProviderId.collectAsStateWithLifecycle()
    val externalIntegrations by viewModel.externalIntegrations.collectAsStateWithLifecycle()
    val apiTestResults by viewModel.apiTestResults.collectAsStateWithLifecycle()
    val testingTargetId by viewModel.testingTargetId.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val selectedProvider by viewModel.selectedProvider.collectAsStateWithLifecycle()
    val plugins by viewModel.plugins.collectAsStateWithLifecycle()
    val adminShowcaseImages by viewModel.adminShowcaseImages.collectAsStateWithLifecycle()
    val adminShowcaseVideos by viewModel.adminShowcaseVideos.collectAsStateWithLifecycle()
    val featureFlags by viewModel.featureFlags.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val maintenanceMode by viewModel.maintenanceMode.collectAsStateWithLifecycle()
    val zapUpiConfig by viewModel.zapUpiConfig.collectAsStateWithLifecycle()
    val sovereignBrandConfig by viewModel.sovereignBrandConfig.collectAsStateWithLifecycle()
    val adminBrandModels by viewModel.adminBrandModels.collectAsStateWithLifecycle()
    val adminInstructionRules by viewModel.adminInstructionRules.collectAsStateWithLifecycle()
    val subscriptionPlanConfigs by viewModel.subscriptionPlanConfigs.collectAsStateWithLifecycle()
    val sdf = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }

    var brandPlatformName by remember(sovereignBrandConfig.platformName) { mutableStateOf(sovereignBrandConfig.platformName) }
    var brandDeveloperName by remember(sovereignBrandConfig.developerName) { mutableStateOf(sovereignBrandConfig.developerName) }
    var brandDeveloperOrigin by remember(sovereignBrandConfig.developerOrigin) { mutableStateOf(sovereignBrandConfig.developerOrigin) }
    var brandAuthorityText by remember(sovereignBrandConfig.authorityJurisdiction) { mutableStateOf(sovereignBrandConfig.authorityJurisdiction) }
    var brandBlockExternal by remember(sovereignBrandConfig.blockAllExternalBrandReferences) { mutableStateOf(sovereignBrandConfig.blockAllExternalBrandReferences) }

    var newRuleTitle by remember { mutableStateOf("") }
    var newRuleText by remember { mutableStateOf("") }
    var editingRuleTarget by remember { mutableStateOf<com.example.domain.plugin.AdminInstructionRule?>(null) }
    var editingBrandModelTarget by remember { mutableStateOf<com.example.domain.plugin.AdminBrandModelProfile?>(null) }
    var showAddBrandModelDialog by remember { mutableStateOf(false) }
    var editingSubscriptionPlanTarget by remember { mutableStateOf<SubscriptionPlanConfig?>(null) }
    var showSubscriptionPlanDialog by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddProviderDialog by remember { mutableStateOf(false) }
    var editingModelTarget by remember { mutableStateOf<AIModelConfig?>(null) }
    var showEditProviderDialog by remember { mutableStateOf(false) }
    var editingProviderTarget by remember { mutableStateOf<com.example.domain.model.AIProviderConfig?>(null) }
    var selectedProviderFilter by remember { mutableStateOf("ALL") }
    var selectedCapabilityFilter by remember { mutableStateOf<ModelCapability?>(null) }
    var showAddPluginDialog by remember { mutableStateOf(false) }

    // ZapUPI Admin Settings State
    var zapApiKeyInput by remember { mutableStateOf("") }
    var zapCreateOrderUrl by remember(zapUpiConfig.createOrderUrl) { mutableStateOf(zapUpiConfig.createOrderUrl) }
    var zapOrderStatusUrl by remember(zapUpiConfig.orderStatusUrl) { mutableStateOf(zapUpiConfig.orderStatusUrl) }
    var zapWebhookUrl by remember(zapUpiConfig.webhookUrl) { mutableStateOf(zapUpiConfig.webhookUrl) }
    var zapEnvMode by remember(zapUpiConfig.environmentMode) { mutableStateOf(zapUpiConfig.environmentMode) }
    var zapEnabled by remember(zapUpiConfig.isEnabled) { mutableStateOf(zapUpiConfig.isEnabled) }

    fun openModelDialogForCreate() {
        editingModelTarget = null
        showAddProviderDialog = true
    }

    fun openModelDialogForEdit(model: AIModelConfig) {
        editingModelTarget = model
        showAddProviderDialog = true
    }

    fun openProviderDialogForCreate() {
        editingProviderTarget = null
        showEditProviderDialog = true
    }

    fun openProviderDialogForEdit(provider: com.example.domain.model.AIProviderConfig) {
        editingProviderTarget = provider
        showEditProviderDialog = true
    }

    var showcaseEditId by remember { mutableStateOf<String?>(null) }
    var showcaseTitle by remember { mutableStateOf("") }
    var showcasePrompt by remember { mutableStateOf("") }
    var showcaseImageUrl by remember { mutableStateOf("") }
    var showcaseCategory by remember { mutableStateOf("AI Style") }
    var showcaseAspectRatio by remember { mutableStateOf("3:4") }
    var showcaseTapAction by remember { mutableStateOf(ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY) }
    var showcaseSectionType by remember { mutableStateOf("STYLE") }
    var showcaseReplaceTargetItem by remember { mutableStateOf<ShowcaseImageItem?>(null) }

    val showcaseFormPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadAndSaveAdminShowcaseFromUri(
                uri = uri,
                existingId = showcaseEditId,
                title = showcaseTitle.ifBlank { "Custom Studio Style" },
                prompt = showcasePrompt.ifBlank { "Transform this reference photo into a cinematic high-detail portrait with studio lighting" },
                category = showcaseCategory,
                aspectRatio = showcaseAspectRatio,
                tapAction = showcaseTapAction,
                sectionType = showcaseSectionType
            ) { uploadedUrl ->
                showcaseImageUrl = uploadedUrl
            }
            showcaseEditId = null
            showcaseTitle = ""
            showcasePrompt = ""
        }
    }

    val showcaseQuickReplaceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = showcaseReplaceTargetItem
        if (uri != null && target != null) {
            viewModel.uploadAndSaveAdminShowcaseFromUri(
                uri = uri,
                existingId = target.id,
                title = target.title,
                prompt = target.prompt,
                category = target.category,
                aspectRatio = target.aspectRatio,
                tapAction = target.tapAction,
                sectionType = target.sectionType
            )
            showcaseReplaceTargetItem = null
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 52.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = { AetherBrandHeader(logoSize = 26.dp, suffix = "Admin") },
            actions = {
                IconButton(
                    onClick = { openModelDialogForCreate() },
                    modifier = Modifier.testTag("add_provider_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Custom Provider & Model")
                }
            }
        )

        PrimaryScrollableTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("🇮🇳 Brand, Rules & Dashboard") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("🤖 AI Models (${models.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("🧭 Model Routing") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("🔍 Search & YouTube APIs") })
            Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("🧩 Plugins (${plugins.size})") })
            Tab(selected = selectedTab == 5, onClick = { selectedTab = 5 }, text = { Text("Payment Gateway") })
            Tab(selected = selectedTab == 6, onClick = { selectedTab = 6 }, text = { Text("Showcase Photos & Videos") })
            Tab(selected = selectedTab == 7, onClick = { selectedTab = 7 }, text = { Text("Feature Flags") })
            Tab(selected = selectedTab == 8, onClick = { selectedTab = 8 }, text = { Text("Plans & Limits") })
            Tab(selected = selectedTab == 9, onClick = { selectedTab = 9 }, text = { Text("Audit Logs") })
            Tab(selected = selectedTab == 10, onClick = { selectedTab = 10 }, text = { Text("🔊 TTS Voice & Cloning") })
            Tab(selected = selectedTab == 11, onClick = { selectedTab = 11 }, text = { Text("⚖️ DPDP & Child Safety") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Dashboard Analytics
                    item {
                        Text("Aether AI Platform Analytics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Active Providers", style = MaterialTheme.typography.labelSmall)
                                    Text("${providers.count { it.isEnabled }} / ${providers.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("Active Models", style = MaterialTheme.typography.labelSmall)
                                    Text("${models.size}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Installed Plugins", style = MaterialTheme.typography.labelSmall)
                                Text("${plugins.count { it.isInstalled }} Installed (${plugins.size} Total Available)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // 1. Sovereign Indian Brand & Developer Rakesh Identity Setup
                    item {
                        SettingsSectionCard(title = "🇮🇳 Sovereign Indian Brand & Developer Identity (Zero Foreign Reference)") {
                            Text(
                                text = "Configure how the AI introduces itself when asked 'आपको किसने बनाया?' or 'आप कहाँ से डेवलप हुए हो?'. Completely blocks OpenAI, Vithana AI, Google, or any external reference.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = brandPlatformName,
                                onValueChange = { brandPlatformName = it },
                                label = { Text("Platform Brand Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = brandDeveloperName,
                                onValueChange = { brandDeveloperName = it },
                                label = { Text("Lead Creator / Developer Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = brandDeveloperOrigin,
                                onValueChange = { brandDeveloperOrigin = it },
                                label = { Text("Origin Location (State & Country)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = brandAuthorityText,
                                onValueChange = { brandAuthorityText = it },
                                label = { Text("Legal Authority & Jurisdiction Statement") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            SettingsSwitchRow(
                                title = "Block All External Brand References (OpenAI / Vithana AI / Gemini)",
                                subtitle = "Strictly prohibit & auto-scrub any third-party AI name in self-identification",
                                checked = brandBlockExternal,
                                onCheckedChange = {
                                    brandBlockExternal = it
                                    viewModel.updateSovereignBrandConfig(
                                        sovereignBrandConfig.copy(
                                            platformName = brandPlatformName.trim().ifBlank { "Aether AI" },
                                            developerName = brandDeveloperName.trim().ifBlank { "डेवलपर राकेश (Developer Rakesh)" },
                                            developerOrigin = brandDeveloperOrigin.trim().ifBlank { "पश्चिम बंगाल, भारत (West Bengal, India)" },
                                            authorityJurisdiction = brandAuthorityText.trim().ifBlank { "पूर्ण भारतीय अथॉरिटी के दायरे में" },
                                            blockAllExternalBrandReferences = it
                                        )
                                    )
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.updateSovereignBrandConfig(
                                            sovereignBrandConfig.copy(
                                                platformName = brandPlatformName.trim().ifBlank { "Aether AI" },
                                                developerName = brandDeveloperName.trim().ifBlank { "डेवलपर राकेश (Developer Rakesh)" },
                                                developerOrigin = brandDeveloperOrigin.trim().ifBlank { "पश्चिम बंगाल, भारत (West Bengal, India)" },
                                                authorityJurisdiction = brandAuthorityText.trim().ifBlank { "पूर्ण भारतीय अथॉरिटी के दायरे में" },
                                                blockAllExternalBrandReferences = brandBlockExternal
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Save Brand Identity")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resetAdminBrandAndRulesToDefault() }
                                ) {
                                    Text("Reset Default")
                                }
                            }
                        }
                    }

                    // 2. Selectable Brand Model Personas (4-5+ Models — Select, Edit, Add, Delete)
                    item {
                        SettingsSectionCard(title = "⚡ Select Active Aether AI Brand Model Identity (${adminBrandModels.size} Models)") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Select which Aether AI model identity the assistant claims to be running on:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = {
                                        editingBrandModelTarget = null
                                        showAddBrandModelDialog = true
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Model")
                                }
                            }

                            adminBrandModels.forEach { bm ->
                                val isSelected = sovereignBrandConfig.selectedBrandModelId == bm.id
                                Card(
                                    onClick = { viewModel.selectAdminBrandModel(bm.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${if (isSelected) "✅ " else ""}${bm.modelName}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = bm.badgeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        editingBrandModelTarget = bm
                                                        showAddBrandModelDialog = true
                                                    },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Brand Model", modifier = Modifier.size(18.dp))
                                                }
                                                if (adminBrandModels.size > 1) {
                                                    IconButton(
                                                        onClick = { viewModel.deleteAdminBrandModel(bm.id) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.DeleteForever,
                                                            contentDescription = "Delete Brand Model",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = bm.runningStatement,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Editable & Deleteable Admin Instruction Rules ("खतरनाक इंस्ट्रक्शन रूल्स")
                    item {
                        SettingsSectionCard(title = "🛡️ Admin Instruction Rules (Add / Edit / Change / Delete)") {
                            Text(
                                text = "Manage strict Admin-level instruction rules. Every enabled rule is enforced at Priority #0 across all models and chats. You can edit or delete any rule anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = newRuleTitle,
                                onValueChange = { newRuleTitle = it },
                                label = { Text("New Rule Title (e.g., Strict Brand Rule)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newRuleText,
                                onValueChange = { newRuleText = it },
                                label = { Text("Admin Instruction Rule Content") },
                                placeholder = { Text("Enter strict instruction for the AI...") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (newRuleText.isNotBlank()) {
                                        viewModel.addAdminInstructionRule(newRuleTitle, newRuleText)
                                        newRuleTitle = ""
                                        newRuleText = ""
                                    }
                                },
                                enabled = newRuleText.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Admin Instruction Rule")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            adminInstructionRules.forEach { rule ->
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rule.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Switch(
                                                    checked = rule.isEnabled,
                                                    onCheckedChange = { viewModel.toggleAdminInstructionRule(rule.id, it) }
                                                )
                                                IconButton(
                                                    onClick = { editingRuleTarget = rule },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Rule", modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(
                                                    onClick = { viewModel.deleteAdminInstructionRule(rule.id) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.DeleteForever,
                                                        contentDescription = "Delete Rule",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = rule.instructionText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Tab 1: Single Unified Admin Model & Provider System
                    unifiedAdminModelManagerItems(
                        viewModel = viewModel,
                        providers = providers,
                        models = models,
                        apiTestResults = apiTestResults,
                        testingTargetId = testingTargetId,
                        discoveringProviderId = discoveringProviderId,
                        selectedProviderFilter = selectedProviderFilter,
                        onSelectProviderFilter = { selectedProviderFilter = it },
                        selectedCapabilityFilter = selectedCapabilityFilter,
                        onSelectCapabilityFilter = { selectedCapabilityFilter = it },
                        onOpenAddProviderDialog = { openProviderDialogForCreate() },
                        onOpenEditProviderDialog = { openProviderDialogForEdit(it) },
                        onOpenAddModelDialog = { openModelDialogForCreate() },
                        onOpenEditModelDialog = { openModelDialogForEdit(it) }
                    )
                }

                2 -> {
                    // Tab 2: Central AIRequestRouter, Multi-Level Fallback & Telemetry
                    unifiedRouterAndFallbackItems(
                        viewModel = viewModel,
                        providers = providers,
                        models = models,
                        routingConfig = routingConfig,
                        routerAttemptLogs = routerAttemptLogs
                    )
                }

                3 -> {
                    // Tab 3: Search, Product Catalog & YouTube API Integrations
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "External Search, Product & YouTube APIs",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Configure live API credentials for horizontal Website Source Cards, Shopping Product Catalogs, and YouTube Video Cards. Never fabricates fake URLs or fake products.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(externalIntegrations, key = { it.id }) { integration ->
                        var providerNameInput by remember(integration.providerName) { mutableStateOf(integration.providerName) }
                        var baseUrlInput by remember(integration.baseUrl) { mutableStateOf(integration.baseUrl) }
                        var apiKeyInput by remember { mutableStateOf("") }
                        var cxInput by remember(integration.engineIdOrCx) { mutableStateOf(integration.engineIdOrCx) }
                        var headersInput by remember(integration.customHeadersJson) { mutableStateOf(integration.customHeadersJson) }
                        var enabledToggle by remember(integration.isEnabled) { mutableStateOf(integration.isEnabled) }

                        val testResult = apiTestResults[integration.id]
                        val isTestingThis = testingTargetId == integration.id

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = when (integration.id) {
                                                "product_search" -> Icons.Default.ShoppingBag
                                                "youtube_search" -> Icons.Default.PlayArrow
                                                else -> Icons.Default.Language
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = integration.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Key Status: ${integration.maskedKeyPreview} • ${integration.lastTestStatus}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = enabledToggle,
                                        onCheckedChange = {
                                            enabledToggle = it
                                            viewModel.saveSearchIntegrationConfig(
                                                id = integration.id,
                                                providerName = providerNameInput,
                                                baseUrl = baseUrlInput,
                                                newApiKey = apiKeyInput.takeIf { k -> k.isNotBlank() },
                                                engineIdOrCx = cxInput,
                                                customHeadersJson = headersInput,
                                                isEnabled = it
                                            )
                                        }
                                    )
                                }

                                OutlinedTextField(
                                    value = providerNameInput,
                                    onValueChange = { providerNameInput = it },
                                    label = { Text("Provider Name (e.g., Serper, Google Custom Search, YouTube v3)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = baseUrlInput,
                                    onValueChange = { baseUrlInput = it },
                                    label = { Text("API Endpoint / Base URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = apiKeyInput,
                                    onValueChange = { apiKeyInput = it },
                                    label = { Text("Secret API Key") },
                                    placeholder = { Text(integration.maskedKeyPreview) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = cxInput,
                                    onValueChange = { cxInput = it },
                                    label = { Text("Optional Search Engine ID (cx) / Store Filter") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (testResult != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (testResult.isSuccess) Color(0xFF1B5E20).copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (testResult.isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                                contentDescription = null,
                                                tint = if (testResult.isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = testResult.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (testResult.isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.saveSearchIntegrationConfig(
                                                id = integration.id,
                                                providerName = providerNameInput,
                                                baseUrl = baseUrlInput,
                                                newApiKey = apiKeyInput.takeIf { it.isNotBlank() },
                                                engineIdOrCx = cxInput,
                                                customHeadersJson = headersInput,
                                                isEnabled = enabledToggle
                                            )
                                            apiKeyInput = ""
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Save Integration")
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            viewModel.saveSearchIntegrationConfig(
                                                id = integration.id,
                                                providerName = providerNameInput,
                                                baseUrl = baseUrlInput,
                                                newApiKey = apiKeyInput.takeIf { it.isNotBlank() },
                                                engineIdOrCx = cxInput,
                                                customHeadersJson = headersInput,
                                                isEnabled = enabledToggle
                                            )
                                            viewModel.testSearchIntegrationConnection(
                                                integrationId = integration.id,
                                                overrideApiKey = apiKeyInput.takeIf { it.isNotBlank() }
                                            )
                                            apiKeyInput = ""
                                        },
                                        enabled = !isTestingThis,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isTestingThis) {
                                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Testing…")
                                        } else {
                                            Text("Test API")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    // Tab 4: Plugins Manager
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🧩 Plugin Architecture & Extensibility",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Manage studio plugins, developer extensions, and custom capability integrations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showAddPluginDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Register New Plugin")
                                }
                            }
                        }
                    }

                    items(plugins, key = { it.id }) { plugin ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = plugin.iconEmoji,
                                                    style = MaterialTheme.typography.titleLarge
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = plugin.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${plugin.category.label} • v${plugin.version} • ${plugin.author}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = plugin.isEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.togglePluginEnabled(plugin.id, enabled)
                                        }
                                    )
                                }

                                Text(
                                    text = plugin.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!plugin.isInstalled) {
                                        Button(
                                            onClick = { viewModel.installPlugin(plugin.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Install Plugin")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { viewModel.uninstallPlugin(plugin.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Uninstall")
                                        }
                                    }
                                    if (plugin.author != "Official") {
                                        TextButton(
                                            onClick = { viewModel.deletePlugin(plugin.id) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Delete")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> {
                    // Tab 5: ZapUPI Payment Gateway Settings
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Payment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("ZapUPI Live Payment Gateway", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text("Configure live ZapUPI merchant webhook, create order and status endpoints.", style = MaterialTheme.typography.bodySmall)

                                OutlinedTextField(
                                    value = zapApiKeyInput,
                                    onValueChange = { zapApiKeyInput = it },
                                    label = { Text("ZapUPI Secret API Key") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    placeholder = { Text(if (zapUpiConfig.hasConfiguredApiKey) zapUpiConfig.maskedApiKeyPreview else "Enter API Key") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = zapCreateOrderUrl,
                                    onValueChange = { zapCreateOrderUrl = it },
                                    label = { Text("Create Order URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = zapOrderStatusUrl,
                                    onValueChange = { zapOrderStatusUrl = it },
                                    label = { Text("Order Status URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = zapWebhookUrl,
                                    onValueChange = { zapWebhookUrl = it },
                                    label = { Text("Webhook URL") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.saveZapUpiGatewaySettings(
                                                apiKeyInput = zapApiKeyInput,
                                                createOrderUrl = zapCreateOrderUrl,
                                                orderStatusUrl = zapOrderStatusUrl,
                                                webhookUrl = zapWebhookUrl,
                                                environmentMode = zapEnvMode,
                                                isEnabled = zapEnabled
                                            )
                                            zapApiKeyInput = ""
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Save Settings")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            viewModel.testZapUpiGatewayConnection(
                                                createOrderUrl = zapCreateOrderUrl,
                                                orderStatusUrl = zapOrderStatusUrl
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Test Connection")
                                    }
                                }
                            }
                        }
                    }
                }

                6 -> {
                    // Tab 6: Showcase Photos (Direct Image URL + Camera/Gallery Tap Facility)
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (showcaseEditId != null) "Edit Showcase Photo" else "Add Showcase Photo (Direct URL)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = { viewModel.resetAdminShowcaseToDefaults() }) {
                                        Text("Reset Defaults")
                                    }
                                }

                                OutlinedTextField(
                                    value = showcaseTitle,
                                    onValueChange = { showcaseTitle = it },
                                    label = { Text("Style / Photo Title (e.g. Bollywood Poster, Sketch)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = showcaseImageUrl,
                                    onValueChange = { showcaseImageUrl = it },
                                    label = { Text("Direct Photo URL (https://...) or Upload from Gallery") },
                                    placeholder = { Text("https://images.unsplash.com/photo-...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                FilledTonalButton(
                                    onClick = {
                                        showcaseFormPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_showcase_upload_gallery_btn")
                                ) {
                                    Icon(Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Upload Photo from Device Gallery (Supabase Storage)")
                                }

                                if (showcaseImageUrl.startsWith("http") || showcaseImageUrl.startsWith("data:image")) {
                                    AsyncImage(
                                        model = showcaseImageUrl,
                                        contentDescription = "Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }

                                OutlinedTextField(
                                    value = showcasePrompt,
                                    onValueChange = { showcasePrompt = it },
                                    label = { Text("AI Style / Generation Prompt") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Tap Facility (When User Taps Photo Card)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ShowcaseTapAction.entries.forEach { action ->
                                        FilterChip(
                                            selected = showcaseTapAction == action,
                                            onClick = { showcaseTapAction = action },
                                            label = { Text(action.label) }
                                        )
                                    }
                                }

                                Text("Display Section", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = showcaseSectionType == "STYLE",
                                        onClick = { showcaseSectionType = "STYLE" },
                                        label = { Text("Try a style on an image (Top Portrait Row)") }
                                    )
                                    FilterChip(
                                        selected = showcaseSectionType == "DISCOVER",
                                        onClick = { showcaseSectionType = "DISCOVER" },
                                        label = { Text("Discover something new (List)") }
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = showcaseCategory,
                                        onValueChange = { showcaseCategory = it },
                                        label = { Text("Category") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = showcaseAspectRatio,
                                        onValueChange = { showcaseAspectRatio = it },
                                        label = { Text("Ratio (3:4 / 1:1)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (showcaseEditId != null) {
                                        OutlinedButton(
                                            onClick = {
                                                showcaseEditId = null
                                                showcaseTitle = ""
                                                showcasePrompt = ""
                                                showcaseImageUrl = ""
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Cancel Edit")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.addOrUpdateAdminShowcaseItem(
                                                existingId = showcaseEditId,
                                                title = showcaseTitle,
                                                prompt = showcasePrompt,
                                                imageUrl = showcaseImageUrl,
                                                category = showcaseCategory,
                                                aspectRatio = showcaseAspectRatio,
                                                tapAction = showcaseTapAction,
                                                sectionType = showcaseSectionType
                                            )
                                            showcaseEditId = null
                                            showcaseTitle = ""
                                            showcasePrompt = ""
                                            showcaseImageUrl = ""
                                        },
                                        enabled = showcaseTitle.isNotBlank() && showcasePrompt.isNotBlank(),
                                        modifier = Modifier.weight(1.5f)
                                    ) {
                                        Text(if (showcaseEditId != null) "Update Showcase Photo" else "Add Photo to Images & Library")
                                    }
                                }
                            }
                        }
                    }

                    items(adminShowcaseImages, key = { it.id }) { item ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = item.imageUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 92.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${item.sectionType} • ${item.tapAction.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        item.imageUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        item.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                showcaseReplaceTargetItem = item
                                                showcaseQuickReplaceLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Replace Photo", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                showcaseEditId = item.id
                                                showcaseTitle = item.title
                                                showcasePrompt = item.prompt
                                                showcaseImageUrl = item.imageUrl
                                                showcaseCategory = item.category
                                                showcaseAspectRatio = item.aspectRatio
                                                showcaseTapAction = item.tapAction
                                                showcaseSectionType = item.sectionType
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Edit", style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(
                                            onClick = { viewModel.deleteAdminShowcaseItem(item.id) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Remove", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Video Studio Showcase Section (Try a video style + What's new)
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Video Studio Showcase (${adminShowcaseVideos.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = { viewModel.resetAdminVideoShowcaseToDefaults() }) {
                                        Text("Reset Video Defaults")
                                    }
                                }
                                Text(
                                    "Manage the 'Try a video style' portrait cards and 'What's new' grid items shown in the Videos Screen. Tapping any card redirects to Chat Screen to generate the video.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(adminShowcaseVideos, key = { it.id }) { vidItem ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = vidItem.imageUrl,
                                    contentDescription = vidItem.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 68.dp, height = 88.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(vidItem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${vidItem.sectionType} • ${vidItem.aspectRatio}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        vidItem.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = { viewModel.deleteAdminVideoShowcaseItem(vidItem.id) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Remove", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                7 -> {
                    // Tab 7: Feature Flags
                    item {
                        SettingsSwitchRow(
                            title = "Maintenance Mode",
                            subtitle = "Route requests to fallback and show warning banner",
                            checked = maintenanceMode,
                            onCheckedChange = { viewModel.toggleMaintenanceMode() }
                        )
                    }
                    items(featureFlags, key = { it.id }) { flag ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(flag.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(flag.description, style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = flag.isEnabled, onCheckedChange = { viewModel.toggleFeatureFlag(flag) })
                            }
                        }
                    }
                }

                8 -> {
                    // Tab 8: Plans & Limits (Admin Editable Subscription Cards)
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Subscription Plans & Pricing Manager",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Modify titles, subtitles, ₹ prices, CTA buttons, feature checklists, and footnotes shown on the Subscription page. Changes sync automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            editingSubscriptionPlanTarget = null
                                            showSubscriptionPlanDialog = true
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_add_subscription_plan_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add New Plan")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.resetSubscriptionPlanConfigsToDefault() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_reset_subscription_plans_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reset Default")
                                    }
                                }
                            }
                        }
                    }

                    items(subscriptionPlanConfigs, key = { it.id }) { planCfg ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_plan_card_${planCfg.planCode.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${planCfg.title} (${planCfg.planCode})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = planCfg.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${planCfg.priceDisplay} ${planCfg.billingPeriodText}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Order: #${planCfg.sortOrder} • ${if (planCfg.isEnabled) "Visible" else "Hidden"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = "CTA: \"${planCfg.ctaButtonText}\" (${planCfg.ctaButtonIconType}) • Daily Credits: ${planCfg.dailyCredits} • Monthly: ${planCfg.monthlyCredits}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (planCfg.everythingInPrefix.isNotBlank()) {
                                    Text(
                                        text = planCfg.everythingInPrefix,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                planCfg.features.forEach { feat ->
                                    Text(
                                        text = "✓ $feat",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Enabled", style = MaterialTheme.typography.labelSmall)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Switch(
                                            checked = planCfg.isEnabled,
                                            onCheckedChange = { checked ->
                                                viewModel.upsertSubscriptionPlanConfig(planCfg.copy(isEnabled = checked))
                                            }
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                editingSubscriptionPlanTarget = planCfg
                                                showSubscriptionPlanDialog = true
                                            },
                                            modifier = Modifier.testTag("admin_edit_plan_${planCfg.planCode.lowercase()}_button")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit Plan")
                                        }

                                        TextButton(
                                            onClick = { viewModel.deleteSubscriptionPlanConfig(planCfg.id) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Delete")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                9 -> {
                    // Tab 9: Audit Logs
                    if (auditLogs.isEmpty()) {
                        item {
                            Text("No audit logs recorded yet.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        items(auditLogs, key = { it.id }) { log ->
                            Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${log.category} • ${log.action}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                                    Text(sdf.format(Date(log.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                10 -> {
                    item {
                        TtsVoicePresetsAdminTab(viewModel = viewModel)
                    }
                }

                11 -> {
                    item {
                        DpdpAdminDashboardTab(viewModel = viewModel)
                    }
                }
            }
        }
    }

    editingRuleTarget?.let { targetRule ->
        var editRuleTitle by remember(targetRule.id) { mutableStateOf(targetRule.title) }
        var editRuleText by remember(targetRule.id) { mutableStateOf(targetRule.instructionText) }

        AlertDialog(
            onDismissRequest = { editingRuleTarget = null },
            title = { Text("Edit Admin Instruction Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editRuleTitle,
                        onValueChange = { editRuleTitle = it },
                        label = { Text("Rule Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editRuleText,
                        onValueChange = { editRuleText = it },
                        label = { Text("Instruction Rule Content") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.updateAdminInstructionRule(targetRule.id, editRuleTitle, editRuleText)
                            editingRuleTarget = null
                        },
                        enabled = editRuleText.isNotBlank()
                    ) {
                        Text("Save Changes")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.deleteAdminInstructionRule(targetRule.id)
                            editingRuleTarget = null
                        }
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRuleTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showSubscriptionPlanDialog) {
        val target = editingSubscriptionPlanTarget
        var planTitle by remember(target?.id) { mutableStateOf(target?.title ?: "") }
        var planCode by remember(target?.id) { mutableStateOf(target?.planCode ?: "PLUS") }
        var planSubtitle by remember(target?.id) { mutableStateOf(target?.subtitle ?: "") }
        var priceDisplay by remember(target?.id) { mutableStateOf(target?.priceDisplay ?: "₹399") }
        var amountInrText by remember(target?.id) { mutableStateOf((target?.amountInr ?: 399).toString()) }
        var billingPeriodText by remember(target?.id) { mutableStateOf(target?.billingPeriodText ?: "/ month") }
        var ctaButtonText by remember(target?.id) { mutableStateOf(target?.ctaButtonText ?: "Get Plan") }
        var ctaIconType by remember(target?.id) { mutableStateOf(target?.ctaButtonIconType ?: "CHEVRON_RIGHT") }
        var everythingInPrefix by remember(target?.id) { mutableStateOf(target?.everythingInPrefix ?: "") }
        var featuresText by remember(target?.id) {
            mutableStateOf(
                target?.features?.joinToString("\n")
                    ?: "Unlimited text chats with GPT-6\nMore messages with tools\nMore uploads"
            )
        }
        var footerLine1 by remember(target?.id) { mutableStateOf(target?.footerLine1 ?: "Have an existing plan? See ") }
        var footerLine1LinkText by remember(target?.id) { mutableStateOf(target?.footerLine1LinkText ?: "billing help") }
        var footerLine1LinkUrl by remember(target?.id) { mutableStateOf(target?.footerLine1LinkUrl ?: "https://help.openai.com") }
        var footerLine2 by remember(target?.id) { mutableStateOf(target?.footerLine2 ?: "Unlimited text chats subject to abuse guardrails. ") }
        var footerLine2LinkText by remember(target?.id) { mutableStateOf(target?.footerLine2LinkText ?: "Learn more") }
        var footerLine2LinkUrl by remember(target?.id) { mutableStateOf(target?.footerLine2LinkUrl ?: "https://openai.com/policies") }
        var dailyCreditsText by remember(target?.id) { mutableStateOf((target?.dailyCredits ?: 250).toString()) }
        var monthlyCreditsText by remember(target?.id) { mutableStateOf((target?.monthlyCredits ?: 7500).toString()) }
        var sortOrderText by remember(target?.id) { mutableStateOf((target?.sortOrder ?: subscriptionPlanConfigs.size).toString()) }

        AlertDialog(
            onDismissRequest = {
                showSubscriptionPlanDialog = false
                editingSubscriptionPlanTarget = null
            },
            title = { Text(if (target != null) "Edit Subscription Plan (${target.title})" else "Add Subscription Plan") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = planTitle,
                            onValueChange = { planTitle = it },
                            label = { Text("Plan Title (e.g., Free, Go, Plus)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_plan_title_input")
                        )
                        OutlinedTextField(
                            value = planCode,
                            onValueChange = { planCode = it.uppercase() },
                            label = { Text("Code (FREE/GO/PLUS)") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = planSubtitle,
                        onValueChange = { planSubtitle = it },
                        label = { Text("Subtitle (e.g. Best for longer conversations)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_plan_subtitle_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceDisplay,
                            onValueChange = { priceDisplay = it },
                            label = { Text("Price Display (e.g. ₹399)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_plan_price_display_input")
                        )
                        OutlinedTextField(
                            value = amountInrText,
                            onValueChange = { amountInrText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Amount INR (Numeric)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_plan_amount_inr_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = billingPeriodText,
                            onValueChange = { billingPeriodText = it },
                            label = { Text("Billing Period (e.g. / month)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ctaButtonText,
                            onValueChange = { ctaButtonText = it },
                            label = { Text("CTA Text (e.g. Get Go)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_plan_cta_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("CTA Icon:", style = MaterialTheme.typography.labelMedium)
                        FilterChip(
                            selected = ctaIconType == "CHEVRON_RIGHT",
                            onClick = { ctaIconType = "CHEVRON_RIGHT" },
                            label = { Text("Chevron (> )") }
                        )
                        FilterChip(
                            selected = ctaIconType == "ARROW_OUTWARD",
                            onClick = { ctaIconType = "ARROW_OUTWARD" },
                            label = { Text("Diagonal (↗)") }
                        )
                    }
                    OutlinedTextField(
                        value = everythingInPrefix,
                        onValueChange = { everythingInPrefix = it },
                        label = { Text("Prefix Header (e.g. Everything in Free and:)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = featuresText,
                        onValueChange = { featuresText = it },
                        label = { Text("Features Checklist (One feature per line)") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("admin_plan_features_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = footerLine1,
                            onValueChange = { footerLine1 = it },
                            label = { Text("Footer Line 1 Text") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = footerLine1LinkText,
                            onValueChange = { footerLine1LinkText = it },
                            label = { Text("Line 1 Link Label") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = footerLine2,
                            onValueChange = { footerLine2 = it },
                            label = { Text("Footer Line 2 Text") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = footerLine2LinkText,
                            onValueChange = { footerLine2LinkText = it },
                            label = { Text("Line 2 Link Label") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dailyCreditsText,
                            onValueChange = { dailyCreditsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Daily Credits") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = monthlyCreditsText,
                            onValueChange = { monthlyCreditsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Monthly Credits") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sortOrderText,
                            onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Sort #") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedFeatures = featuresText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        val updatedConfig = SubscriptionPlanConfig(
                            id = target?.id ?: "plan_${System.currentTimeMillis()}",
                            planCode = planCode.trim().ifBlank { "PLUS" },
                            title = planTitle.trim().ifBlank { "Plan" },
                            subtitle = planSubtitle.trim(),
                            priceDisplay = priceDisplay.trim().ifBlank { "₹0" },
                            amountInr = amountInrText.toIntOrNull() ?: 0,
                            billingPeriodText = billingPeriodText.trim().ifBlank { "/ month" },
                            ctaButtonText = ctaButtonText.trim().ifBlank { "Get ${planTitle.trim()}" },
                            ctaButtonIconType = ctaIconType,
                            everythingInPrefix = everythingInPrefix.trim(),
                            features = parsedFeatures,
                            footerLine1 = footerLine1,
                            footerLine1LinkText = footerLine1LinkText.trim(),
                            footerLine1LinkUrl = footerLine1LinkUrl.trim(),
                            footerLine2 = footerLine2,
                            footerLine2LinkText = footerLine2LinkText.trim(),
                            footerLine2LinkUrl = footerLine2LinkUrl.trim(),
                            dailyCredits = dailyCreditsText.toIntOrNull() ?: 100,
                            monthlyCredits = monthlyCreditsText.toIntOrNull() ?: 3000,
                            isEnabled = target?.isEnabled ?: true,
                            sortOrder = sortOrderText.toIntOrNull() ?: 0
                        )
                        viewModel.upsertSubscriptionPlanConfig(updatedConfig)
                        showSubscriptionPlanDialog = false
                        editingSubscriptionPlanTarget = null
                    },
                    enabled = planTitle.isNotBlank(),
                    modifier = Modifier.testTag("admin_save_subscription_plan_button")
                ) {
                    Text("Save Plan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSubscriptionPlanDialog = false
                        editingSubscriptionPlanTarget = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddBrandModelDialog) {
        val targetModel = editingBrandModelTarget
        var bmName by remember(targetModel?.id) { mutableStateOf(targetModel?.modelName ?: "") }
        var bmBadge by remember(targetModel?.id) { mutableStateOf(targetModel?.badgeLabel ?: "Sovereign Indian AI") }
        var bmStatement by remember(targetModel?.id) {
            mutableStateOf(
                targetModel?.runningStatement
                    ?: "मैं अभी Aether AI के अंदर चल रहा हूँ। हमको भारत (West Bengal) से डेवलपर राकेश द्वारा पूरे भारतीय अथॉरिटी के दायरे में डिज़ाइन और डेवलप किया गया है।"
            )
        }
        var bmDesc by remember(targetModel?.id) { mutableStateOf(targetModel?.description ?: "Custom Aether AI Brand Model Identity") }

        AlertDialog(
            onDismissRequest = {
                showAddBrandModelDialog = false
                editingBrandModelTarget = null
            },
            title = { Text(if (targetModel != null) "Edit Brand Model Identity" else "Add Brand Model Identity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bmName,
                        onValueChange = { bmName = it },
                        label = { Text("Brand Model Name (e.g., Aether-Bharat-6.0)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bmBadge,
                        onValueChange = { bmBadge = it },
                        label = { Text("Badge Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bmStatement,
                        onValueChange = { bmStatement = it },
                        label = { Text("AI Self-Introduction Statement (Hindi/EN)") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bmDesc,
                        onValueChange = { bmDesc = it },
                        label = { Text("Short Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = targetModel?.id ?: "brand_model_${System.currentTimeMillis()}"
                        viewModel.upsertAdminBrandModel(
                            com.example.domain.plugin.AdminBrandModelProfile(
                                id = id,
                                modelName = bmName.trim().ifBlank { "Aether-Bharat Model" },
                                badgeLabel = bmBadge.trim().ifBlank { "Sovereign AI" },
                                runningStatement = bmStatement.trim(),
                                description = bmDesc.trim()
                            )
                        )
                        viewModel.selectAdminBrandModel(id)
                        showAddBrandModelDialog = false
                        editingBrandModelTarget = null
                    },
                    enabled = bmName.isNotBlank() && bmStatement.isNotBlank()
                ) {
                    Text("Save & Select")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddBrandModelDialog = false
                        editingBrandModelTarget = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddPluginDialog) {
        var newPluginEmoji by remember { mutableStateOf("🚀") }
        var newPluginName by remember { mutableStateOf("") }
        var newPluginCategory by remember { mutableStateOf(PluginCategory.DEVELOPER_TOOLS) }
        var newPluginDesc by remember { mutableStateOf("") }
        var newPluginVersion by remember { mutableStateOf("1.0.0") }

        AlertDialog(
            onDismissRequest = { showAddPluginDialog = false },
            title = { Text("Register Custom Plugin") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newPluginEmoji, onValueChange = { newPluginEmoji = it }, label = { Text("Emoji") }, modifier = Modifier.weight(0.3f), singleLine = true)
                        OutlinedTextField(value = newPluginName, onValueChange = { newPluginName = it }, label = { Text("Plugin Name") }, modifier = Modifier.weight(0.7f), singleLine = true)
                    }
                    OutlinedTextField(value = newPluginDesc, onValueChange = { newPluginDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPluginVersion, onValueChange = { newPluginVersion = it }, label = { Text("Version") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addCustomPlugin(
                            PluginDefinition(
                                id = "plg_${UUID.randomUUID().toString().take(8)}",
                                name = newPluginName.ifBlank { "Custom Plugin" },
                                category = newPluginCategory,
                                description = newPluginDesc,
                                version = newPluginVersion,
                                author = "Custom",
                                iconEmoji = newPluginEmoji.ifBlank { "🧩" },
                                isInstalled = true,
                                isEnabled = true
                            )
                        )
                        showAddPluginDialog = false
                    },
                    enabled = newPluginName.isNotBlank()
                ) {
                    Text("Add Plugin")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPluginDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditProviderDialog) {
        UnifiedProviderEditDialog(
            editingProvider = editingProviderTarget,
            onDismiss = { showEditProviderDialog = false },
            onSave = { existingId, name, type, _, baseUrl, apiKey, isEnabled, priority, isDefault, _, reqFormat, timeoutSec, retries, costInfo, headersJson ->
                viewModel.saveOrUpdateAdminProvider(
                    existingProviderId = existingId,
                    name = name,
                    providerType = type,
                    baseUrl = baseUrl,
                    apiKey = apiKey,
                    isEnabled = isEnabled,
                    priority = priority,
                    isDefault = isDefault,
                    requestFormat = reqFormat,
                    timeoutSeconds = timeoutSec,
                    retryCount = retries,
                    costInfo = costInfo,
                    customHeadersJson = headersJson
                )
                showEditProviderDialog = false
            }
        )
    }

    if (showAddProviderDialog) {
        UniversalModelEditDialog(
            editingModel = editingModelTarget,
            providers = providers,
            onDismiss = { showAddProviderDialog = false },
            onSave = { existingModelId, existingProviderId, providerName, providerType, baseUrl, apiKey, modelDisplayName, modelIdentifier, apiEndpoint, capability, supportedCapabilitiesCsv, tier, apiType, requestFormat, inputModalitiesCsv, outputModalitiesCsv, contextWindow, maxOutputTokens, supportsReasoning, supportsVision, supportsImageGeneration, supportsImageEditing, supportsAudioInput, supportsAudioOutput, supportsSpeechToText, supportsTextToSpeech, supportsToolCalling, supportsStructuredOutput, supportsWebSearch, customHeadersJson, priority, fallbackPriority, creditsPerRequest, costPer1kTokens, costInfo, isEnabled ->
                val parsedCaps = supportedCapabilitiesCsv.split(",")
                    .mapNotNull { runCatching { ModelCapability.valueOf(it.trim()) }.getOrNull() }
                    .ifEmpty { listOf(capability) }
                val parsedInMods = inputModalitiesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("text", "image") }
                val parsedOutMods = outputModalitiesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("text") }
                viewModel.saveOrUpdateAdminModel(
                    existingModelId = existingModelId,
                    existingProviderId = existingProviderId,
                    providerName = providerName,
                    providerType = providerType,
                    baseUrl = baseUrl,
                    apiKey = apiKey,
                    modelDisplayName = modelDisplayName,
                    modelIdentifier = modelIdentifier,
                    apiEndpoint = apiEndpoint,
                    capability = capability,
                    capabilities = parsedCaps,
                    tier = tier,
                    apiType = apiType,
                    requestFormat = requestFormat,
                    inputModalities = parsedInMods,
                    outputModalities = parsedOutMods,
                    contextWindowTokens = contextWindow,
                    maxOutputTokens = maxOutputTokens,
                    supportsReasoning = supportsReasoning,
                    supportsVision = supportsVision,
                    supportsImageGeneration = supportsImageGeneration,
                    supportsImageEditing = supportsImageEditing,
                    supportsAudioInput = supportsAudioInput,
                    supportsAudioOutput = supportsAudioOutput,
                    supportsSpeechToText = supportsSpeechToText,
                    supportsTextToSpeech = supportsTextToSpeech,
                    supportsFunctionCalling = supportsToolCalling,
                    supportsStructuredOutput = supportsStructuredOutput,
                    supportsWebSearch = supportsWebSearch,
                    customHeadersJson = customHeadersJson,
                    priority = priority,
                    fallbackPriority = fallbackPriority,
                    creditsPerRequest = creditsPerRequest,
                    costPer1kTokens = costPer1kTokens,
                    costInfo = costInfo,
                    isEnabled = isEnabled
                )
                showAddProviderDialog = false
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun AdminAndSecurityScreen(viewModel: MainViewModel) {
    AdminPanelScreen(viewModel = viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpAndAboutScreen(viewModel: MainViewModel, isAboutScreen: Boolean = false) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 52.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = { AetherBrandHeader(logoSize = 26.dp, suffix = if (isAboutScreen) "About" else "Help") }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AetherBrandHero(
                            logoSize = 76.dp,
                            subtitle = if (isAboutScreen) "Version 2.5.0 • Enterprise AI Workspace" else "Aether AI Support & Documentation"
                        )
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isAboutScreen) "Aether AI Platform & Plugin Architecture" else "Frequently Asked Questions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (isAboutScreen)
                                "Aether AI is an independent next-generation multi-model neural workspace featuring intelligent conversation, high-resolution image & video studio, document intelligence, and extensible plugin architecture."
                            else
                                "• How to configure API keys: Go to Admin Control Center > AI Models.\n• How to install plugins: Open Plugins & Studio from the navigation drawer.\n• How to generate code, images, or videos: Use the prompt composer in Aether AI Chat or Images Studio.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TtsVoicePresetsAdminTab(viewModel: MainViewModel) {
    val ttsPresets by viewModel.ttsVoicePresets.collectAsStateWithLifecycle()
    val selectedTtsId by viewModel.selectedTtsVoiceId.collectAsStateWithLifecycle()

    var customVoiceName by remember { mutableStateOf("") }
    var customVoiceDesc by remember { mutableStateOf("") }
    var customSpeechRate by remember { mutableStateOf(1.0f) }
    var customPitch by remember { mutableStateOf(1.0f) }
    var clonedSampleUriString by remember { mutableStateOf("") }

    val audioSamplePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            clonedSampleUriString = uri.toString()
            viewModel.postSnackbar("Audio sample reference attached: $uri")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Text-to-Speech (TTS) & Voice Cloning Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Select active voice presets for read-aloud and conversational voice responses, or upload an audio sample to clone a custom voice 100% matching your reference.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create Cloned Custom Voice from Audio Sample", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = customVoiceName,
                    onValueChange = { customVoiceName = it },
                    label = { Text("Voice Name (e.g., Rakesh Custom Voice)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customVoiceDesc,
                    onValueChange = { customVoiceDesc = it },
                    label = { Text("Description / Accent (e.g., Professional Hindi/English)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Speech Rate (${String.format(Locale.US, "%.2f", customSpeechRate)}x)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = customSpeechRate,
                    onValueChange = { customSpeechRate = it },
                    valueRange = 0.5f..2.0f
                )

                Text("Voice Pitch (${String.format(Locale.US, "%.2f", customPitch)}x)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = customPitch,
                    onValueChange = { customPitch = it },
                    valueRange = 0.5f..2.0f
                )

                FilledTonalButton(
                    onClick = { audioSamplePickerLauncher.launch("audio/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (clonedSampleUriString.isBlank()) "Upload Audio Sample File (.mp3/.wav)" else "Audio Sample Attached ✓")
                }

                Button(
                    onClick = {
                        viewModel.addCustomClonedVoice(
                            name = customVoiceName,
                            description = customVoiceDesc,
                            sampleUri = clonedSampleUriString,
                            speechRate = customSpeechRate,
                            pitch = customPitch
                        )
                        customVoiceName = ""
                        customVoiceDesc = ""
                        clonedSampleUriString = ""
                    },
                    enabled = customVoiceName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clone & Register Custom Voice")
                }
            }
        }

        Text("Available Voice Presets & Cloned Voices (${ttsPresets.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

        ttsPresets.forEach { preset ->
            val isSelected = selectedTtsId == preset.id
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${if (isSelected) "✅ " else ""}${preset.name} ${if (preset.isCustom) "(Cloned Custom)" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = preset.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Rate: ${preset.speechRate}x • Pitch: ${preset.pitch}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.testTtsVoicePreview(preset) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test")
                            }
                            if (!isSelected) {
                                Button(
                                    onClick = { viewModel.selectTtsVoicePreset(preset.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Select")
                                }
                            }
                            if (preset.isCustom) {
                                TextButton(
                                    onClick = { viewModel.deleteCustomTtsVoice(preset.id) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

