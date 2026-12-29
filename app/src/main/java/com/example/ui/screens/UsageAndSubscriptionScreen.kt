package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.AppDestination
import com.example.ui.MainViewModel
import com.example.ui.components.AetherBrandHeader
import com.example.ui.components.AetherLogoMark
import com.example.ui.theme.GeminiSparkleGradient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageAndCreditsScreen(viewModel: MainViewModel) {
    val balance by viewModel.creditBalance.collectAsStateWithLifecycle()
    val usageHistory by viewModel.usageHistory.collectAsStateWithLifecycle()
    val sdf = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 52.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = { Text("Usage & Aether Cloud Storage") },
            actions = {
                TextButton(onClick = { viewModel.navigateTo(AppDestination.SUBSCRIPTION) }) {
                    Text("Aether AI Pro")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Storage & Token Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AetherLogoMark(size = 38.dp)
                                Column {
                                    Text(
                                        text = "Aether Cloud Storage & Tokens",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${balance.remainingCredits} / ${balance.dailyLimit} Daily Neural Units",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "2 TB Plan",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val dailyProgress = (balance.remainingCredits.toFloat() / balance.dailyLimit.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { dailyProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Text(
                            text = "Daily reset at 00:00 UTC • 2,000,000 token context window available for Aether 3.1 Pro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = { viewModel.resetCredits() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset / Refill Daily Credits Now")
                        }
                    }
                }
            }

            // Stats Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Tokens Today",
                        value = "${balance.tokensToday}",
                        icon = Icons.Default.Bolt,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Aether Studio Art",
                        value = "${balance.imagesGeneratedCount}",
                        icon = Icons.Default.Image,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatCard(
                        label = "Docs Analyzed",
                        value = "${balance.filesProcessedCount}",
                        icon = Icons.Default.Storage,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Voice Minutes",
                        value = "${balance.voiceSecondsCount / 60}m ${balance.voiceSecondsCount % 60}s",
                        icon = Icons.Default.Mic,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(
                    text = "RECENT USAGE & ACTIVITY LOG",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (usageHistory.isEmpty()) {
                item {
                    Text(
                        text = "No recent usage records. Conversations and image generations will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(usageHistory, key = { it.id }) { rec ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = rec.requestType,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${rec.promptTokens + rec.completionTokens} tokens • ${rec.modelId.removePrefix("model_").replace("gemini", "aether")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "-${rec.creditsUsed} units",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sdf.format(Date(rec.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun MetricStatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val paymentState by viewModel.paymentVerificationState.collectAsStateWithLifecycle()
    val zapUpiConfig by viewModel.zapUpiConfig.collectAsStateWithLifecycle()
    val planConfigs by viewModel.subscriptionPlanConfigs.collectAsStateWithLifecycle()
    val activePlan = currentUser?.plan ?: SubscriptionPlan.FREE
    var inAppPaymentUrl by remember { mutableStateOf<String?>(null) }

    val enabledPlans = remember(planConfigs) {
        planConfigs.filter { it.isEnabled }.sortedBy { it.sortOrder }
    }

    // Automatically check authoritative subscription status from Supabase backend when screen opens/resumes
    LaunchedEffect(Unit) {
        viewModel.refreshSubscriptionStatusFromBackend(silent = true)
    }

    // Automatically close in-app payment WebView when backend webhook confirms payment is paid
    LaunchedEffect(paymentState.orderStatus) {
        if (paymentState.orderStatus.equals("paid", ignoreCase = true)) {
            inAppPaymentUrl = null
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFFFFFFF)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean white minimal TopBar matching the reference screenshots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("subscription_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF0D0D0D)
                    )
                }

                Text(
                    text = "Upgrade your plan",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0D0D0D)
                )

                IconButton(
                    onClick = { viewModel.triggerManualSubscriptionStatusCheck() },
                    modifier = Modifier.testTag("subscription_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Subscription Status",
                        tint = Color(0xFF5D5D5D)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFFFFFF))
                    .testTag("subscription_plans_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // ZapUPI Payment Verification Status Card (Shown while waiting for Backend Webhook Confirmation)
                if (paymentState.isVerifying || paymentState.orderStatus != "idle") {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFF4F4F4)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_verification_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (paymentState.isVerifying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.5.dp,
                                            color = Color(0xFF0D0D0D)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Payment,
                                            contentDescription = null,
                                            tint = Color(0xFF0D0D0D)
                                        )
                                    }
                                    Text(
                                        text = paymentState.statusMessage.ifBlank { "Payment verification in progress..." },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0D0D0D)
                                    )
                                }

                                if (!paymentState.activeOrderId.isNullOrBlank()) {
                                    Text(
                                        text = "Order ID: ${paymentState.activeOrderId} • Amount: ₹${paymentState.amountInr} • Status: ${paymentState.orderStatus.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFF424242)
                                    )
                                }

                                Text(
                                    text = "Your subscription is activated automatically by the Supabase Backend once the ZapUPI Webhook & Order Status API confirm payment.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5D5D5D)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.triggerManualSubscriptionStatusCheck() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0D0D0D),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Check Status Now")
                                    }
                                    if (paymentState.paymentUrl.isNotBlank() && paymentState.orderStatus == "pending") {
                                        OutlinedButton(
                                            onClick = {
                                                inAppPaymentUrl = paymentState.paymentUrl
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Open In-App Checkout", color = Color(0xFF0D0D0D))
                                        }
                                    } else {
                                        TextButton(onClick = { viewModel.dismissPaymentVerificationBanner() }) {
                                            Text("Dismiss", color = Color(0xFF5D5D5D))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Exact 100% Reference Subscription Plan Cards (Free, Go, Plus, and any Admin-configured plans)
                items(enabledPlans, key = { it.id }) { planConfig ->
                    val isCurrentPlan = activePlan.name.equals(planConfig.planCode, ignoreCase = true)
                    ExactReferenceSubscriptionCard(
                        planConfig = planConfig,
                        isCurrentPlan = isCurrentPlan,
                        isPaymentGatewayEnabled = zapUpiConfig.isEnabled,
                        onSelectPlan = {
                            if (planConfig.amountInr <= 0 || planConfig.planCode.equals("FREE", ignoreCase = true)) {
                                viewModel.postSnackbar("Free plan is active by default.")
                            } else if (!zapUpiConfig.isEnabled) {
                                viewModel.postSnackbar("Payment gateway is currently disabled by Admin.")
                            } else {
                                viewModel.initiateSubscriptionConfigCheckout(planConfig) { paymentUrl ->
                                    inAppPaymentUrl = paymentUrl
                                }
                            }
                        },
                        onOpenUrl = { url ->
                            if (url.isNotBlank()) {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    // In-App ZapUPI Payment Checkout WebView Modal (Never redirects out to external browser!)
    inAppPaymentUrl?.let { checkoutUrl ->
        InAppZapUpiPaymentDialog(
            paymentUrl = checkoutUrl,
            orderId = paymentState.activeOrderId ?: "ORD-PENDING",
            amountInr = paymentState.amountInr,
            planName = paymentState.targetPlan?.displayName ?: "Subscription",
            statusMessage = paymentState.statusMessage.ifBlank { "Payment verification in progress..." },
            onCheckStatusNow = { viewModel.triggerManualSubscriptionStatusCheck() },
            onDismiss = { inAppPaymentUrl = null }
        )
    }
}

@Composable
internal fun ExactReferenceSubscriptionCard(
    planConfig: com.example.domain.model.SubscriptionPlanConfig,
    isCurrentPlan: Boolean,
    isPaymentGatewayEnabled: Boolean,
    onSelectPlan: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFFFFFFF),
        border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subscription_card_${planConfig.planCode.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp)
        ) {
            // Plan Title (e.g., "Free", "Go", "Plus")
            Text(
                text = planConfig.title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF0D0D0D),
                letterSpacing = (-0.3).sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle (e.g., "Best for trying out Vithana AI", "Best for longer conversations")
            Text(
                text = planConfig.subtitle,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF6E6E6E)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Price Row (e.g., "₹0" + "/ month", "₹399" + "/ month", "₹1,999" + "/ month")
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = planConfig.priceDisplay,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF0D0D0D),
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = planConfig.billingPeriodText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF6E6E6E),
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Black Pill CTA Button ("Get Free >", "Get Go ↗", "Get Plus >")
            val buttonEnabled = planConfig.amountInr <= 0 || isPaymentGatewayEnabled
            Button(
                onClick = onSelectPlan,
                enabled = buttonEnabled,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0D0D0D),
                    contentColor = Color(0xFFFFFFFF),
                    disabledContainerColor = Color(0xFF0D0D0D).copy(alpha = 0.4f),
                    disabledContentColor = Color(0xFFFFFFFF)
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .testTag("zapupi_pay_${planConfig.planCode.lowercase()}_button")
            ) {
                Text(
                    text = planConfig.ctaButtonText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFFFFFFF)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val ctaIcon = if (planConfig.ctaButtonIconType.equals("ARROW_OUTWARD", ignoreCase = true)) {
                    Icons.Default.ArrowOutward
                } else {
                    Icons.Default.ChevronRight
                }
                Icon(
                    imageVector = ctaIcon,
                    contentDescription = null,
                    tint = Color(0xFFFFFFFF),
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Thin light divider
            HorizontalDivider(
                thickness = 1.dp,
                color = Color(0xFFEEEEEE)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Optional prefix (e.g. "Everything in Free and:", "Everything in Go and:")
            if (planConfig.everythingInPrefix.isNotBlank()) {
                Text(
                    text = planConfig.everythingInPrefix,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF6E6E6E)
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Feature Checklist with Checkmark Icons
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                planConfig.features.forEach { featureText ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF0D0D0D),
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = featureText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF1F1F1F),
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Footnotes at the bottom of the card
            if (planConfig.footerLine1.isNotBlank() || planConfig.footerLine1LinkText.isNotBlank() ||
                planConfig.footerLine2.isNotBlank() || planConfig.footerLine2LinkText.isNotBlank()
            ) {
                Spacer(modifier = Modifier.height(28.dp))

                if (planConfig.footerLine1.isNotBlank() || planConfig.footerLine1LinkText.isNotBlank()) {
                    val line1Annotated = buildAnnotatedString {
                        append(planConfig.footerLine1)
                        if (planConfig.footerLine1LinkText.isNotBlank()) {
                            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                                append(planConfig.footerLine1LinkText)
                            }
                        }
                    }
                    Text(
                        text = line1Annotated,
                        fontSize = 12.sp,
                        color = Color(0xFF7A7A7A),
                        lineHeight = 16.sp,
                        modifier = Modifier.clickable(
                            enabled = planConfig.footerLine1LinkUrl.isNotBlank()
                        ) {
                            onOpenUrl(planConfig.footerLine1LinkUrl)
                        }
                    )
                }

                if (planConfig.footerLine2.isNotBlank() || planConfig.footerLine2LinkText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val line2Annotated = buildAnnotatedString {
                        append(planConfig.footerLine2)
                        if (planConfig.footerLine2LinkText.isNotBlank()) {
                            withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                                append(planConfig.footerLine2LinkText)
                            }
                        }
                    }
                    Text(
                        text = line2Annotated,
                        fontSize = 12.sp,
                        color = Color(0xFF7A7A7A),
                        lineHeight = 16.sp,
                        modifier = Modifier.clickable(
                            enabled = planConfig.footerLine2LinkUrl.isNotBlank()
                        ) {
                            onOpenUrl(planConfig.footerLine2LinkUrl)
                        }
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppZapUpiPaymentDialog(
    paymentUrl: String,
    orderId: String,
    amountInr: Int,
    planName: String,
    statusMessage: String,
    onCheckStatusNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isPageLoading by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // In-App Checkout Header
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp,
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Secure In-App Checkout",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "ZapUPI In-App Checkout • ₹$amountInr ($planName)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Order: $orderId • Protected by Backend Webhook",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { webViewRef?.reload() }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reload payment page")
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close payment page")
                            }
                        }
                    }
                }

                if (isPageLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                // Embedded In-App WebView — Keeps all HTTP/HTTPS payment redirects inside the app!
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewRef = this
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    loadsImagesAutomatically = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    javaScriptCanOpenWindowsAutomatically = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                    setSupportMultipleWindows(false)
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUri = request?.url ?: return false
                                        val scheme = targetUri.scheme?.lowercase() ?: ""

                                        // Keep ALL http and https URLs (zapupi.com, bank pages, redirects) inside this in-app WebView!
                                        if (scheme == "http" || scheme == "https") {
                                            return false
                                        }

                                        // Support UPI deep links (upi://pay, phonepe://, paytmmp://, tez://, gpay://) if user taps a UPI app icon
                                        return try {
                                            val upiIntent = Intent(Intent.ACTION_VIEW, targetUri).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(upiIntent)
                                            true
                                        } catch (_: Exception) {
                                            true
                                        }
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        isPageLoading = false
                                    }
                                }
                                loadUrl(paymentUrl)
                            }
                        },
                        update = { view ->
                            webViewRef = view
                        }
                    )
                }

                // Bottom Verification Bar inside the In-App Payment Page
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 2
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = onCheckStatusNow) {
                            Text("Verify Status")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(viewModel: MainViewModel) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val sdf = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            expandedHeight = 52.dp,
            navigationIcon = {
                IconButton(onClick = { viewModel.navigateBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            title = { Text("Notifications & Updates") },
            actions = {
                IconButton(onClick = { viewModel.markAllNotificationsRead() }) {
                    Icon(Icons.Default.DoneAll, contentDescription = "Mark all as read")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(notifications, key = { it.id }) { notif ->
                Card(
                    onClick = { viewModel.markNotificationRead(notif.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!notif.isRead) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = notif.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = sdf.format(Date(notif.createdAt)),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(notif.body, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
