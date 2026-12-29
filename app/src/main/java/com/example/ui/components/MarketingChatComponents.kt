package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.marketing.BusinessDirectoryItem
import com.example.domain.marketing.CompetitorInsight
import com.example.domain.marketing.MarketingContentItem
import com.example.domain.marketing.MarketingStep
import com.example.domain.marketing.MarketingStepStatus
import com.example.domain.marketing.MarketingStrategyData
import com.example.domain.marketing.MarketingTaskState
import com.example.domain.marketing.MarketingTaskStatus

/**
 * Modern In-Chat Card displaying the Autonomous Marketing Agent state,
 * interactive step checklist, strategy previews, human-in-the-loop OTP entry,
 * content approval gates, and final report.
 */
@Composable
fun MarketingAgentChatCard(
    taskState: MarketingTaskState,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onEdit: (String, String) -> Unit,
    onSubmitAuth: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isStepsExpanded by remember { mutableStateOf(true) }
    var isStrategyExpanded by remember { mutableStateOf(false) }
    var isDirectoriesExpanded by remember { mutableStateOf(false) }
    var enteredOtpCode by remember { mutableStateOf("") }
    var editingContentItem by remember { mutableStateOf<MarketingContentItem?>(null) }
    var editedContentBody by remember { mutableStateOf("") }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("marketing_agent_card_${taskState.taskId}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = when (taskState.status) {
                MarketingTaskStatus.WAITING_APPROVAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                MarketingTaskStatus.WAITING_HUMAN_AUTH -> Color(0xFFF59E0B).copy(alpha = 0.8f)
                MarketingTaskStatus.COMPLETED -> Color(0xFF10B981).copy(alpha = 0.6f)
                MarketingTaskStatus.FAILED -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {

            // HEADER: Agent Brand & Live Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "AUTONOMOUS MARKETING AGENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.8.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "Kimi K2.6",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "${taskState.companyName} • ${taskState.goalDescription}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Status Indicator
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when (taskState.status) {
                        MarketingTaskStatus.WAITING_APPROVAL -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        MarketingTaskStatus.WAITING_HUMAN_AUTH -> Color(0xFFF59E0B).copy(alpha = 0.18f)
                        MarketingTaskStatus.COMPLETED -> Color(0xFF10B981).copy(alpha = 0.15f)
                        MarketingTaskStatus.FAILED, MarketingTaskStatus.CANCELLED -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isLive = taskState.status != MarketingTaskStatus.COMPLETED &&
                            taskState.status != MarketingTaskStatus.FAILED &&
                            taskState.status != MarketingTaskStatus.CANCELLED

                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when (taskState.status) {
                                        MarketingTaskStatus.WAITING_APPROVAL -> MaterialTheme.colorScheme.primary
                                        MarketingTaskStatus.WAITING_HUMAN_AUTH -> Color(0xFFF59E0B)
                                        MarketingTaskStatus.COMPLETED -> Color(0xFF10B981)
                                        MarketingTaskStatus.FAILED, MarketingTaskStatus.CANCELLED -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                                .alpha(if (isLive) pulseAlpha else 1.0f)
                        )
                        Text(
                            text = when (taskState.status) {
                                MarketingTaskStatus.INITIALIZING -> "Initializing"
                                MarketingTaskStatus.RESEARCHING -> "Researching"
                                MarketingTaskStatus.PLANNING_STRATEGY -> "Planning"
                                MarketingTaskStatus.DISCOVERING_DIRECTORIES -> "Directories"
                                MarketingTaskStatus.GENERATING_CONTENT -> "Writing Copy"
                                MarketingTaskStatus.WAITING_APPROVAL -> "Approval Needed"
                                MarketingTaskStatus.EXECUTING_BROWSER -> "Browser Listing"
                                MarketingTaskStatus.WAITING_HUMAN_AUTH -> "OTP Needed"
                                MarketingTaskStatus.COMPLETED -> "Done"
                                MarketingTaskStatus.FAILED -> "Failed"
                                MarketingTaskStatus.CANCELLED -> "Cancelled"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when (taskState.status) {
                                MarketingTaskStatus.WAITING_APPROVAL -> MaterialTheme.colorScheme.primary
                                MarketingTaskStatus.WAITING_HUMAN_AUTH -> Color(0xFFD97706)
                                MarketingTaskStatus.COMPLETED -> Color(0xFF059669)
                                MarketingTaskStatus.FAILED, MarketingTaskStatus.CANCELLED -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(8.dp))

            // HUMAN-IN-THE-LOOP AUTH REQUIRED CARD (OTP / 2FA / Login Interruption)
            if (taskState.requiresHumanAuth) {
                HumanAuthPromptCard(
                    authPrompt = taskState.authPrompt ?: "Please enter verification code to verify directory ownership.",
                    enteredCode = enteredOtpCode,
                    onCodeChanged = { enteredOtpCode = it },
                    onSubmit = {
                        if (enteredOtpCode.isNotBlank()) {
                            onSubmitAuth(enteredOtpCode)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // USER APPROVAL CARD FOR PUBLIC CONTENT
            if (taskState.requiresUserApproval && taskState.contentItems.isNotEmpty()) {
                ContentApprovalSection(
                    contentItems = taskState.contentItems,
                    onApprove = onApprove,
                    onReject = onReject,
                    onStartEdit = { item ->
                        editingContentItem = item
                        editedContentBody = item.body
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // EDIT CONTENT DIALOG / INLINE SHEET
            if (editingContentItem != null) {
                InlineContentEditCard(
                    item = editingContentItem!!,
                    editedText = editedContentBody,
                    onTextChanged = { editedContentBody = it },
                    onSave = {
                        onEdit(editingContentItem!!.id, editedContentBody)
                        editingContentItem = null
                    },
                    onDismiss = { editingContentItem = null }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // LIVE STEP-BY-STEP PROGRESS CHECKLIST
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isStepsExpanded = !isStepsExpanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val completedCount = taskState.steps.count { it.status == MarketingStepStatus.COMPLETED }
                Text(
                    text = "Execution Pipeline (${completedCount}/${taskState.steps.size} Steps)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (isStepsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = isStepsExpanded) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    taskState.steps.forEach { step ->
                        StepItemRow(step = step, pulseAlpha = pulseAlpha)
                    }
                }
            }

            // STRATEGY & COMPETITOR PREVIEWS (Collapsible)
            if (taskState.strategy != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isStrategyExpanded = !isStrategyExpanded }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Marketing Strategy & Competitor Blueprint",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = if (isStrategyExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = isStrategyExpanded) {
                    StrategyDetailsSection(
                        strategy = taskState.strategy,
                        competitors = taskState.competitors
                    )
                }
            }

            // DISCOVERED DIRECTORIES (Collapsible)
            if (taskState.directories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isDirectoriesExpanded = !isDirectoriesExpanded }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Business, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Business Directories (${taskState.directories.size} High-DA Platforms)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = if (isDirectoriesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = isDirectoriesExpanded) {
                    DirectoriesGridSection(directories = taskState.directories)
                }
            }

            // BROWSER SESSION PREVIEW (If active or completed)
            if (taskState.browserPreview != null) {
                Spacer(modifier = Modifier.height(8.dp))
                BrowserSessionPreviewCard(preview = taskState.browserPreview)
            }

            // FINAL REPORT SUMMARY CARD (When completed)
            if (taskState.status == MarketingTaskStatus.COMPLETED && !taskState.finalReportSummary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                FinalReportCard(reportText = taskState.finalReportSummary)
            }
        }
    }
}

@Composable
private fun StepItemRow(
    step: MarketingStep,
    pulseAlpha: Float
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Icon indicator
        when (step.status) {
            MarketingStepStatus.COMPLETED -> {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Completed",
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(17.dp)
                )
            }
            MarketingStepStatus.RUNNING -> {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .alpha(pulseAlpha),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Working",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
            MarketingStepStatus.WAITING_APPROVAL -> {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "Waiting Approval",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            MarketingStepStatus.WAITING_AUTH -> {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = "Waiting OTP",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(16.dp)
                )
            }
            MarketingStepStatus.FAILED -> {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Failed",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = "Pending",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = step.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (step.status == MarketingStepStatus.RUNNING) FontWeight.Bold else FontWeight.Medium,
                color = if (step.status == MarketingStepStatus.COMPLETED) {
                    MaterialTheme.colorScheme.onSurface
                } else if (step.status == MarketingStepStatus.RUNNING) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                }
            )
            if (!step.details.isNullOrBlank()) {
                Text(
                    text = step.details,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Human-in-the-Loop OTP verification input card rendered directly inside chat.
 */
@Composable
private fun HumanAuthPromptCard(
    authPrompt: String,
    enteredCode: String,
    onCodeChanged: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("human_auth_prompt_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFEF3C7)
        ),
        border = BorderStroke(1.dp, Color(0xFFF59E0B))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Security Verification / OTP Required",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = authPrompt,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78350F)
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = enteredCode,
                    onValueChange = onCodeChanged,
                    placeholder = { Text("Enter OTP / Code", fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("marketing_otp_input"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFB45309),
                        unfocusedBorderColor = Color(0xFFD97706),
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    )
                )

                Button(
                    onClick = onSubmit,
                    enabled = enteredCode.isNotBlank(),
                    modifier = Modifier.testTag("submit_marketing_otp_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB45309))
                ) {
                    Text("Verify & Continue", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Content Approval Section showing preview and Approve/Edit/Reject actions.
 */
@Composable
private fun ContentApprovalSection(
    contentItems: List<MarketingContentItem>,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit,
    onStartEdit: (MarketingContentItem) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("content_approval_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Review Marketing Assets Before Publishing",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TextButton(
                    onClick = { onApprove("ALL") },
                    modifier = Modifier.testTag("approve_all_marketing_button")
                ) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Approve All", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            contentItems.forEach { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = item.platform,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = item.type,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Action Buttons: Approve, Edit, Reject
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { onReject(item.id) },
                                modifier = Modifier.testTag("reject_marketing_${item.id}")
                            ) {
                                Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Reject", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { onStartEdit(item) },
                                modifier = Modifier.testTag("edit_marketing_${item.id}"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.Edit, null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Edit", fontSize = 12.sp)
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Button(
                                onClick = { onApprove(item.id) },
                                modifier = Modifier.testTag("approve_marketing_${item.id}"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                            ) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve & Publish", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineContentEditCard(
    item: MarketingContentItem,
    editedText: String,
    onTextChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Edit Content for ${item.platform}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = editedText,
                onValueChange = onTextChanged,
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 8
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(6.dp))
                Button(onClick = onSave) { Text("Save Changes") }
            }
        }
    }
}

@Composable
private fun StrategyDetailsSection(
    strategy: MarketingStrategyData,
    competitors: List<CompetitorInsight>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Value proposition & Audience
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("Core Value Proposition", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(strategy.valueProposition, style = MaterialTheme.typography.bodySmall)

                Spacer(modifier = Modifier.height(6.dp))
                Text("Target Demographics & ICP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(strategy.targetAudience, style = MaterialTheme.typography.bodySmall)
            }
        }

        // Competitors
        if (competitors.isNotEmpty()) {
            Text("Top Competitors & Counter-Positioning:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            competitors.forEach { comp ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(comp.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text("• Weakness: ${comp.weaknesses}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("• Our Edge: ${comp.marketGap}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoriesGridSection(directories: List<BusinessDirectoryItem>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        directories.forEach { dir ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dir.name, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodySmall)
                        Text(dir.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "DA ${dir.domainAuthority}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrowserSessionPreviewCard(preview: com.example.domain.marketing.BrowserActionPreview) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Language, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text("Playwright Browser Session", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(preview.currentUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(preview.lastActionDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FinalReportCard(reportText: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                Text("Autonomous Campaign Execution Completed", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF065F46))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "All verified directories have been populated and marketing assets are ready for distribution.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF047857)
            )
        }
    }
}
