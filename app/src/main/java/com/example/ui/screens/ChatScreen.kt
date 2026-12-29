package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PersonAddAlt1
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.domain.model.Conversation
import com.example.domain.model.GeneratedVideoData
import com.example.domain.model.TaskIntentType
import com.example.domain.plugin.BrainMemoryItem
import kotlinx.coroutines.delay
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.mutableIntStateOf
import com.example.ui.VoiceUiState
import com.example.ui.TtsUiState
import com.example.ui.components.AetherAvatarBadge
import com.example.ui.components.AetherBrandHeader
import com.example.ui.components.AetherBrandHero
import com.example.ui.components.AetherLogoMark
import com.example.ui.components.ChatGptSourcesInlineTriggerButton
import com.example.ui.components.ChatImageCard
import com.example.ui.components.ChatSuggestionRow
import com.example.ui.components.ChatVideoCard
import com.example.ui.components.HorizontalProductCatalogSection
import com.example.ui.components.HorizontalWebSourcesSection
import com.example.ui.components.HorizontalYouTubeVideosSection
import com.example.ui.components.SearchCardsLoadingSkeletonRow
import com.example.ui.components.SearchStatusNoticeCard
import com.example.ui.components.UploadedFileCard
import com.example.ui.components.UploadedPhotoCard
import com.example.ui.components.WebResearchBannersRow
import com.example.ui.components.WebSourcesModalBottomSheet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.aetherai.ultimate.R
import com.example.domain.model.AIModelConfig
import com.example.domain.model.AttachmentItem
import com.example.domain.model.AttachmentType
import com.example.domain.model.ChatGenerationMode
import com.example.domain.model.ChatMessage
import com.example.domain.model.MessageDeliveryStatus
import com.example.domain.model.MessageRole
import com.example.domain.model.ModelTier
import com.example.domain.model.PluginDefinition
import com.example.domain.model.RequestLifecycleState
import com.example.domain.model.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.MessageDeliveryState
import com.example.ui.components.MarkdownRenderer
import com.example.ui.theme.GeminiSparkleGradient
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val ChatContainerMaxWidth = 600.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: MainViewModel,
    onOpenDrawer: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val messages by viewModel.activeConversationMessages.collectAsStateWithLifecycle()
    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val models by viewModel.models.collectAsStateWithLifecycle()
    val isStreaming by viewModel.isStreaming.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val creditBalance by viewModel.creditBalance.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val isConversationalVoiceMode by viewModel.isConversationalVoiceMode.collectAsStateWithLifecycle()
    val editingMessageId by viewModel.editingMessageId.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val chatGenerationMode by viewModel.chatGenerationMode.collectAsStateWithLifecycle()
    val messageDeliveryStates by viewModel.messageDeliveryStates.collectAsStateWithLifecycle()
    val activeConversations by viewModel.activeConversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val isTemporaryChatMode by viewModel.isTemporaryChatMode.collectAsStateWithLifecycle()
    val brainMemories by viewModel.brainMemories.collectAsStateWithLifecycle()
    val isBrainMemoryEnabled by viewModel.isBrainMemoryEnabled.collectAsStateWithLifecycle()
    val userBrainInstruction by viewModel.userBrainInstruction.collectAsStateWithLifecycle()
    val liveAnalysisStage by viewModel.liveAnalysisStage.collectAsStateWithLifecycle()
    val userDomainCounts by viewModel.userDomainCounts.collectAsStateWithLifecycle()
    val plugins by viewModel.plugins.collectAsStateWithLifecycle()
    val activeReferencedPlugins by viewModel.activeReferencedPlugins.collectAsStateWithLifecycle()
    val unreadCount = notifications.count { !it.isRead }

    var showGenerationToolsSheet by remember { mutableStateOf(false) }
    var showAiBrainSheet by remember { mutableStateOf(false) }
    var showGoogleAccountDialog by remember { mutableStateOf(false) }
    var showSupabaseSetupDialog by remember { mutableStateOf(false) }
    var showModelDropdown by remember { mutableStateOf(false) }
    var showChatMoreMenu by remember { mutableStateOf(false) }
    var showInvitePeopleDialog by remember { mutableStateOf(false) }
    var inviteCollabTopicInput by remember { mutableStateOf("") }
    var showRenameActiveChatDialog by remember { mutableStateOf(false) }
    var activeChatRenameInput by remember { mutableStateOf("") }
    var showDeleteActiveChatDialog by remember { mutableStateOf(false) }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var showPluginPickerDialog by remember { mutableStateOf(false) }
    var selectedPluginForDetail by remember { mutableStateOf<PluginDefinition?>(null) }
    var messageToConfirmDelete by remember { mutableStateOf<ChatMessage?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val listState = rememberLazyListState()

    // Non-locking Auto-Scroll & Manual Scroll Detection Engine during Active AI Response Generation:
    // - Automatically scrolls with streaming tokens without locking or blocking user touch/gestures.
    // - Detects user-initiated manual scrolling (upward scroll / dragging while streaming) to immediately pause auto-scroll.
    // - Re-attaches or resumes auto-scroll when scrolled back to bottom or when a new generation starts.
    var userDetachedAutoScroll by remember(activeConversationId) { mutableStateOf(false) }

    val isAtBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems == 0) {
                true
            } else {
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
                if (lastVisible == null) {
                    true
                } else {
                    val viewportEnd = layoutInfo.viewportEndOffset
                    val itemBottom = lastVisible.offset + lastVisible.size
                    lastVisible.index >= totalItems - 2 && (itemBottom - viewportEnd) <= 120
                }
            }
        }
    }

    // Detect user-initiated manual scrolling during active streaming response generation to pause auto-scroll
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { isScrolling ->
                if (isScrolling && isStreaming && !isAtBottom) {
                    userDetachedAutoScroll = true
                }
            }
    }

    // Automatically re-engage auto-scroll when generation starts or when user returns to bottom
    LaunchedEffect(isStreaming) {
        if (isStreaming) {
            userDetachedAutoScroll = false
            if (settings.autoScroll && messages.isNotEmpty()) {
                val totalCount = listState.layoutInfo.totalItemsCount
                val bottomIdx = if (totalCount > 0) totalCount - 1 else messages.lastIndex
                runCatching {
                    listState.scrollToItem(bottomIdx)
                }
            }
        }
    }

    // When a brand-new message bubble is added (e.g. user sends prompt or assistant replies), smoothly animate scroll to bottom
    LaunchedEffect(activeConversationId, messages.size) {
        if (settings.autoScroll && messages.isNotEmpty()) {
            userDetachedAutoScroll = false
            // Allow the LazyColumn layout pass to measure and layout the new item before animating
            kotlinx.coroutines.delay(60)
            val totalCount = listState.layoutInfo.totalItemsCount
            val targetIdx = if (totalCount > 0) totalCount - 1 else messages.lastIndex
            runCatching {
                listState.animateScrollToItem(targetIdx)
            }
        }
    }

    // Non-locking auto-scroll during live token streaming when auto-scroll is enabled and not manually paused/detached
    val lastMessageContentLen = messages.lastOrNull()?.content?.length ?: 0
    LaunchedEffect(lastMessageContentLen, isStreaming) {
        if (
            isStreaming &&
            settings.autoScroll &&
            messages.isNotEmpty() &&
            !userDetachedAutoScroll &&
            !listState.isScrollInProgress
        ) {
            val totalCount = listState.layoutInfo.totalItemsCount
            val bottomAnchorIdx = if (totalCount > 0) totalCount - 1 else messages.lastIndex
            runCatching {
                listState.scrollToItem(bottomAnchorIdx)
            }
        }
    }

    // Activity Result Launchers for Photo/Video Picker, Camera, Document Picker, and Permissions
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris: List<Uri> ->
        uris.forEach { uri -> viewModel.handlePickedUri(uri) }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        uris.forEach { uri -> viewModel.handlePickedUri(uri) }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            pendingCameraUri?.let { viewModel.handlePickedUri(it) }
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            val uri = viewModel.attachmentManager.createCameraCaptureUri()
            pendingCameraUri = uri
            if (uri != null) takePictureLauncher.launch(uri)
        } else {
            viewModel.postSnackbar("Camera permission is required to capture photos.")
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var pendingVoiceConversationStart by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            if (pendingVoiceConversationStart) {
                pendingVoiceConversationStart = false
                focusManager.clearFocus()
                keyboardController?.hide()
                viewModel.startConversationalVoiceMode()
            } else {
                viewModel.toggleVoiceRecording()
            }
        } else {
            pendingVoiceConversationStart = false
            viewModel.postSnackbar("Microphone permission is required for voice input.")
        }
    }

    val triggerCamera: () -> Unit = {
        val hasCameraPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPerm) {
            val uri = viewModel.attachmentManager.createCameraCaptureUri()
            pendingCameraUri = uri
            if (uri != null) takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val triggerVoiceInput: () -> Unit = {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMicPerm) {
            pendingVoiceConversationStart = false
            viewModel.toggleVoiceRecording()
        } else {
            pendingVoiceConversationStart = false
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val triggerConversationalVoice: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        val hasMicPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMicPerm) {
            viewModel.toggleConversationalVoiceMode()
        } else {
            pendingVoiceConversationStart = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Rotating Multi-Color Gradient Border Animation for the Input Box
    val inputBorderTransition = rememberInfiniteTransition(label = "input_border_spin")
    val borderRotationAngle by inputBorderTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "borderRotationAngle"
    )

    val isNewChatScreen = messages.isEmpty() && activeConversationId == null
    val activeConversation = remember(activeConversations, activeConversationId) {
        activeConversations.find { it.id == activeConversationId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Exact Reference Top App Bar:
        // - In New Chat state (Screenshot): Left 2-line menu + Center "✨ Get Plus" pill + Right Group/Invite PersonAdd icon + Right Dashed Temporary Chat bubble icon
        // - In Active Chat state (Screenshot): Left 2-line menu + Right Compose/New Chat icon + Right 3-dot options menu
        ChatScreenReferenceTopBar(
            isNewChatScreen = isNewChatScreen,
            isTemporaryChatMode = isTemporaryChatMode,
            isVoiceMode = isConversationalVoiceMode,
            showChatMoreMenu = showChatMoreMenu,
            onDismissMoreMenu = { showChatMoreMenu = false },
            onOpenMoreMenu = { showChatMoreMenu = true },
            onOpenDrawer = onOpenDrawer,
            onNavigateSubscription = { viewModel.navigateTo(AppDestination.SUBSCRIPTION) },
            onOpenInvitePeople = { showInvitePeopleDialog = true },
            onToggleTemporaryChat = { viewModel.toggleTemporaryChatMode() },
            onStartNewChat = { viewModel.createNewConversation() },
            activeConversation = activeConversation,
            selectedModelName = selectedModel.displayName,
            onOpenModelSelector = { showModelDropdown = true },
            onShareChat = {
                val convId = activeConversationId
                if (convId != null) {
                    viewModel.exportOrShareConversation(convId, asJson = false)
                } else if (messages.isNotEmpty()) {
                    val text = messages.joinToString("\n\n") { "${it.role.name}: ${it.content}" }
                    viewModel.shareMessageText(text)
                }
            },
            onRenameChat = {
                activeChatRenameInput = activeConversation?.title ?: "Chat"
                showRenameActiveChatDialog = true
            },
            onTogglePinChat = {
                activeConversation?.let { viewModel.togglePinConversation(it) }
            },
            onToggleArchiveChat = {
                activeConversation?.let { viewModel.toggleArchiveConversation(it) }
            },
            onExportJsonChat = {
                activeConversationId?.let { viewModel.exportOrShareConversation(it, asJson = true) }
            },
            onDeleteChat = {
                showDeleteActiveChatDialog = true
            }
        )

        // Temporary Chat Mode Banner (when Temporary Chat is active)
        AnimatedVisibility(visible = isTemporaryChatMode) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("temporary_chat_active_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TemporaryChatDashedBubbleIcon(
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Temporary Chat • This chat won't appear in history or update AI Brain memory",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = { viewModel.toggleTemporaryChatMode() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text("Turn off", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Optional Model Selector Dropdown when triggered from the 3-dot menu
        Box(modifier = Modifier.fillMaxWidth()) {
            DropdownMenu(
                expanded = showModelDropdown,
                onDismissRequest = { showModelDropdown = false }
            ) {
                models.forEach { m ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (m.id == selectedModel.id) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.width(16.dp))
                                }
                                Column {
                                    Text(
                                        text = m.displayName,
                                        fontWeight = if (m.id == selectedModel.id) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = m.providerName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        onClick = {
                            showModelDropdown = false
                            viewModel.selectModel(m)
                        }
                    )
                }
            }
        }

        // Offline Status Banner
        AnimatedVisibility(visible = !isOnline) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = "Offline",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Offline Mode — Viewing cached chats & saving drafts locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Active Text-to-Speech Read-Aloud Controller Bar (only when not in conversational voice mode)
        AnimatedVisibility(visible = ttsState.speakingMessageId != null && !isConversationalVoiceMode) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (ttsState.isPaused) "Speech Paused (${ttsState.speechRate}x)" else "Reading Response Aloud (${ttsState.speechRate}x)…",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Row {
                        IconButton(
                            onClick = {
                                if (ttsState.isPaused) viewModel.voiceAndTtsManager.resumeSpeech()
                                else viewModel.voiceAndTtsManager.pauseSpeech()
                            }
                        ) {
                            Icon(
                                imageVector = if (ttsState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (ttsState.isPaused) "Resume speech" else "Pause speech"
                            )
                        }
                        IconButton(onClick = { viewModel.voiceAndTtsManager.stopSpeech() }) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Stop speech"
                            )
                        }
                    }
                }
            }
        }

        // Main Chat Message Stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (messages.isEmpty() && !voiceState.isListening && !isConversationalVoiceMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = ChatContainerMaxWidth),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyChatWelcomeHero(
                        selectedModel = selectedModel,
                        userName = currentUser?.displayName ?: "there",
                        onQuickPrompt = { prompt -> viewModel.sendMessage(prompt) },
                        onNavigateImages = { viewModel.navigateTo(AppDestination.IMAGES) },
                        onNavigatePlugins = { viewModel.navigateTo(AppDestination.PLUGINS) }
                    )
                }
            } else if (messages.isNotEmpty()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = ChatContainerMaxWidth)
                        .testTag("chat_messages_list"),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = settings.chatDensity.verticalSpacingDp.dp,
                        bottom = if (isConversationalVoiceMode) 190.dp else settings.chatDensity.verticalSpacingDp.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(settings.chatDensity.verticalSpacingDp.dp)
                ) {
                    if (messages.size >= 40) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(onClick = { viewModel.loadMoreMessages() }) {
                                    Text("Load earlier messages")
                                }
                            }
                        }
                    }

                    val latestUserMsg = messages.lastOrNull { it.role == MessageRole.USER }

                    items(
                        items = messages,
                        key = { it.id }
                    ) { msg ->
                        val deliveryState = if (msg.role == MessageRole.USER) {
                            messageDeliveryStates[msg.id]
                        } else null

                        ChatMessageBubble(
                            message = msg,
                            deliveryState = deliveryState,
                            latestUserPrompt = latestUserMsg?.content.orEmpty(),
                            latestUserAttachments = latestUserMsg?.attachments.orEmpty(),
                            liveAnalysisStage = liveAnalysisStage,
                            showTimestamp = settings.showTimestamps,
                            isSpeakingThis = ttsState.speakingMessageId == msg.id,
                            onCopyText = { text -> viewModel.copyToClipboard("Response", text) },
                            onCopyCode = { code -> viewModel.copyToClipboard("Code snippet", code) },
                            onShare = { viewModel.shareMessageText(msg.content) },
                            onReadAloud = {
                                if (ttsState.speakingMessageId == msg.id) {
                                    viewModel.voiceAndTtsManager.stopSpeech()
                                } else {
                                    viewModel.voiceAndTtsManager.speakMessage(msg.id, msg.content)
                                }
                            },
                            onRegenerate = { viewModel.regenerateResponse(msg) },
                            onContinue = { viewModel.continueGeneration(msg) },
                            onEditUserMessage = { viewModel.startEditingUserMessage(msg) },
                            onResendUserMessage = {
                                viewModel.retryUserMessage(msg.id)
                            },
                            onRetryFailedMessage = {
                                viewModel.retryUserMessage(msg.id)
                            },
                            onAnimateToVideo = { prompt ->
                                viewModel.animateImageToVideo(prompt, msg.generatedImageUrl)
                            },
                            onQuickEditImage = { editInstruction ->
                                viewModel.requestImageEdit(editInstruction, msg.generatedImageUrl)
                            },
                            onModifyFileWithAi = { fileName, fileContent, instruction ->
                                viewModel.modifyOpenedFileWithAi(fileName, fileContent, instruction)
                            },
                            onSuggestionClick = { prompt -> viewModel.sendMessage(prompt) },
                            onReport = { viewModel.reportMessage(msg) },
                            onDelete = { messageToConfirmDelete = msg },
                            onApproveMarketing = { contentId ->
                                viewModel.approveMarketingAction(msg.id, contentId)
                            },
                            onRejectMarketing = { contentId ->
                                viewModel.rejectMarketingAction(msg.id, contentId)
                            },
                            onEditMarketing = { contentId, newBody ->
                                viewModel.editMarketingContent(msg.id, contentId, newBody)
                            },
                            onSubmitMarketingAuth = { otpCode ->
                                viewModel.submitMarketingAuthOtp(msg.id, otpCode)
                            },
                            onRetryMarketing = {
                                viewModel.retryMarketingTask(msg.id)
                            }
                        )
                    }

                    // Bottom anchor item so scrolling to bottom always reaches the very bottom of long streaming messages
                    item(key = "chat_bottom_anchor") {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                // ChatGpt-style floating "Scroll to Bottom" button when the user scrolls up
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isAtBottom && messages.isNotEmpty(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Surface(
                        onClick = {
                            userDetachedAutoScroll = false
                            scope.launch {
                                val totalCount = listState.layoutInfo.totalItemsCount
                                val bottomIdx = if (totalCount > 0) totalCount - 1 else messages.lastIndex
                                runCatching {
                                    listState.animateScrollToItem(bottomIdx)
                                }
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                        tonalElevation = 6.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(38.dp)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .testTag("scroll_to_bottom_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Scroll to bottom",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Floating ChatGpt Voice Orb (Screenshot): Floats gracefully above the composer in Voice Mode
            if (isConversationalVoiceMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 24.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    VithanaVoiceOrb(
                        isSpeaking = ttsState.isSpeaking,
                        isProcessing = isStreaming && !voiceState.isListening,
                        modifier = Modifier
                            .clickable {
                                viewModel.interruptAndListenInVoiceMode()
                            }
                            .testTag("floating_vithana_voice_orb")
                    )
                }
            }
        }

        // Editing User Message Indicator
        AnimatedVisibility(visible = editingMessageId != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = ChatContainerMaxWidth)
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Editing user message",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = { viewModel.cancelEditingMessage() }) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        // Pending Attachments Preview Strip
        AnimatedVisibility(visible = pendingAttachments.isNotEmpty() && !isConversationalVoiceMode) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = ChatContainerMaxWidth)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pendingAttachments.any { it.attachmentType == AttachmentType.IMAGE }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = chatGenerationMode == ChatGenerationMode.IMAGE,
                                onClick = { viewModel.setChatGenerationMode(ChatGenerationMode.IMAGE) },
                                label = { Text("🖼️ Generate / Edit Photo", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = chatGenerationMode == ChatGenerationMode.VIDEO,
                                onClick = { viewModel.setChatGenerationMode(ChatGenerationMode.VIDEO) },
                                label = { Text("🎬 Animate to Video", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = chatGenerationMode == ChatGenerationMode.AUTO,
                                onClick = { viewModel.setChatGenerationMode(ChatGenerationMode.AUTO) },
                                label = { Text("✨ Smart Auto", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pendingAttachments.forEach { att ->
                            PendingAttachmentChip(
                                item = att,
                                onRemove = { viewModel.removePendingAttachment(att.id) },
                                onUpdateContent = { newName, newContent ->
                                    viewModel.updatePendingAttachmentContent(att.id, newName, newContent)
                                },
                                onModifyWithAi = { fileName, fileContent, instruction ->
                                    viewModel.removePendingAttachment(att.id)
                                    viewModel.modifyOpenedFileWithAi(fileName, fileContent, instruction)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Active Referenced Plugins Strip above Chat Box (shows installed plugin reference badges when tapped)
        AnimatedVisibility(visible = activeReferencedPlugins.isNotEmpty() && !isConversationalVoiceMode) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = ChatContainerMaxWidth)
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeReferencedPlugins.forEach { refPlugin ->
                        Surface(
                            onClick = { selectedPluginForDetail = refPlugin },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("referenced_plugin_chip_${refPlugin.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(refPlugin.iconEmoji, fontSize = 13.sp)
                                Text(
                                    text = refPlugin.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.removeReferencedPlugin(refPlugin.id) },
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove plugin",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Authentic ChatGpt-Style Compact Single-Pill Composer Input Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Screenshot 3: Floating ChatGpt Attachment & Tools Menu anchored at bottom-left
            if (showAttachmentMenu) {
                Popup(
                    alignment = Alignment.BottomStart,
                    offset = IntOffset(x = 32, y = -120),
                    onDismissRequest = { showAttachmentMenu = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    ChatGptAttachmentMenuCard(
                        onGenerateImage = {
                            showAttachmentMenu = false
                            viewModel.updateInputText("/image ")
                        },
                        onGenerateVideo = {
                            showAttachmentMenu = false
                            viewModel.updateInputText("/video ")
                        },
                        onCamera = {
                            showAttachmentMenu = false
                            triggerCamera()
                        },
                        onPhotos = {
                            showAttachmentMenu = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onFiles = {
                            showAttachmentMenu = false
                            documentPickerLauncher.launch(arrayOf("*/*"))
                        },
                        onPlugins = {
                            showAttachmentMenu = false
                            showPluginPickerDialog = true
                        },
                        onThinkHarder = {
                            showAttachmentMenu = false
                            val newThinking = !settings.thinkingEnabled
                            viewModel.updateSettings { it.copy(thinkingEnabled = newThinking) }
                        }
                    )
                }
            }

            // ChatGpt Live Conversational Voice Mode Orb (Screenshot 4) — placed cleanly above the input box, only in Live Voice Mode
            // ChatGpt Live Conversational Voice Mode vs Standard Chat Input
            if (isConversationalVoiceMode) {
                BackHandler {
                    viewModel.stopConversationalVoiceMode()
                }
                LiveVoiceCallDeck(
                    voiceState = voiceState,
                    ttsState = ttsState,
                    isStreaming = isStreaming,
                    currentModelName = selectedModel.displayName,
                    onToggleMic = {
                        if (voiceState.isListening) {
                            viewModel.stopVoiceRecognition()
                        } else {
                            viewModel.startConversationalListeningTurn()
                        }
                    },
                    onInterrupt = {
                        viewModel.interruptAndListenInVoiceMode()
                    },
                    onEndCall = {
                        viewModel.stopConversationalVoiceMode()
                    }
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = ChatContainerMaxWidth)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    val isVoiceActive = voiceState.isListening
                    // Compact Single-Row Rounded Pill (Screenshots 1, 2)
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp, max = 140.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Plus Button (+) on the left (Screenshots 1, 2)
                            IconButton(
                                onClick = { showAttachmentMenu = !showAttachmentMenu },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("attach_plus_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add attachment or tools",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            // 2. Middle Text Input Field: "Reply to ChatGpt" (Screenshots 1, 2)
                            BasicTextField(
                                value = inputText,
                                onValueChange = { viewModel.updateInputText(it) },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                maxLines = 5,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("chat_input_field"),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (inputText.isEmpty()) {
                                            val placeholderLabel = when {
                                                voiceState.errorText != null -> voiceState.errorText!!
                                                voiceState.isListening -> {
                                                    val pt = voiceState.partialTranscript
                                                    if (pt.isNotBlank() && !pt.startsWith("Listening") && !pt.startsWith("Hearing")) {
                                                        pt
                                                    } else {
                                                        "Listening…"
                                                    }
                                                }
                                                activeReferencedPlugins.isNotEmpty() -> {
                                                    val names = activeReferencedPlugins.joinToString(", ") { it.name }
                                                    "$names active — Tap Send or type message…"
                                                }
                                                else -> "Reply to ChatGpt"
                                            }
                                            Text(
                                                text = placeholderLabel,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    color = if (voiceState.errorText != null) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                    },
                                                    fontSize = 15.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )

                            // 3. Right-Side Dynamic Controls: Mic and Circular Action Button
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (voiceState.isListening) {
                                    // Voice-to-Text Dictation inside the Input Box (Mic tapped):
                                    // Continuous speech-to-text until user taps Stop or Send
                                    IconButton(
                                        onClick = { viewModel.stopVoiceRecognition() },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = "Stop voice dictation",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    if (inputText.isNotBlank() || activeReferencedPlugins.isNotEmpty()) {
                                        // Send Arrow when speech has been transcribed into the input box
                                        Surface(
                                            onClick = { viewModel.sendVoiceQueryImmediately() },
                                            shape = CircleShape,
                                            color = Color.Black,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("send_message_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowUpward,
                                                    contentDescription = "Send message",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        // Black circular close button (white X) to cancel dictation
                                        Surface(
                                            onClick = {
                                                viewModel.updateInputText("")
                                                viewModel.voiceAndTtsManager.cancelAndClearVoiceInput()
                                            },
                                            shape = CircleShape,
                                            color = Color.Black,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("cancel_voice_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Cancel Voice Dictation",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                } else if (isStreaming) {
                                    // Stop generation button (black circle with white square)
                                    Surface(
                                        onClick = { viewModel.stopGeneration() },
                                        shape = CircleShape,
                                        color = Color.Black,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("stop_generation_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Stop,
                                                contentDescription = "Stop generation",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else {
                                    // Default / Typing Mode:
                                    // Microphone icon button for direct speech-to-text into the input box
                                    IconButton(
                                        onClick = { triggerVoiceInput() },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("voice_input_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = "Voice input",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    // Circular Action Button: Send Arrow (when text/attachments/plugins present) or Waveform Circle (when empty)
                                    if (inputText.isNotBlank() || pendingAttachments.isNotEmpty() || activeReferencedPlugins.isNotEmpty()) {
                                        // Solid black circle with white UP ARROW (Screenshot 2)
                                        Surface(
                                            onClick = { viewModel.sendMessage() },
                                            shape = CircleShape,
                                            color = Color.Black,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("send_message_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowUpward,
                                                    contentDescription = "Send message",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        // Solid black circle with Voice Waveform icon (Screenshot 1) — starts Live Conversational Voice Mode
                                        Surface(
                                            onClick = { triggerConversationalVoice() },
                                            shape = CircleShape,
                                            color = Color.Black,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("voice_circle_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.GraphicEq,
                                                    contentDescription = "Voice mode",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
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
        }
    }

    // Delete message confirmation dialog
    messageToConfirmDelete?.let { msg ->
        AlertDialog(
            onDismissRequest = { messageToConfirmDelete = null },
            title = { Text("Delete Message?") },
            text = { Text("This message will be permanently removed from this conversation.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMessage(msg.id)
                        messageToConfirmDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { messageToConfirmDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Generation Tools & Parameters Bottom Sheet
    if (showGenerationToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGenerationToolsSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "AI Assistant & Brain Controls",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                // Quick Access to AI Brain & User Instructions
                Surface(
                    onClick = {
                        showGenerationToolsSheet = false
                        showAiBrainSheet = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "AI Brain & Custom Instructions (दिमाग)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Give custom Brain instructions & manage cross-chat memory (${brainMemories.count { it.isEnabled }} active)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Configure",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Stream Responses Live", style = MaterialTheme.typography.titleSmall)
                        Text("Render tokens in real-time via SSE", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = settings.streamingEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(streamingEnabled = enabled) }
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Extended Reasoning / Thinking", style = MaterialTheme.typography.titleSmall)
                        Text("Show model reasoning steps before final answer", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = settings.thinkingEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(thinkingEnabled = enabled) }
                        }
                    )
                }
                Column {
                    Text(
                        text = "Temperature: ${String.format(Locale.US, "%.2f", settings.temperature)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = settings.temperature,
                        onValueChange = { temp ->
                            viewModel.updateSettings { it.copy(temperature = temp) }
                        },
                        valueRange = 0f..1.5f
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Google Account & Profile / Settings Dialog (ChatGpt & Gemini style)
    if (showGoogleAccountDialog) {
        GoogleAccountAndSettingsDialog(
            viewModel = viewModel,
            onOpenAiBrain = { showAiBrainSheet = true },
            onOpenSupabaseSetup = { showSupabaseSetupDialog = true },
            onDismiss = { showGoogleAccountDialog = false }
        )
    }

    // Supabase Setup Dialog
    if (showSupabaseSetupDialog) {
        SupabaseSetupDialog(
            viewModel = viewModel,
            onDismiss = { showSupabaseSetupDialog = false }
        )
    }

    // Global AI Brain (दिमाग) & User Custom Instructions Bottom Sheet
    if (showAiBrainSheet) {
        AiBrainMemoryBottomSheet(
            viewModel = viewModel,
            userBrainInstruction = userBrainInstruction,
            brainMemories = brainMemories,
            userDomainCounts = userDomainCounts,
            isBrainEnabled = isBrainMemoryEnabled,
            totalChatsCount = activeConversations.size,
            onDismiss = { showAiBrainSheet = false }
        )
    }

    // In-Chat Plugins Picker Dialog (when user taps "Plugins" in the + menu)
    if (showPluginPickerDialog) {
        InChatPluginPickerDialog(
            plugins = plugins,
            activeReferencedPlugins = activeReferencedPlugins,
            onTapPlugin = { plugin ->
                viewModel.attachPluginToChat(plugin)
                showPluginPickerDialog = false
            },
            onSendPluginNow = { plugin ->
                showPluginPickerDialog = false
                viewModel.activatePluginDirectlyInChat(plugin)
            },
            onOpenPluginDetail = { plugin ->
                selectedPluginForDetail = plugin
            },
            onOpenFullStore = {
                showPluginPickerDialog = false
                viewModel.navigateTo(AppDestination.PLUGINS)
            },
            onDismiss = { showPluginPickerDialog = false }
        )
    }

    // Individual Plugin Install / Detail Dialog (when user taps any plugin inside the dialog)
    selectedPluginForDetail?.let { initialPlugin ->
        val livePlugin = plugins.find { it.id == initialPlugin.id } ?: initialPlugin
        val isReferenced = activeReferencedPlugins.any { it.id == livePlugin.id }
        InChatPluginInstallDialog(
            plugin = livePlugin,
            isReferencedInChat = isReferenced,
            onInstallAndUse = {
                viewModel.attachPluginToChat(livePlugin)
                selectedPluginForDetail = null
                showPluginPickerDialog = false
            },
            onSendPluginDirectly = {
                selectedPluginForDetail = null
                showPluginPickerDialog = false
                viewModel.activatePluginDirectlyInChat(livePlugin)
            },
            onToggleInstallOnly = {
                if (livePlugin.isInstalled) {
                    viewModel.uninstallPlugin(livePlugin.id)
                    viewModel.removeReferencedPlugin(livePlugin.id)
                } else {
                    viewModel.installPlugin(livePlugin.id)
                }
            },
            onRemoveReference = {
                viewModel.removeReferencedPlugin(livePlugin.id)
                selectedPluginForDetail = null
            },
            onDismiss = { selectedPluginForDetail = null }
        )
    }

    // Rename Active Conversation Dialog (triggered from the 3-dot menu)
    if (showRenameActiveChatDialog && activeConversationId != null) {
        AlertDialog(
            onDismissRequest = { showRenameActiveChatDialog = false },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = activeChatRenameInput,
                    onValueChange = { activeChatRenameInput = it },
                    label = { Text("Conversation Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = activeConversationId
                        if (targetId != null && activeChatRenameInput.isNotBlank()) {
                            viewModel.renameConversation(targetId, activeChatRenameInput)
                        }
                        showRenameActiveChatDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameActiveChatDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Active Conversation Dialog (triggered from the 3-dot menu)
    if (showDeleteActiveChatDialog && activeConversationId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteActiveChatDialog = false },
            title = { Text("Delete Conversation?") },
            text = {
                Text("Are you sure you want to permanently delete this conversation and all its messages?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = activeConversationId
                        if (targetId != null) {
                            viewModel.deleteConversation(targetId)
                        }
                        showDeleteActiveChatDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteActiveChatDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Invite People / Collaborative Group Chat Dialog (triggered from the top-right PersonAdd icon in New Chat)
    if (showInvitePeopleDialog) {
        val shareSessionCode = remember { UUID.randomUUID().toString().take(8) }
        val shareLink = "https://aether.ai/join/$shareSessionCode"
        AlertDialog(
            onDismissRequest = { showInvitePeopleDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAddAlt1,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Invite to Group Chat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Invite friends or teammates to collaborate with AI together in a shared chat session, or start a collaborative room right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inviteCollabTopicInput,
                        onValueChange = { inviteCollabTopicInput = it },
                        label = { Text("Group Chat Topic (Optional)") },
                        placeholder = { Text("e.g., Startup Brainstorm, Trip Planner") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invite_group_topic_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = shareLink,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    viewModel.copyToClipboard("Group Chat Invite Link", shareLink)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("copy_invite_link_button")
                            ) {
                                Text("Copy Link", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val topic = inviteCollabTopicInput.trim().ifBlank { "AI Group Chat" }
                            showInvitePeopleDialog = false
                            viewModel.shareMessageText("Join my collaborative AI chat \"$topic\": $shareLink")
                        },
                        modifier = Modifier.testTag("share_invite_link_button")
                    ) {
                        Text("Share Invite")
                    }
                    Button(
                        onClick = {
                            val topic = inviteCollabTopicInput.trim().ifBlank { "Collaborative Group Chat" }
                            showInvitePeopleDialog = false
                            inviteCollabTopicInput = ""
                            viewModel.createNewConversation("Start a collaborative group chat session on: $topic")
                        },
                        modifier = Modifier.testTag("start_group_chat_button")
                    ) {
                        Text("Start Group Chat")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showInvitePeopleDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatScreenReferenceTopBar(
    isNewChatScreen: Boolean,
    isTemporaryChatMode: Boolean = false,
    isVoiceMode: Boolean = false,
    showChatMoreMenu: Boolean,
    onDismissMoreMenu: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    onOpenDrawer: () -> Unit,
    onNavigateSubscription: () -> Unit,
    onOpenInvitePeople: () -> Unit = {},
    onToggleTemporaryChat: () -> Unit = {},
    onStartNewChat: () -> Unit,
    activeConversation: Conversation? = null,
    selectedModelName: String = "GPT-6",
    onOpenModelSelector: () -> Unit = {},
    onShareChat: () -> Unit = {},
    onRenameChat: () -> Unit = {},
    onTogglePinChat: () -> Unit = {},
    onToggleArchiveChat: () -> Unit = {},
    onExportJsonChat: () -> Unit = {},
    onDeleteChat: () -> Unit = {}
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val softRoundButtonBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    } else {
        Color(0xFFF3F3F5)
    }
    val getPlusPillBg = if (isDark) {
        Color(0xFF282747)
    } else {
        Color(0xFFEDEDFA)
    }
    val getPlusAccentColor = if (isDark) {
        Color(0xFF938DF8)
    } else {
        Color(0xFF4F46E5)
    }

    if (isVoiceMode) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Circular speaker button + "ChatGpt Voice" (matches screenshot)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onOpenDrawer,
                        shape = CircleShape,
                        color = softRoundButtonBg,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("voice_top_speaker_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = "Speaker",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Aether",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Voice",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Right: 3-dot options menu
                Surface(
                    onClick = onOpenMoreMenu,
                    shape = CircleShape,
                    color = softRoundButtonBg,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("chat_more_options_button")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left cluster: Round circular drawer button + adjacent "✨ Get Plus" pill (in New Chat state)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenDrawer,
                    shape = CircleShape,
                    color = softRoundButtonBg,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("open_drawer_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        ChatGptDrawerMenuIcon(
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (isNewChatScreen) {
                    // Exact Screenshot Design: Soft Lavender-Indigo "✨ Get Plus" Pill Button right next to the left circular menu button
                    Surface(
                        onClick = onNavigateSubscription,
                        shape = RoundedCornerShape(24.dp),
                        color = getPlusPillBg,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("get_plus_top_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = getPlusAccentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Get Plus",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = getPlusAccentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Right cluster:
            // - New Chat State: Person-Add / Invite to Group Chat + Dashed Temporary Chat bubble
            // - Active Chat State: New Chat compose icon + 3-dot more options menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isNewChatScreen) {
                    // 1) Person-Add / Invite to Group Chat icon button in subtle circular container
                    Surface(
                        onClick = onOpenInvitePeople,
                        shape = CircleShape,
                        color = softRoundButtonBg,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("new_chat_invite_top_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonAddAlt1,
                                contentDescription = "Invite people to chat",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    // 2) Dashed Chat Bubble / Temporary Chat toggle icon button in subtle circular container
                    Surface(
                        onClick = onToggleTemporaryChat,
                        shape = CircleShape,
                        color = if (isTemporaryChatMode) getPlusPillBg else softRoundButtonBg,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("temporary_chat_top_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            TemporaryChatDashedBubbleIcon(
                                tint = if (isTemporaryChatMode) getPlusAccentColor else MaterialTheme.colorScheme.onBackground,
                                isActive = isTemporaryChatMode,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                } else {
                    // Exact Active Chat Screenshot Design: Right-side New Chat (compose pen icon) + 3-dot menu
                    IconButton(
                        onClick = onStartNewChat,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("new_chat_top_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = "New chat",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = onOpenMoreMenu,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("chat_more_options_top_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showChatMoreMenu,
                            onDismissRequest = onDismissMoreMenu
                        ) {
                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                onClick = {
                                    onDismissMoreMenu()
                                    onShareChat()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    onDismissMoreMenu()
                                    onRenameChat()
                                }
                            )
                            if (activeConversation != null) {
                                DropdownMenuItem(
                                    text = { Text(if (activeConversation.isPinned) "Unpin" else "Pin") },
                                    leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                                    onClick = {
                                        onDismissMoreMenu()
                                        onTogglePinChat()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (activeConversation.isArchived) "Unarchive" else "Archive") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (activeConversation.isArchived) Icons.Default.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        onDismissMoreMenu()
                                        onToggleArchiveChat()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Export JSON") },
                                leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                                onClick = {
                                    onDismissMoreMenu()
                                    onExportJsonChat()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Model ($selectedModelName)") },
                                leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                                onClick = {
                                    onDismissMoreMenu()
                                    onOpenModelSelector()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    onDismissMoreMenu()
                                    onDeleteChat()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatGptDrawerMenuIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeWidth = 2.2.dp.toPx()
        val topY = size.height * 0.36f
        val bottomY = size.height * 0.66f
        val startX = size.width * 0.14f
        val topEndX = size.width * 0.86f
        val bottomEndX = size.width * 0.58f

        drawLine(
            color = tint,
            start = Offset(startX, topY),
            end = Offset(topEndX, topY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(startX, bottomY),
            end = Offset(bottomEndX, bottomY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun TemporaryChatDashedBubbleIcon(
    tint: Color,
    isActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeWidth = 2.0.dp.toPx()
        val radius = (size.minDimension / 2f) - strokeWidth
        val center = Offset(size.width / 2f, size.height / 2f)
        val dashLength = 3.2.dp.toPx()
        val gapLength = 2.6.dp.toPx()

        if (isActive) {
            drawCircle(
                color = tint.copy(alpha = 0.15f),
                radius = radius,
                center = center
            )
        }

        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(
                width = strokeWidth,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLength, gapLength), 0f),
                cap = StrokeCap.Round
            )
        )

        // Small speech bubble tail at bottom-left
        val tailPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x - radius * 0.48f, center.y + radius * 0.72f)
            lineTo(center.x - radius * 0.88f, center.y + radius * 0.96f)
            lineTo(center.x - radius * 0.18f, center.y + radius * 0.88f)
        }
        drawPath(
            path = tailPath,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round
            )
        )

        if (isActive) {
            // Subtle checkmark or active center dot when Temporary Chat is ON
            drawCircle(
                color = tint,
                radius = 2.6.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
private fun InChatPluginPickerDialog(
    plugins: List<PluginDefinition>,
    activeReferencedPlugins: List<PluginDefinition>,
    onTapPlugin: (PluginDefinition) -> Unit,
    onSendPluginNow: (PluginDefinition) -> Unit = {},
    onOpenPluginDetail: (PluginDefinition) -> Unit,
    onOpenFullStore: () -> Unit,
    onDismiss: () -> Unit
) {
    val installedPlugins = remember(plugins) { plugins.filter { it.isInstalled } }
    val storePlugins = remember(plugins) { plugins.filter { !it.isInstalled } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Extension,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Plugins & Chat Tools",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Select any plugin to activate in chat — send directly with or without typing",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (installedPlugins.isNotEmpty()) {
                    item {
                        Text(
                            text = "INSTALLED PLUGINS (Tap to activate in Chat)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                        )
                    }
                    items(installedPlugins, key = { "inst_${it.id}" }) { plugin ->
                        val isReferenced = activeReferencedPlugins.any { it.id == plugin.id }
                        Surface(
                            onClick = { onTapPlugin(plugin) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isReferenced) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isReferenced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(plugin.iconEmoji, fontSize = 18.sp)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = plugin.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isReferenced) "Active in Chat • Ready to send" else "Installed • Tap to activate in chat",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isReferenced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        onClick = { onSendPluginNow(plugin) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "Send",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    TextButton(
                                        onClick = { onOpenPluginDetail(plugin) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("Info", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (storePlugins.isNotEmpty()) {
                    item {
                        Text(
                            text = "AVAILABLE PLUGINS (Tap to Install & Activate in Chat)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(storePlugins, key = { "store_${it.id}" }) { plugin ->
                        Surface(
                            onClick = { onTapPlugin(plugin) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(plugin.iconEmoji, fontSize = 18.sp)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = plugin.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = plugin.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onSendPluginNow(plugin) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Use Now",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenFullStore) {
                Text("Open Plugin Store")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun InChatPluginInstallDialog(
    plugin: PluginDefinition,
    isReferencedInChat: Boolean,
    onInstallAndUse: () -> Unit,
    onSendPluginDirectly: () -> Unit = {},
    onToggleInstallOnly: () -> Unit,
    onRemoveReference: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(plugin.iconEmoji, fontSize = 22.sp)
                    }
                }
                Column {
                    Text(
                        text = plugin.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "v${plugin.version} • by ${plugin.author} • ${plugin.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = plugin.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (plugin.isInstalled) "✅ Installed & Ready" else "📦 Ready to Install",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (plugin.isInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "You can activate ${plugin.name} in chat and send immediately without typing, or type any task for this plugin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onSendPluginDirectly) {
                    Text("Send & Start in Chat")
                }
                if (isReferencedInChat) {
                    OutlinedButton(onClick = onRemoveReference) {
                        Text("Remove")
                    }
                } else {
                    OutlinedButton(onClick = onInstallAndUse) {
                        Text("Add to Chat")
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onToggleInstallOnly) {
                    Text(if (plugin.isInstalled) "Uninstall" else "Install Only")
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
private fun ChatGptAttachmentMenuCard(
    onGenerateImage: () -> Unit,
    onGenerateVideo: () -> Unit,
    onCamera: () -> Unit,
    onPhotos: () -> Unit,
    onFiles: () -> Unit,
    onPlugins: () -> Unit,
    onThinkHarder: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.width(210.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VithanaMenuItem(
                icon = Icons.Filled.AutoAwesome,
                label = "Generate Image",
                onClick = onGenerateImage
            )
            VithanaMenuItem(
                icon = Icons.Filled.Videocam,
                label = "Generate Video",
                onClick = onGenerateVideo
            )
            VithanaMenuItem(
                icon = Icons.Default.CameraAlt,
                label = "Camera",
                onClick = onCamera
            )
            VithanaMenuItem(
                icon = Icons.Outlined.Image,
                label = "Photos",
                onClick = onPhotos
            )
            VithanaMenuItem(
                icon = Icons.Outlined.AttachFile,
                label = "Files",
                onClick = onFiles
            )
            VithanaMenuItem(
                icon = Icons.Default.Extension,
                label = "Plugins",
                onClick = onPlugins
            )
            VithanaMenuItem(
                icon = Icons.Outlined.Psychology,
                label = "Think harder",
                onClick = onThinkHarder
            )
        }
    }
}

@Composable
private fun VithanaMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LiveVoiceCallDeck(
    voiceState: VoiceUiState,
    ttsState: TtsUiState,
    isStreaming: Boolean,
    currentModelName: String,
    onToggleMic: () -> Unit,
    onInterrupt: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds++
        }
    }
    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val durationText = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = ChatContainerMaxWidth)
            .testTag("live_voice_call_deck")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Live Indicator + Call Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dotAlpha by rememberInfiniteTransition(label = "call_dot").animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(800, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot_alpha"
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(Color(0xFF4CAF50).copy(alpha = dotAlpha), CircleShape)
                    )
                    Text(
                        text = "LIVE AI CALL",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50),
                        letterSpacing = 1.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = durationText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Center: ChatGpt Voice Orb with interactive pulse
            VithanaVoiceOrb(
                isSpeaking = ttsState.isSpeaking,
                isProcessing = isStreaming && !voiceState.isListening,
                modifier = Modifier
                    .size(136.dp)
                    .clickable {
                        if (ttsState.isSpeaking || isStreaming) {
                            onInterrupt()
                        } else if (!voiceState.isListening) {
                            onToggleMic()
                        }
                    }
                    .testTag("call_voice_orb")
            )

            // Live Caption Subtitle Pill (Never a text box!)
            val liveStatusText = when {
                ttsState.isSpeaking -> "AI is speaking live… (Tap to interrupt)"
                isStreaming && !voiceState.isListening -> "Thinking & speaking…"
                voiceState.isListening -> {
                    val pt = voiceState.partialTranscript
                    if (pt.isNotBlank() && !pt.startsWith("Listening") && !pt.startsWith("Hearing")) {
                        "“$pt”"
                    } else {
                        "Listening live… Speak naturally"
                    }
                }
                else -> "Microphone muted. Tap Unmute to speak."
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = liveStatusText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (ttsState.isSpeaking) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (ttsState.isSpeaking) {
                        MaterialTheme.colorScheme.primary
                    } else if (voiceState.isListening) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            // Call Controls: Mute, Speak/Interrupt, End Call (Red Circular Button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mute / Unmute
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onToggleMic,
                        shape = CircleShape,
                        color = if (voiceState.isListening) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("call_mute_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceState.isListening) Icons.Default.Mic else Icons.Default.MicOff,
                                contentDescription = if (voiceState.isListening) "Mute" else "Unmute",
                                tint = if (voiceState.isListening) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Text(
                        text = if (voiceState.isListening) "Mute" else "Unmute",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Speak / Interrupt
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onInterrupt,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("call_interrupt_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = "Interrupt or speak",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Text(
                        text = "Speak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // End Call (Red Circular Button)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onEndCall,
                        shape = CircleShape,
                        color = Color(0xFFE53935),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("end_call_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Text(
                        text = "End Call",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE53935)
                    )
                }
            }
        }
    }
}

@Composable
private fun VithanaVoiceOrb(
    modifier: Modifier = Modifier,
    isSpeaking: Boolean = false,
    isProcessing: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb_pulse")
    val pulseDuration = when {
        isSpeaking -> 580
        isProcessing -> 850
        else -> 1200
    }
    val scale by infiniteTransition.animateFloat(
        initialValue = if (isSpeaking) 0.90f else 0.95f,
        targetValue = if (isSpeaking) 1.15f else 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseDuration, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseDuration, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_alpha"
    )

    Box(
        modifier = modifier.size(136.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .size((118 * scale).dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE1F5FE).copy(alpha = alpha),
                            Color(0xFF81D4FA).copy(alpha = alpha * 0.9f),
                            Color(0xFF29B6F6).copy(alpha = alpha * 0.78f),
                            Color(0xFF0288D1).copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        ) {}
    }
}

@Composable
private fun EmptyChatWelcomeHero(
    selectedModel: AIModelConfig,
    userName: String,
    onQuickPrompt: (String) -> Unit,
    onNavigateImages: () -> Unit,
    onNavigatePlugins: () -> Unit
) {
    val firstName = userName.split(" ").firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "there"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Official Aether AI Brand Hero
        AetherBrandHero(
            logoSize = 72.dp,
            fontSize = 26.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "What can I help with today?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ChatGpt-style Quick Starter Suggestion Cards
        val suggestions = listOf(
            "💻 Write a Kotlin Jetpack Compose app" to "Create a clean Android app screen with M3 design",
            "🚀 Brainstorm high-impact startup ideas" to "Give me 3 innovative AI SaaS product concepts",
            "🔬 Explain quantum computing simply" to "Explain quantum superposition and entanglement for beginners",
            "🎨 Generate stunning AI artwork & video" to "Describe a cinematic futuristic neon cityscape"
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { (title, prompt) ->
                Surface(
                    onClick = { onQuickPrompt(prompt) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_suggestion_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleAccountAndSettingsDialog(
    viewModel: MainViewModel,
    onOpenAiBrain: () -> Unit = {},
    onOpenSupabaseSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val creditBalance by viewModel.creditBalance.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AetherBrandHeader(logoSize = 28.dp, suffix = "Account")
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // User Profile Header Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(GeminiSparkleGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (currentUser?.displayName?.firstOrNull() ?: 'A').uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUser?.displayName ?: "Aether AI User",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentUser?.email ?: "user@aether.ai",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Aether AI Pro Plan Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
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
                                text = "Aether AI Pro",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${creditBalance.remainingCredits} units",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Aether AI Pro • 2 TB Cloud Storage",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                viewModel.navigateTo(AppDestination.SUBSCRIPTION)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Manage Subscription")
                        }
                    }
                }

                HorizontalDivider()

                // Settings & Features Quick List
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AccountActionRow(
                        icon = Icons.Outlined.Psychology,
                        label = "AI Brain & Custom Instructions (दिमाग)",
                        onClick = {
                            onDismiss()
                            onOpenAiBrain()
                        }
                    )
                    AccountActionRow(
                        icon = Icons.Default.Settings,
                        label = "Settings & Preferences",
                        onClick = {
                            onDismiss()
                            viewModel.navigateTo(AppDestination.SETTINGS)
                        }
                    )
                    AccountActionRow(
                        icon = Icons.Default.Extension,
                        label = "Plugins & Studio (App Dev)",
                        onClick = {
                            onDismiss()
                            viewModel.navigateTo(AppDestination.PLUGINS)
                        }
                    )
                    AccountActionRow(
                        icon = Icons.Default.Image,
                        label = "Image Studio & Gallery",
                        onClick = {
                            onDismiss()
                            viewModel.navigateTo(AppDestination.IMAGES)
                        }
                    )
                    AccountActionRow(
                        icon = Icons.Default.Videocam,
                        label = "Video Studio & MP4 Player",
                        onClick = {
                            onDismiss()
                            viewModel.navigateTo(AppDestination.VIDEOS)
                        }
                    )
                    AccountActionRow(
                        icon = Icons.Default.Storage,
                        label = "Configure Supabase Backend & Keys",
                        onClick = {
                            onDismiss()
                            onOpenSupabaseSetup()
                        }
                    )
                    AccountActionRow(
                        icon = Icons.Default.Storage,
                        label = "Usage & Cloud Storage",
                        onClick = {
                            onDismiss()
                            viewModel.navigateTo(AppDestination.USAGE)
                        }
                    )
                    if (viewModel.isCurrentUserVerifiedAdmin()) {
                        AccountActionRow(
                            icon = Icons.Default.Security,
                            label = "Admin & Remote Config",
                            onClick = {
                                onDismiss()
                                viewModel.navigateTo(AppDestination.ADMIN)
                            }
                        )
                    }
                    AccountActionRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        label = "Help & Architecture Guide (Hindi/EN)",
                        onClick = {
                            onDismiss()
                            viewModel.navigateTo(AppDestination.HELP)
                        }
                    )
                }

                HorizontalDivider()

                // Sign in / Sign out
                Button(
                    onClick = {
                        onDismiss()
                        if (currentUser != null) {
                            viewModel.authRepository.logout()
                            viewModel.postSnackbar("Signed out of Aether AI Account")
                        } else {
                            viewModel.navigateTo(AppDestination.AUTH)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (currentUser != null) "Sign Out" else "Sign In to Aether AI")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupabaseSetupDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("supabase_direct_prefs", Context.MODE_PRIVATE) }
    var projectUrlInput by remember { mutableStateOf(prefs.getString("supabase_url", "").orEmpty()) }
    var anonKeyInput by remember { mutableStateOf(prefs.getString("supabase_key", "").orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Supabase Backend Setup") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Enter your Supabase Project URL and Anon/Service Key for persistent cloud storage, chat sync, and credit accounting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = projectUrlInput,
                    onValueChange = { projectUrlInput = it },
                    label = { Text("Supabase Project URL") },
                    placeholder = { Text("https://your-project.supabase.co") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = anonKeyInput,
                    onValueChange = { anonKeyInput = it },
                    label = { Text("Supabase Anon / Service Key") },
                    placeholder = { Text("eyJhbGciOiJIUzI1NiIsIn...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = projectUrlInput.trim()
                    val cleanKey = anonKeyInput.trim()
                    if (cleanUrl.isNotBlank() && cleanKey.isNotBlank()) {
                        prefs.edit()
                            .putString("supabase_url", cleanUrl)
                            .putString("supabase_key", cleanKey)
                            .apply()
                        viewModel.postSnackbar("Supabase configured successfully!")
                        onDismiss()
                    } else {
                        viewModel.postSnackbar("Please enter both Project URL and Key.")
                    }
                }
            ) {
                Text("Save & Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AccountActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    deliveryState: MessageDeliveryState? = null,
    latestUserPrompt: String = "",
    latestUserAttachments: List<AttachmentItem> = emptyList(),
    liveAnalysisStage: String = "",
    showTimestamp: Boolean,
    isSpeakingThis: Boolean,
    onCopyText: (String) -> Unit,
    onCopyCode: (String) -> Unit,
    onShare: () -> Unit,
    onReadAloud: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onEditUserMessage: () -> Unit,
    onResendUserMessage: () -> Unit,
    onRetryFailedMessage: () -> Unit = {},
    onAnimateToVideo: (String) -> Unit = {},
    onQuickEditImage: (String) -> Unit = {},
    onModifyFileWithAi: (String, String, String) -> Unit = { _, _, _ -> },
    onSuggestionClick: (String) -> Unit = {},
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onApproveMarketing: (String) -> Unit = {},
    onRejectMarketing: (String) -> Unit = {},
    onEditMarketing: (String, String) -> Unit = { _, _ -> },
    onSubmitMarketingAuth: (String) -> Unit = {},
    onRetryMarketing: () -> Unit = {}
) {
    val isUser = message.role == MessageRole.USER
    var menuExpanded by remember { mutableStateOf(false) }

    val isPureMediaAssistantResponse = !isUser &&
        !message.isError &&
        (message.generatedVideo != null || message.generatedImageUrl != null)

    if (isUser) {
        // SIMPLE, CLEAN USER CHAT / REQUEST (No card wrapper, no header row, no card borders)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (message.attachments.isNotEmpty()) {
                Column(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    message.attachments.forEach { att ->
                        if (att.attachmentType == AttachmentType.IMAGE) {
                            UploadedPhotoCard(attachment = att)
                        } else {
                            UploadedFileCard(
                                attachment = att,
                                onCopyContent = onCopyCode,
                                onModifyWithAi = onModifyFileWithAi
                            )
                        }
                    }
                }
            }

            if (message.content.isNotBlank()) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Copy") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                            onClick = {
                                menuExpanded = false
                                onCopyText(message.content)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                            onClick = {
                                menuExpanded = false
                                onEditUserMessage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Resend") },
                            leadingIcon = { Icon(Icons.Outlined.Replay, null) },
                            onClick = {
                                menuExpanded = false
                                onResendUserMessage()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.padding(top = 1.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Message options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Only show a simple inline retry action if the request actually failed
            if (deliveryState?.deliveryStatus == MessageDeliveryStatus.FAILED) {
                Row(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("message_failed_indicator"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = deliveryState.errorMessage ?: "Request failed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 240.dp)
                    )
                    TextButton(
                        onClick = onRetryFailedMessage,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(24.dp)
                            .testTag("retry_failed_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Retry",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        return
    }

    // ASSISTANT RETURN / RESULT AREA (Frameless, clean ChatGpt-style layout with Working/Analyzing Text-Only Skin-Color Shimmer)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = ChatContainerMaxWidth)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Optional Thinking trace (clean inline text)
        if (!isPureMediaAssistantResponse && !message.thinkingText.isNullOrBlank()) {
            Row(
                modifier = Modifier.padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = message.thinkingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // In-Chat Generated Video
        if (message.generatedVideo != null) {
            val vid = message.generatedVideo
            val isPendingVideo = vid.videoUrl.isBlank() && vid.localFilePath.isBlank() && (
                vid.status.equals("queued", ignoreCase = true) ||
                    vid.status.equals("processing", ignoreCase = true) ||
                    vid.style.equals("QUEUED", ignoreCase = true) ||
                    vid.style.equals("PROCESSING", ignoreCase = true)
                )
            ChatVideoCard(
                videoData = vid,
                onDownload = { onCopyText(vid.prompt) },
                onExtend = onAnimateToVideo,
                onRemake = onAnimateToVideo,
                onCopyPrompt = onCopyText
            )

            // Action row below completed video (matching Screenshot 2: Thumbs Up, Thumbs Down, Share, More on left; Speaker on right)
            if (!isPendingVideo) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onCopyText(vid.prompt) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ThumbUp,
                                contentDescription = "Good video response",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onReport,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ThumbDown,
                                contentDescription = "Bad video response",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share video",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onReadAloud,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = "Read aloud",
                            tint = if (isSpeakingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // In-Chat Generated Image
        if (message.generatedImageUrl != null) {
            ChatImageCard(
                imageUriOrBase64 = message.generatedImageUrl,
                prompt = message.generatedImagePrompt ?: message.content,
                aspectRatio = message.generatedImageAspectRatio ?: "1:1",
                onAnimateToVideo = onAnimateToVideo,
                onQuickEdit = onQuickEditImage,
                onDownload = { onCopyText(message.generatedImageUrl) },
                onCopyPrompt = onCopyText
            )
        }

        // Official Website / App / Model Preview Banners (og:image) at the top of Web Research responses (matching ChatGpt Screenshot 1)
        if (!isPureMediaAssistantResponse && message.sources.isNotEmpty()) {
            WebResearchBannersRow(sources = message.sources)
        }

        // Return / Result Area: Visual Typing Indicator & Premium Working/Analyzing Shimmer during processing & live streaming
        if (message.isStreaming && message.content.isBlank() && message.generatedImageUrl == null && message.generatedVideo == null) {
            PremiumAgentWorkingShimmerRow(
                userPrompt = latestUserPrompt,
                attachments = latestUserAttachments,
                liveAnalysisStage = liveAnalysisStage
            )
        } else if (!isPureMediaAssistantResponse && message.content.isNotBlank()) {
            // Autonomous Marketing Agent In-Chat Live Card
            if (message.marketingTask != null) {
                com.example.ui.components.MarketingAgentChatCard(
                    taskState = message.marketingTask,
                    onApprove = onApproveMarketing,
                    onReject = onRejectMarketing,
                    onEdit = onEditMarketing,
                    onSubmitAuth = onSubmitMarketingAuth,
                    onRetry = onRetryMarketing
                )
            } else {
                MarkdownRenderer(
                    markdown = message.content,
                    onCopyCode = onCopyCode,
                    onModifyWithAi = onModifyFileWithAi
                )
            }
            if (message.isStreaming) {
                AiTypingIndicator(
                    label = "AI is typing…",
                    isCompact = true,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("streaming_typing_indicator")
                )
            }
        }

        // Rich Per-Message Sections (Products, YouTube Videos, Search Loading)
        if (!isPureMediaAssistantResponse) {
            if (message.isLoadingSearchCards) {
                SearchCardsLoadingSkeletonRow()
            }
            if (message.products.isNotEmpty()) {
                HorizontalProductCatalogSection(products = message.products)
            }
            if (message.youtubeVideos.isNotEmpty()) {
                HorizontalYouTubeVideosSection(videos = message.youtubeVideos)
            }
            if (!message.searchStatusNotice.isNullOrBlank()) {
                SearchStatusNoticeCard(notice = message.searchStatusNotice)
            }
        }

        // State for the ChatGpt-style "Sources" ModalBottomSheet
        var showSourcesBottomSheet by remember(message.id) { mutableStateOf(false) }
        var showMoreActionMenu by remember(message.id) { mutableStateOf(false) }

        // ChatGpt-style Action Row below completed AI text responses:
        // Left: Copy, VolumeUp (Read Aloud), ThumbUp, ThumbDown, Share, MoreHoriz (3 dots), and inline "Sources" button with stacked favicons!
        if (!message.isStreaming && !isPureMediaAssistantResponse && message.content.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onCopyText(message.content) },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("action_copy_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy response",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onReadAloud,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("action_read_aloud_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = "Read aloud",
                        tint = if (isSpeakingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = { onCopyText(message.content) },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("action_thumb_up_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ThumbUp,
                        contentDescription = "Good response",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onReport,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("action_thumb_down_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ThumbDown,
                        contentDescription = "Bad response",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("action_share_${message.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share response",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { showMoreActionMenu = true },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("action_more_dots_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreActionMenu,
                        onDismissRequest = { showMoreActionMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Regenerate response") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreActionMenu = false
                                onRegenerate()
                            }
                        )
                        if (message.sources.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("View web sources (${message.sources.size})") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMoreActionMenu = false
                                    showSourcesBottomSheet = true
                                }
                            )
                        }
                    }
                }

                // Right next to the 3-dot icon: ChatGpt-style stacked favicons + "Sources" trigger button!
                if (message.sources.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    ChatGptSourcesInlineTriggerButton(
                        sources = message.sources,
                        onClick = { showSourcesBottomSheet = true }
                    )
                }
            }
        } else if (!isPureMediaAssistantResponse && message.sources.isNotEmpty()) {
            // Fallback during streaming if sources are already available
            HorizontalWebSourcesSection(sources = message.sources)
        }

        // Scrollable ModalBottomSheet showing all discovered web research sources (matching Screenshots 3, 4, 5)
        if (showSourcesBottomSheet && message.sources.isNotEmpty()) {
            WebSourcesModalBottomSheet(
                sources = message.sources,
                onDismiss = { showSourcesBottomSheet = false }
            )
        }
    }
}

/**
 * ChatGpt-style Premium Working & Analyzing Status Indicator shown in the Return / Result area
 * during the request delay.
 * - Features a small spinning circle on the left (like a compact Sending spinner).
 * - Dynamically generates message-specific multi-step analysis stages based on the customer's exact message:
 *   • Website URL / Domain Name -> Connects to website, checks public docs & pages, analyzes content
 *   • Raw Customer Data / Numbers / CSV / JSON -> Parses data rows, checks metrics & patterns
 *   • Attached Files -> Opens & inspects the specific file name
 *   • Indian Village / Locality / District -> Searches verified Bharat locality & regional records
 *   • General / Creator / Business Topic -> Analyzes the customer's exact topic step by step
 * - Applies a warm Skin-Color Shimmer Effect STRICTLY INSIDE THE TEXT LETTERS ONLY
 *   (via `TextStyle(brush = Brush.linearGradient(...))`), with zero background or screen shimmer.
 */
@Composable
private fun PremiumAgentWorkingShimmerRow(
    userPrompt: String = "",
    attachments: List<AttachmentItem> = emptyList(),
    liveAnalysisStage: String = ""
) {
    val dynamicStages = remember(userPrompt, attachments) {
        val trimmed = userPrompt.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val shortTopic = trimmed
            .replace("\n", " ")
            .take(32)
            .let { if (trimmed.length > 32) "$it…" else it }

        // Detect Website URL or Domain Name in customer's message
        val urlOrDomainMatch = Regex(
            "(?:https?://)?((?:[a-zA-Z0-9-]+\\.)+(?:com|in|org|net|io|tech|ai|dev|co\\.in|gov\\.in|ac\\.in|edu|app|xyz|me|info|biz|co|cloud|store|online))",
            RegexOption.IGNORE_CASE
        ).find(trimmed)?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)

        val isCodeFileExt = urlOrDomainMatch != null && (
            urlOrDomainMatch.endsWith(".html") || urlOrDomainMatch.endsWith(".java") ||
                urlOrDomainMatch.endsWith(".kt") || urlOrDomainMatch.endsWith(".xml") ||
                urlOrDomainMatch.endsWith(".js") || urlOrDomainMatch.endsWith(".css") ||
                urlOrDomainMatch.endsWith(".json") || urlOrDomainMatch.endsWith(".py")
            )
        val detectedDomain = if (!isCodeFileExt) urlOrDomainMatch else null

        val looksLikeStructuredData = (trimmed.contains("{") && trimmed.contains(":")) ||
            trimmed.lines().count { it.count { c -> c == ',' || c == '|' || c == '\t' } >= 2 } >= 2 ||
            Regex("\\b\\d+(?:\\.\\d+)?\\b").findAll(trimmed).count() >= 4 ||
            lower.contains("डेटा") || lower.contains("data")

        val isBharatLocalityQuery = lower.contains("गाँव") || lower.contains("गांव") ||
            lower.contains("village") || lower.contains("जिला") || lower.contains("ज़िला") ||
            lower.contains("district") || lower.contains("तहसील") || lower.contains("ब्लॉक") ||
            lower.contains("पिनकोड") || lower.contains("pincode") || lower.contains("पंचायत")

        val isHistoricalQuery = lower.contains("साल पहले") || lower.contains("साल पहला") ||
            lower.contains("पिछले साल") || lower.contains("saal pehle") || lower.contains("saal pehla") ||
            lower.contains("pichle saal") || lower.contains("year ago") || lower.contains("years ago") ||
            lower.contains("last year") || lower.contains("2025") || lower.contains("2024")

        val isCurrentOrFactualQuery = lower.contains("अभी") || lower.contains("वर्तमान") ||
            lower.contains("कौन है") || lower.contains("किसकी सरकार") || lower.contains("सरकार") ||
            lower.contains("वेस्ट बंगाल") || lower.contains("बंगाल") || lower.contains("सबसे पावरफुल") ||
            lower.contains("सबसे शक्तिशाली") || lower.contains("kaun hai") || lower.contains("kon hai") ||
            lower.contains("sarkar") || lower.contains("government") || lower.contains("sabse powerful") ||
            lower.contains("most powerful") || lower.contains("current") || lower.contains("latest") ||
            lower.contains("abhi") || lower.contains("2026")

        when {
            detectedDomain != null -> listOf(
                "Working...",
                "Connecting to $detectedDomain & checking public access...",
                "Scanning $detectedDomain public pages & docs...",
                "Analyzing website structure, metadata & content...",
                "Synthesizing complete website analysis..."
            )
            attachments.isNotEmpty() -> {
                val firstAttName = attachments.first().name.take(26)
                listOf(
                    "Working...",
                    "Opening & reading $firstAttName...",
                    "Analyzing file content, structure & details...",
                    "Applying instructions & verifying accuracy...",
                    "Preparing complete result..."
                )
            }
            looksLikeStructuredData -> listOf(
                "Working...",
                "Reading & parsing your provided data...",
                "Analyzing data values, patterns & key metrics...",
                "Verifying calculations & insights...",
                "Structuring detailed data report..."
            )
            isHistoricalQuery -> listOf(
                "Working...",
                "Resolving requested historical timeframe vs 2026...",
                "Searching verified past records & Brain memory...",
                "Validating historical & current facts for \"$shortTopic\"...",
                "Preparing verified comparison..."
            )
            isCurrentOrFactualQuery -> listOf(
                "Working...",
                "Fetching live 2026 current data & verified news...",
                "Checking Admin instructions & verified Brain memory...",
                "Validating 2026 real-time accuracy for \"$shortTopic\"...",
                "Preparing verified current response..."
            )
            isBharatLocalityQuery -> listOf(
                "Working...",
                "Checking verified Bharat locality & regional data...",
                "Analyzing village/district records & Brain memory...",
                "Verifying facts for \"$shortTopic\"...",
                "Preparing verified response..."
            )
            shortTopic.isNotBlank() -> listOf(
                "Working...",
                "Analyzing your message: \"$shortTopic\"...",
                "Checking verified 2026 knowledge & Brain context...",
                "Structuring clear, human-like explanation...",
                "Finalizing response..."
            )
            else -> listOf(
                "Working...",
                "Analyzing request & context...",
                "Checking verified 2026 Brain knowledge...",
                "Preparing response..."
            )
        }
    }

    var currentStageIndex by remember(dynamicStages) { mutableStateOf(0) }

    LaunchedEffect(dynamicStages) {
        while (true) {
            delay(900L)
            currentStageIndex = (currentStageIndex + 1) % dynamicStages.size
        }
    }

    val displayedStageText = if (liveAnalysisStage.isNotBlank()) {
        liveAnalysisStage
    } else {
        dynamicStages[currentStageIndex.coerceIn(0, dynamicStages.lastIndex)]
    }

    val infiniteTransition = rememberInfiniteTransition(label = "skinToneTextShimmer")
    val shimmerTranslate by infiniteTransition.animateFloat(
        initialValue = -180f,
        targetValue = 540f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    // Warm skin-color shimmer brush applied ONLY inside the text glyphs
    val skinToneTextBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF8A7F78), // Muted warm base text color
            Color(0xFFD8A487), // Warm tan skin tone
            Color(0xFFF7D4BC), // Soft luminous peach skin tone
            Color(0xFFFFEFE5), // High-luminance skin highlight peak
            Color(0xFFF7D4BC), // Soft luminous peach skin tone
            Color(0xFFD8A487), // Warm tan skin tone
            Color(0xFF8A7F78)  // Muted warm base text color
        ),
        start = Offset(shimmerTranslate - 130f, 0f),
        end = Offset(shimmerTranslate + 130f, 0f)
    )

    Column(
        modifier = Modifier
            .padding(vertical = 6.dp)
            .testTag("agent_working_shimmer_indicator"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Visual AI Typing Indicator Pill (pulsing staggered dots + AI badge)
        AiTypingIndicator(
            label = "AI is processing response…",
            isCompact = false,
            modifier = Modifier.testTag("ai_typing_indicator")
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Small circle spinner alongside the text-only shimmer
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 1.9.dp,
                color = Color(0xFFE8B89A),
                trackColor = Color(0xFF8A7F78).copy(alpha = 0.25f)
            )

            Text(
                text = displayedStageText,
                style = MaterialTheme.typography.bodyMedium.merge(
                    TextStyle(
                        fontWeight = FontWeight.SemiBold,
                        brush = skinToneTextBrush
                    )
                )
            )
        }
    }
}

/**
 * Visual Typing Indicator Component that appears when the AI is processing or streaming a response
 * to improve perceived responsiveness of the streaming chat.
 * Renders a smooth 3-dot staggered wave animation with an optional status label inside a clean pill.
 */
@Composable
fun AiTypingIndicator(
    label: String = "AI is typing…",
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "ai_typing_dots_transition")

    val dot1Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, delayMillis = 0, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1Alpha"
    )
    val dot2Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, delayMillis = 160, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2Alpha"
    )
    val dot3Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, delayMillis = 320, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3Alpha"
    )

    val dotSize = if (isCompact) 6.dp else 7.dp

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isCompact) 0.45f else 0.65f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isCompact) 10.dp else 12.dp,
                vertical = if (isCompact) 5.dp else 7.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isCompact) {
                AetherLogoMark(
                    size = 16.dp,
                    showBorder = false
                )
            }

            // 3 Staggered Pulsing Typing Dots
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("ai_typing_dots_row")
            ) {
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = dot1Alpha))
                )
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = dot2Alpha))
                )
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = dot3Alpha))
                )
            }

            if (label.isNotBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiBrainMemoryBottomSheet(
    viewModel: MainViewModel,
    userBrainInstruction: String,
    brainMemories: List<BrainMemoryItem>,
    userDomainCounts: Map<String, Int> = emptyMap(),
    isBrainEnabled: Boolean,
    totalChatsCount: Int,
    onDismiss: () -> Unit
) {
    var editableBrainInstruction by remember(userBrainInstruction) {
        mutableStateOf(userBrainInstruction.take(500))
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Bharat Omni-Brain & Instruction (दिमाग)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Human-like all-rounder intelligence across all $totalChatsCount chats",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = isBrainEnabled,
                    onCheckedChange = { viewModel.setBrainMemoryEnabled(it) }
                )
            }

            // 1. Single Capped Master Brain Instruction (Limit: 1 Instruction, max 500 chars to prevent server load)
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
                    text = "${editableBrainInstruction.length}/500 chars",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = editableBrainInstruction,
                onValueChange = { editableBrainInstruction = it.take(500) },
                placeholder = { Text("Enter 1 unified instruction for the AI Brain (server-load optimized, max 500 chars)…") },
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        viewModel.resetUserBrainInstructionToDefault()
                    }
                ) {
                    Text("Reset Default")
                }
                Button(
                    onClick = {
                        viewModel.updateUserBrainInstruction(editableBrainInstruction.take(500))
                    }
                ) {
                    Text("Save Single Instruction")
                }
            }

            // 2. Adaptive User Work & Expertise Learning Summary
            if (userDomainCounts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Adaptive Expertise Learned From Your Work:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val topDomains = userDomainCounts.entries.sortedByDescending { it.value }.take(3)
                        Text(
                            text = topDomains.joinToString(" • ") { "${it.key} (${it.value}x)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Verified Brain Knowledge & Locality Memory (${brainMemories.size}/20)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(brainMemories, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "${item.title} • ${item.category}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = item.isEnabled,
                                    onCheckedChange = { viewModel.toggleBrainMemoryItem(item.id, it) }
                                )
                                IconButton(
                                    onClick = { viewModel.deleteBrainMemoryItem(item.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove memory",
                                        modifier = Modifier.size(16.dp)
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

@Composable
private fun PendingAttachmentChip(
    item: AttachmentItem,
    onRemove: () -> Unit,
    onUpdateContent: (String, String) -> Unit = { _, _ -> },
    onModifyWithAi: (String, String, String) -> Unit = { _, _, _ -> }
) {
    var showEditPendingDialog by remember { mutableStateOf(false) }

    val thumbBitmap = remember(item.id, item.base64Data) {
        val b64 = item.base64Data
        if (item.attachmentType == AttachmentType.IMAGE && !b64.isNullOrBlank()) {
            runCatching {
                val clean = b64.substringAfter("base64,")
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } else null
    }

    if (item.attachmentType == AttachmentType.IMAGE) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.width(124.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                ) {
                    if (thumbBitmap != null) {
                        Image(
                            bitmap = thumbBitmap.asImageBitmap(),
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = item.uriString,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(22.dp)
                    ) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove attachment",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    } else {
        val ext = item.name.substringAfterLast('.', "").uppercase().take(5).ifBlank {
            item.attachmentType.label.uppercase().take(4)
        }
        val cleanContent = remember(item.id, item.extractedTextPreview, item.extractedPreview) {
            item.resolvedExtractedText.orEmpty()
                .lines()
                .filterNot { it.startsWith("=== ATTACHED ") || it.startsWith("=== END OF ATTACHED ") }
                .joinToString("\n")
                .trim()
        }

        Surface(
            onClick = { showEditPendingDialog = true },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("📎", style = MaterialTheme.typography.bodySmall)
                Column {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 150.dp)
                    )
                    Text(
                        text = "$ext • Tap to open & modify",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove attachment",
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (showEditPendingDialog) {
            var editableName by remember(item.name) { mutableStateOf(item.name) }
            var editableText by remember(cleanContent) { mutableStateOf(cleanContent) }
            var aiInstruction by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { showEditPendingDialog = false },
                title = {
                    Text(
                        text = "Open & Modify File",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editableName,
                            onValueChange = { editableName = it },
                            label = { Text("File Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editableText,
                            onValueChange = { editableText = it },
                            label = { Text("File Content (Edit Directly)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = aiInstruction,
                            onValueChange = { aiInstruction = it },
                            label = { Text("Or Tell AI How to Modify This File") },
                            placeholder = { Text("e.g., Fix errors, add feature, redesign UI…") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                showEditPendingDialog = false
                                onModifyWithAi(
                                    editableName.ifBlank { item.name },
                                    editableText,
                                    aiInstruction.ifBlank {
                                        "Inspect and modify `${editableName.ifBlank { item.name }}` and return the complete updated file."
                                    }
                                )
                            }
                        ) {
                            Text("AI Modify Now")
                        }
                        OutlinedButton(
                            onClick = {
                                onUpdateContent(editableName.ifBlank { item.name }, editableText)
                                showEditPendingDialog = false
                            }
                        ) {
                            Text("Save Edits")
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditPendingDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectorBottomSheet(
    models: List<AIModelConfig>,
    selectedModel: AIModelConfig,
    onSelectModel: (AIModelConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTierFilter by remember { mutableStateOf<ModelTier?>(null) }
    val enabledModels = remember(models) { models.filter { it.isEnabled } }
    val filteredModels = remember(enabledModels, selectedTierFilter) {
        if (selectedTierFilter == null) enabledModels
        else enabledModels.filter { it.tier == selectedTierFilter }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Select AI Provider & Model",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Tier Filter Chips (Fast, Balanced, Advanced, Image, Vision)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTierFilter == null,
                    onClick = { selectedTierFilter = null },
                    label = { Text("All Models") }
                )
                ModelTier.entries.forEach { tier ->
                    FilterChip(
                        selected = selectedTierFilter == tier,
                        onClick = { selectedTierFilter = if (selectedTierFilter == tier) null else tier },
                        label = { Text(tier.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredModels, key = { it.id }) { model ->
                    val isSelected = model.id == selectedModel.id
                    Surface(
                        onClick = { onSelectModel(model) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 0.5.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${model.providerName} • ${model.capability.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${model.creditsPerRequest} cr",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = model.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text("${model.contextWindowTokens / 1000}K ctx") }
                                )
                                AssistChip(
                                    onClick = {},
                                    label = { Text(model.capability.badge) }
                                )
                                AssistChip(
                                    onClick = {},
                                    label = { Text(model.tier.badge) }
                                )
                                if (model.supportsVision) {
                                    AssistChip(onClick = {}, label = { Text("Vision") })
                                }
                                if (model.supportsImageGeneration) {
                                    AssistChip(onClick = {}, label = { Text("Image Gen") })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

