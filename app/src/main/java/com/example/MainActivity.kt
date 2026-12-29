package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppDestination
import com.example.ui.components.DownloadedFileToastBar
import com.example.domain.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.components.AetherBrandHero
import com.example.ui.screens.AdminAndSecurityScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AetherNavigationDrawerContent
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FilesAndDocsScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HelpAndAboutScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PluginsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.UsageAndCreditsScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.TermsAndConditionsScreen
import com.example.ui.screens.ParentalConsentScreen
import com.example.ui.screens.ConsentManagementScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: android.content.Intent?) {
        val chatId = intent?.getStringExtra("chatId")
        val notificationType = intent?.getStringExtra("notificationType")
        if (!chatId.isNullOrBlank()) {
            mainViewModel.selectConversation(chatId)
            mainViewModel.navigateTo(AppDestination.CHAT)
        } else if (notificationType == "admin") {
            mainViewModel.navigateTo(AppDestination.NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNotificationIntent(intent)
        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }
            var showSplash by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(1000)
                showSplash = false
            }

            MyApplicationTheme(
                darkTheme = useDarkTheme,
                dynamicColor = settings.dynamicColor,
                fontScale = settings.fontScale
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AetherAppShell(viewModel = mainViewModel)

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(350))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF040814),
                                            Color(0xFF081226),
                                            Color(0xFF040814)
                                        )
                                    )
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { showSplash = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                AetherBrandHero(
                                    logoSize = 96.dp,
                                    fontSize = 32.sp,
                                    subtitle = "Made in India 🇮🇳 • Next-Gen AI Workspace"
                                )
                                Spacer(modifier = Modifier.height(28.dp))
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color(0xFF29E5FF),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AetherAppShell(viewModel: MainViewModel) {
    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val maintenanceMode by viewModel.maintenanceMode.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // STRICT FIREBASE AUTH NAVIGATION LOGIC
    LaunchedEffect(currentUser) {
        val firebaseAuth = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance() }.getOrNull()
        val firebaseUser = firebaseAuth?.currentUser
        if (firebaseUser == null || currentUser == null) {
            viewModel.navigateTo(AppDestination.AUTH)
        } else if (currentDestination == AppDestination.AUTH) {
            viewModel.navigateTo(AppDestination.CHAT)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            if (msg.isNotBlank()) {
                val isBillingError = msg.contains("Auth", ignoreCase = true) ||
                    msg.contains("Balance", ignoreCase = true) ||
                    msg.contains("Unsupported", ignoreCase = true) ||
                    msg.contains("Credit", ignoreCase = true)

                snackbarHostState.currentSnackbarData?.dismiss()
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = msg,
                        actionLabel = if (isBillingError) "Billing" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.navigateTo(AppDestination.SUBSCRIPTION)
                    }
                }
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen || currentDestination != AppDestination.CHAT) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.navigateBack()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AetherNavigationDrawerContent(
                viewModel = viewModel,
                onCloseDrawer = {
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (maintenanceMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Maintenance Mode Active: Routing requests to resilient fallback.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentDestination) {
                            AppDestination.HOME,
                            AppDestination.CHAT -> ChatScreen(
                                viewModel = viewModel,
                                onOpenDrawer = { scope.launch { drawerState.open() } }
                            )
                            AppDestination.HISTORY -> ChatHistoryScreen(
                                viewModel = viewModel,
                                initialTab = 0
                            )
                            AppDestination.SAVED -> ChatHistoryScreen(
                                viewModel = viewModel,
                                initialTab = 1
                            )
                            AppDestination.DRAWER_HISTORY -> ChatHistoryScreen(
                                viewModel = viewModel,
                                initialTab = 0
                            )
                            AppDestination.SEARCH -> GlobalSearchScreen(viewModel = viewModel)
                            AppDestination.IMAGES,
                            AppDestination.IMAGE_STUDIO -> ImageStudioScreen(viewModel = viewModel)
                            AppDestination.VIDEOS,
                            AppDestination.VIDEO_STUDIO -> VideoStudioScreen(viewModel = viewModel)
                            AppDestination.LIBRARY,
                            AppDestination.GALLERY -> LibraryScreen(viewModel = viewModel)
                            AppDestination.PLUGINS -> PluginsScreen(viewModel = viewModel)
                            AppDestination.FILES -> FilesAndDocsScreen(viewModel = viewModel)
                            AppDestination.USAGE -> UsageAndCreditsScreen(viewModel = viewModel)
                            AppDestination.SUBSCRIPTION -> SubscriptionScreen(viewModel = viewModel)
                            AppDestination.NOTIFICATIONS -> NotificationsScreen(viewModel = viewModel)
                            AppDestination.PROFILE -> ProfileScreen(viewModel = viewModel)
                            AppDestination.AUTH -> AuthScreen(viewModel = viewModel)
                            AppDestination.SETTINGS -> SettingsScreen(viewModel = viewModel)
                            AppDestination.ADMIN,
                            AppDestination.ADMIN_PANEL -> AdminAndSecurityScreen(viewModel = viewModel)
                            AppDestination.HELP -> HelpAndAboutScreen(
                                viewModel = viewModel,
                                isAboutScreen = false
                            )
                            AppDestination.ABOUT -> HelpAndAboutScreen(
                                viewModel = viewModel,
                                isAboutScreen = true
                            )
                            AppDestination.PRIVACY_POLICY -> PrivacyPolicyScreen(
                                viewModel = viewModel,
                                onBack = { viewModel.navigateBack() }
                            )
                            AppDestination.TERMS_CONDITIONS -> TermsAndConditionsScreen(
                                viewModel = viewModel,
                                onBack = { viewModel.navigateBack() }
                            )
                            AppDestination.PARENTAL_CONSENT -> ParentalConsentScreen(
                                viewModel = viewModel,
                                onBack = { viewModel.navigateBack() }
                            )
                            AppDestination.CONSENT_MANAGEMENT -> ConsentManagementScreen(
                                viewModel = viewModel,
                                onBack = { viewModel.navigateBack() }
                            )
                        }
                    }
                }
            }

            DownloadedFileToastBar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(bottom = 74.dp)
                    .zIndex(25f)
            )

            CleanSwipeableTopToastHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(bottom = 68.dp, start = 20.dp, end = 20.dp)
                    .zIndex(20f)
            )
        }
    }
}

@Composable
private fun CleanSwipeableTopToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val currentData = hostState.currentSnackbarData
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    LaunchedEffect(currentData) {
        offsetX.snapTo(0f)
        offsetY.snapTo(0f)
    }

    AnimatedVisibility(
        visible = currentData != null,
        enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { it / 3 }, animationSpec = tween(150)),
        exit = fadeOut(tween(120)) + slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(120)),
        modifier = modifier
    ) {
        val data = currentData ?: return@AnimatedVisibility
        val rawMessage = data.visuals.message
        val cleanText = remember(rawMessage) {
            rawMessage
                .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "")
                .replace(Regex("[✨🎉🚀🤖🎨🎬⚡🔥💡✅❌⚠️•]+"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { rawMessage.trim() }
        }
        val dragAlpha = (1f - (abs(offsetX.value) / 220f).coerceIn(0f, 0.85f) - (abs(offsetY.value) / 120f).coerceIn(0f, 0.85f))
            .coerceIn(0.15f, 1f)

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .graphicsLayer { alpha = dragAlpha }
                .widthIn(max = 320.dp)
                .background(
                    color = Color(0xE6262626),
                    shape = RoundedCornerShape(6.dp)
                )
                .pointerInput(data) {
                    detectDragGestures(
                        onDragEnd = {
                            if (abs(offsetX.value) > 55f || abs(offsetY.value) > 30f) {
                                data.dismiss()
                            } else {
                                scope.launch { offsetX.animateTo(0f, tween(140)) }
                                scope.launch { offsetY.animateTo(0f, tween(140)) }
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetX.animateTo(0f, tween(140)) }
                            scope.launch { offsetY.animateTo(0f, tween(140)) }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                offsetX.snapTo(offsetX.value + dragAmount.x)
                                offsetY.snapTo((offsetY.value + dragAmount.y).coerceIn(-80f, 80f))
                            }
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    data.dismiss()
                }
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("clean_top_toast_pill")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = cleanText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 15.sp
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val actionLabel = data.visuals.actionLabel
                if (!actionLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFF93C5FD),
                        modifier = Modifier
                            .clickable { data.performAction() }
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
