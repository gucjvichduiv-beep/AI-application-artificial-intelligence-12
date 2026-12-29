package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.Conversation
import com.example.domain.model.SortOption
import com.example.domain.model.AppDestination
import com.example.ui.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AetherNavigationDrawerContent(
    viewModel: MainViewModel,
    onCloseDrawer: () -> Unit
) {
    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val activeConversations by viewModel.activeConversations.collectAsStateWithLifecycle()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val creditBalance by viewModel.creditBalance.collectAsStateWithLifecycle()

    var conversationToRename by remember { mutableStateOf<Conversation?>(null) }
    var renameText by remember { mutableStateOf("") }
    var conversationToDelete by remember { mutableStateOf<Conversation?>(null) }
    var drawerSearchQuery by remember { mutableStateOf("") }

    val filteredDrawerConversations = remember(activeConversations, drawerSearchQuery) {
        if (drawerSearchQuery.isBlank()) {
            activeConversations
        } else {
            val q = drawerSearchQuery.trim()
            activeConversations.filter { conv ->
                conv.title.contains(q, ignoreCase = true) ||
                    conv.lastMessagePreview.contains(q, ignoreCase = true)
            }
        }
    }

    ModalDrawerSheet(
        modifier = Modifier
            .width(310.dp)
            .fillMaxHeight(),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 12.dp)
        ) {
            // 1. Clean Top Header: Pill Search Bar + Circular New Chat Compose Icon Button (100% matching reference)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("drawer_search_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (drawerSearchQuery.isEmpty()) {
                                Text(
                                    text = "Search",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = drawerSearchQuery,
                                onValueChange = {
                                    drawerSearchQuery = it
                                    viewModel.updateSearchQuery(it)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_search_input")
                            )
                        }
                        if (drawerSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    drawerSearchQuery = ""
                                    viewModel.updateSearchQuery("")
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Circular New Chat / Compose Icon Button on the right of Search bar
                Surface(
                    onClick = {
                        viewModel.startNewConversation()
                        onCloseDrawer()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("drawer_new_chat_icon_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = "New chat",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 2. Clean Primary Navigation Menu in Exact Reference Order:
            // New chat -> Images -> Videos -> Library -> Plugins
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Row 1: New chat
                CleanDrawerNavRow(
                    icon = Icons.Outlined.EditNote,
                    label = "New chat",
                    isSelected = false,
                    onClick = {
                        viewModel.startNewConversation()
                        onCloseDrawer()
                    },
                    testTag = "drawer_new_chat_button"
                )

                // Row 2: Images
                CleanDrawerNavRow(
                    icon = Icons.Outlined.Image,
                    label = "Images",
                    isSelected = currentDestination == AppDestination.IMAGES || currentDestination == AppDestination.IMAGE_STUDIO,
                    onClick = {
                        viewModel.navigateTo(AppDestination.IMAGES)
                        onCloseDrawer()
                    },
                    testTag = "drawer_images_shortcut"
                )

                // Row 3: Videos
                CleanDrawerNavRow(
                    icon = Icons.Outlined.Videocam,
                    label = "Videos",
                    isSelected = currentDestination == AppDestination.VIDEOS || currentDestination == AppDestination.VIDEO_STUDIO,
                    onClick = {
                        viewModel.navigateTo(AppDestination.VIDEOS)
                        onCloseDrawer()
                    },
                    testTag = "drawer_videos_shortcut"
                )

                // Row 4: Library
                CleanDrawerNavRow(
                    icon = Icons.Outlined.Folder,
                    label = "Library",
                    isSelected = currentDestination == AppDestination.LIBRARY || currentDestination == AppDestination.FILES,
                    onClick = {
                        viewModel.navigateTo(AppDestination.LIBRARY)
                        onCloseDrawer()
                    },
                    testTag = "drawer_library_shortcut"
                )

                // Row 5: Apps / Plugins
                CleanDrawerNavRow(
                    icon = Icons.Outlined.Extension,
                    label = "Apps & Plugins",
                    isSelected = currentDestination == AppDestination.PLUGINS,
                    onClick = {
                        viewModel.navigateTo(AppDestination.PLUGINS)
                        onCloseDrawer()
                    },
                    testTag = "drawer_plugins_shortcut"
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            // 3. Chat History List (Clean flat list matching reference, filtered by Search query)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (filteredDrawerConversations.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (drawerSearchQuery.isBlank()) "No chat history yet" else "No matching chats found",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    val pinned = filteredDrawerConversations.filter { it.isPinned }
                    val unpinned = filteredDrawerConversations.filter { !it.isPinned }

                    val now = System.currentTimeMillis()
                    val oneDay = 24 * 60 * 60 * 1000L
                    val todayConvs = unpinned.filter { now - it.updatedAt < oneDay }
                    val yesterdayConvs = unpinned.filter { (now - it.updatedAt) in oneDay..(2 * oneDay) }
                    val prev7DaysConvs = unpinned.filter { (now - it.updatedAt) in (2 * oneDay)..(7 * oneDay) }
                    val olderConvs = unpinned.filter { now - it.updatedAt > (7 * oneDay) }

                    if (pinned.isNotEmpty()) {
                        item {
                            Text(
                                text = "📌 PINNED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(pinned, key = { "pinned_${it.id}" }) { conv ->
                            DrawerConversationRow(
                                conversation = conv,
                                isSelected = conv.id == activeConvId && currentDestination == AppDestination.CHAT,
                                onSelect = {
                                    viewModel.selectConversation(conv.id)
                                    onCloseDrawer()
                                },
                                onRename = {
                                    conversationToRename = conv
                                    renameText = conv.title
                                },
                                onTogglePin = { viewModel.togglePinConversation(conv) },
                                onToggleArchive = { viewModel.toggleArchiveConversation(conv) },
                                onShare = { viewModel.exportOrShareConversation(conv, asJson = false) },
                                onExportJson = { viewModel.exportOrShareConversation(conv, asJson = true) },
                                onDelete = { conversationToDelete = conv }
                            )
                        }
                    }

                    if (todayConvs.isNotEmpty()) {
                        item {
                            Text(
                                text = "TODAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(todayConvs, key = { it.id }) { conv ->
                            DrawerConversationRow(
                                conversation = conv,
                                isSelected = conv.id == activeConvId && currentDestination == AppDestination.CHAT,
                                onSelect = {
                                    viewModel.selectConversation(conv.id)
                                    onCloseDrawer()
                                },
                                onRename = {
                                    conversationToRename = conv
                                    renameText = conv.title
                                },
                                onTogglePin = { viewModel.togglePinConversation(conv) },
                                onToggleArchive = { viewModel.toggleArchiveConversation(conv) },
                                onShare = { viewModel.exportOrShareConversation(conv, asJson = false) },
                                onExportJson = { viewModel.exportOrShareConversation(conv, asJson = true) },
                                onDelete = { conversationToDelete = conv }
                            )
                        }
                    }

                    if (yesterdayConvs.isNotEmpty()) {
                        item {
                            Text(
                                text = "YESTERDAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(yesterdayConvs, key = { it.id }) { conv ->
                            DrawerConversationRow(
                                conversation = conv,
                                isSelected = conv.id == activeConvId && currentDestination == AppDestination.CHAT,
                                onSelect = {
                                    viewModel.selectConversation(conv.id)
                                    onCloseDrawer()
                                },
                                onRename = {
                                    conversationToRename = conv
                                    renameText = conv.title
                                },
                                onTogglePin = { viewModel.togglePinConversation(conv) },
                                onToggleArchive = { viewModel.toggleArchiveConversation(conv) },
                                onShare = { viewModel.exportOrShareConversation(conv, asJson = false) },
                                onExportJson = { viewModel.exportOrShareConversation(conv, asJson = true) },
                                onDelete = { conversationToDelete = conv }
                            )
                        }
                    }

                    if (prev7DaysConvs.isNotEmpty()) {
                        item {
                            Text(
                                text = "PREVIOUS 7 DAYS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(prev7DaysConvs, key = { it.id }) { conv ->
                            DrawerConversationRow(
                                conversation = conv,
                                isSelected = conv.id == activeConvId && currentDestination == AppDestination.CHAT,
                                onSelect = {
                                    viewModel.selectConversation(conv.id)
                                    onCloseDrawer()
                                },
                                onRename = {
                                    conversationToRename = conv
                                    renameText = conv.title
                                },
                                onTogglePin = { viewModel.togglePinConversation(conv) },
                                onToggleArchive = { viewModel.toggleArchiveConversation(conv) },
                                onShare = { viewModel.exportOrShareConversation(conv, asJson = false) },
                                onExportJson = { viewModel.exportOrShareConversation(conv, asJson = true) },
                                onDelete = { conversationToDelete = conv }
                            )
                        }
                    }

                    if (olderConvs.isNotEmpty()) {
                        item {
                            Text(
                                text = "OLDER CHATS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(olderConvs, key = { it.id }) { conv ->
                            DrawerConversationRow(
                                conversation = conv,
                                isSelected = conv.id == activeConvId && currentDestination == AppDestination.CHAT,
                                onSelect = {
                                    viewModel.selectConversation(conv.id)
                                    onCloseDrawer()
                                },
                                onRename = {
                                    conversationToRename = conv
                                    renameText = conv.title
                                },
                                onTogglePin = { viewModel.togglePinConversation(conv) },
                                onToggleArchive = { viewModel.toggleArchiveConversation(conv) },
                                onShare = { viewModel.exportOrShareConversation(conv, asJson = false) },
                                onExportJson = { viewModel.exportOrShareConversation(conv, asJson = true) },
                                onDelete = { conversationToDelete = conv }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            // 3. Bottom Footer: Clean Vithana AI-style User Profile Row (opens Vithana AI-style Profile & Settings screen)
            val displayUserName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Business FF tournament"
            val initials = computeProfileInitials(displayUserName)

            Surface(
                onClick = {
                    viewModel.navigateTo(AppDestination.PROFILE)
                    onCloseDrawer()
                },
                shape = RoundedCornerShape(14.dp),
                color = if (currentDestination == AppDestination.PROFILE) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_profile_shortcut")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Color(0xFF109375)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelLarge,
                            color = androidx.compose.ui.graphics.Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayUserName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isStrictVerifiedAdmin(currentUser)) {
                            Text(
                                text = "Admin Access",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Account & Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Rename Dialog
    conversationToRename?.let { conv ->
        AlertDialog(
            onDismissRequest = { conversationToRename = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Conversation Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameConversation(conv.id, renameText)
                        conversationToRename = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { conversationToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Destructive Delete Confirmation Dialog
    conversationToDelete?.let { conv ->
        AlertDialog(
            onDismissRequest = { conversationToDelete = null },
            title = { Text("Delete Conversation?") },
            text = { Text("Are you sure you want to permanently delete \"${conv.title}\" and all its messages?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteConversation(conv.id)
                        conversationToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { conversationToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CleanDrawerNavRow(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DrawerConversationRow(
    conversation: Conversation,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onShare: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (conversation.isPinned) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = conversation.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Conversation menu",
                        modifier = Modifier.size(16.dp)
                    )
                }
                ConversationThreeDotMenu(
                    expanded = menuExpanded,
                    conversation = conversation,
                    onDismiss = { menuExpanded = false },
                    onRename = onRename,
                    onTogglePin = onTogglePin,
                    onToggleArchive = onToggleArchive,
                    onShare = onShare,
                    onExportJson = onExportJson,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
fun ConversationThreeDotMenu(
    expanded: Boolean,
    conversation: Conversation,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onShare: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Default.Edit, null) },
            onClick = {
                onDismiss()
                onRename()
            }
        )
        DropdownMenuItem(
            text = { Text(if (conversation.isPinned) "Unpin" else "Pin") },
            leadingIcon = { Icon(Icons.Default.PushPin, null) },
            onClick = {
                onDismiss()
                onTogglePin()
            }
        )
        DropdownMenuItem(
            text = { Text(if (conversation.isArchived) "Restore from Archive" else "Archive") },
            leadingIcon = { Icon(if (conversation.isArchived) Icons.Default.Unarchive else Icons.Default.Archive, null) },
            onClick = {
                onDismiss()
                onToggleArchive()
            }
        )
        DropdownMenuItem(
            text = { Text("Share Markdown") },
            leadingIcon = { Icon(Icons.Default.Share, null) },
            onClick = {
                onDismiss()
                onShare()
            }
        )
        DropdownMenuItem(
            text = { Text("Export JSON") },
            leadingIcon = { Icon(Icons.Outlined.Download, null) },
            onClick = {
                onDismiss()
                onExportJson()
            }
        )
        DropdownMenuItem(
            text = { Text("Delete") },
            leadingIcon = { Icon(Icons.Default.Delete, null) },
            onClick = {
                onDismiss()
                onDelete()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHistoryScreen(
    viewModel: MainViewModel,
    initialTab: Int = 0
) {
    val activeConversations by viewModel.activeConversations.collectAsStateWithLifecycle()
    val pinnedConversations by viewModel.pinnedConversations.collectAsStateWithLifecycle()
    val archivedConversations by viewModel.archivedConversations.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var conversationToRename by remember { mutableStateOf<Conversation?>(null) }
    var renameText by remember { mutableStateOf("") }
    var conversationToDelete by remember { mutableStateOf<Conversation?>(null) }

    val displayedList = when (selectedTab) {
        1 -> pinnedConversations
        2 -> archivedConversations
        else -> activeConversations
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
            title = { Text("Conversation History") },
            actions = {
                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(Icons.Default.Sort, contentDescription = "Sort conversations")
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        SortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sortMenuExpanded = false
                                    viewModel.setSortOption(option)
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = { viewModel.startNewConversation() }) {
                    Icon(Icons.Default.Add, contentDescription = "New Conversation")
                }
            }
        )

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Active (${activeConversations.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Pinned (${pinnedConversations.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Archived (${archivedConversations.size})") }
            )
        }

        if (displayedList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No conversations in this view",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Start a new chat or switch tabs above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayedList, key = { it.id }) { conv ->
                    ConversationHistoryCard(
                        conversation = conv,
                        onClick = { viewModel.selectConversation(conv.id) },
                        onRename = {
                            conversationToRename = conv
                            renameText = conv.title
                        },
                        onTogglePin = { viewModel.togglePinConversation(conv) },
                        onToggleArchive = { viewModel.toggleArchiveConversation(conv) },
                        onShare = { viewModel.exportOrShareConversation(conv, asJson = false) },
                        onExportJson = { viewModel.exportOrShareConversation(conv, asJson = true) },
                        onDelete = { conversationToDelete = conv }
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { viewModel.loadMoreConversations() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Load More History (Pagination)")
                    }
                }
            }
        }
    }

    conversationToRename?.let { conv ->
        AlertDialog(
            onDismissRequest = { conversationToRename = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameConversation(conv.id, renameText)
                    conversationToRename = null
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { conversationToRename = null }) { Text("Cancel") }
            }
        )
    }

    conversationToDelete?.let { conv ->
        AlertDialog(
            onDismissRequest = { conversationToDelete = null },
            title = { Text("Delete Conversation?") },
            text = { Text("Permanently delete \"${conv.title}\"? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteConversation(conv.id)
                        conversationToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { conversationToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ConversationHistoryCard(
    conversation: Conversation,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onShare: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val sdf = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (conversation.isPinned) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More options")
                    }
                    ConversationThreeDotMenu(
                        expanded = menuExpanded,
                        conversation = conversation,
                        onDismiss = { menuExpanded = false },
                        onRename = onRename,
                        onTogglePin = onTogglePin,
                        onToggleArchive = onToggleArchive,
                        onShare = onShare,
                        onExportJson = onExportJson,
                        onDelete = onDelete
                    )
                }
            }

            if (conversation.lastMessagePreview.isNotBlank()) {
                Text(
                    text = conversation.lastMessagePreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${conversation.selectedModelId.removePrefix("model_").replace("gemini", "aether")} • ${conversation.totalTokens} tokens",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = sdf.format(Date(conversation.updatedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(viewModel: MainViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val matchingConversations by viewModel.searchResultsConversations.collectAsStateWithLifecycle()
    val matchingMessages by viewModel.searchResultsMessages.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 52.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = { Text("Search Conversations & Messages") }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Search titles, prompts, or AI responses…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Recent Searches section when query is empty
            if (searchQuery.isBlank()) {
                if (recentSearches.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Searches", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { viewModel.clearSearchHistory() }) {
                            Text("Clear History")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recentSearches) { recent ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.updateSearchQuery(recent) },
                                label = { Text(recent) }
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Search Across All Chats", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Finds exact matches in conversation titles, user prompts, and AI answers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (matchingConversations.isEmpty() && matchingMessages.isEmpty()) {
                // No-result state
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No results found for \"$searchQuery\"",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Try searching for a different keyword or model topic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (matchingConversations.isNotEmpty()) {
                        item {
                            Text(
                                text = "MATCHING CONVERSATIONS (${matchingConversations.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(matchingConversations, key = { "c_${it.id}" }) { conv ->
                            Card(
                                onClick = {
                                    viewModel.commitRecentSearch(searchQuery)
                                    viewModel.selectConversation(conv.id)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(conv.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        conv.lastMessagePreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (matchingMessages.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "MATCHING MESSAGES (${matchingMessages.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(matchingMessages, key = { "m_${it.id}" }) { msg ->
                            Card(
                                onClick = {
                                    viewModel.commitRecentSearch(searchQuery)
                                    viewModel.selectConversation(msg.conversationId)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (msg.role.name == "USER") "You" else "Aether AI (${msg.modelId})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = msg.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
