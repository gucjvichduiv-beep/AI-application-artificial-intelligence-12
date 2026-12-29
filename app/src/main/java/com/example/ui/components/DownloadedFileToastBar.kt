package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.download.DownloadStatus
import com.example.domain.download.DownloadedFileManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DownloadedFileToastBar(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notice by DownloadedFileManager.currentNotice.collectAsState()
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(notice) {
        if (notice != null && notice?.status == DownloadStatus.COMPLETE) {
            offsetX.snapTo(0f)
            // Auto dismiss after 8 seconds of completion
            delay(8000L)
            DownloadedFileManager.dismiss()
        }
    }

    AnimatedVisibility(
        visible = notice != null,
        enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { it }, animationSpec = tween(160)),
        exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it }, animationSpec = tween(140)),
        modifier = modifier
    ) {
        val currentNotice = notice ?: return@AnimatedVisibility
        val dragAlpha = (1f - (abs(offsetX.value) / 200f)).coerceIn(0.2f, 1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer { alpha = dragAlpha }
                .pointerInput(currentNotice) {
                    detectDragGestures(
                        onDragEnd = {
                            if (abs(offsetX.value) > 70f) {
                                DownloadedFileManager.dismiss()
                            } else {
                                scope.launch { offsetX.animateTo(0f, tween(120)) }
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetX.animateTo(0f, tween(120)) }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch { offsetX.snapTo(offsetX.value + dragAmount.x) }
                        }
                    )
                }
                .testTag("downloaded_file_toast_bar")
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF212121),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Label: "Starting download" (Screenshot 1) or "Download complete" (Screenshot 2)
                    Text(
                        text = if (currentNotice.status == DownloadStatus.STARTING) {
                            "Starting download"
                        } else {
                            "Download complete"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Color.White
                    )

                    // Right Actions
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // "Open" action (shown when COMPLETE - Screenshot 2)
                        if (currentNotice.status == DownloadStatus.COMPLETE) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                modifier = Modifier
                                    .clickable {
                                        DownloadedFileManager.openFile(context, currentNotice)
                                        DownloadedFileManager.dismiss()
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("open_downloaded_file_action")
                            )
                        }

                        // Close "✕" icon (Screenshots 1 & 2)
                        IconButton(
                            onClick = { DownloadedFileManager.dismiss() },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("dismiss_download_toast_action")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFFD1D5DB),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
