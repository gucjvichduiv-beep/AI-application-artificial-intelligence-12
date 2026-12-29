package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FilterVintage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.domain.model.ChatMessage
import com.example.domain.model.GeneratedVideoData
import com.example.domain.model.ProductCatalogCardItem
import com.example.domain.model.TaskIntentType
import com.example.domain.model.WebSourceCardItem
import com.example.domain.model.YouTubeVideoCardItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Renders the two-stage Gemini/Advanced AI Video Generation & Video Player experience:
 * - Stage 1 (While Generating):
 *   1. Top status message in English:
 *      "I'm generating your video. This could take a few minutes, so check back to see when your video is ready."
 *   2. Compact rounded card (`RoundedCornerShape(24.dp)`) with a subtle shimmer wave & text shimmer:
 *      - "Generating your video..."
 *      - "This may take a few minutes"
 * - Stage 2 (When Ready):
 *   1. Ready status header above the card ("आपकी वीडियो तैयार है!" for Hindi/Hinglish prompts, or "Your video is ready!").
 *   2. Clean rounded Video Player Card (`RoundedCornerShape(24.dp)`) with:
 *      - Top-right translucent white circular Download (`↓` in circle) & Share buttons
 *      - Center translucent white circular Play/Pause button (`56.dp`)
 *      - Bottom-left translucent white time pill (`00:00 / 00:10`)
 *      - Bottom-right translucent white circular Volume/Mute toggle button
 *      - Bottom horizontal seekbar track with crisp white circular thumb
 */
@Composable
fun ChatVideoCard(
    videoData: GeneratedVideoData,
    onDownload: () -> Unit,
    onExtend: (String) -> Unit,
    onRemake: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    isLowCreditOrFree: Boolean = false,
    onUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var showFullScreenVideo by remember { mutableStateOf(false) }
    var currentProgress by remember { mutableFloatStateOf(0f) }
    var activeMediaPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var actualDurationSec by remember(videoData.durationSeconds) {
        mutableStateOf(videoData.durationSeconds.takeIf { it > 0 } ?: 10)
    }
    val totalSeconds = actualDurationSec.coerceAtLeast(4)

    var isVideoPrepared by remember(videoData.id, videoData.videoUrl) { mutableStateOf(false) }
    var isThumbnailLoaded by remember(videoData.id) { mutableStateOf(false) }

    val hasRealVideoSource = remember(videoData.localFilePath, videoData.videoUrl) {
        (videoData.localFilePath.isNotBlank() && java.io.File(videoData.localFilePath).exists()) ||
            videoData.videoUrl.startsWith("http")
    }

    val isPendingGeneration = !hasRealVideoSource && (
        videoData.status.equals("queued", ignoreCase = true) ||
            videoData.status.equals("processing", ignoreCase = true) ||
            videoData.style.equals("QUEUED", ignoreCase = true) ||
            videoData.style.equals("PROCESSING", ignoreCase = true)
        )

    var videoDisplayPercent by remember(videoData.id) {
        mutableStateOf(if (isPendingGeneration) 1 else 100)
    }
    var hadPendingPhase by remember(videoData.id) { mutableStateOf(isPendingGeneration) }
    var isVideoRevealDone by remember(videoData.id) { mutableStateOf(!isPendingGeneration && hasRealVideoSource) }

    LaunchedEffect(isPendingGeneration, hasRealVideoSource) {
        if (isPendingGeneration) {
            hadPendingPhase = true
            isVideoRevealDone = false
            if (videoDisplayPercent >= 100 || videoDisplayPercent < 1) {
                videoDisplayPercent = 1
            }
            while (isPendingGeneration && !hasRealVideoSource) {
                val delayMs = when {
                    videoDisplayPercent < 25 -> 120L
                    videoDisplayPercent < 55 -> 220L
                    videoDisplayPercent < 80 -> 380L
                    videoDisplayPercent < 92 -> 650L
                    else -> 1200L
                }
                delay(delayMs)
                if (videoDisplayPercent < 95) {
                    videoDisplayPercent += 1
                }
            }
        }

        if (hasRealVideoSource && !isVideoRevealDone) {
            // Smoothly complete remaining percentage up to 100% without jump
            while (videoDisplayPercent < 100) {
                delay(30L)
                videoDisplayPercent += 1
            }
            videoDisplayPercent = 100
            delay(280L)
            isVideoRevealDone = true
        }
    }

    val isShowingGenerationAnimation = !isVideoRevealDone

    // Sync mute state to MediaPlayer when toggled
    LaunchedEffect(isMuted, activeMediaPlayer) {
        runCatching {
            val mp = activeMediaPlayer
            if (mp != null) {
                val vol = if (isMuted) 0f else 1f
                mp.setVolume(vol, vol)
            }
        }
    }

    // 24fps real-time playback & timer update loop
    LaunchedEffect(isPlaying, isShowingGenerationAnimation, totalSeconds) {
        if (isPlaying && !isShowingGenerationAnimation) {
            val stepMs = 41L // ~24fps
            val totalSteps = (totalSeconds * 1000L) / stepMs
            while (isPlaying) {
                delay(stepMs)
                val mp = activeMediaPlayer
                val updatedFromPlayer = runCatching {
                    if (mp != null && hasRealVideoSource && mp.duration > 0) {
                        val durSec = (mp.duration / 1000).coerceAtLeast(1)
                        actualDurationSec = durSec
                        currentProgress = (mp.currentPosition.toFloat() / mp.duration.toFloat()).coerceIn(0f, 1f)
                        true
                    } else {
                        false
                    }
                }.getOrDefault(false)

                if (!updatedFromPlayer) {
                    currentProgress += (1f / totalSteps)
                    if (currentProgress >= 1f) {
                        currentProgress = 0f
                    }
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cleanVideoCardShimmer")
    val shimmerSweep by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "videoCardShimmerSweep"
    )
    val textShimmerTranslate by infiniteTransition.animateFloat(
        initialValue = -160f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "videoTextShimmerTranslate"
    )
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveOffset"
    )

    val parsedBitmap = remember(videoData.thumbnailBase64, videoData.sourceImagePromptOrBase64) {
        val rawB64 = videoData.thumbnailBase64.ifBlank { videoData.sourceImagePromptOrBase64.orEmpty() }
        if (rawB64.isNotBlank() && !rawB64.startsWith("http")) {
            try {
                val clean = rawB64.substringAfter("base64,")
                val decoded = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    val aspect = when (videoData.aspectRatio) {
        "9:16" -> 9f / 16f
        "1:1" -> 1f
        "4:3" -> 4f / 3f
        else -> 16f / 10f
    }

    val lowerPrompt = remember(videoData.prompt) { videoData.prompt.lowercase() }
    val isHindiOrHinglishPrompt = remember(videoData.prompt) {
        val hasDevanagari = videoData.prompt.any { it in '\u0900'..'\u097F' }
        val hasHinglish = lowerPrompt.contains("banao") || lowerPrompt.contains("bana do") ||
            lowerPrompt.contains("banakar") || lowerPrompt.contains("banane") ||
            lowerPrompt.contains("dikhao") || lowerPrompt.contains("ek video") ||
            lowerPrompt.contains("mera video") || lowerPrompt.contains("photo se")
        hasDevanagari || hasHinglish
    }

    val hasRain = lowerPrompt.contains("rain") || lowerPrompt.contains("storm") || lowerPrompt.contains("barish") || lowerPrompt.contains("बारिश")
    val hasSnow = lowerPrompt.contains("snow") || lowerPrompt.contains("winter") || lowerPrompt.contains("barf") || lowerPrompt.contains("बर्फ")
    val hasFire = lowerPrompt.contains("fire") || lowerPrompt.contains("flame") || lowerPrompt.contains("आग")
    val hasCarOrSpeed = lowerPrompt.contains("car") || lowerPrompt.contains("drive") || lowerPrompt.contains("racing") || lowerPrompt.contains("bike") || lowerPrompt.contains("गाड़ी") || lowerPrompt.contains("कार")
    val isZoomOut = lowerPrompt.contains("zoom out") || lowerPrompt.contains("दूर")
    val isPan = lowerPrompt.contains("pan") || lowerPrompt.contains("slide")

    val currentSecInt = (currentProgress * totalSeconds).toInt().coerceIn(0, totalSeconds)
    val formattedCurrentTime = String.format(java.util.Locale.US, "%02d:%02d", currentSecInt / 60, currentSecInt % 60)
    val formattedTotalTime = String.format(java.util.Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)

    if (isShowingGenerationAnimation) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("chat_video_card_${videoData.id}"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Stage title above the canvas (matching Screenshot 184013: "Polishing details")
            Text(
                text = if (isHindiOrHinglishPrompt) "वीडियो तैयार किया जा रहा है..." else "Generating video...",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                ),
                modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF090E17))
                    .border(1.dp, Color(0xFF1E293B).copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    .testTag("video_generating_full_card"),
                contentAlignment = Alignment.Center
            ) {
                // High-Tech Dot Matrix Pattern with Smooth Sweeping Wave
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 1. Midnight Base
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF090E17),
                                Color(0xFF0F1A2A),
                                Color(0xFF142236),
                                Color(0xFF0A121D)
                            )
                        )
                    )

                    // 2. Dot Matrix Pattern with Wave Glow
                    val dotSpacing = 19.dp.toPx()
                    val cols = (w / dotSpacing).toInt()
                    val rows = (h / dotSpacing).toInt()
                    for (c in 0..cols) {
                        for (r in 0..rows) {
                            val dotX = c * dotSpacing
                            val dotY = r * dotSpacing
                            val distFromWave = kotlin.math.abs(dotX - (shimmerSweep * w))
                            val waveInfluence = (1f - (distFromWave / (w * 0.38f))).coerceIn(0f, 1f)
                            val dotAlpha = 0.08f + (waveInfluence * 0.45f)
                            val dotColor = if (waveInfluence > 0.15f) Color(0xFF38BDF8) else Color(0xFF64748B)

                            drawCircle(
                                color = dotColor.copy(alpha = dotAlpha),
                                radius = 1.15.dp.toPx() * (1f + waveInfluence * 0.35f),
                                center = Offset(dotX, dotY)
                            )
                        }
                    }

                    // 3. Subtle Bottom Glowing Progress Track (0% -> 100%)
                    val progressFraction = (videoDisplayPercent / 100f).coerceIn(0f, 1f)
                    val trackHeight = 3.5.dp.toPx()
                    drawRect(
                        color = Color(0xFF1E293B).copy(alpha = 0.6f),
                        topLeft = Offset(0f, h - trackHeight),
                        size = androidx.compose.ui.geometry.Size(w, trackHeight)
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF2563EB),
                                Color(0xFF38BDF8),
                                Color(0xFF818CF8)
                            )
                        ),
                        topLeft = Offset(0f, h - trackHeight),
                        size = androidx.compose.ui.geometry.Size(w * progressFraction, trackHeight)
                    )
                }

                // Bottom-Right: Live Percentage Badge (matching Screenshot 184013: "39%")
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF090E17).copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.40f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = "${videoDisplayPercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        ),
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Upgrade Banner below canvas (matching Screenshot 184013)
            // Appears ONLY when credits are low or free trial, never constantly!
            if (isLowCreditOrFree) {
                Column(modifier = Modifier.padding(top = 10.dp, start = 2.dp)) {
                    Text(
                        text = "Want more detail and accuracy? Try Plus.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        onClick = onUpgrade,
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1E293B).copy(alpha = 0.70f),
                        border = BorderStroke(1.dp, Color(0xFF334155).copy(alpha = 0.6f)),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Get Plus",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }
    } else {
        val canRenderCompletedVideo = hasRealVideoSource &&
            !videoData.status.equals("failed", ignoreCase = true) &&
            !videoData.status.equals("error", ignoreCase = true)

        if (!canRenderCompletedVideo) {
            return
        }

        // STAGE 2: Exact Screenshot 2 Layout — Ready Header + Clean Rounded Video Player Card
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("chat_video_card_${videoData.id}"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isHindiOrHinglishPrompt) "आपकी वीडियो तैयार है!" else "Your video is ready!",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF141820))
                    .clickable { isPlaying = !isPlaying },
                contentAlignment = Alignment.Center
            ) {
                val resolvedThumb = remember(videoData.prompt, videoData.sourceImagePromptOrBase64) {
                    if (!videoData.sourceImagePromptOrBase64.isNullOrBlank() && videoData.sourceImagePromptOrBase64.startsWith("http")) {
                        videoData.sourceImagePromptOrBase64
                    } else {
                        com.example.providers.MediaEndpoints.resolveImageUrl(videoData.prompt)
                    }
                }

                if (!isPlaying || !isVideoPrepared) {
                    if (parsedBitmap != null) {
                        Image(
                            bitmap = parsedBitmap.asImageBitmap(),
                            contentDescription = "Video cover thumbnail",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        SubcomposeAsyncImage(
                            model = resolvedThumb,
                            contentDescription = "Video cover thumbnail",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    // Centered Play Overlay Button
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play video",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx ->
                        android.widget.VideoView(ctx).apply {
                            val targetUri = if (videoData.localFilePath.isNotBlank() && java.io.File(videoData.localFilePath).exists()) {
                                android.net.Uri.fromFile(java.io.File(videoData.localFilePath))
                            } else {
                                android.net.Uri.parse(videoData.videoUrl)
                            }
                            setVideoURI(targetUri)
                            setOnPreparedListener { mp ->
                                activeMediaPlayer = mp
                                isVideoPrepared = true
                                isThumbnailLoaded = true
                                mp.isLooping = true
                                val vol = if (isMuted) 0f else 1f
                                mp.setVolume(vol, vol)
                                if (mp.duration > 0) {
                                    actualDurationSec = (mp.duration / 1000).coerceAtLeast(1)
                                }
                                if (isPlaying) {
                                    start()
                                } else {
                                    seekTo(1)
                                }
                            }
                        }
                    },
                    update = { vv ->
                        runCatching {
                            if (isPlaying && !vv.isPlaying) {
                                vv.start()
                            } else if (!isPlaying && vv.isPlaying) {
                                vv.pause()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top-Right Floating Controls: Translucent White Circular Download (↓ in circle) & Share Buttons
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Download Button (Circle with Downward Arrow inside, matching Screenshot 2)
                    Surface(
                        onClick = {
                            saveGeneratedVideoToDownloads(context, videoData, parsedBitmap)
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(19.dp)) {
                                val strokePx = 1.8.dp.toPx()
                                val r = (size.minDimension / 2f) - strokePx * 0.5f
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                drawCircle(
                                    color = Color(0xFF1F1F1F),
                                    radius = r,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = strokePx)
                                )
                                // Vertical arrow stem
                                drawLine(
                                    color = Color(0xFF1F1F1F),
                                    start = Offset(cx, cy - r * 0.45f),
                                    end = Offset(cx, cy + r * 0.42f),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                                // Arrowhead wings
                                val wingX = r * 0.32f
                                val wingY = cy + r * 0.12f
                                val tipY = cy + r * 0.44f
                                drawLine(
                                    color = Color(0xFF1F1F1F),
                                    start = Offset(cx - wingX, wingY),
                                    end = Offset(cx, tipY),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFF1F1F1F),
                                    start = Offset(cx + wingX, wingY),
                                    end = Offset(cx, tipY),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }

                    // 2. Share Button (matching Screenshot 2)
                    Surface(
                        onClick = {
                            shareGeneratedVideo(context, videoData)
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share video",
                                tint = Color(0xFF1F1F1F),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Center Play / Pause Circular Translucent White Button (matching Screenshot 2)
                Surface(
                    onClick = { isPlaying = !isPlaying },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.84f),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPlaying) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = "Pause video",
                                tint = Color(0xFF1F1F1F),
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            // Crisp outlined play triangle matching Screenshot 2
                            Canvas(modifier = Modifier.size(22.dp)) {
                                val strokePx = 1.9.dp.toPx()
                                val w = size.width
                                val h = size.height
                                val path = Path().apply {
                                    moveTo(w * 0.28f, h * 0.18f)
                                    lineTo(w * 0.82f, h * 0.50f)
                                    lineTo(w * 0.28f, h * 0.82f)
                                    close()
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFF1F1F1F),
                                    style = Stroke(
                                        width = strokePx,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }

                // Bottom Overlay Controls: Time Pill (00:00 / 00:10), Volume/Mute Button & Scrubber Track with White Thumb
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Time Pill ("00:00 / 00:10")
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.84f)
                        ) {
                            Text(
                                text = "$formattedCurrentTime / $formattedTotalTime",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color(0xFF1F1F1F),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        // Right: Circular Speaker / Mute Button
                        Surface(
                            onClick = { isMuted = !isMuted },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.84f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute video" else "Mute video",
                                    tint = Color(0xFF1F1F1F),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Bottom Scrubber / Seekbar with White Circular Thumb (matching Screenshot 2)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                    ) {
                        val trackHeight = 4.dp.toPx()
                        val thumbRadius = 6.5.dp.toPx()
                        val cy = size.height / 2f
                        val startX = thumbRadius
                        val endX = (size.width - thumbRadius).coerceAtLeast(startX + 1f)
                        val trackWidth = endX - startX
                        val activeX = startX + trackWidth * currentProgress.coerceIn(0f, 1f)

                        // Full translucent white background track
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = Offset(startX, cy),
                            end = Offset(endX, cy),
                            strokeWidth = trackHeight,
                            cap = StrokeCap.Round
                        )

                        // Active progress line
                        if (activeX > startX) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.95f),
                                start = Offset(startX, cy),
                                end = Offset(activeX, cy),
                                strokeWidth = trackHeight,
                                cap = StrokeCap.Round
                            )
                        }

                        // Crisp white circular thumb
                        drawCircle(
                            color = Color.White,
                            radius = thumbRadius,
                            center = Offset(activeX, cy)
                        )
                    }
                }
            }
        }
    }

    if (showFullScreenVideo) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showFullScreenVideo = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0B131F))
                        .clickable { isPlaying = !isPlaying },
                    contentAlignment = Alignment.Center
                ) {
                    if (hasRealVideoSource) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            factory = { ctx ->
                                android.widget.VideoView(ctx).apply {
                                    val targetUri = if (videoData.localFilePath.isNotBlank() && java.io.File(videoData.localFilePath).exists()) {
                                        android.net.Uri.fromFile(java.io.File(videoData.localFilePath))
                                    } else {
                                        android.net.Uri.parse(videoData.videoUrl)
                                    }
                                    setVideoURI(targetUri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (parsedBitmap != null) {
                        Image(
                            bitmap = parsedBitmap.asImageBitmap(),
                            contentDescription = "Full screen video",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Top bar in Full-Screen Video Dialog: Download & Close
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { saveGeneratedVideoToDownloads(context, videoData, parsedBitmap) }
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Download MP4")
                    }
                    FilledTonalIconButton(
                        onClick = { showFullScreenVideo = false }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }
        }
    }
}

/**
 * Renders an interactive, ultra-clean Image Preview inside the chat stream.
 * Shows the Dark Steel / Deep Blue Shimmer Effect with bottom-right 0% -> 100% percentage while generating,
 * and reveals a clean, frameless rounded image with 1-tap download and tap-to-view full-screen lightbox.
 */
@Composable
fun ChatImageCard(
    imageUriOrBase64: String,
    prompt: String,
    aspectRatio: String,
    onAnimateToVideo: (String) -> Unit,
    onQuickEdit: (String) -> Unit,
    onDownload: () -> Unit,
    onCopyPrompt: (String) -> Unit,
    isLowCreditOrFree: Boolean = false,
    onUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFullImagePreview by remember { mutableStateOf(false) }
    var showPromptDialog by remember { mutableStateOf(false) }
    val isPendingGeneration = imageUriOrBase64.equals("PENDING_GENERATION", ignoreCase = true) ||
        imageUriOrBase64.startsWith("PENDING", ignoreCase = true)

    var displayPercent by remember { mutableStateOf(if (isPendingGeneration) 1 else 100) }

    val parsedBitmap = remember(imageUriOrBase64) {
        if (!isPendingGeneration && imageUriOrBase64.isNotBlank()) {
            try {
                when {
                    imageUriOrBase64.startsWith("/") || imageUriOrBase64.startsWith("file://") -> {
                        val path = imageUriOrBase64.removePrefix("file://")
                        val file = java.io.File(path)
                        if (file.exists() && file.length() > 0) {
                            BitmapFactory.decodeFile(file.absolutePath)
                        } else null
                    }
                    imageUriOrBase64.startsWith("http://") || imageUriOrBase64.startsWith("https://") -> {
                        null
                    }
                    else -> {
                        val clean = imageUriOrBase64.substringAfter("base64,")
                        val decoded = Base64.decode(clean, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                    }
                }
            } catch (e: Exception) {
                null
            }
        } else null
    }

    val hasValidCompletedImage = !isPendingGeneration && (
        parsedBitmap != null ||
            imageUriOrBase64.startsWith("http://") ||
            imageUriOrBase64.startsWith("https://") ||
            imageUriOrBase64.startsWith("/") ||
            imageUriOrBase64.startsWith("file://")
    )
    var isRevealed by remember { mutableStateOf(!isPendingGeneration && hasValidCompletedImage) }

    LaunchedEffect(isPendingGeneration, hasValidCompletedImage) {
        if (isPendingGeneration) {
            isRevealed = false
            if (displayPercent >= 100 || displayPercent < 1) {
                displayPercent = 1
            }
            while (isPendingGeneration && !hasValidCompletedImage) {
                val delayMs = when {
                    displayPercent < 25 -> 80L
                    displayPercent < 55 -> 140L
                    displayPercent < 80 -> 240L
                    displayPercent < 92 -> 400L
                    else -> 750L
                }
                delay(delayMs)
                if (displayPercent < 95) {
                    displayPercent += 1
                }
            }
        }

        if (hasValidCompletedImage && !isRevealed) {
            // Smoothly finish 1% by 1% from current progress all the way to 100%
            while (displayPercent < 100) {
                delay(28L)
                displayPercent += 1
            }
            displayPercent = 100
            delay(260L) // Brief hold so user clearly sees 100% complete
            isRevealed = true
        } else if (!isPendingGeneration) {
            isRevealed = true
        }
    }

    if (!isPendingGeneration && !hasValidCompletedImage) {
        return
    }

    val shimmerTransition = rememberInfiniteTransition(label = "darkSteelImageShimmer")
    val shimmerSweep by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerSweep"
    )

    val aspect = when (aspectRatio) {
        "9:16" -> 9f / 16f
        "1:1" -> 1f
        "4:3" -> 4f / 3f
        "3:4" -> 3f / 4f
        "3:2" -> 3f / 2f
        "16:9" -> 16f / 9f
        else -> 1f
    }

    val effectiveAspect = if (parsedBitmap != null && parsedBitmap.height > 0) {
        (parsedBitmap.width.toFloat() / parsedBitmap.height.toFloat()).coerceIn(0.68f, 1.35f)
    } else {
        aspect.coerceIn(0.68f, 1.35f)
    }

    val isShowingGenerationAnimation = !isRevealed

    val currentStageTitle = when {
        displayPercent >= 100 -> "Artwork Ready"
        displayPercent >= 88 -> "Polishing details"
        displayPercent >= 60 -> "Synthesizing depth & lighting"
        displayPercent >= 30 -> "Generating artwork"
        else -> "Initializing neural canvas"
    }

    // Clean, compact container matching ChatGPT styling
    Column(
        modifier = modifier
            .widthIn(max = 330.dp)
            .padding(vertical = 6.dp)
            .testTag("chat_image_card")
    ) {
        if (isShowingGenerationAnimation) {
            // Stage title above the canvas
            Text(
                text = currentStageTitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                ),
                modifier = Modifier.padding(bottom = 10.dp, start = 2.dp)
            )
        }

        Box(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .heightIn(max = 410.dp)
                .aspectRatio(if (isShowingGenerationAnimation) aspect.coerceIn(0.75f, 1.25f) else effectiveAspect)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF090E17))
                .then(
                    if (isShowingGenerationAnimation) {
                        Modifier.border(
                            width = 1.dp,
                            color = Color(0xFF1E293B).copy(alpha = 0.70f),
                            shape = RoundedCornerShape(22.dp)
                        )
                    } else {
                        Modifier
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clickable { showFullImagePreview = true }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isShowingGenerationAnimation) {
                // Pure Unobstructed High-Tech Dot Matrix Pattern with Wave Glow
                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val w = size.width
                    val h = size.height

                    // 1. Sleek Midnight Gradient Base
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF090E17),
                                Color(0xFF0F1A2A),
                                Color(0xFF142236),
                                Color(0xFF0A121D)
                            )
                        )
                    )

                    // 2. High-Tech Dot Matrix Pattern with Wave Glow
                    val dotSpacing = 19.dp.toPx()
                    val cols = (w / dotSpacing).toInt()
                    val rows = (h / dotSpacing).toInt()
                    for (c in 0..cols) {
                        for (r in 0..rows) {
                            val dotX = c * dotSpacing
                            val dotY = r * dotSpacing
                            val distFromWave = kotlin.math.abs(dotX - (shimmerSweep * w))
                            val waveInfluence = (1f - (distFromWave / (w * 0.38f))).coerceIn(0f, 1f)
                            val dotAlpha = 0.08f + (waveInfluence * 0.45f)
                            val dotColor = if (waveInfluence > 0.15f) Color(0xFF38BDF8) else Color(0xFF64748B)

                            drawCircle(
                                color = dotColor.copy(alpha = dotAlpha),
                                radius = 1.15.dp.toPx() * (1f + waveInfluence * 0.35f),
                                center = Offset(dotX, dotY)
                            )
                        }
                    }

                    // 3. Subtle Bottom Glowing Progress Track (0% -> 100%)
                    val progressFraction = (displayPercent / 100f).coerceIn(0f, 1f)
                    val trackHeight = 3.5.dp.toPx()
                    drawRect(
                        color = Color(0xFF1E293B).copy(alpha = 0.6f),
                        topLeft = Offset(0f, h - trackHeight),
                        size = androidx.compose.ui.geometry.Size(w, trackHeight)
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF2563EB),
                                Color(0xFF38BDF8),
                                Color(0xFF818CF8)
                            )
                        ),
                        topLeft = Offset(0f, h - trackHeight),
                        size = androidx.compose.ui.geometry.Size(w * progressFraction, trackHeight)
                    )
                }

                // Bottom-Right: Live Percentage Badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF090E17).copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.40f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = "${displayPercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        ),
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                if (parsedBitmap != null) {
                    Image(
                        bitmap = parsedBitmap.asImageBitmap(),
                        contentDescription = "Generated artwork",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (imageUriOrBase64.startsWith("http") || imageUriOrBase64.startsWith("/") || imageUriOrBase64.startsWith("file://")) {
                    SubcomposeAsyncImage(
                        model = coil.request.ImageRequest.Builder(context)
                            .data(imageUriOrBase64)
                            .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                            .crossfade(true)
                            .build(),
                        contentDescription = "Generated artwork",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF0B1320)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val bandW = w * 0.70f
                                    val startX = shimmerSweep * w
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color(0xFF2563EB).copy(alpha = 0.22f),
                                                Color(0xFF38BDF8).copy(alpha = 0.45f),
                                                Color(0xFF818CF8).copy(alpha = 0.35f),
                                                Color(0xFF2563EB).copy(alpha = 0.22f),
                                                Color.Transparent
                                            ),
                                            start = Offset(startX - bandW, 0f),
                                            end = Offset(startX + bandW, h)
                                        )
                                    )
                                }
                                CircularProgressIndicator(
                                    color = Color(0xFF38BDF8),
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        },
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = Color(0xFF38BDF8),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = prompt.ifBlank { "Artwork Ready" },
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    )
                }

                // Bottom-Right: Subtle circular Share button inside image
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.50f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.20f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(36.dp)
                ) {
                    IconButton(
                        onClick = {
                            shareGeneratedImage(context, parsedBitmap, imageUriOrBase64, prompt)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share image",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Action Bar below image (matching ChatGPT styling: Copy, Thumbs Up, Thumbs Down, 3 dots menu)
        if (!isShowingGenerationAnimation) {
            var showImageMenu by remember { mutableStateOf(false) }
            var userFeedback by remember { mutableStateOf<Boolean?>(null) }

            Row(
                modifier = Modifier
                    .padding(top = 4.dp, start = 2.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 1. Copy Prompt
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText("AI Image Prompt", prompt)
                        clipboard.setPrimaryClip(clip)
                        android.widget.Toast.makeText(context, "Prompt copied to clipboard", android.widget.Toast.LENGTH_SHORT).show()
                        onCopyPrompt(prompt)
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy prompt",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(17.dp)
                    )
                }

                // 2. Thumbs Up
                IconButton(
                    onClick = {
                        userFeedback = true
                        android.widget.Toast.makeText(context, "Thanks for your feedback!", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ThumbUp,
                        contentDescription = "Like",
                        tint = if (userFeedback == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(17.dp)
                    )
                }

                // 3. Thumbs Down
                IconButton(
                    onClick = {
                        userFeedback = false
                        android.widget.Toast.makeText(context, "Feedback noted", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ThumbDown,
                        contentDescription = "Dislike",
                        tint = if (userFeedback == false) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(17.dp)
                    )
                }

                // 4. More Options (...)
                Box {
                    IconButton(
                        onClick = { showImageMenu = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "More image options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showImageMenu,
                        onDismissRequest = { showImageMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Save to Gallery") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showImageMenu = false
                                saveGeneratedImageToDownloads(context, parsedBitmap, imageUriOrBase64, prompt)
                                onDownload()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit with AI") },
                            leadingIcon = {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showImageMenu = false
                                onQuickEdit(prompt)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Animate to Video") },
                            leadingIcon = {
                                Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showImageMenu = false
                                onAnimateToVideo(prompt)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("View Full Prompt") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showImageMenu = false
                                showPromptDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                showImageMenu = false
                                shareGeneratedImage(context, parsedBitmap, imageUriOrBase64, prompt)
                            }
                        )
                    }
                }
            }
        }

        if (isShowingGenerationAnimation && isLowCreditOrFree) {
            // Upgrade Banner below canvas
            Column(modifier = Modifier.padding(top = 14.dp, start = 2.dp)) {
                Text(
                    text = "Want more detail and accuracy? Try Plus.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    onClick = onUpgrade,
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.70f),
                    border = BorderStroke(1.dp, Color(0xFF334155).copy(alpha = 0.6f)),
                    modifier = Modifier.height(36.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Get Plus",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                        )
                    }
                }
            }
        }
    }

    // ChatGPT-Style Fullscreen Lightbox Preview (Matching Screenshot 1 & 2)
    if (showFullImagePreview && !isShowingGenerationAnimation) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showFullImagePreview = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                // Interactive pinch-to-zoom & pan image
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                val maxOffsetX = (size.width * (scale - 1f)) / 2f
                                val maxOffsetY = (size.height * (scale - 1f)) / 2f
                                offset = if (scale > 1f) {
                                    Offset(
                                        x = (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                                        y = (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                    )
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val imgMod = Modifier
                        .fillMaxWidth()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                    if (parsedBitmap != null) {
                        Image(
                            bitmap = parsedBitmap.asImageBitmap(),
                            contentDescription = "Full screen artwork",
                            contentScale = ContentScale.Fit,
                            modifier = imgMod
                        )
                    } else {
                        AsyncImage(
                            model = coil.request.ImageRequest.Builder(context)
                                .data(imageUriOrBase64)
                                .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                                .crossfade(true)
                                .build(),
                            contentDescription = "Full screen artwork",
                            contentScale = ContentScale.Fit,
                            modifier = imgMod
                        )
                    }
                }

                // Top Bar (matching Screenshot 2): Circular Close (left) + Download & White Pill Share (right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        IconButton(onClick = { showFullImagePreview = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close preview",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    saveGeneratedImageToDownloads(context, parsedBitmap, imageUriOrBase64, prompt)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download image",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier
                                .height(40.dp)
                                .clickable {
                                    shareGeneratedImage(context, parsedBitmap, imageUriOrBase64, prompt)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share",
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Share",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.Black
                                    )
                                )
                            }
                        }
                    }
                }

                // Bottom Bar (matching Screenshot 2): Floating Pill Actions (Edit, Animate, Prompt)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = Color(0xFF161B22).copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    showFullImagePreview = false
                                    onQuickEdit(prompt)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit image",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }

                            TextButton(
                                onClick = {
                                    showFullImagePreview = false
                                    onAnimateToVideo("Create a video")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Movie,
                                    contentDescription = "Animate to video",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Animate", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }

                            TextButton(
                                onClick = {
                                    showPromptDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "View prompt",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Prompt", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPromptDialog) {
        AlertDialog(
            onDismissRequest = { showPromptDialog = false },
            title = {
                Text(
                    text = "Image Prompt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                SelectionContainer {
                    Text(
                        text = prompt.ifBlank { "No prompt specified" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCopyPrompt(prompt)
                        android.widget.Toast.makeText(context, "Prompt copied to clipboard", android.widget.Toast.LENGTH_SHORT).show()
                        showPromptDialog = false
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy Prompt",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPromptDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

/**
 * Simple, cardless display for User-Uploaded Photos & Video References inside the chat stream.
 * Displays ONLY the original photo/video with clean rounded corners (no surrounding card box,
 * no badge overlay, no footer bar), while the user's text prompt appears simply below it.
 * Tapping the photo/video opens a full-screen preview with 1-tap download.
 */
@Composable
fun UploadedPhotoCard(
    attachment: com.example.domain.model.AttachmentItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFullPreview by remember { mutableStateOf(false) }
    val isVideoAttachment = remember(attachment.mimeType, attachment.name) {
        attachment.mimeType.startsWith("video/") ||
            attachment.name.endsWith(".mp4", ignoreCase = true) ||
            attachment.name.endsWith(".mov", ignoreCase = true) ||
            attachment.name.endsWith(".webm", ignoreCase = true)
    }

    val decodedBitmap = remember(attachment.id, attachment.base64Data) {
        val b64 = attachment.base64Data
        if (!b64.isNullOrBlank()) {
            runCatching {
                val clean = b64.substringAfter("base64,")
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } else null
    }

    Box(
        modifier = modifier
            .widthIn(min = 160.dp, max = 260.dp)
            .heightIn(min = 140.dp, max = 240.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { showFullPreview = true }
            .testTag("uploaded_photo_card"),
        contentAlignment = Alignment.Center
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = attachment.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 240.dp)
            )
        } else {
            AsyncImage(
                model = attachment.uriString,
                contentDescription = attachment.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 240.dp)
            )
        }

        if (isVideoAttachment) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .size(48.dp)
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play uploaded video",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    if (showFullPreview) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showFullPreview = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isVideoAttachment && attachment.uriString.isNotBlank()) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.widget.VideoView(ctx).apply {
                                setVideoURI(android.net.Uri.parse(attachment.uriString))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    start()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 460.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = attachment.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    AsyncImage(
                        model = attachment.uriString,
                        contentDescription = attachment.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (decodedBitmap != null) {
                        FilledTonalIconButton(
                            onClick = {
                                saveGeneratedImageToDownloads(context, decodedBitmap, attachment.base64Data.orEmpty(), attachment.name)
                            }
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Download")
                        }
                    }
                    FilledTonalIconButton(
                        onClick = { showFullPreview = false }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview")
                    }
                }
            }
        }
    }
}

/**
 * Dedicated File Reference component for User-Uploaded Files (HTML, XML, Java, Kotlin, JS, JSON, ZIP, SWB, PDF, TXT, etc.).
 * Displays file extension badge, filename, file size, line/char stats, and opens an interactive code/file viewer & copy dialog on tap.
 */
@Composable
fun UploadedFileCard(
    attachment: com.example.domain.model.AttachmentItem,
    onCopyContent: (String) -> Unit,
    onModifyWithAi: ((fileName: String, fileContent: String, instruction: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFileDialog by remember { mutableStateOf(false) }

    val ext = remember(attachment.name) {
        attachment.name.substringAfterLast('.', "").uppercase().take(6).ifBlank {
            attachment.attachmentType.label.uppercase().take(4)
        }
    }

    val badgeColor = remember(ext) {
        when (ext) {
            "HTML", "HTM" -> Color(0xFFE44D26)
            "XML" -> Color(0xFF007ACC)
            "JAVA" -> Color(0xFFD35400)
            "KT", "KTS" -> Color(0xFF7F52FF)
            "JS", "JSX", "TS", "TSX" -> Color(0xFFD4AC0D)
            "CSS", "SCSS" -> Color(0xFF2965F1)
            "PY" -> Color(0xFF3776AB)
            "JSON" -> Color(0xFF16A085)
            "ZIP", "SWB" -> Color(0xFF8E44AD)
            "PDF" -> Color(0xFFC0392B)
            else -> Color(0xFF2E6B9E)
        }
    }

    val cleanFileContent = remember(attachment.id, attachment.extractedTextPreview, attachment.extractedPreview) {
        val raw = attachment.resolvedExtractedText.orEmpty()
        raw.lines()
            .filterNot { line ->
                line.startsWith("=== ATTACHED ") || line.startsWith("=== END OF ATTACHED ")
            }
            .joinToString("\n")
            .trim()
    }

    val lineCount = remember(cleanFileContent) {
        if (cleanFileContent.isBlank()) 0 else cleanFileContent.lines().size
    }

    Surface(
        onClick = { showFileDialog = true },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
            .testTag("uploaded_file_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "📎",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = attachment.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 220.dp)
            )
            Text(
                text = "• $ext",
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (showFileDialog) {
        var editableFileName by remember(attachment.name) { mutableStateOf(attachment.name) }
        var editableContent by remember(cleanFileContent) { mutableStateOf(cleanFileContent) }
        var aiModifyInstruction by remember { mutableStateOf("") }

        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showFileDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1724)),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .border(1.dp, Color(0xFF355980), RoundedCornerShape(20.dp))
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
                                text = editableFileName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$ext • ${maxOf(1L, editableContent.toByteArray().size / 1024L)} KB" +
                                    if (editableContent.isNotBlank()) " • ${editableContent.lines().size} lines" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF8CA9C9)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (editableContent.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        onCopyContent(editableContent)
                                        android.widget.Toast.makeText(context, "Copied $editableFileName", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copy file content",
                                        tint = Color(0xFF8CC4FA)
                                    )
                                }
                            }
                            IconButton(onClick = { showFileDialog = false }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Editable Source Code / File Content Viewer & Modifier
                    OutlinedTextField(
                        value = editableContent,
                        onValueChange = { editableContent = it },
                        label = { Text("Opened File Content (Tap to Edit / Modify Directly)", color = Color(0xFF8CC4FA)) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFE2ECF7)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 300.dp)
                    )

                    if (onModifyWithAi != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "✨ Fix Errors & Bugs" to "Inspect `${editableFileName}`, fix all errors/bugs, and return the complete working file.",
                                "⚡ Upgrade Features" to "Upgrade `${editableFileName}` with cleaner architecture, better error handling, and full functionality.",
                                "🎨 Improve UI & Styling" to "Redesign and polish the UI/layout in `${editableFileName}` to look modern and responsive.",
                                "🧹 Refactor & Clean" to "Refactor and optimize `${editableFileName}` while preserving all existing behavior."
                            ).forEach { (chipLabel, chipPrompt) ->
                                Surface(
                                    onClick = {
                                        showFileDialog = false
                                        onModifyWithAi(editableFileName, editableContent, chipPrompt)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF172A40),
                                    border = BorderStroke(1.dp, Color(0xFF2E547C))
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFBEE3F8),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = aiModifyInstruction,
                                onValueChange = { aiModifyInstruction = it },
                                placeholder = { Text("Tell AI how to modify this file…", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    showFileDialog = false
                                    onModifyWithAi(
                                        editableFileName,
                                        editableContent,
                                        aiModifyInstruction.ifBlank {
                                            "Modify `$editableFileName` and return the complete updated file."
                                        }
                                    )
                                }
                            ) {
                                Text("AI Modify", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun saveGeneratedImageToDownloads(
    context: android.content.Context,
    bitmap: android.graphics.Bitmap?,
    imageUriOrBase64: String,
    prompt: String
) {
    val slug = prompt.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(28)
        .ifBlank { "aether_photo" }
    val fileName = "${slug}_${System.currentTimeMillis() % 10000}.png"

    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        try {
            val pngBytes: ByteArray? = when {
                bitmap != null -> {
                    val out = java.io.ByteArrayOutputStream()
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    out.toByteArray()
                }
                imageUriOrBase64.startsWith("/") || imageUriOrBase64.startsWith("file://") -> {
                    val path = imageUriOrBase64.removePrefix("file://")
                    val file = java.io.File(path)
                    if (file.exists() && file.length() > 0) file.readBytes() else null
                }
                imageUriOrBase64.startsWith("http") -> {
                    runCatching {
                        val client = okhttp3.OkHttpClient.Builder()
                            .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
                            .build()
                        val req = okhttp3.Request.Builder()
                            .url(imageUriOrBase64)
                            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                            .build()
                        client.newCall(req).execute().use { it.body?.bytes() }
                    }.getOrNull()
                }
                imageUriOrBase64.isNotBlank() -> {
                    val clean = imageUriOrBase64.substringAfter("base64,")
                    Base64.decode(clean, Base64.DEFAULT)
                }
                else -> null
            }

            if (pngBytes != null && pngBytes.isNotEmpty()) {
                val resolver = context.contentResolver
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                    }
                }
                val uri = resolver.insert(android.provider.MediaStore.Files.getContentUri("external"), values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(pngBytes) }
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        android.widget.Toast.makeText(context, "Saved $fileName to Downloads", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (_: Exception) {}
    }
}

private fun shareGeneratedImage(
    context: android.content.Context,
    bitmap: android.graphics.Bitmap?,
    imageUriOrBase64: String,
    prompt: String
) {
    runCatching {
        val shareText = if (imageUriOrBase64.startsWith("http")) {
            "${prompt.ifBlank { "AI Generated Artwork" }}\n${imageUriOrBase64}"
        } else {
            prompt.ifBlank { "AI Generated Artwork" }
        }
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = android.content.Intent.createChooser(intent, "Share Image").apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

private fun saveGeneratedVideoToDownloads(
    context: android.content.Context,
    videoData: GeneratedVideoData,
    fallbackBitmap: android.graphics.Bitmap?
) {
    val slug = videoData.prompt.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(28)
        .ifBlank { "aether_video" }
    val fileName = "${slug}_${System.currentTimeMillis() % 10000}.mp4"

    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        try {
            var mp4Bytes: ByteArray? = null
            if (videoData.localFilePath.isNotBlank()) {
                val localFile = java.io.File(videoData.localFilePath)
                if (localFile.exists() && localFile.length() > 0) {
                    mp4Bytes = localFile.readBytes()
                }
            }
            if ((mp4Bytes == null || mp4Bytes.isEmpty()) && videoData.videoUrl.startsWith("http")) {
                mp4Bytes = runCatching {
                    java.net.URL(videoData.videoUrl).openStream().use { it.readBytes() }
                }.getOrNull()
            }
            if (mp4Bytes == null || mp4Bytes.isEmpty()) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(context, "Video file is still processing or unavailable", android.widget.Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            if (mp4Bytes != null && mp4Bytes.isNotEmpty()) {
                val resolver = context.contentResolver
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                    }
                }
                val uri = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(mp4Bytes) }
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        android.widget.Toast.makeText(context, "Saved $fileName to Downloads", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (_: Exception) {}
    }
}

private fun shareGeneratedVideo(
    context: android.content.Context,
    videoData: GeneratedVideoData
) {
    val shareText = if (videoData.videoUrl.startsWith("http")) {
        "${videoData.prompt}\n${videoData.videoUrl}"
    } else {
        videoData.prompt
    }
    runCatching {
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = android.content.Intent.createChooser(intent, "Share Video").apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

/**
 * Intelligent follow-up suggestion chips underneath assistant messages to support seamless multi-turn AI interactions.
 */
@Composable
fun ChatSuggestionRow(
    message: ChatMessage,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestions = remember(message.id, message.taskIntent, message.generatedVideo, message.generatedImageUrl) {
        when {
            message.generatedVideo != null -> listOf(
                "➕ Extend video by 5 seconds",
                "🏎️ Make the camera movement faster",
                "🌧️ Add rainy atmospheric lighting",
                "🌆 Turn into cyberpunk night scene"
            )
            message.generatedImageUrl != null || message.taskIntent == TaskIntentType.IMAGE_GENERATION.name || message.taskIntent == TaskIntentType.IMAGE_EDITING.name -> listOf(
                "🎬 Turn this image into an 8-second video",
                "🌧️ Make it rainy with wet asphalt",
                "🌆 Change background to modern futuristic city",
                "✨ Add volumetric cinematic lighting"
            )
            message.taskIntent == TaskIntentType.CODING.name -> listOf(
                "🧪 Add comprehensive Unit Tests",
                "⚡ Optimize performance & reduce complexity",
                "📱 Convert to Jetpack Compose",
                "🔍 Explain this step-by-step"
            )
            message.taskIntent == TaskIntentType.ANALYSIS.name -> listOf(
                "📝 Summarize key takeaways in 3 bullets",
                "💡 Suggest practical next steps",
                "🌐 Translate explanation to Hindi"
            )
            else -> emptyList()
        }
    }

    if (suggestions.isNotEmpty()) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { suggestion ->
                AssistChip(
                    onClick = { onSuggestionClick(suggestion) },
                    label = {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        labelColor = MaterialTheme.colorScheme.primary
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

/**
 * Horizontal row of official website / app / model preview banners (og:image) shown at the top of
 * web-researched AI responses (matching ChatGPT's side-by-side banner images in Screenshot 1).
 */
@Composable
fun WebResearchBannersRow(
    sources: List<WebSourceCardItem>,
    modifier: Modifier = Modifier
) {
    val bannerSources = remember(sources) {
        sources.filter { it.bannerImageUrl.isNotBlank() && it.bannerImageUrl.startsWith("http") }.take(4)
    }
    if (bannerSources.isEmpty()) return
    val context = LocalContext.current

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("web_research_banners_row"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(bannerSources, key = { "banner_${it.id}" }) { source ->
            Card(
                onClick = { openUrlSafely(context, source.url) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .width(210.dp)
                    .height(145.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = source.bannerImageUrl,
                        contentDescription = source.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (source.faviconUrl.isNotBlank()) {
                                AsyncImage(
                                    model = source.faviconUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = source.domain.ifBlank { source.title }.take(22),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * ChatGPT-style inline "Sources" trigger button with overlapping circular website favicons
 * placed directly to the right of the message 3-dots (`⋮`) button in the bottom action bar (Screenshot 3).
 */
@Composable
fun ChatGptSourcesInlineTriggerButton(
    sources: List<WebSourceCardItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (sources.isEmpty()) return
    val distinctDomainSources = remember(sources) {
        sources.distinctBy { it.domain.ifBlank { it.url } }.take(3)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("chatgpt_sources_inline_trigger"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Overlapping circular favicons stack
        Box(
            contentAlignment = Alignment.CenterStart
        ) {
            distinctDomainSources.forEachIndexed { idx, src ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .padding(start = (idx * 13).dp)
                        .size(20.dp)
                ) {
                    if (src.faviconUrl.isNotBlank()) {
                        AsyncImage(
                            model = src.faviconUrl,
                            contentDescription = src.domain,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = src.domain,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Sources",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * ChatGPT-style scrollable "Sources" ModalBottomSheet (Screenshots 4 & 5).
 * Displays primary cited sources at the top with favicon + domain + bold title,
 * and additional sources under a "More" section with description snippets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebSourcesModalBottomSheet(
    sources: List<WebSourceCardItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val primarySources = remember(sources) { sources.take(6) }
    val moreSources = remember(sources) { if (sources.size > 6) sources.drop(6) else emptyList() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
                .testTag("web_sources_bottom_sheet")
        ) {
            Text(
                text = "Sources",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.padding(top = 4.dp)
            )

            primarySources.forEachIndexed { index, source ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openUrlSafely(context, source.url)
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .testTag("sheet_source_item_$index"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (source.faviconUrl.isNotBlank()) {
                            AsyncImage(
                                model = source.faviconUrl,
                                contentDescription = source.domain,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = source.domain.ifBlank { "Web Source" },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = source.title.ifBlank { source.url },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            if (moreSources.isNotEmpty()) {
                Text(
                    text = "More",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                moreSources.forEachIndexed { idx, source ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openUrlSafely(context, source.url)
                            }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("sheet_more_source_item_$idx"),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (source.faviconUrl.isNotBlank()) {
                                AsyncImage(
                                    model = source.faviconUrl,
                                    contentDescription = source.domain,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                text = source.domain.ifBlank { "Web Source" },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = source.title.ifBlank { source.url },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (source.description.isNotBlank()) {
                            Text(
                                text = source.description,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Horizontal scrolling Website / Source Citations section attached to a specific assistant message.
 * Includes an expandable/collapsible header and swipeable source cards, plus bottom sheet trigger.
 */
@Composable
fun HorizontalWebSourcesSection(
    sources: List<WebSourceCardItem>,
    modifier: Modifier = Modifier
) {
    if (sources.isEmpty()) return
    var showSourcesSheet by remember { mutableStateOf(false) }

    ChatGptSourcesInlineTriggerButton(
        sources = sources,
        onClick = { showSourcesSheet = true },
        modifier = modifier
    )

    if (showSourcesSheet) {
        WebSourcesModalBottomSheet(
            sources = sources,
            onDismiss = { showSourcesSheet = false }
        )
    }
}

/**
 * Horizontal scrolling Product Catalog cards attached to a specific assistant message.
 */
@Composable
fun HorizontalProductCatalogSection(
    products: List<ProductCatalogCardItem>,
    modifier: Modifier = Modifier
) {
    if (products.isEmpty()) return
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ShoppingBag,
                contentDescription = "Products",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Matching Products (${products.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("horizontal_products_list"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
        ) {
            items(products, key = { it.id }) { product ->
                Card(
                    onClick = { openUrlSafely(context, product.productUrl) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .width(230.dp)
                        .testTag("product_card_${product.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (product.imageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = product.imageUrl,
                                    contentDescription = product.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.ShoppingBag,
                                    contentDescription = product.name,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }

                            if (product.storeName.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(bottomEnd = 10.dp),
                                    modifier = Modifier.align(Alignment.TopStart)
                                ) {
                                    Text(
                                        text = product.storeName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = product.price,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (product.rating.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Rating",
                                        tint = Color(0xFFFFB300),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = product.rating,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (product.shortInfo.isNotBlank()) {
                            Text(
                                text = product.shortInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = { openUrlSafely(context, product.productUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("View Product", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun openUrlSafely(context: android.content.Context, urlString: String) {
    val trimmed = urlString.trim()
    if (trimmed.isBlank()) return
    val cleanUrl = when {
        trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("www.", ignoreCase = true) ||
            trimmed.startsWith("flipkart.com", ignoreCase = true) ||
            trimmed.startsWith("amazon.in", ignoreCase = true) ||
            trimmed.startsWith("amazon.com", ignoreCase = true) -> "https://$trimmed"
        else -> {
            val encoded = java.net.URLEncoder.encode(trimmed, "UTF-8")
            "https://www.flipkart.com/search?q=$encoded"
        }
    }
    val uri = android.net.Uri.parse(cleanUrl)
    try {
        val customTabsIntent = androidx.browser.customtabs.CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        if (context !is android.app.Activity) {
            customTabsIntent.intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        customTabsIntent.launchUrl(context, uri)
    } catch (e: Exception) {
        try {
            val fallback = android.content.Intent(android.content.Intent.ACTION_VIEW, uri).apply {
                if (context !is android.app.Activity) {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(fallback)
        } catch (_: Exception) {}
    }
}

/**
 * Horizontal scrolling YouTube video cards attached to a specific assistant message.
 */
@Composable
fun HorizontalYouTubeVideosSection(
    videos: List<YouTubeVideoCardItem>,
    modifier: Modifier = Modifier
) {
    if (videos.isEmpty()) return
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFFF0000),
                modifier = Modifier.size(width = 22.dp, height = 16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "YouTube",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = "YouTube Videos (${videos.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("horizontal_youtube_list"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)
        ) {
            items(videos, key = { it.id }) { video ->
                Card(
                    onClick = { openUrlSafely(context, video.videoUrl) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .width(260.dp)
                        .testTag("youtube_card_${video.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            if (video.thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = video.thumbnailUrl,
                                    contentDescription = video.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Play button overlay
                            Surface(
                                shape = CircleShape,
                                color = Color(0xCCFF0000),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play YouTube video",
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            if (video.duration.isNotBlank()) {
                                Surface(
                                    color = Color(0xCC000000),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = video.duration,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (video.channelName.isNotBlank()) {
                                Text(
                                    text = video.channelName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            FilledTonalButton(
                                onClick = { openUrlSafely(context, video.videoUrl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Watch on YouTube", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Loading skeleton row shown while live search/product/YouTube cards are being fetched.
 */
@Composable
fun SearchCardsLoadingSkeletonRow(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeleton_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(3) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha),
                modifier = Modifier
                    .width(210.dp)
                    .height(110.dp)
            ) {}
        }
    }
}

/**
 * Notice banner shown inside an assistant message if live Web/Product/YouTube search was requested
 * but the corresponding search provider API key is not configured or unavailable.
 */
@Composable
fun SearchStatusNoticeCard(
    notice: String,
    modifier: Modifier = Modifier
) {
    if (notice.isBlank()) return
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Search status notice",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = notice,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

