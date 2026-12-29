package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.example.domain.model.AppDestination
import com.example.domain.model.AttachmentItem
import com.example.domain.model.GeneratedImageItem
import com.example.domain.model.GeneratedVideoItem
import com.example.domain.model.ShowcaseImageItem
import com.example.domain.model.ShowcaseTapAction
import com.example.ui.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val ShowcaseImageItem.primaryColor: Color get() = Color(0xFF1A1B4B)
val ShowcaseImageItem.secondaryColor: Color get() = Color(0xFF00E5FF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageStudioScreen(viewModel: MainViewModel) {
    BackHandler {
        viewModel.navigateBack()
    }

    val context = LocalContext.current
    val generatedImages by viewModel.generatedImages.collectAsStateWithLifecycle()
    val adminShowcaseImages by viewModel.adminShowcaseImages.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGeneratingImage.collectAsStateWithLifecycle()

    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedAspectRatio by rememberSaveable { mutableStateOf("1:1") }
    var activeStyleTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPhotoSourceSheetForItem by remember { mutableStateOf<ShowcaseImageItem?>(null) }
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }
    var previewGeneratedItem by remember { mutableStateOf<GeneratedImageItem?>(null) }

    val aspectRatios = listOf("1:1", "16:9", "9:16", "4:3")

    // Gallery Picker for Showcase Style or Vision upload
    val styleGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val target = adminShowcaseImages.find { it.id == activeStyleTargetId }
        if (uri != null) {
            if (target != null) {
                viewModel.applyShowcaseStyleWithPhoto(target, uri)
                activeStyleTargetId = null
            } else {
                viewModel.handlePickedUri(uri)
                viewModel.navigateTo(AppDestination.CHAT)
            }
        }
    }

    // Camera Capture Launcher for Showcase Style or direct capture
    val styleCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val uri = pendingCameraUriString?.let { Uri.parse(it) }
        val target = adminShowcaseImages.find { it.id == activeStyleTargetId }
        if (success && uri != null) {
            if (target != null) {
                viewModel.applyShowcaseStyleWithPhoto(target, uri)
                activeStyleTargetId = null
            } else {
                viewModel.handlePickedUri(uri)
                viewModel.navigateTo(AppDestination.CHAT)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            val uri = viewModel.attachmentManager.createCameraCaptureUri()
            pendingCameraUriString = uri?.toString()
            if (uri != null) {
                styleCameraLauncher.launch(uri)
            }
        } else {
            viewModel.postSnackbar("Camera permission is required to take a photo.")
        }
    }

    fun triggerCameraForShowcase(item: ShowcaseImageItem?) {
        activeStyleTargetId = item?.id
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val uri = viewModel.attachmentManager.createCameraCaptureUri()
            pendingCameraUriString = uri?.toString()
            if (uri != null) {
                styleCameraLauncher.launch(uri)
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun triggerGalleryForShowcase(item: ShowcaseImageItem?) {
        activeStyleTargetId = item?.id
        styleGalleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun handleShowcaseCardTap(item: ShowcaseImageItem) {
        when (item.tapAction) {
            ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY -> {
                showPhotoSourceSheetForItem = item
            }
            ShowcaseTapAction.DIRECT_GALLERY -> {
                triggerGalleryForShowcase(item)
            }
            ShowcaseTapAction.DIRECT_CAMERA -> {
                triggerCameraForShowcase(item)
            }
            ShowcaseTapAction.DIRECT_CHAT_PROMPT -> {
                viewModel.openShowcasePromptInChat(item, autoSend = true)
            }
        }
    }

    val styleCards = remember(adminShowcaseImages) {
        val styles = adminShowcaseImages.filter { it.sectionType.equals("STYLE", ignoreCase = true) }
        styles.ifEmpty { adminShowcaseImages }
    }
    val discoverCards = remember(adminShowcaseImages) {
        val disc = adminShowcaseImages.filter { it.sectionType.equals("DISCOVER", ignoreCase = true) }
        disc.ifEmpty { adminShowcaseImages }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 56.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = {
                Text(
                    text = "Images",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            actions = {
                IconButton(
                    onClick = { triggerCameraForShowcase(null) }
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Take photo")
                }
                IconButton(
                    onClick = { triggerGalleryForShowcase(null) }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Open gallery")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // 1. Clean Vithana AI-style "Describe an image" pill input bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                placeholder = {
                                    Text(
                                        text = "Describe an image",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("image_prompt_input")
                            )
                            if (prompt.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        viewModel.generateStudioImage(prompt, selectedAspectRatio)
                                        prompt = ""
                                    },
                                    enabled = !isGenerating,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("generate_image_button")
                                ) {
                                    if (isGenerating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Generate image",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = { triggerGalleryForShowcase(null) },
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddAPhoto,
                                        contentDescription = "Upload photo",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Compact Aspect Ratio chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        aspectRatios.forEach { ratio ->
                            FilterChip(
                                selected = selectedAspectRatio == ratio,
                                onClick = { selectedAspectRatio = ratio },
                                label = { Text(ratio, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (isGenerating) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Thinking → Processing → Generating",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "AI Image Studio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. "Try a style on an image" — Horizontal clean portrait cards (Exact Vithana AI Images style)
            if (styleCards.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Try a style on an image",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(end = 8.dp)
                        ) {
                            items(styleCards, key = { "style_${it.id}" }) { item ->
                                CleanStylePortraitCard(
                                    item = item,
                                    onClick = { handleShowcaseCardTap(item) }
                                )
                            }
                        }
                    }
                }
            }

            // 3. "What's new" — 2-column clean rounded photo grid (Exact Vithana AI Images style)
            if (discoverCards.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "What's new",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        val rows = discoverCards.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        CleanDiscoverGridCard(
                                            item = item,
                                            onClick = { handleShowcaseCardTap(item) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. User's Generated Images Grid (All images inside Images section as well as Library)
            if (generatedImages.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Your Generated Images (${generatedImages.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        val genRows = generatedImages.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            genRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { img ->
                                        CleanGeneratedPhotoTile(
                                            item = img,
                                            onClick = { previewGeneratedItem = img },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Camera or Gallery chooser when tapping a Showcase photo card
    showPhotoSourceSheetForItem?.let { item ->
        ShowcasePhotoActionBottomSheet(
            item = item,
            onDismiss = { showPhotoSourceSheetForItem = null },
            onTakePhoto = {
                val target = item
                showPhotoSourceSheetForItem = null
                triggerCameraForShowcase(target)
            },
            onChooseFromGallery = {
                val target = item
                showPhotoSourceSheetForItem = null
                triggerGalleryForShowcase(target)
            },
            onGenerateDirectlyInChat = {
                val target = item
                showPhotoSourceSheetForItem = null
                viewModel.openShowcasePromptInChat(target, autoSend = true)
            }
        )
    }

    // Fullscreen Viewer for Generated Images
    previewGeneratedItem?.let { item ->
        CleanFullscreenGeneratedImageDialog(
            item = item,
            onDismiss = { previewGeneratedItem = null },
            onSave = { viewModel.postSnackbar("Saved image to gallery") },
            onShare = { viewModel.shareMessageText(item.prompt) },
            onSendToChat = {
                previewGeneratedItem = null
                viewModel.requestImageEdit(
                    editInstruction = "Restyle or refine this reference image: \"${item.prompt}\"",
                    referenceImageUrlOrBase64 = item.imageUriOrBase64
                )
                viewModel.navigateTo(AppDestination.CHAT)
            },
            onDelete = {
                viewModel.deleteGeneratedImage(item.id)
                previewGeneratedItem = null
            }
        )
    }
}

/**
 * Clean portrait card used in "Try a style on an image" horizontal row (Vithana AI style).
 */
@Composable
fun CleanStylePortraitCard(
    item: ShowcaseImageItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(122.dp)
            .clickable { onClick() },
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .width(122.dp)
                .height(158.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            ShowcasePhotoImageRenderer(
                item = item,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

/**
 * Clean 2-column grid card used in "What's new" & Library sections (Vithana AI style).
 */
@Composable
fun CleanDiscoverGridCard(
    item: ShowcaseImageItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
    ) {
        ShowcasePhotoImageRenderer(
            item = item,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.68f)
                        )
                    )
                )
        )
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        )
    }
}

/**
 * Renders a ShowcaseImageItem's photo immediately from direct URL (`imageUrl`), `data:image` URI, or `previewImageBase64`.
 */
@Composable
fun ShowcasePhotoImageRenderer(
    item: ShowcaseImageItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val base64Source = remember(item.imageUrl, item.previewImageBase64) {
        val raw = when {
            item.imageUrl.startsWith("data:image") -> item.imageUrl.substringAfter("base64,", "")
            !item.previewImageBase64.isNullOrBlank() -> item.previewImageBase64.substringAfter("base64,")
            else -> ""
        }
        if (raw.isNotBlank()) {
            runCatching {
                val bytes = Base64.decode(raw, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        } else null
    }

    if (base64Source != null) {
        Image(
            bitmap = base64Source,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else if (item.imageUrl.isNotBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(item.imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(listOf(Color(0xFF232738), Color(0xFF151824)))
            ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Image,
                contentDescription = item.title,
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

/**
 * Clean square/rounded photo tile for user-generated images in Images & Library grids.
 */
@Composable
fun CleanGeneratedPhotoTile(
    item: GeneratedImageItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val decodedBitmap = remember(item.imageUriOrBase64) {
        val raw = item.imageUriOrBase64
        if (raw.isNotBlank() && !raw.startsWith("http")) {
            runCatching {
                val clean = raw.substringAfter("base64,")
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        } else null
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap,
                contentDescription = item.prompt,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (item.imageUriOrBase64.startsWith("http")) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.imageUriOrBase64)
                    .crossfade(true)
                    .build(),
                contentDescription = item.prompt,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

/**
 * Clean Vithana AI-style bottom sheet / dialog when tapping a Showcase photo card:
 * Lets the user Take a Photo with Camera, Choose a Photo from Gallery, or Generate directly in Chat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowcasePhotoActionBottomSheet(
    item: ShowcaseImageItem,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onChooseFromGallery: () -> Unit,
    onGenerateDirectlyInChat: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Selected style preview header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    ShowcasePhotoImageRenderer(
                        item = item,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Select a photo from your gallery or take a photo with camera to apply this style.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider()

            // Option 1: Take photo with Camera
            Surface(
                onClick = onTakePhoto,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("showcase_take_photo_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Take photo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Take photo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Open camera and apply ${item.title} style",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Option 2: Choose photo from Gallery
            Surface(
                onClick = onChooseFromGallery,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("showcase_choose_gallery_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = "Choose from gallery",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Choose from gallery",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Pick a photo from your device gallery",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Option 3: Send Showcase Reference Image + Prompt directly to Chat
            OutlinedButton(
                onClick = onGenerateDirectlyInChat,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Use Reference Image & Prompt in Chat")
            }
        }
    }
}

@Composable
fun CleanFullscreenGeneratedImageDialog(
    item: GeneratedImageItem,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onSendToChat: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val decoded = remember(item.imageUriOrBase64) {
        val raw = item.imageUriOrBase64
        if (raw.isNotBlank() && !raw.startsWith("http")) {
            runCatching {
                val clean = raw.substringAfter("base64,")
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onSave) {
                            Icon(Icons.Outlined.Download, contentDescription = "Save", tint = Color.White)
                        }
                        IconButton(onClick = onShare) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = Color.White)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (decoded != null) {
                        Image(
                            bitmap = decoded,
                            contentDescription = item.prompt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (item.imageUriOrBase64.startsWith("http")) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(item.imageUriOrBase64)
                                .crossfade(true)
                                .build(),
                            contentDescription = item.prompt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (item.prompt.isNotBlank()) {
                        Text(
                            text = item.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onSendToChat,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open in Chat")
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// UNIFIED LIBRARY SCREEN (Clean Vithana AI Style Image Grid + Files)
// -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(viewModel: MainViewModel) {
    BackHandler {
        viewModel.navigateBack()
    }

    val context = LocalContext.current
    val generatedImages by viewModel.generatedImages.collectAsStateWithLifecycle()
    val generatedVideos by viewModel.generatedVideos.collectAsStateWithLifecycle()
    val adminShowcaseImages by viewModel.adminShowcaseImages.collectAsStateWithLifecycle()
    val allAttachments by viewModel.allUserAttachments.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterIndex by remember { mutableIntStateOf(0) } // 0: All Media, 1: Photos, 2: Videos, 3: Style Library, 4: Files & Docs
    var selectedImageModal by remember { mutableStateOf<GeneratedImageItem?>(null) }
    var selectedVideoModal by remember { mutableStateOf<GeneratedVideoItem?>(null) }
    var showPhotoSourceSheetForItem by remember { mutableStateOf<ShowcaseImageItem?>(null) }
    var activeStyleTargetForPhoto by remember { mutableStateOf<ShowcaseImageItem?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val filterTabs = listOf("All Media", "Photos", "Videos", "Style Library", "Files & Docs", "Advanced Settings")

    val imageLoader = context.imageLoader
    var diskCacheSizeStr by remember {
        mutableStateOf(
            runCatching {
                val sizeBytes = imageLoader.diskCache?.size ?: 0L
                val sizeMb = sizeBytes.toDouble() / (1024 * 1024)
                if (sizeMb >= 1.0) "%.2f MB".format(sizeMb) else "%.2f KB".format(sizeBytes.toDouble() / 1024)
            }.getOrDefault("0.00 KB")
        )
    }

    fun clearCoilCache() {
        runCatching {
            imageLoader.diskCache?.clear()
            imageLoader.memoryCache?.clear()
            val sizeBytes = imageLoader.diskCache?.size ?: 0L
            val sizeMb = sizeBytes.toDouble() / (1024 * 1024)
            diskCacheSizeStr = if (sizeMb >= 1.0) "%.2f MB".format(sizeMb) else "%.2f KB".format(sizeBytes.toDouble() / 1024)
            viewModel.postSnackbar("Coil disk & memory cache cleared successfully!")
        }.onFailure {
            viewModel.postSnackbar("Failed to clear cache: ${it.localizedMessage}")
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.handlePickedUri(it) }
    }

    val libraryGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val target = activeStyleTargetForPhoto
        if (uri != null) {
            if (target != null) {
                viewModel.applyShowcaseStyleWithPhoto(target, uri)
                activeStyleTargetForPhoto = null
            } else {
                viewModel.handlePickedUri(uri)
                viewModel.navigateTo(AppDestination.CHAT)
            }
        }
    }

    val libraryCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val uri = pendingCameraUri
        val target = activeStyleTargetForPhoto
        if (success && uri != null) {
            if (target != null) {
                viewModel.applyShowcaseStyleWithPhoto(target, uri)
                activeStyleTargetForPhoto = null
            } else {
                viewModel.handlePickedUri(uri)
                viewModel.navigateTo(AppDestination.CHAT)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            val uri = viewModel.attachmentManager.createCameraCaptureUri()
            pendingCameraUri = uri
            if (uri != null) {
                libraryCameraLauncher.launch(uri)
            }
        } else {
            viewModel.postSnackbar("Camera permission is required to take a photo.")
        }
    }

    fun triggerCameraForShowcase(item: ShowcaseImageItem?) {
        activeStyleTargetForPhoto = item
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val uri = viewModel.attachmentManager.createCameraCaptureUri()
            pendingCameraUri = uri
            if (uri != null) {
                libraryCameraLauncher.launch(uri)
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun triggerGalleryForShowcase(item: ShowcaseImageItem?) {
        activeStyleTargetForPhoto = item
        libraryGalleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun handleShowcaseCardTap(item: ShowcaseImageItem) {
        when (item.tapAction) {
            ShowcaseTapAction.DIALOG_CAMERA_OR_GALLERY -> {
                showPhotoSourceSheetForItem = item
            }
            ShowcaseTapAction.DIRECT_GALLERY -> {
                triggerGalleryForShowcase(item)
            }
            ShowcaseTapAction.DIRECT_CAMERA -> {
                triggerCameraForShowcase(item)
            }
            ShowcaseTapAction.DIRECT_CHAT_PROMPT -> {
                viewModel.openShowcasePromptInChat(item, autoSend = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 56.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            actions = {
                IconButton(
                    onClick = { viewModel.navigateTo(AppDestination.VIDEOS) }
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = "Video Studio")
                }
                IconButton(
                    onClick = { triggerCameraForShowcase(null) }
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Camera")
                }
                IconButton(
                    onClick = { triggerGalleryForShowcase(null) }
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery")
                }
                IconButton(
                    onClick = {
                        documentPicker.launch(
                            arrayOf(
                                "application/pdf",
                                "text/plain",
                                "text/csv",
                                "application/json",
                                "image/*"
                            )
                        )
                    }
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = "Upload File")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        // Clean Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = { Text("Search photos, videos, styles and docs…") },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        ScrollableTabRow(
            selectedTabIndex = selectedFilterIndex,
            edgePadding = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            filterTabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedFilterIndex == index,
                    onClick = { selectedFilterIndex = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedFilterIndex == index) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        val filteredUserImages = remember(generatedImages, searchQuery) {
            generatedImages.filter {
                searchQuery.isBlank() || it.prompt.contains(searchQuery, ignoreCase = true)
            }
        }
        val filteredVideos = remember(generatedVideos, searchQuery) {
            generatedVideos.filter {
                searchQuery.isBlank() || it.prompt.contains(searchQuery, ignoreCase = true)
            }
        }
        val filteredShowcase = remember(adminShowcaseImages, searchQuery) {
            adminShowcaseImages.filter {
                searchQuery.isBlank() ||
                    it.title.contains(searchQuery, ignoreCase = true) ||
                    it.prompt.contains(searchQuery, ignoreCase = true)
            }
        }
        val filteredDocs = remember(allAttachments, searchQuery) {
            allAttachments.filter {
                searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // User Generated Images / Photos section (All Media: 0 or Photos: 1)
            if ((selectedFilterIndex == 0 || selectedFilterIndex == 1) && filteredUserImages.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Photos & Created Images (${filteredUserImages.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = { viewModel.navigateTo(AppDestination.IMAGES) }) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Photo Studio")
                            }
                        }
                        val rows = filteredUserImages.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { img ->
                                        CleanGeneratedPhotoTile(
                                            item = img,
                                            onClick = { selectedImageModal = img },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedFilterIndex == 1 && filteredUserImages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "No Photos Created Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Create high-definition AI photos and art with text prompts in Photo Studio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Button(
                                onClick = { viewModel.navigateTo(AppDestination.IMAGES) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create Photo in Photo Studio")
                            }
                        }
                    }
                }
            }

            // User Generated Videos section (All Media: 0 or Videos: 2)
            if (selectedFilterIndex == 0 || selectedFilterIndex == 2) {
                if (filteredVideos.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI Videos (${filteredVideos.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = { viewModel.navigateTo(AppDestination.VIDEOS) }) {
                                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Video Studio")
                            }
                        }
                    }
                    items(filteredVideos, key = { "lib_vid_${it.id}" }) { videoItem ->
                        VideoItemCard(
                            videoItem = videoItem,
                            onPlay = { selectedVideoModal = videoItem },
                            onShare = {
                                runCatching {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "AI Generated Video")
                                        val content = if (videoItem.videoUrl.isNotBlank()) {
                                            "Check out this AI video generated with Aether AI:\n\nPrompt: ${videoItem.prompt}\n\nVideo URL: ${videoItem.videoUrl}"
                                        } else {
                                            "AI Video generated with Aether AI:\n\nPrompt: ${videoItem.prompt}"
                                        }
                                        putExtra(Intent.EXTRA_TEXT, content)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share AI Video"))
                                }
                            },
                            onDownload = {
                                if (videoItem.videoUrl.isNotBlank() && videoItem.videoUrl.startsWith("http")) {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(videoItem.videoUrl))
                                        context.startActivity(intent)
                                        viewModel.postSnackbar("Opening video download link...")
                                    }.onFailure {
                                        viewModel.postSnackbar("Unable to open download link")
                                    }
                                } else {
                                    viewModel.postSnackbar("Video saved in your Aether library")
                                }
                            },
                            onDelete = { viewModel.deleteGeneratedVideo(videoItem.id) },
                            onReusePrompt = {
                                viewModel.navigateTo(AppDestination.VIDEOS)
                            }
                        )
                    }
                } else if (selectedFilterIndex == 2) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "No AI Videos Created Yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Generate cinematic AI videos with sound, custom camera motions, and text prompts.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Button(
                                    onClick = { viewModel.navigateTo(AppDestination.VIDEOS) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Videocam, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Open Video Studio")
                                }
                            }
                        }
                    }
                }
            }

            // Admin Showcase Images in clean Vithana AI style horizontal + 2-column grid (All Media: 0 or Style Library: 3)
            if ((selectedFilterIndex == 0 || selectedFilterIndex == 3) && filteredShowcase.isNotEmpty()) {
                val styleItems = filteredShowcase.filter { it.sectionType.equals("STYLE", ignoreCase = true) }
                val discoverItems = filteredShowcase.filter { !it.sectionType.equals("STYLE", ignoreCase = true) }

                if (styleItems.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Try a style on an image",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                items(styleItems, key = { "lib_style_${it.id}" }) { item ->
                                    CleanStylePortraitCard(
                                        item = item,
                                        onClick = { handleShowcaseCardTap(item) }
                                    )
                                }
                            }
                        }
                    }
                }

                val gridShowcase = discoverItems.ifEmpty { filteredShowcase }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Featured Gallery",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val rows = gridShowcase.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        CleanDiscoverGridCard(
                                            item = item,
                                            onClick = { handleShowcaseCardTap(item) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Files & Documents section (All Media: 0 or Files & Docs: 4)
            if (selectedFilterIndex == 4 || (selectedFilterIndex == 0 && filteredDocs.isNotEmpty())) {
                item {
                    Text(
                        text = "Files & Attachments (${filteredDocs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (filteredDocs.isEmpty()) {
                    item {
                        Text(
                            text = "No uploaded files yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(filteredDocs, key = { it.id }) { item ->
                        AttachmentItemCard(
                            item = item,
                            onDelete = { viewModel.deleteStoredAttachment(item.id) },
                            onDiscussInChat = {
                                viewModel.startNewConversation("Analyze this attached document: ${item.name}")
                                viewModel.navigateTo(AppDestination.CHAT)
                            }
                        )
                    }
                }
            }

            // Advanced Settings section (Advanced Settings: 5)
            if (selectedFilterIndex == 5) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Advanced Settings & Storage",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Manage local media cache and storage used by Coil to optimize device performance and free up space.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = "Coil Disk Cache",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Cached images and video previews",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = diskCacheSizeStr,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { clearCoilCache() },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Clear Coil Disk Cache")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Camera / Gallery Bottom Sheet for Library Showcase cards
    showPhotoSourceSheetForItem?.let { item ->
        ShowcasePhotoActionBottomSheet(
            item = item,
            onDismiss = { showPhotoSourceSheetForItem = null },
            onTakePhoto = {
                val target = item
                showPhotoSourceSheetForItem = null
                triggerCameraForShowcase(target)
            },
            onChooseFromGallery = {
                val target = item
                showPhotoSourceSheetForItem = null
                triggerGalleryForShowcase(target)
            },
            onGenerateDirectlyInChat = {
                val target = item
                showPhotoSourceSheetForItem = null
                viewModel.openShowcasePromptInChat(target, autoSend = true)
            }
        )
    }

    // Fullscreen Video Playback Dialog
    selectedVideoModal?.let { videoItem ->
        VideoPlaybackDialog(
            videoItem = videoItem,
            onDismiss = { selectedVideoModal = null },
            onShare = {
                runCatching {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "AI Generated Video")
                        val content = if (videoItem.videoUrl.isNotBlank()) {
                            "Check out this AI video generated with Aether AI:\n\nPrompt: ${videoItem.prompt}\n\nVideo URL: ${videoItem.videoUrl}"
                        } else {
                            "AI Video generated with Aether AI:\n\nPrompt: ${videoItem.prompt}"
                        }
                        putExtra(Intent.EXTRA_TEXT, content)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share AI Video"))
                }
            },
            onDownload = {
                if (videoItem.videoUrl.isNotBlank() && videoItem.videoUrl.startsWith("http")) {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(videoItem.videoUrl))
                        context.startActivity(intent)
                        viewModel.postSnackbar("Opening video download link...")
                    }.onFailure {
                        viewModel.postSnackbar("Unable to open download link")
                    }
                } else {
                    viewModel.postSnackbar("Video saved in your Aether library")
                }
            }
        )
    }

    // Fullscreen Viewer for Generated Images in Library
    selectedImageModal?.let { item ->
        CleanFullscreenGeneratedImageDialog(
            item = item,
            onDismiss = { selectedImageModal = null },
            onSave = { viewModel.postSnackbar("Saved image to gallery") },
            onShare = { viewModel.shareMessageText(item.prompt) },
            onSendToChat = {
                selectedImageModal = null
                viewModel.startNewConversation("Refine or animate this image: \"${item.prompt}\"")
                viewModel.navigateTo(AppDestination.CHAT)
            },
            onDelete = {
                viewModel.deleteGeneratedImage(item.id)
                selectedImageModal = null
            }
        )
    }
}

@Composable
private fun AttachmentItemCard(
    item: AttachmentItem,
    onDelete: () -> Unit,
    onDiscussInChat: () -> Unit
) {
    val dateStr = remember(item.createdAt) {
        SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(item.createdAt))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.mimeType.startsWith("image")) Icons.Default.Image else Icons.Default.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.sizeBytes / 1024} KB • $dateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = onDiscussInChat,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Chat")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun FilesAndDocsScreen(viewModel: MainViewModel) {
    LibraryScreen(viewModel = viewModel)
}
