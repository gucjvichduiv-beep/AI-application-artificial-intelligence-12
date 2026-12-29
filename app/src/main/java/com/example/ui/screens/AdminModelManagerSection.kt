package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.RadioButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AIProviderConfig
import com.example.domain.model.ApiTestResult
import com.example.domain.model.ModelCapability
import com.example.domain.model.ModelRoutingConfig
import com.example.domain.model.ModelTier
import com.example.domain.model.ProviderType
import com.example.domain.model.RouterAttemptLog
import com.example.ui.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.unifiedAdminModelManagerItems(
    viewModel: MainViewModel,
    providers: List<AIProviderConfig>,
    models: List<AIModelConfig>,
    apiTestResults: Map<String, ApiTestResult>,
    testingTargetId: String?,
    discoveringProviderId: String?,
    selectedProviderFilter: String,
    onSelectProviderFilter: (String) -> Unit,
    selectedCapabilityFilter: ModelCapability?,
    onSelectCapabilityFilter: (ModelCapability?) -> Unit,
    onOpenAddProviderDialog: () -> Unit,
    onOpenEditProviderDialog: (AIProviderConfig) -> Unit,
    onOpenAddModelDialog: () -> Unit,
    onOpenEditModelDialog: (AIModelConfig) -> Unit
) {
    // 1. Unified Header Card
    item {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ),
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
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Unified AI Model & Provider Manager",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dynamic Registry • OpenAI, Indos, OpenRouter & Custom Gateways",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    TextButton(onClick = { viewModel.clearRouterAttemptLogs() }) {
                        Text("Clear Logs", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Text(
                    text = "Manage independent AI providers, dynamically sync live model catalogs, edit fine-grained model capabilities & modalities, run capability-specific live API tests, and control multi-level automatic failover.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenAddModelDialog,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_add_custom_model_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add AI Model")
                    }
                    FilledTonalButton(
                        onClick = onOpenAddProviderDialog,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_add_provider_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Provider")
                    }
                }

                val isBatchTesting by viewModel.isBatchTestingModels.collectAsStateWithLifecycle()
                val batchProgressText by viewModel.batchTestProgressText.collectAsStateWithLifecycle()

                val healthyCount = models.count { it.healthStatus.equals("HEALTHY", ignoreCase = true) }
                val untestedCount = models.count { it.healthStatus.equals("UNTESTED", ignoreCase = true) }
                val balanceErrCount = models.count { it.healthStatus.equals("BALANCE_ERROR", ignoreCase = true) }
                val authErrCount = models.count { it.healthStatus.equals("AUTH_ERROR", ignoreCase = true) }
                val notFoundOrUnsupportedCount = models.count {
                    it.healthStatus.equals("NOT_FOUND", ignoreCase = true) ||
                        it.healthStatus.equals("UNSUPPORTED", ignoreCase = true) ||
                        it.healthStatus.equals("DEGRADED", ignoreCase = true) ||
                        it.healthStatus.equals("UNAVAILABLE", ignoreCase = true) ||
                        it.healthStatus.equals("UNHEALTHY", ignoreCase = true)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Text(
                    text = "Live 56-Model Verification Breakdown (Honest Real-Time Status)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaBadge("Total: ${models.size}", isPrimary = true)
                    MetaBadge("Healthy: $healthyCount")
                    MetaBadge("Untested: $untestedCount")
                    if (balanceErrCount > 0) MetaBadge("Balance Error: $balanceErrCount", isWarning = true)
                    if (authErrCount > 0) MetaBadge("Auth Error: $authErrCount", isWarning = true)
                    if (notFoundOrUnsupportedCount > 0) MetaBadge("404 / Unsupported / Degraded: $notFoundOrUnsupportedCount", isWarning = true)
                }

                OutlinedButton(
                    onClick = {
                        val provFilter = selectedProviderFilter.takeIf { it != "ALL" }
                        viewModel.testAllAiModelsLive(provFilter)
                    },
                    enabled = !isBatchTesting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_test_all_models_btn")
                ) {
                    if (isBatchTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(batchProgressText.ifBlank { "Testing All Models Live…" }, style = MaterialTheme.typography.labelMedium)
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Live Diagnostic Test on All ${models.size} Models")
                    }
                }
            }
        }
    }

    // 2. Routing Policy Selection Card (Screenshot 1)
    item {
        val currentPolicy by viewModel.routingPolicy.collectAsStateWithLifecycle()
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Routing policy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                // Priority order option
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (currentPolicy == com.example.providers.RoutingPolicy.PRIORITY_ORDER) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = if (currentPolicy == com.example.providers.RoutingPolicy.PRIORITY_ORDER) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setRoutingPolicy(com.example.providers.RoutingPolicy.PRIORITY_ORDER) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(
                            selected = currentPolicy == com.example.providers.RoutingPolicy.PRIORITY_ORDER,
                            onClick = { viewModel.setRoutingPolicy(com.example.providers.RoutingPolicy.PRIORITY_ORDER) }
                        )
                        Column {
                            Text(
                                text = "Priority order",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Always start at top key, move down on failure",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Round-robin option
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (currentPolicy == com.example.providers.RoutingPolicy.ROUND_ROBIN) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = if (currentPolicy == com.example.providers.RoutingPolicy.ROUND_ROBIN) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setRoutingPolicy(com.example.providers.RoutingPolicy.ROUND_ROBIN) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(
                            selected = currentPolicy == com.example.providers.RoutingPolicy.ROUND_ROBIN,
                            onClick = { viewModel.setRoutingPolicy(com.example.providers.RoutingPolicy.ROUND_ROBIN) }
                        )
                        Column {
                            Text(
                                text = "Round-robin",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Rotate between all enabled keys",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    item {
        Text(
            text = "Configured AI Providers (${providers.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    // Provider Cards (Screenshot 1 Layout)
    itemsIndexed(providers, key = { _, it -> "prov_${it.id}" }) { index, provider ->
        val isTestingProv = testingTargetId == provider.id
        val provTestResult = apiTestResults[provider.id] ?: apiTestResults["discover_${provider.id}"]
        val sdf = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_provider_card_${provider.id}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header Row: Index Number + Name + Arrows (↑ ↓) + Quick Actions (⚡ ✎ 🗑)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Text(
                            text = provider.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Up and Down Reordering Arrows
                        IconButton(
                            onClick = { viewModel.moveProviderUp(provider.id) },
                            enabled = index > 0,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(16.dp))
                        }

                        IconButton(
                            onClick = { viewModel.moveProviderDown(provider.id) },
                            enabled = index < providers.lastIndex,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(16.dp))
                        }
                    }

                    // Quick Action Icons: Test ⚡, Edit ✎, Delete 🗑
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val firstModel = models.firstOrNull { it.providerId == provider.id }
                                if (firstModel != null) {
                                    viewModel.testAiModelConnection(firstModel.id)
                                } else {
                                    viewModel.discoverProviderModels(provider.id)
                                }
                            },
                            enabled = !isTestingProv,
                            modifier = Modifier.size(32.dp)
                        ) {
                            if (isTestingProv) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Bolt, contentDescription = "Test API", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }

                        IconButton(
                            onClick = { onOpenEditProviderDialog(provider) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Provider", modifier = Modifier.size(18.dp))
                        }

                        if (providers.size > 1) {
                            IconButton(
                                onClick = { viewModel.deleteAdminProvider(provider.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = "Delete Provider", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Badges & Keys Row: [Enabled/Disabled] [Health OK] Masked Key
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (provider.isEnabled) Color(0xFF1B5E20).copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (provider.isEnabled) "Enabled" else "Disabled",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (provider.isEnabled) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    HealthBadge(status = provider.healthStatus)

                    val maskedKey = if (provider.maskedApiKey.isNotBlank()) provider.maskedApiKey else "••••••••"
                    Text(
                        text = maskedKey,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Capabilities text summary
                val capabilitiesSummary = provider.supportedCapabilities.joinToString(", ") { cap ->
                    when (cap) {
                        ModelCapability.TEXT_GENERATION, ModelCapability.CODING -> "chat"
                        ModelCapability.IMAGE_GENERATION, ModelCapability.IMAGE_EDITING -> "images"
                        ModelCapability.VIDEO_GENERATION -> "video"
                        ModelCapability.SPEECH_TO_TEXT, ModelCapability.TEXT_TO_SPEECH -> "voice"
                        else -> cap.badge.lowercase()
                    }
                }.ifBlank { "chat, images, video" }

                Text(
                    text = capabilitiesSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Footer Row: Last used timestamp & error count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val lastUsedText = if (provider.lastSuccessfulRequestAt > 0L) {
                        "Last used: ${sdf.format(Date(provider.lastSuccessfulRequestAt))}"
                    } else "Last used: Never"

                    Text(
                        text = "$lastUsedText • Errors: ${provider.errorCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (provider.errorCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Switch(
                        checked = provider.isEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.toggleProviderEnabled(provider.id, enabled)
                        }
                    )
                }

                if (provTestResult != null) {
                    TestStatusBanner(testResult = provTestResult)
                }
            }
        }
    }

    // 3. Universal Model Registry Filter Bar
    item {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dynamic Model Registry (${models.size} total)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Filter by Provider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedProviderFilter == "ALL",
                    onClick = { onSelectProviderFilter("ALL") },
                    label = { Text("All Providers") }
                )
                providers.forEach { prov ->
                    FilterChip(
                        selected = selectedProviderFilter == prov.id,
                        onClick = { onSelectProviderFilter(prov.id) },
                        label = { Text(prov.name) }
                    )
                }
            }

            // Filter by Capability
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCapabilityFilter == null,
                    onClick = { onSelectCapabilityFilter(null) },
                    label = { Text("All Capabilities") }
                )
                ModelCapability.entries.forEach { cap ->
                    FilterChip(
                        selected = selectedCapabilityFilter == cap,
                        onClick = { onSelectCapabilityFilter(cap) },
                        label = { Text(cap.badge) }
                    )
                }
            }
        }
    }

    // 4. Filtered Universal Model Cards
    val filteredModels = models.filter { model ->
        val matchesProv = selectedProviderFilter == "ALL" || model.providerId == selectedProviderFilter
        val matchesCap = selectedCapabilityFilter == null ||
            model.capability == selectedCapabilityFilter ||
            selectedCapabilityFilter in model.capabilities
        matchesProv && matchesCap
    }.sortedWith(
        compareByDescending<AIModelConfig> { it.isEnabled }
            .thenBy { it.priority }
            .thenBy { it.fallbackPriority }
    )

    items(filteredModels, key = { it.id }) { model ->
        val provider = providers.find { it.id == model.providerId }
        val testResult = apiTestResults[model.id]
        val isTestingThis = testingTargetId == model.id
        var showProviderSwitchMenu by remember { mutableStateOf(false) }

        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_model_card_${model.id}")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Model Name, Provider, Model ID, Status, Health, Enable Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = model.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            HealthBadge(status = model.healthStatus)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (model.isEnabled) Color(0xFF1B5E20).copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (model.isEnabled) "ENABLED" else "DISABLED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (model.isEnabled) Color(0xFF2E7D32)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Provider: ${provider?.name ?: model.providerName} • ID: ${model.modelIdentifier}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Endpoint: ${model.apiEndpoint} • Format: ${model.requestFormat}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = model.isEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.toggleModelEnabled(model.id, enabled)
                        }
                    )
                }

                // Capabilities & Modality Badges
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaBadge("Primary: ${model.capability.badge}", isPrimary = true)
                    if (model.supportsReasoning) MetaBadge("Reasoning")
                    if (model.supportsVision) MetaBadge("Vision")
                    if (model.supportsImageGeneration) MetaBadge("Image Gen")
                    if (model.supportsImageEditing) MetaBadge("Image Edit")
                    if (model.supportsSpeechToText) MetaBadge("STT")
                    if (model.supportsTextToSpeech) MetaBadge("TTS")
                    if (model.supportsAudioInput || model.supportsAudioOutput) MetaBadge("Audio I/O")
                    if (model.supportsFunctionCalling) MetaBadge("Tools")
                    if (model.supportsStructuredOutput) MetaBadge("JSON/Schema")
                    if (model.supportsWebSearch) MetaBadge("Web Search")
                }

                // Priority, Cost, Context, Modalities Row
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaBadge("Priority: ${model.priority} (Fallback: ${model.fallbackPriority})")
                    MetaBadge("Cost: ${model.costInfo.ifBlank { "$${model.costPer1kTokens}/1K" }}")
                    MetaBadge("In: ${model.inputModalities.joinToString(",")} → Out: ${model.outputModalities.joinToString(",")}")
                    MetaBadge("Ctx: ${model.contextWindowTokens / 1000}K • MaxOut: ${model.maxOutputTokens}")
                }

                // Last Test Result Summary
                Text(
                    text = "Last Test Result: ${model.lastTestStatus}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (testResult != null) {
                    TestStatusBanner(testResult = testResult)
                }

                // Action Row 1: [Edit] [Test API] [Duplicate] [Delete]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenEditModelDialog(model) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelSmall)
                    }

                    FilledTonalButton(
                        onClick = { viewModel.testAiModelConnection(model.id) },
                        enabled = !isTestingThis,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("test_model_api_${model.id}")
                    ) {
                        if (isTestingThis) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Testing…", style = MaterialTheme.typography.labelSmall)
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Test API", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.duplicateAdminModel(model.id) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelSmall)
                    }

                    TextButton(
                        onClick = { viewModel.deleteAdminModel(model.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = "Delete model", modifier = Modifier.size(17.dp))
                    }
                }

                // Action Row 2: Quick Priority & Quick Change Provider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Priority Order:", style = MaterialTheme.typography.labelSmall)
                        OutlinedButton(
                            onClick = {
                                viewModel.updateAdminModelPriority(
                                    modelId = model.id,
                                    priority = (model.priority - 1).coerceAtLeast(1),
                                    fallbackPriority = (model.fallbackPriority - 1).coerceAtLeast(1)
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Higher Priority", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Promote", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.updateAdminModelPriority(
                                    modelId = model.id,
                                    priority = model.priority + 1,
                                    fallbackPriority = model.fallbackPriority + 1
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Lower Priority", modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Demote", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Box {
                        TextButton(
                            onClick = { showProviderSwitchMenu = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Change Provider", style = MaterialTheme.typography.labelSmall)
                        }
                        DropdownMenu(
                            expanded = showProviderSwitchMenu,
                            onDismissRequest = { showProviderSwitchMenu = false }
                        ) {
                            providers.forEach { targetProv ->
                                DropdownMenuItem(
                                    text = { Text("${targetProv.name} (${targetProv.protocol})") },
                                    onClick = {
                                        showProviderSwitchMenu = false
                                        viewModel.saveOrUpdateAdminModel(
                                            existingModelId = model.id,
                                            existingProviderId = targetProv.id,
                                            providerName = targetProv.name,
                                            providerType = targetProv.providerType,
                                            baseUrl = targetProv.baseUrl,
                                            apiKey = "",
                                            modelDisplayName = model.displayName,
                                            modelIdentifier = model.modelIdentifier,
                                            capability = model.capability,
                                            capabilities = model.capabilities,
                                            tier = model.tier,
                                            apiEndpoint = model.apiEndpoint,
                                            apiType = targetProv.apiType,
                                            requestFormat = targetProv.requestFormat,
                                            inputModalities = model.inputModalities,
                                            outputModalities = model.outputModalities,
                                            customHeadersJson = model.customHeadersJson,
                                            priority = model.priority,
                                            fallbackPriority = model.fallbackPriority,
                                            creditsPerRequest = model.creditsPerRequest,
                                            costPer1kTokens = model.costPer1kTokens,
                                            costInfo = model.costInfo,
                                            isEnabled = model.isEnabled,
                                            contextWindowTokens = model.contextWindowTokens,
                                            maxOutputTokens = model.maxOutputTokens,
                                            supportsStreaming = model.supportsStreaming,
                                            supportsReasoning = model.supportsReasoning,
                                            supportsVision = model.supportsVision,
                                            supportsImageGeneration = model.supportsImageGeneration,
                                            supportsImageEditing = model.supportsImageEditing,
                                            supportsAudioInput = model.supportsAudioInput,
                                            supportsAudioOutput = model.supportsAudioOutput,
                                            supportsSpeechToText = model.supportsSpeechToText,
                                            supportsTextToSpeech = model.supportsTextToSpeech,
                                            supportsFunctionCalling = model.supportsFunctionCalling,
                                            supportsStructuredOutput = model.supportsStructuredOutput,
                                            supportsWebSearch = model.supportsWebSearch,
                                            description = model.description
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.unifiedRouterAndFallbackItems(
    viewModel: MainViewModel,
    providers: List<AIProviderConfig>,
    models: List<AIModelConfig>,
    routingConfig: Map<ModelCapability, ModelRoutingConfig>,
    routerAttemptLogs: List<RouterAttemptLog>
) {
    item {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Route, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "AIRequestRouter & Multi-Level Fallback System",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Every user request passes through AIRequestRouter. It inspects the request capability, validates input/output modalities, strips unsupported parameters, routes to the highest-priority compatible model, and automatically fails over across OpenAI → Indos → OpenRouter → Aether Neural Engine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Capability Routing & Live Fallback Chain Preview
    items(ModelCapability.entries.toList(), key = { "route_${it.name}" }) { capability ->
        val currentRoute = routingConfig[capability]
        val compatibleCandidates = models.filter { model ->
            val prov = providers.find { it.id == model.providerId }
            val hasCap = model.capability == capability || capability in model.capabilities
            model.isEnabled && (prov == null || prov.isEnabled) && hasCap
        }.sortedWith(
            compareByDescending<AIModelConfig> { it.id == currentRoute?.modelId }
                .thenBy { providers.find { p -> p.id == it.providerId }?.priority ?: 99 }
                .thenBy { it.priority }
                .thenBy { it.fallbackPriority }
        )
        val assignedModel = compatibleCandidates.firstOrNull()
        var dropdownExpanded by remember { mutableStateOf(false) }

        Card(
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${capability.label} (${capability.badge})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (assignedModel != null) {
                                "Primary: ${assignedModel.displayName} (${assignedModel.providerName})"
                            } else {
                                "No enabled model supports ${capability.label}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (assignedModel != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }

                    Box {
                        OutlinedButton(onClick = { dropdownExpanded = true }) {
                            Text("Primary Model", style = MaterialTheme.typography.labelSmall)
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            compatibleCandidates.forEach { candidate ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(candidate.displayName, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${candidate.providerName} • ${candidate.modelIdentifier} (P${candidate.priority})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    },
                                    onClick = {
                                        dropdownExpanded = false
                                        viewModel.updateCapabilityRouting(capability, candidate.id)
                                    }
                                )
                            }
                        }
                    }
                }

                if (compatibleCandidates.size > 1) {
                    val chainText = compatibleCandidates.take(5).joinToString(" → ") {
                        "${it.providerName}: ${it.displayName}"
                    }
                    Text(
                        text = "Fallback Chain (${compatibleCandidates.size} eligible): $chainText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Internal Router Attempt Logs Section
    item {
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Internal Router Attempt & Failover Logs (${routerAttemptLogs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real failure reasons, latency, HTTP status, attempt count, and final selected model (API keys are never logged).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { viewModel.clearRouterAttemptLogs() }) {
                        Text("Clear Logs", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    if (routerAttemptLogs.isEmpty()) {
        item {
            Text(
                text = "No router attempt logs yet. Send a chat, vision, coding, or image request to inspect live routing telemetry.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    } else {
        items(routerAttemptLogs.take(40), key = { it.id }) { log ->
            val sdf = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (log.isSuccess) {
                        Color(0xFF1B5E20).copy(alpha = 0.10f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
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
                        Text(
                            text = "${if (log.isSuccess) "✓ SUCCESS" else "✗ FAILED"} • ${log.providerName} / ${log.modelIdentifier}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (log.isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "${log.latencyMs} ms • #${log.attemptNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = "Capability: ${log.capability} • ReqID: ${log.requestId} • HTTP: ${log.httpStatus} • Code: ${log.errorCode}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace
                    )
                    if (log.errorMessage.isNotBlank()) {
                        Text(
                            text = "Reason: ${log.errorMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (log.finalSelectedModel.isNotBlank()) {
                        Text(
                            text = "Final Selected Model: ${log.finalSelectedModel} (${sdf.format(Date(log.timestamp))})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthBadge(status: String) {
    val normalized = status.uppercase()
    val (bg, fg, label) = when (normalized) {
        "HEALTHY" -> Triple(Color(0xFF1B5E20).copy(alpha = 0.16f), Color(0xFF2E7D32), "HEALTHY")
        "BALANCE_ERROR" -> Triple(Color(0xFFE65100).copy(alpha = 0.18f), Color(0xFFEF6C00), "BALANCE ERROR")
        "AUTH_ERROR" -> Triple(Color(0xFFB71C1C).copy(alpha = 0.18f), Color(0xFFC62828), "AUTH ERROR")
        "NOT_FOUND" -> Triple(Color(0xFF6A1B9A).copy(alpha = 0.16f), Color(0xFF8E24AA), "NOT FOUND (404)")
        "UNSUPPORTED" -> Triple(Color(0xFFE65100).copy(alpha = 0.16f), Color(0xFFD84315), "UNSUPPORTED")
        "DEGRADED" -> Triple(Color(0xFFE65100).copy(alpha = 0.16f), Color(0xFFEF6C00), "DEGRADED")
        "UNAVAILABLE", "UNHEALTHY" -> Triple(Color(0xFFB71C1C).copy(alpha = 0.16f), Color(0xFFC62828), "UNAVAILABLE")
        "UNTESTED" -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, "UNTESTED")
        else -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, normalized)
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MetaBadge(
    text: String,
    isPrimary: Boolean = false,
    isWarning: Boolean = false
) {
    val bg = when {
        isWarning -> MaterialTheme.colorScheme.errorContainer
        isPrimary -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }
    val fg = when {
        isWarning -> MaterialTheme.colorScheme.onErrorContainer
        isPrimary -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TestStatusBanner(testResult: ApiTestResult) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (testResult.isSuccess) Color(0xFF1B5E20).copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (testResult.isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (testResult.isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = testResult.statusTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (testResult.isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = testResult.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (testResult.isSuccess) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
fun ModelTagChip(
    modelId: String,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.padding(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = modelId,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $modelId",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .size(14.dp)
                    .clickable { onRemove() }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedProviderEditDialog(
    editingProvider: AIProviderConfig?,
    onDismiss: () -> Unit,
    onSave: (
        existingProviderId: String?,
        name: String,
        type: ProviderType,
        protocol: String,
        baseUrl: String,
        apiKey: String,
        isEnabled: Boolean,
        priority: Int,
        isDefaultProvider: Boolean,
        supportedCapabilitiesCsv: String,
        requestFormat: String,
        timeoutSeconds: Int,
        retryCount: Int,
        costInfo: String,
        customHeadersJson: String
    ) -> Unit
) {
    var selectedType by remember(editingProvider) {
        mutableStateOf(editingProvider?.providerType ?: ProviderType.INDOS)
    }
    var name by remember(editingProvider) {
        mutableStateOf(editingProvider?.name ?: selectedType.label)
    }
    var baseUrl by remember(editingProvider) {
        mutableStateOf(editingProvider?.baseUrl ?: selectedType.defaultBaseUrl)
    }
    var apiKey by remember(editingProvider) { mutableStateOf("") }
    var isEnabled by remember(editingProvider) { mutableStateOf(editingProvider?.isEnabled ?: true) }
    var showPassword by remember { mutableStateOf(false) }

    var chatModel by remember(editingProvider, selectedType) {
        mutableStateOf(
            when (selectedType) {
                ProviderType.INDOS -> "openai/gpt-5.6-luna"
                ProviderType.KIE_AI -> "openai/gpt-5.6-luna"
                ProviderType.OPENROUTER -> "anthropic/claude-3.5-sonnet"
                ProviderType.OPENAI -> "gpt-4o"
                else -> "default"
            }
        )
    }

    var imageModel by remember(editingProvider, selectedType) {
        mutableStateOf(
            when (selectedType) {
                ProviderType.INDOS -> ""
                ProviderType.KIE_AI -> "flux-3/klein-text-to-image"
                ProviderType.OPENROUTER -> "openrouter/meta/muse-image"
                ProviderType.OPENAI -> "dall-e-3"
                else -> ""
            }
        )
    }

    var textModels by remember(editingProvider, selectedType) {
        mutableStateOf(
            when (selectedType) {
                ProviderType.INDOS -> listOf(
                    "DeepInfra/zai-org/GLM-5.3-Flash",
                    "DeepInfra/Qwen/Qwen3-Max-Thinking",
                    "DeepInfra/moonshotai/Kimi-K2.7-Code",
                    "Sarvam/sarvam-105b-conversations"
                )
                ProviderType.KIE_AI -> emptyList()
                ProviderType.OPENROUTER -> listOf("anthropic/claude-3.5-sonnet", "openai/gpt-4o")
                ProviderType.OPENAI -> listOf("gpt-4o", "gpt-4o-mini")
                else -> listOf("custom-text-model")
            }
        )
    }

    var imageModels by remember(editingProvider, selectedType) {
        mutableStateOf(
            when (selectedType) {
                ProviderType.INDOS -> emptyList()
                ProviderType.KIE_AI -> listOf("google/imagen4", "flux-3/klein-text-to-image", "nano-banana-pro", "flux-2")
                ProviderType.OPENROUTER -> listOf("openrouter/meta/muse-image")
                ProviderType.OPENAI -> listOf("dall-e-3")
                else -> emptyList()
            }
        )
    }

    var videoModels by remember(editingProvider, selectedType) {
        mutableStateOf(
            when (selectedType) {
                ProviderType.MIXROUTE -> listOf("dreamina-seedance-2-5-260628", "kling-3.0-omni", "kling-3.0")
                ProviderType.INDOS -> emptyList()
                ProviderType.KIE_AI -> listOf("wan/2-2-a14b-text-to-video-turbo", "wan/2-2-a14b-image-to-video-turbo", "wan-2.1")
                else -> emptyList()
            }
        )
    }

    var voiceModels by remember(editingProvider, selectedType) {
        mutableStateOf(
            when (selectedType) {
                ProviderType.INDOS -> listOf("sarvam/hindi-tts-1")
                ProviderType.KIE_AI -> listOf("eleven-labs-turbo-v2")
                else -> emptyList()
            }
        )
    }

    var newModelCapability by remember { mutableStateOf("Text") }
    var newModelId by remember { mutableStateOf("") }

    var chatChecked by remember(editingProvider) { mutableStateOf(true) }
    var imagesChecked by remember(editingProvider, selectedType) {
        mutableStateOf(selectedType != ProviderType.INDOS)
    }
    var videoChecked by remember(editingProvider, selectedType) {
        mutableStateOf(selectedType != ProviderType.INDOS)
    }
    var voiceChecked by remember(editingProvider) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, Color(0xFF1E88E5)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Row 1: Provider selector and Label
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Provider",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        var providerMenuExpanded by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { providerMenuExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val provLabel = when (selectedType) {
                                        ProviderType.MIXROUTE -> "MixRoute AI (Seedance 2.5 & Kling 3.0)"
                                        ProviderType.INDOS -> "Indos (India AI API)"
                                        ProviderType.KIE_AI -> "Key.ai (KIE.AI)"
                                        ProviderType.OPENROUTER -> "OpenRouter"
                                        ProviderType.OPENAI -> "OpenAI"
                                        ProviderType.OPENAI_COMPATIBLE -> "Custom"
                                        ProviderType.GOOGLE_GEMINI -> "Google Gemini"
                                        else -> selectedType.label
                                    }
                                    Text(
                                        text = provLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = providerMenuExpanded,
                                onDismissRequest = { providerMenuExpanded = false }
                            ) {
                                listOf(
                                    ProviderType.MIXROUTE to "MixRoute AI (Seedance 2.5 & Kling 3.0)",
                                    ProviderType.INDOS to "Indos (India AI API)",
                                    ProviderType.KIE_AI to "Key.ai (KIE.AI)",
                                    ProviderType.OPENROUTER to "OpenRouter",
                                    ProviderType.OPENAI to "OpenAI",
                                    ProviderType.OPENAI_COMPATIBLE to "Custom",
                                    ProviderType.GOOGLE_GEMINI to "Google Gemini"
                                ).forEach { (pt, labelText) ->
                                    DropdownMenuItem(
                                        text = { Text(labelText) },
                                        onClick = {
                                            selectedType = pt
                                            providerMenuExpanded = false
                                            if (editingProvider == null || name.isBlank() || name == editingProvider.name) {
                                                name = labelText
                                            }
                                            baseUrl = pt.defaultBaseUrl
                                            if (pt == ProviderType.INDOS) {
                                                imagesChecked = false
                                                videoChecked = false
                                            } else {
                                                imagesChecked = true
                                                videoChecked = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Label",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Row 2: API key input
                Column {
                    Text(
                        text = "API key (leave empty to keep the current key)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        placeholder = { Text("sk-...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle API key visibility"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Row 3: Chat model & Image model
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat model",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = chatModel,
                            onValueChange = { chatModel = it },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Image model",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = if (selectedType == ProviderType.INDOS) "" else imageModel,
                            onValueChange = { imageModel = it },
                            placeholder = {
                                Text(if (selectedType == ProviderType.INDOS) "(Key.ai only)" else "nano-banana-pro")
                            },
                            enabled = selectedType != ProviderType.INDOS,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Row 4: Base URL
                Column {
                    Text(
                        text = "Base URL (only for Custom / self-hosted)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Row 5: Inner Card: Models on this key
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Models on this key",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Add as many text, image, video and voice models as you want.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    when (selectedType) {
                                        ProviderType.INDOS -> {
                                            textModels = listOf("openai/gpt-5.6-luna", "Novita/xiaomimimo/mimo-v2.5", "Deepseek/deepseek-v4-pro", "Sarvam/saaras:v4")
                                            imageModels = emptyList()
                                            videoModels = emptyList()
                                            voiceModels = listOf("sarvam/hindi-tts-1")
                                        }
                                        ProviderType.KIE_AI -> {
                                            textModels = listOf("openai/gpt-5.6-luna", "claude-3-7-sonnet", "deepseek-r1")
                                            imageModels = listOf("nano-banana-pro", "gpt-image-1", "flux-pro")
                                            videoModels = listOf("kling-video-1.5", "wan-video-2.1")
                                            voiceModels = listOf("eleven-labs-turbo-v2")
                                        }
                                        else -> {}
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Fetch models", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // Text section
                        Text("Text (${textModels.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        if (textModels.isEmpty()) {
                            Text("none", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                textModels.forEach { mId ->
                                    ModelTagChip(mId, onRemove = { textModels = textModels.filter { it != mId } })
                                }
                            }
                        }

                        // Image section
                        Text("Image (${imageModels.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        if (imageModels.isEmpty()) {
                            Text("none", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                imageModels.forEach { mId ->
                                    ModelTagChip(mId, onRemove = { imageModels = imageModels.filter { it != mId } })
                                }
                            }
                        }

                        // Video section
                        Text("Video (${videoModels.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        if (videoModels.isEmpty()) {
                            Text("none", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                videoModels.forEach { mId ->
                                    ModelTagChip(mId, onRemove = { videoModels = videoModels.filter { it != mId } })
                                }
                            }
                        }

                        // Voice section
                        Text("Voice (${voiceModels.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        if (voiceModels.isEmpty()) {
                            Text("none", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                voiceModels.forEach { mId ->
                                    ModelTagChip(mId, onRemove = { voiceModels = voiceModels.filter { it != mId } })
                                }
                            }
                        }

                        // Add model row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var capabilityMenuExpanded by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.weight(0.35f)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { capabilityMenuExpanded = true }
                                        .padding(horizontal = 8.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(newModelCapability, style = MaterialTheme.typography.bodySmall)
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = capabilityMenuExpanded,
                                    onDismissRequest = { capabilityMenuExpanded = false }
                                ) {
                                    val availableCaps = if (selectedType == ProviderType.INDOS) {
                                        listOf("Text", "Voice")
                                    } else {
                                        listOf("Text", "Image", "Video", "Voice")
                                    }
                                    availableCaps.forEach { cap ->
                                        DropdownMenuItem(
                                            text = { Text(cap) },
                                            onClick = {
                                                newModelCapability = cap
                                                capabilityMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = newModelId,
                                onValueChange = { newModelId = it },
                                placeholder = { Text("model-id", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.55f)
                            )

                            IconButton(
                                onClick = {
                                    val trimmed = newModelId.trim()
                                    if (trimmed.isNotBlank()) {
                                        when (newModelCapability) {
                                            "Text" -> if (!textModels.contains(trimmed)) textModels = textModels + trimmed
                                            "Image" -> if (!imageModels.contains(trimmed)) imageModels = imageModels + trimmed
                                            "Video" -> if (!videoModels.contains(trimmed)) videoModels = videoModels + trimmed
                                            "Voice" -> if (!voiceModels.contains(trimmed)) voiceModels = voiceModels + trimmed
                                        }
                                        newModelId = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add model", tint = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }

                // Row 6: Checkboxes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = chatChecked, onCheckedChange = { chatChecked = it })
                        Text("Chat", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = imagesChecked,
                            onCheckedChange = { imagesChecked = it },
                            enabled = selectedType != ProviderType.INDOS
                        )
                        Text(
                            text = "Images",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedType == ProviderType.INDOS) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = videoChecked,
                            onCheckedChange = { videoChecked = it },
                            enabled = selectedType != ProviderType.INDOS
                        )
                        Text(
                            text = "Video",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedType == ProviderType.INDOS) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = voiceChecked, onCheckedChange = { voiceChecked = it })
                        Text("Voice", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isEnabled, onCheckedChange = { isEnabled = it })
                        Text("Enabled", style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Row 7: Action buttons (Cancel & Save)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val capsList = mutableListOf<String>()
                            if (chatChecked) {
                                capsList.add("TEXT_GENERATION")
                                capsList.add("CODING")
                                capsList.add("ANALYSIS_REASONING")
                            }
                            if (imagesChecked && selectedType != ProviderType.INDOS) {
                                capsList.add("IMAGE_GENERATION")
                                capsList.add("IMAGE_EDITING")
                            }
                            if (videoChecked && selectedType != ProviderType.INDOS) {
                                capsList.add("VIDEO_GENERATION")
                            }
                            if (voiceChecked) {
                                capsList.add("SPEECH_TO_TEXT")
                                capsList.add("TEXT_TO_SPEECH")
                            }
                            val capsCsv = capsList.joinToString(",").ifBlank { "TEXT_GENERATION" }

                            onSave(
                                editingProvider?.id,
                                name,
                                selectedType,
                                selectedType.name,
                                baseUrl,
                                apiKey,
                                isEnabled,
                                editingProvider?.priority ?: 1,
                                editingProvider?.isDefault ?: false,
                                capsCsv,
                                selectedType.defaultRequestFormat,
                                editingProvider?.timeoutSeconds ?: 60,
                                editingProvider?.retryCount ?: 2,
                                editingProvider?.costInfo ?: "Standard API pricing",
                                editingProvider?.customHeadersJson ?: "{}"
                            )
                        },
                        enabled = name.isNotBlank() && baseUrl.isNotBlank()
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalModelEditDialog(
    editingModel: AIModelConfig?,
    providers: List<AIProviderConfig>,
    onDismiss: () -> Unit,
    onSave: (
        existingModelId: String?,
        existingProviderId: String?,
        providerName: String,
        providerType: ProviderType,
        baseUrl: String,
        apiKey: String,
        modelDisplayName: String,
        modelIdentifier: String,
        apiEndpoint: String,
        capability: ModelCapability,
        supportedCapabilitiesCsv: String,
        tier: ModelTier,
        apiType: String,
        requestFormat: String,
        inputModalitiesCsv: String,
        outputModalitiesCsv: String,
        contextWindow: Int,
        maxOutputTokens: Int,
        supportsReasoning: Boolean,
        supportsVision: Boolean,
        supportsImageGeneration: Boolean,
        supportsImageEditing: Boolean,
        supportsAudioInput: Boolean,
        supportsAudioOutput: Boolean,
        supportsSpeechToText: Boolean,
        supportsTextToSpeech: Boolean,
        supportsToolCalling: Boolean,
        supportsStructuredOutput: Boolean,
        supportsWebSearch: Boolean,
        customHeadersJson: String,
        priority: Int,
        fallbackPriority: Int,
        creditsPerRequest: Int,
        costPer1kTokens: Double,
        costInfo: String,
        isEnabled: Boolean
    ) -> Unit
) {
    val initialProvider = remember(editingModel, providers) {
        providers.find { it.id == editingModel?.providerId } ?: providers.firstOrNull()
    }
    var selectedProviderId by remember(editingModel) {
        mutableStateOf(initialProvider?.id ?: "provider_indos")
    }
    val currentProvider = providers.find { it.id == selectedProviderId } ?: initialProvider

    var provName by remember(currentProvider) {
        mutableStateOf(currentProvider?.name ?: "Indos")
    }
    var selectedProvType by remember(currentProvider) {
        mutableStateOf(currentProvider?.providerType ?: ProviderType.INDOS)
    }
    var provUrl by remember(currentProvider) {
        mutableStateOf(currentProvider?.baseUrl ?: "https://api.indos.tech/v1")
    }
    var provApiKey by remember { mutableStateOf("") }

    var displayName by remember(editingModel) {
        mutableStateOf(editingModel?.displayName ?: "")
    }
    var modelId by remember(editingModel) {
        mutableStateOf(editingModel?.modelIdentifier ?: "")
    }
    var apiEndpoint by remember(editingModel) {
        mutableStateOf(editingModel?.apiEndpoint ?: "/chat/completions")
    }
    var primaryCapability by remember(editingModel) {
        mutableStateOf(editingModel?.capability ?: ModelCapability.TEXT_GENERATION)
    }
    var requestFormat by remember(editingModel) {
        mutableStateOf(editingModel?.requestFormat ?: "OPENAI_CHAT")
    }
    var inputModalitiesCsv by remember(editingModel) {
        mutableStateOf(editingModel?.inputModalities?.joinToString(",") ?: "text,image")
    }
    var outputModalitiesCsv by remember(editingModel) {
        mutableStateOf(editingModel?.outputModalities?.joinToString(",") ?: "text")
    }
    var contextWindow by remember(editingModel) {
        mutableStateOf((editingModel?.contextWindowTokens ?: 128000).toString())
    }
    var maxOutputTokens by remember(editingModel) {
        mutableStateOf((editingModel?.maxOutputTokens ?: 8192).toString())
    }

    var supportsReasoning by remember(editingModel) {
        mutableStateOf(editingModel?.supportsReasoning ?: false)
    }
    var supportsVision by remember(editingModel) {
        mutableStateOf(editingModel?.supportsVision ?: true)
    }
    var supportsImageGeneration by remember(editingModel) {
        mutableStateOf(editingModel?.supportsImageGeneration ?: false)
    }
    var supportsImageEditing by remember(editingModel) {
        mutableStateOf(editingModel?.supportsImageEditing ?: false)
    }
    var supportsAudioInput by remember(editingModel) {
        mutableStateOf(editingModel?.supportsAudioInput ?: false)
    }
    var supportsAudioOutput by remember(editingModel) {
        mutableStateOf(editingModel?.supportsAudioOutput ?: false)
    }
    var supportsSpeechToText by remember(editingModel) {
        mutableStateOf(editingModel?.supportsSpeechToText ?: false)
    }
    var supportsTextToSpeech by remember(editingModel) {
        mutableStateOf(editingModel?.supportsTextToSpeech ?: false)
    }
    var supportsToolCalling by remember(editingModel) {
        mutableStateOf(editingModel?.supportsFunctionCalling ?: true)
    }
    var supportsStructuredOutput by remember(editingModel) {
        mutableStateOf(editingModel?.supportsStructuredOutput ?: true)
    }
    var supportsWebSearch by remember(editingModel) {
        mutableStateOf(editingModel?.supportsWebSearch ?: false)
    }

    var priority by remember(editingModel) {
        mutableStateOf((editingModel?.priority ?: 1).toString())
    }
    var fallbackPriority by remember(editingModel) {
        mutableStateOf((editingModel?.fallbackPriority ?: 1).toString())
    }
    var creditsPerReq by remember(editingModel) {
        mutableStateOf((editingModel?.creditsPerRequest ?: 1).toString())
    }
    var costPer1k by remember(editingModel) {
        mutableStateOf((editingModel?.costPer1kTokens ?: 0.002).toString())
    }
    var costInfo by remember(editingModel) {
        mutableStateOf(editingModel?.costInfo ?: "$0.002 / 1K tokens")
    }
    var customHeadersJson by remember(editingModel) {
        mutableStateOf(editingModel?.customHeadersJson ?: "")
    }
    var isEnabled by remember(editingModel) {
        mutableStateOf(editingModel?.isEnabled ?: true)
    }

    val requestFormatPresets = listOf(
        "OPENAI_CHAT",
        "OPENAI_IMAGES",
        "INDOS_VIDEOS",
        "OPENAI_AUDIO_STT",
        "OPENAI_AUDIO_TTS",
        "OPENROUTER_CHAT",
        "GEMINI_GENERATE"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (editingModel != null) "Edit Model: ${editingModel.displayName}" else "Add Universal AI Model")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1. Select Provider", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    providers.forEach { p ->
                        FilterChip(
                            selected = selectedProviderId == p.id,
                            onClick = {
                                selectedProviderId = p.id
                                provName = p.name
                                selectedProvType = p.providerType
                                provUrl = p.baseUrl
                                requestFormat = p.requestFormat
                            },
                            label = { Text(p.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = provApiKey,
                    onValueChange = { provApiKey = it },
                    label = { Text("Provider API Key (Optional update, stored encrypted)") },
                    placeholder = { Text("Leave blank to use provider's saved key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("2. Model Identity & Protocol", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name (e.g., GPT-4o, Indos DeepSeek R1, Flux.1 Pro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = { Text("Model ID (e.g., gpt-4o, gpt-image-1, anthropic/claude-3.7-sonnet)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = apiEndpoint,
                    onValueChange = { apiEndpoint = it },
                    label = { Text("API Endpoint Path (e.g., /chat/completions, /images/generations)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Request Format Preset", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    requestFormatPresets.forEach { fmt ->
                        FilterChip(
                            selected = requestFormat == fmt,
                            onClick = {
                                requestFormat = fmt
                                apiEndpoint = when (fmt) {
                                    "OPENAI_IMAGES" -> "/images/generations"
                                    "INDOS_VIDEOS" -> "/videos"
                                    "OPENAI_AUDIO_STT" -> "/audio/transcriptions"
                                    "OPENAI_AUDIO_TTS" -> "/audio/speech"
                                    else -> "/chat/completions"
                                }
                            },
                            label = { Text(fmt) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("3. Primary Capability", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModelCapability.entries.forEach { cap ->
                        FilterChip(
                            selected = primaryCapability == cap,
                            onClick = {
                                primaryCapability = cap
                                when (cap) {
                                    ModelCapability.IMAGE_GENERATION -> {
                                        supportsImageGeneration = true
                                        requestFormat = "OPENAI_IMAGES"
                                        apiEndpoint = "/images/generations"
                                        outputModalitiesCsv = "image"
                                    }
                                    ModelCapability.IMAGE_EDITING -> {
                                        supportsImageEditing = true
                                        supportsVision = true
                                        requestFormat = "OPENAI_IMAGES"
                                        apiEndpoint = "/images/edits"
                                        inputModalitiesCsv = "text,image"
                                        outputModalitiesCsv = "image,text"
                                    }
                                    ModelCapability.VIDEO_GENERATION -> {
                                        requestFormat = "INDOS_VIDEOS"
                                        apiEndpoint = "/videos"
                                        inputModalitiesCsv = "text,image"
                                        outputModalitiesCsv = "video"
                                    }
                                    ModelCapability.VISION -> {
                                        supportsVision = true
                                        inputModalitiesCsv = "text,image"
                                    }
                                    ModelCapability.SPEECH_TO_TEXT -> {
                                        supportsSpeechToText = true
                                        supportsAudioInput = true
                                        requestFormat = "OPENAI_AUDIO_STT"
                                        apiEndpoint = "/audio/transcriptions"
                                        inputModalitiesCsv = "audio"
                                        outputModalitiesCsv = "text"
                                    }
                                    ModelCapability.TEXT_TO_SPEECH -> {
                                        supportsTextToSpeech = true
                                        supportsAudioOutput = true
                                        requestFormat = "OPENAI_AUDIO_TTS"
                                        apiEndpoint = "/audio/speech"
                                        inputModalitiesCsv = "text"
                                        outputModalitiesCsv = "audio"
                                    }
                                    ModelCapability.ANALYSIS_REASONING -> {
                                        supportsReasoning = true
                                    }
                                    else -> {}
                                }
                            },
                            label = { Text(cap.label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("4. Capabilities & Modalities Matrix", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputModalitiesCsv,
                        onValueChange = { inputModalitiesCsv = it },
                        label = { Text("Input Modalities (text,image,audio)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = outputModalitiesCsv,
                        onValueChange = { outputModalitiesCsv = it },
                        label = { Text("Output Modalities (text,image,audio)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contextWindow,
                        onValueChange = { contextWindow = it },
                        label = { Text("Context Window") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxOutputTokens,
                        onValueChange = { maxOutputTokens = it },
                        label = { Text("Max Output Tokens") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Capability Boolean Checkboxes
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CapabilityToggleChip("Reasoning", supportsReasoning) { supportsReasoning = it }
                    CapabilityToggleChip("Vision", supportsVision) { supportsVision = it }
                    CapabilityToggleChip("Image Gen", supportsImageGeneration) { supportsImageGeneration = it }
                    CapabilityToggleChip("Image Editing", supportsImageEditing) { supportsImageEditing = it }
                    CapabilityToggleChip("Audio Input", supportsAudioInput) { supportsAudioInput = it }
                    CapabilityToggleChip("Audio Output", supportsAudioOutput) { supportsAudioOutput = it }
                    CapabilityToggleChip("Speech-to-Text", supportsSpeechToText) { supportsSpeechToText = it }
                    CapabilityToggleChip("Text-to-Speech", supportsTextToSpeech) { supportsTextToSpeech = it }
                    CapabilityToggleChip("Tool / Function Calling", supportsToolCalling) { supportsToolCalling = it }
                    CapabilityToggleChip("Structured Output", supportsStructuredOutput) { supportsStructuredOutput = it }
                    CapabilityToggleChip("Web / Search", supportsWebSearch) { supportsWebSearch = it }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("5. Priority, Fallback & Cost", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priority,
                        onValueChange = { priority = it },
                        label = { Text("Priority (1=Highest)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fallbackPriority,
                        onValueChange = { fallbackPriority = it },
                        label = { Text("Fallback Priority") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costPer1k,
                        onValueChange = { costPer1k = it },
                        label = { Text("Cost / 1K Tokens ($)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = creditsPerReq,
                        onValueChange = { creditsPerReq = it },
                        label = { Text("Credits / Req") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = costInfo,
                    onValueChange = { costInfo = it },
                    label = { Text("Cost Display Label (e.g., $0.002 / 1K tokens, $0.04 / image)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = customHeadersJson,
                    onValueChange = { customHeadersJson = it },
                    label = { Text("Optional Model Headers JSON") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Model Enabled for Router Selection", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isEnabled, onCheckedChange = { isEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val caps = mutableSetOf(primaryCapability.name)
                    if (supportsReasoning) caps.add(ModelCapability.ANALYSIS_REASONING.name)
                    if (supportsVision) caps.add(ModelCapability.VISION.name)
                    if (supportsImageGeneration) caps.add(ModelCapability.IMAGE_GENERATION.name)
                    if (supportsImageEditing) caps.add(ModelCapability.IMAGE_EDITING.name)
                    if (supportsSpeechToText) caps.add(ModelCapability.SPEECH_TO_TEXT.name)
                    if (supportsTextToSpeech) caps.add(ModelCapability.TEXT_TO_SPEECH.name)
                    if (supportsAudioInput || supportsAudioOutput) caps.add(ModelCapability.AUDIO.name)
                    if (supportsWebSearch) caps.add(ModelCapability.WEB_SEARCH.name)
                    if (supportsToolCalling) caps.add(ModelCapability.CODING.name)

                    onSave(
                        editingModel?.id,
                        selectedProviderId,
                        provName,
                        selectedProvType,
                        provUrl,
                        provApiKey,
                        displayName.ifBlank { modelId },
                        modelId,
                        apiEndpoint,
                        primaryCapability,
                        caps.joinToString(","),
                        editingModel?.tier ?: ModelTier.ADVANCED,
                        selectedProvType.name,
                        requestFormat,
                        inputModalitiesCsv,
                        outputModalitiesCsv,
                        contextWindow.toIntOrNull() ?: 128000,
                        maxOutputTokens.toIntOrNull() ?: 8192,
                        supportsReasoning,
                        supportsVision,
                        supportsImageGeneration,
                        supportsImageEditing,
                        supportsAudioInput,
                        supportsAudioOutput,
                        supportsSpeechToText,
                        supportsTextToSpeech,
                        supportsToolCalling,
                        supportsStructuredOutput,
                        supportsWebSearch,
                        customHeadersJson,
                        priority.toIntOrNull() ?: 1,
                        fallbackPriority.toIntOrNull() ?: 1,
                        creditsPerReq.toIntOrNull() ?: 1,
                        costPer1k.toDoubleOrNull() ?: 0.0,
                        costInfo,
                        isEnabled
                    )
                },
                enabled = modelId.isNotBlank()
            ) {
                Text(if (editingModel != null) "Save Model Changes" else "Add Model to Registry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CapabilityToggleChip(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    FilterChip(
        selected = checked,
        onClick = { onCheckedChange(!checked) },
        label = { Text(label) }
    )
}
