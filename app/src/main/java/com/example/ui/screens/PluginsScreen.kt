package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PluginCategory
import com.example.domain.model.PluginDefinition
import com.example.domain.model.PluginStatus
import com.example.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginsScreen(viewModel: MainViewModel) {
    val plugins by viewModel.plugins.collectAsStateWithLifecycle()
    val activeReferencedPlugins by viewModel.activeReferencedPlugins.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf("") }
    var expandedDropdown by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var selectedPluginForDialog by remember { mutableStateOf<PluginDefinition?>(null) }

    val filteredPlugins = remember(plugins, searchQuery, selectedCategoryFilter) {
        val byQuery = if (searchQuery.isBlank()) plugins else {
            val q = searchQuery.trim().lowercase()
            plugins.filter {
                it.name.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.badgeText.lowercase().contains(q)
            }
        }
        when (selectedCategoryFilter) {
            "Installed" -> byQuery.filter { it.isInstalled }
            "Popular" -> byQuery.filter { !it.isInstalled || it.category == PluginCategory.DEVELOPER_TOOLS }
            else -> byQuery
        }
    }

    val installedPlugins = remember(filteredPlugins) { filteredPlugins.filter { it.isInstalled } }
    val popularPlugins = remember(filteredPlugins) {
        filteredPlugins.filter {
            !it.isInstalled && it.id in listOf(
                "plugin_gmail_assistant",
                "plugin_health_coach",
                "plugin_google_drive",
                "plugin_github_devops"
            )
        }
    }
    val newAndNoteworthyPlugins = remember(filteredPlugins, popularPlugins) {
        val popIds = popularPlugins.map { it.id }.toSet()
        filteredPlugins.filter { !it.isInstalled && it.id !in popIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar matching Screenshot 2
        TopAppBar(
            title = {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { expandedDropdown = !expandedDropdown }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Plugins",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Expand Plugins menu",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = expandedDropdown,
                        onDismissRequest = { expandedDropdown = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Plugins (${plugins.size})") },
                            onClick = { selectedCategoryFilter = "All"; expandedDropdown = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Installed (${plugins.count { it.isInstalled }})") },
                            onClick = { selectedCategoryFilter = "Installed"; expandedDropdown = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Popular & Developer Tools") },
                            onClick = { selectedCategoryFilter = "Popular"; expandedDropdown = false }
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("plugins_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            },
            actions = {
                IconButton(onClick = { viewModel.postSnackbar("Plugins synchronized • Made in India 🇮🇳") }) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh Plugins")
                }
            }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Installed Section matching Screenshot 2
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Installed",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${installedPlugins.size} active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Horizontal bubble icons row matching screenshot 2
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(installedPlugins.ifEmpty { plugins.take(5) }, key = { it.id }) { plugin ->
                            val isReferencedInChat = activeReferencedPlugins.any { it.id == plugin.id }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedPluginForDialog = plugin
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isReferencedInChat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                    shadowElevation = 2.dp
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = plugin.iconEmoji, style = MaterialTheme.typography.headlineSmall)
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = plugin.name.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Installed plugins list so user can also tap to open install/reference dialog directly
                    installedPlugins.forEach { plugin ->
                        val isReferenced = activeReferencedPlugins.any { it.id == plugin.id }
                        PluginListTile(
                            name = plugin.name,
                            desc = plugin.description,
                            isInstalled = true,
                            isReferencedInChat = isReferenced,
                            emoji = plugin.iconEmoji,
                            onClick = { selectedPluginForDialog = plugin },
                            onActionClick = {
                                viewModel.attachPluginToChat(plugin)
                                viewModel.navigateBack()
                            }
                        )
                    }
                }
            }

            // 2. Popular Section matching Screenshot 2
            if (popularPlugins.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Popular",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        popularPlugins.forEach { plugin ->
                            PluginListTile(
                                name = plugin.name,
                                desc = plugin.description,
                                isInstalled = plugin.isInstalled,
                                isReferencedInChat = activeReferencedPlugins.any { it.id == plugin.id },
                                emoji = plugin.iconEmoji,
                                onClick = { selectedPluginForDialog = plugin },
                                onActionClick = { selectedPluginForDialog = plugin }
                            )
                        }
                    }
                }
            }

            // 3. New & Noteworthy Section matching Screenshot 2
            if (newAndNoteworthyPlugins.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "New & Noteworthy",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        newAndNoteworthyPlugins.forEach { plugin ->
                            PluginListTile(
                                name = plugin.name,
                                desc = plugin.description,
                                isInstalled = plugin.isInstalled,
                                isReferencedInChat = activeReferencedPlugins.any { it.id == plugin.id },
                                emoji = plugin.iconEmoji,
                                onClick = { selectedPluginForDialog = plugin },
                                onActionClick = { selectedPluginForDialog = plugin }
                            )
                        }
                    }
                }
            }
        }

        // Search Bar at bottom matching Screenshot 2
        Surface(
            modifier = Modifier.fillMaxWidth(),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search plugins") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                singleLine = true
            )
        }
    }

    // Plugin Install / Use in Chat Dialog when any plugin is tapped
    selectedPluginForDialog?.let { plugin ->
        val latestPlugin = plugins.find { it.id == plugin.id } ?: plugin
        PluginActionDetailDialog(
            plugin = latestPlugin,
            onDismiss = { selectedPluginForDialog = null },
            onInstallPlugin = {
                viewModel.installPlugin(latestPlugin.id)
            },
            onUninstallPlugin = {
                viewModel.uninstallPlugin(latestPlugin.id)
                selectedPluginForDialog = null
            },
            onUseInChat = {
                viewModel.attachPluginToChat(latestPlugin)
                selectedPluginForDialog = null
                viewModel.navigateBack()
            }
        )
    }
}

@Composable
fun PluginActionDetailDialog(
    plugin: PluginDefinition,
    onDismiss: () -> Unit,
    onInstallPlugin: () -> Unit,
    onUninstallPlugin: () -> Unit,
    onUseInChat: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = plugin.iconEmoji, style = MaterialTheme.typography.headlineSmall)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plugin.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${plugin.badgeText} • ${plugin.version}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = plugin.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (plugin.capabilities.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Capabilities:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    plugin.capabilities.forEach { cap ->
                        Text(
                            text = "• ${cap.name}: ${cap.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (plugin.isInstalled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (plugin.isInstalled) {
                            "✓ Installed — Tap 'Use in Chat (@${plugin.name})' to add this plugin reference directly into your chat box."
                        } else {
                            "Tap 'Install Plugin' below to install ${plugin.name} and use it as a reference inside the chat box."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!plugin.isInstalled) {
                    Button(onClick = onInstallPlugin) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Install Plugin")
                    }
                } else {
                    Button(onClick = onUseInChat) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Use in Chat (@${plugin.name.substringBefore(" ")})")
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (plugin.isInstalled) {
                    TextButton(onClick = onUninstallPlugin) {
                        Text("Uninstall", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
fun PluginListTile(
    name: String,
    desc: String,
    isInstalled: Boolean,
    isReferencedInChat: Boolean = false,
    emoji: String,
    onClick: () -> Unit,
    onActionClick: () -> Unit = onClick
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (isInstalled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = emoji, style = MaterialTheme.typography.titleMedium)
                }
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isReferencedInChat) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "In Chat",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }

        IconButton(onClick = onActionClick) {
            Icon(
                imageVector = if (isInstalled) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
                contentDescription = if (isInstalled) "Installed — Use in Chat" else "Install Plugin",
                tint = if (isInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
