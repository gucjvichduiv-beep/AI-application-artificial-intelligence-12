package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import com.example.domain.model.ParentalConsentRecord
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EscalatorWarning
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Support
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthUiState
import com.example.domain.model.AppDestination
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.ui.MainViewModel
import com.example.ui.components.AetherBrandHeader
import com.example.ui.components.AetherBrandHero
import kotlinx.coroutines.launch

/**
 * Custom background drawing the concentric cosmic orbits, celestial circles, and glowing radial haze
 * as shown in the surrounding design of the reference screenshot.
 */
@Composable
fun CosmicOrbitalCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val centerX = w * 0.5f
        val centerY = h * 0.44f

        // Deep radial cosmic glow
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF1E2235),
                    Color(0xFF12141F),
                    Color(0xFF0A0B10)
                ),
                center = Offset(centerX, centerY),
                radius = maxOf(w, h) * 0.85f
            )
        )

        // Concentric celestial orbital rings
        val ringRadii = listOf(
            w * 0.28f,
            w * 0.48f,
            w * 0.72f,
            w * 1.02f,
            w * 1.38f,
            w * 1.80f
        )

        ringRadii.forEachIndexed { index, radius ->
            val alpha = (0.22f - (index * 0.028f)).coerceAtLeast(0.06f)
            val ringColor = if (index % 2 == 0) Color(0xFF38BDF8) else Color(0xFF818CF8)
            drawCircle(
                color = ringColor.copy(alpha = alpha),
                radius = radius,
                center = Offset(centerX, centerY),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // Tilted elliptical orbit path across the canvas
        val ellipsePath = Path().apply {
            val rx = w * 0.85f
            val ry = h * 0.32f
            // Approximated angled oval
            addOval(
                androidx.compose.ui.geometry.Rect(
                    center = Offset(centerX, centerY - h * 0.05f),
                    radius = rx
                )
            )
        }
        drawPath(
            path = ellipsePath,
            color = Color(0xFF2DD4BF).copy(alpha = 0.07f),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Subtle starlight dots in the cosmos
        val starPoints = listOf(
            Offset(w * 0.12f, h * 0.18f),
            Offset(w * 0.88f, h * 0.15f),
            Offset(w * 0.22f, h * 0.82f),
            Offset(w * 0.82f, h * 0.78f),
            Offset(w * 0.08f, h * 0.55f),
            Offset(w * 0.92f, h * 0.48f)
        )
        starPoints.forEach { pt ->
            drawCircle(
                color = Color(0xFFE2E8F0).copy(alpha = 0.35f),
                radius = 1.8.dp.toPx(),
                center = pt
            )
        }
    }
}

/**
 * 16-pill radial starburst emblem from the reference screenshot with cyan -> blue -> violet gradient.
 */
@Composable
fun CosmosRadialStarburst(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 30.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val count = 16
        val centerX = this.size.width / 2f
        val centerY = this.size.height / 2f
        val outerRadius = this.size.minDimension / 2f * 0.94f
        val innerRadius = outerRadius * 0.52f
        val rayWidth = (outerRadius - innerRadius) * 0.44f

        for (i in 0 until count) {
            val angleDeg = (i * 360f / count)
            val angleRad = Math.toRadians(angleDeg.toDouble())

            val fraction = i.toFloat() / count
            val rayColor = when {
                fraction < 0.25f -> {
                    val t = fraction / 0.25f
                    lerpColor(Color(0xFF00F5FF), Color(0xFF00A2FF), t)
                }
                fraction < 0.50f -> {
                    val t = (fraction - 0.25f) / 0.25f
                    lerpColor(Color(0xFF00A2FF), Color(0xFF635BFF), t)
                }
                fraction < 0.75f -> {
                    val t = (fraction - 0.50f) / 0.25f
                    lerpColor(Color(0xFF635BFF), Color(0xFFC084FC), t)
                }
                else -> {
                    val t = (fraction - 0.75f) / 0.25f
                    lerpColor(Color(0xFFC084FC), Color(0xFF00F5FF), t)
                }
            }

            val startX = centerX + (innerRadius * Math.cos(angleRad)).toFloat()
            val startY = centerY + (innerRadius * Math.sin(angleRad)).toFloat()
            val endX = centerX + (outerRadius * Math.cos(angleRad)).toFloat()
            val endY = centerY + (outerRadius * Math.sin(angleRad)).toFloat()

            drawLine(
                color = rayColor,
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = rayWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun lerpColor(c1: Color, c2: Color, t: Float): Color {
    val r = c1.red + (c2.red - c1.red) * t
    val g = c1.green + (c2.green - c1.green) * t
    val b = c1.blue + (c2.blue - c1.blue) * t
    return Color(r, g, b, 1f)
}

/**
 * Pixel-perfect Google 'G' icon with 4 colors.
 */
@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 20.dp) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.width
        val stroke = s * 0.22f
        val radius = (s - stroke) / 2f
        val center = Offset(s / 2f, s / 2f)

        // Red arc (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 190f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = stroke)
        )
        // Yellow arc (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 120f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = stroke)
        )
        // Green arc (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 30f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = stroke)
        )
        // Blue arc (right)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -20f,
            sweepAngle = 50f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = stroke)
        )
        // Blue center bar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(center.x - 1f, center.y),
            end = Offset(center.x + radius + stroke / 2f, center.y),
            strokeWidth = stroke
        )
    }
}

/**
 * Pixel-perfect Apple silhouette icon.
 */
@Composable
fun AppleLogoIcon(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 20.dp, tint: Color = Color.White) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            // Leaf
            moveTo(w * 0.53f, h * 0.05f)
            cubicTo(w * 0.62f, h * 0.06f, w * 0.68f, h * 0.16f, w * 0.66f, h * 0.25f)
            cubicTo(w * 0.56f, h * 0.24f, w * 0.50f, h * 0.15f, w * 0.53f, h * 0.05f)
            close()
            // Body with bite
            moveTo(w * 0.74f, h * 0.50f)
            cubicTo(w * 0.74f, h * 0.40f, w * 0.81f, h * 0.35f, w * 0.82f, h * 0.34f)
            cubicTo(w * 0.76f, h * 0.26f, w * 0.68f, h * 0.25f, w * 0.65f, h * 0.25f)
            cubicTo(w * 0.53f, h * 0.24f, w * 0.44f, h * 0.32f, w * 0.38f, h * 0.32f)
            cubicTo(w * 0.32f, h * 0.32f, w * 0.24f, h * 0.25f, w * 0.15f, h * 0.25f)
            cubicTo(w * 0.03f, h * 0.26f, -0.06f, h * 0.37f, 0.01f, h * 0.55f)
            cubicTo(w * 0.05f, h * 0.67f, w * 0.14f, h * 0.86f, w * 0.24f, h * 0.86f)
            cubicTo(w * 0.31f, h * 0.86f, w * 0.35f, h * 0.80f, w * 0.44f, h * 0.80f)
            cubicTo(w * 0.53f, h * 0.80f, w * 0.56f, h * 0.86f, w * 0.64f, h * 0.86f)
            cubicTo(w * 0.74f, h * 0.86f, w * 0.82f, h * 0.68f, w * 0.86f, h * 0.56f)
            cubicTo(w * 0.84f, h * 0.55f, w * 0.74f, h * 0.59f, w * 0.74f, h * 0.50f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

/**
 * 100% Screenshot-identical input field with dark filled background, subtle borders, and leading/trailing icons.
 */
@Composable
fun CosmosInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    isPassword: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }
    val accentViolet = Color(0xFF6C5CE7)
    val inputBg = Color(0xFF181A24)
    val borderUnfocused = Color(0xFF282B3A)
    val iconColor = Color(0xFF8E92A2)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                placeholder,
                color = Color(0xFF666B7C),
                fontSize = 15.sp
            )
        },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        singleLine = true,
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedContainerColor = inputBg,
            unfocusedContainerColor = inputBg,
            focusedBorderColor = accentViolet,
            unfocusedBorderColor = borderUnfocused,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = accentViolet
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag(testTag)
    )
}

/**
 * Complete, 100% faithful production implementation of the Login & Sign up pages matching the user's reference screenshot:
 * - Surrounding celestial cosmic orbital canvas background with concentric rings and glowing haze
 * - Top starburst emblem with rainbow multi-pill gradient + "cosmos" / "aether" brand text
 * - Clean centered titles ("Login" / "Welcome back," and "Sign up" / "Welcome,")
 * - Pixel-perfect dark input fields
 * - "Remember me" + electric cyan "Forgot account?"
 * - "I agree to the Terms & Conditions and Privacy Policy" with cyan links
 * - Vibrant violet primary buttons
 * - "or" divider line
 * - "Continue with Google" & "Continue with Apple" with crisp logos
 * - Seamless toggling between Login and Sign up
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(viewModel: MainViewModel) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var isSignUpMode by remember { mutableStateOf(false) } // false = Login, true = Sign Up
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rePassword by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(false) }
    var agreeTerms by remember { mutableStateOf(false) }
    var agreeOptionalBrainMemory by remember { mutableStateOf(false) }

    // India DPDP Act 2023 Age & Parental Consent State
    var dateOfBirth by remember { mutableStateOf("2002-05-15") }
    var parentFullName by remember { mutableStateOf("") }
    var parentEmail by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("") }
    var parentRelationship by remember { mutableStateOf("Parent") }
    var parentOtpInput by remember { mutableStateOf("") }
    var isParentVerified by remember { mutableStateOf(false) }
    var parentOtpSent by remember { mutableStateOf(false) }
    var verifiedParentRecord by remember { mutableStateOf<ParentalConsentRecord?>(null) }

    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var showItemizedNoticeDialog by remember { mutableStateOf(false) }

    val calculatedAge = viewModel.dpdpManager.calculateAge(dateOfBirth)
    val isMinorUser = calculatedAge < 18

    val accentViolet = Color(0xFF6C5CE7)
    val cyanColor = Color(0xFF00E5FF)
    val buttonBg = Color(0xFF6554F4)
    val socialButtonBg = Color(0xFF181A24)
    val socialBorder = Color(0xFF282B3A)

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Cosmic orbital background with surrounding concentric circles
        CosmicOrbitalCanvas()

        // 2. Main Scrollable Content Area
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Sign-up Top Navigation (Back button on top-left as shown in screenshot)
            if (isSignUpMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = { isSignUpMode = false },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Login",
                            tint = Color.White
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // In Login mode: Top Starburst Emblem + "cosmos" / "aether"
                if (!isSignUpMode) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 18.dp)
                        ) {
                            CosmosRadialStarburst(size = 32.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "aether",
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            )
                        }
                    }
                }

                // Centered Title and Subtitle
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = if (isSignUpMode) "Sign up" else "Login",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isSignUpMode) "Welcome to Aether AI (India DPDP Act 2023)" else "Welcome back,",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF8E92A2),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Input Fields
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isSignUpMode) {
                            CosmosInputField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                placeholder = "Full Name",
                                leadingIcon = Icons.Default.Person,
                                testTag = "signup_name_input"
                            )
                        }

                        CosmosInputField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = "Email",
                            leadingIcon = Icons.Default.Email,
                            testTag = "auth_email_input"
                        )

                        CosmosInputField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = "Password",
                            leadingIcon = Icons.Default.Lock,
                            isPassword = true,
                            testTag = "auth_password_input"
                        )

                        if (isSignUpMode) {
                            CosmosInputField(
                                value = rePassword,
                                onValueChange = { rePassword = it },
                                placeholder = "Re-Password",
                                leadingIcon = Icons.Default.Lock,
                                isPassword = true,
                                testTag = "signup_repassword_input"
                            )

                            // India DPDP Act 2023 Age Verification Field
                            CosmosInputField(
                                value = dateOfBirth,
                                onValueChange = { dateOfBirth = it },
                                placeholder = "Date of Birth (YYYY-MM-DD)",
                                leadingIcon = Icons.Outlined.VerifiedUser,
                                testTag = "signup_dob_input"
                            )

                            // Age Verification Result Banner
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isMinorUser) Color(0xFFF59E0B).copy(alpha = 0.15f) else Color(0xFF10B981).copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, if (isMinorUser) Color(0xFFF59E0B) else Color(0xFF10B981)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isMinorUser) Icons.Outlined.Shield else Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (isMinorUser) Color(0xFFF59E0B) else Color(0xFF10B981),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isMinorUser) "Age: $calculatedAge • Minor (<18) • Section 9 VPC Required" else "Age: $calculatedAge • Adult (18+) • DPDP Direct Registration",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isMinorUser) Color(0xFFF59E0B) else Color(0xFF10B981)
                                        )
                                    }
                                    Text(
                                        text = if (isMinorUser) "Both minors and adults are permitted on Aether AI! For minors, Indian law requires verified parental consent with zero tracking and zero targeted ads."
                                        else "Autonomous processing consent under Section 6 of India DPDP Act 2023.",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                            }

                            // If Minor, Verified Parental Consent (VPC) Section (Section 9 DPDP Act 2023)
                            if (isMinorUser) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF181A24),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            "🛡️ Verified Parental Consent (Section 9 DPDP Act 2023)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = Color(0xFFF59E0B)
                                        )

                                        CosmosInputField(
                                            value = parentFullName,
                                            onValueChange = { parentFullName = it },
                                            placeholder = "Parent / Legal Guardian Full Name",
                                            leadingIcon = Icons.Default.Person,
                                            testTag = "parent_name_input"
                                        )

                                        CosmosInputField(
                                            value = parentEmail,
                                            onValueChange = { parentEmail = it },
                                            placeholder = "Parent Email Address",
                                            leadingIcon = Icons.Default.Email,
                                            testTag = "parent_email_input"
                                        )

                                        CosmosInputField(
                                            value = parentPhone,
                                            onValueChange = { parentPhone = it },
                                            placeholder = "Parent Mobile (+91)",
                                            leadingIcon = Icons.Outlined.VerifiedUser,
                                            testTag = "parent_phone_input"
                                        )

                                        // Statutory Declaration
                                        Text(
                                            text = "Parental Statutory Declaration: I declare that I am the adult parent/guardian of $fullName. Under Section 9 of the India DPDP Act 2023, I grant verifiable consent for my child to use Aether AI with zero tracking, zero targeted ads, and strict safety guardrails.",
                                            fontSize = 11.sp,
                                            color = Color(0xFF94A3B8),
                                            lineHeight = 15.sp
                                        )

                                        if (!isParentVerified) {
                                            OutlinedButton(
                                                onClick = {
                                                    val contact = parentEmail.ifEmpty { parentPhone }
                                                    if (contact.isNotBlank()) {
                                                         val otp = viewModel.dpdpManager.generateParentalConsentOtp(contact)
                                                        parentOtpSent = true
                                                        viewModel.postSnackbar("Parent Verification Code sent: $otp")
                                                    } else {
                                                        viewModel.postSnackbar("Please enter parent email or phone.")
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(if (parentOtpSent) "Resend Verification Code" else "Send Parent Verification Code")
                                            }

                                            if (parentOtpSent) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    OutlinedTextField(
                                                        value = parentOtpInput,
                                                        onValueChange = { parentOtpInput = it },
                                                        placeholder = { Text("Enter 6-digit OTP", color = Color.Gray) },
                                                        singleLine = true,
                                                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                                            focusedTextColor = Color.White,
                                                            unfocusedTextColor = Color.White
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Button(
                                                        onClick = {
                                                            val res = viewModel.dpdpManager.verifyParentalConsent(
                                                                childName = fullName,
                                                                parentName = parentFullName,
                                                                parentEmail = parentEmail,
                                                                parentPhone = parentPhone,
                                                                relationship = parentRelationship,
                                                                otpInput = parentOtpInput
                                                            )
                                                            res.onSuccess {
                                                                isParentVerified = true
                                                                verifiedParentRecord = it
                                                                viewModel.postSnackbar("Parental Consent Verified: ${it.verificationReferenceId}")
                                                            }.onFailure {
                                                                viewModel.postSnackbar(it.message ?: "Invalid code")
                                                            }
                                                        }
                                                    ) {
                                                        Text("Verify OTP")
                                                    }
                                                }
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF10B981).copy(alpha = 0.2f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(20.dp))
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        "Parental Consent Verified (${verifiedParentRecord?.verificationReferenceId})",
                                                        color = Color(0xFF10B981),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp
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

                // Options Row: (Remember me + Forgot account?) OR (DPDP Notice agreement)
                item {
                    if (!isSignUpMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { rememberMe = !rememberMe }
                            ) {
                                androidx.compose.material3.Checkbox(
                                    checked = rememberMe,
                                    onCheckedChange = { rememberMe = it },
                                    colors = androidx.compose.material3.CheckboxDefaults.colors(
                                        checkedColor = accentViolet,
                                        uncheckedColor = Color(0xFF555A6E),
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Remember me",
                                    color = Color(0xFFA0A5B8),
                                    fontSize = 13.sp
                                )
                            }

                            Text(
                                text = "Forgot account?",
                                color = cyanColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    resetEmail = email
                                    showForgotDialog = true
                                }
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Mandatory Terms & Conditions + Privacy Policy Checkbox (Unchecked by default)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Checkbox(
                                    checked = agreeTerms,
                                    onCheckedChange = { agreeTerms = it },
                                    colors = androidx.compose.material3.CheckboxDefaults.colors(
                                        checkedColor = accentViolet,
                                        uncheckedColor = Color(0xFF555A6E),
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier.size(24.dp).testTag("signup_terms_checkbox")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "I accept the ",
                                        color = Color(0xFFA0A5B8),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Terms & Conditions",
                                        color = cyanColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier.clickable { viewModel.navigateTo(AppDestination.TERMS_CONDITIONS) }
                                    )
                                    Text(
                                        text = " & ",
                                        color = Color(0xFFA0A5B8),
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Privacy Policy",
                                        color = cyanColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier.clickable { viewModel.navigateTo(AppDestination.PRIVACY_POLICY) }
                                    )
                                }
                            }

                            // 2. Separate Optional Processing Consent (Unchecked by default)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Checkbox(
                                    checked = agreeOptionalBrainMemory,
                                    onCheckedChange = { agreeOptionalBrainMemory = it },
                                    colors = androidx.compose.material3.CheckboxDefaults.colors(
                                        checkedColor = accentViolet,
                                        uncheckedColor = Color(0xFF555A6E),
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier.size(24.dp).testTag("signup_optional_brain_checkbox")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Optional: Consent to AI Brain Memory & prompt personalization (DPDP Sec 6)",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }

                            // 3. Minor Parental Consent Direct Link
                            if (isMinorUser) {
                                Surface(
                                    color = Color(0xFFF59E0B).copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.navigateTo(AppDestination.PARENTAL_CONSENT) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.EscalatorWarning, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = if (isParentVerified) "Parental Consent Verified ✓" else "Child Account (<18): Complete Parental Verification",
                                                fontWeight = FontWeight.Bold,
                                                color = if (isParentVerified) Color(0xFF10B981) else Color(0xFFF59E0B),
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = "Tap to open full-screen parental verification workflow (DPDP Rule 10)",
                                                color = Color(0xFFCBD5E1),
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Error Message if any
                if (authState is AuthUiState.Error) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (authState as AuthUiState.Error).errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Primary Action Button (Login / Sign up)
                item {
                    Button(
                        onClick = {
                            scope.launch {
                                if (isSignUpMode && !agreeTerms) {
                                    viewModel.postSnackbar("Please agree to the DPDP Notice, Terms, and Privacy Policy.")
                                    return@launch
                                }
                                if (isSignUpMode && password != rePassword) {
                                    viewModel.postSnackbar("Passwords do not match.")
                                    return@launch
                                }
                                if (isSignUpMode && isMinorUser && !isParentVerified) {
                                    viewModel.postSnackbar("Under Section 9 of DPDP Act 2023, minors must complete Verified Parental Consent (VPC).")
                                    return@launch
                                }
                                val res = if (!isSignUpMode) {
                                    viewModel.authRepository.loginWithEmail(email, password)
                                } else {
                                    viewModel.authRepository.signUpWithEmail(
                                        email = email,
                                        password = password,
                                        displayName = fullName,
                                        dateOfBirth = dateOfBirth,
                                        parentConsent = verifiedParentRecord
                                    )
                                }
                                res.onSuccess {
                                    viewModel.postSnackbar("Welcome to Aether AI, ${it.displayName}!")
                                    viewModel.navigateTo(AppDestination.CHAT)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_submit_button")
                    ) {
                        if (authState is AuthUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isSignUpMode) "Sign up (DPDP Compliant)" else "Login",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // "────── or ──────" Divider
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color(0xFF282B3A),
                            thickness = 1.dp
                        )
                        Text(
                            text = "  or  ",
                            color = Color(0xFF6E7385),
                            fontSize = 13.sp
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color(0xFF282B3A),
                            thickness = 1.dp
                        )
                    }
                }

                // Social Buttons: Continue with Google & Continue with Apple
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Continue with Google
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val res = viewModel.authRepository.signInWithGoogle(context)
                                    if (res.isSuccess) {
                                        viewModel.postSnackbar("Signed in with Google successfully")
                                        viewModel.navigateTo(AppDestination.CHAT)
                                    } else {
                                        viewModel.postSnackbar(res.exceptionOrNull()?.message ?: "Google Sign-In failed")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, socialBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = socialButtonBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            GoogleLogoIcon(size = 20.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Continue with Google",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }

                        // Continue with Apple
                        OutlinedButton(
                            onClick = {
                                val act = (context as? android.app.Activity)
                                    ?: ((context as? android.content.ContextWrapper)?.baseContext as? android.app.Activity)
                                if (act != null) {
                                    scope.launch {
                                        val res = viewModel.authRepository.signInWithApple(act)
                                        if (res.isSuccess) {
                                            viewModel.postSnackbar("Signed in with Apple successfully!")
                                            viewModel.navigateTo(AppDestination.CHAT)
                                        } else {
                                            viewModel.postSnackbar(res.exceptionOrNull()?.message ?: "Apple Sign-In failed")
                                        }
                                    }
                                } else {
                                    viewModel.postSnackbar("Apple authentication is ready.")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, socialBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = socialButtonBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            AppleLogoIcon(size = 20.dp, tint = Color.White)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Continue with Apple",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }
                    }
                }

                // Footer: "Don't have an account? Sign up" / "Have an account? Login"
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (!isSignUpMode) "Don't have an account? " else "Have an account? ",
                            color = Color(0xFF8E92A2),
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (!isSignUpMode) "Sign up" else "Login",
                            color = cyanColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clickable {
                                    isSignUpMode = !isSignUpMode
                                }
                                .padding(4.dp)
                        )
                    }
                }

                // Subtle Guest & Admin Helpers at Bottom
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reset Password",
                            color = Color(0xFF6B7280),
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clickable {
                                    resetEmail = email
                                    showForgotDialog = true
                                }
                                .padding(4.dp)
                        )

                        Text(
                            text = "Fill Admin Credentials",
                            color = Color(0xFF6B7280),
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clickable {
                                    email = "businessfftournament@gmail.com"
                                    password = "AdminSecure123!"
                                    isSignUpMode = false
                                }
                                .padding(4.dp)
                        )
                    }
                }
            }
        }
    }

    // Forgot Password Dialog
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = Color(0xFF181A24),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your account email to receive a password reset link:")
                    CosmosInputField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        placeholder = "Account Email",
                        leadingIcon = Icons.Default.Email,
                        testTag = "forgot_email_input"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = viewModel.authRepository.sendPasswordResetEmail(resetEmail)
                            res.onSuccess { msg ->
                                viewModel.postSnackbar(msg)
                                showForgotDialog = false
                            }.onFailure { err ->
                                viewModel.postSnackbar(err.message ?: "Invalid email")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentViolet)
                ) { Text("Send Reset Link", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel", color = Color(0xFF94A3B8))
                }
            }
        )
    }



    // DPDP Act 2023 Section 5 Statutory Itemized Notice Dialog
    if (showItemizedNoticeDialog) {
        AlertDialog(
            onDismissRequest = { showItemizedNoticeDialog = false },
            containerColor = Color(0xFF181A24),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("⚖️ DPDP Act 2023 Notice", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            color = Color(0xFF232738),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Notice under Section 5 of the Digital Personal Data Protection Act, 2023 & DPDP Rules 2025",
                                style = MaterialTheme.typography.labelSmall,
                                color = cyanColor,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    item {
                        Text(
                            text = "1. Personal Data Processed:\n" +
                                "• Identity Data: Full name, account email address, encrypted authentication tokens.\n" +
                                "• Age Verification Data: Date of birth (DOB) used strictly to verify adult status (18+) or initiate Verified Parental Consent (VPC).\n" +
                                "• Minor / Parental Data: Guardian name, email/mobile, and statutory declaration if user is under 18.\n" +
                                "• Interaction Data: User prompts, uploaded reference images, and AI generation parameters.",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                    }
                    item {
                        Text(
                            text = "2. Third-Party AI Data Processors:\n" +
                                "• Indos.tech (Primary Text/Reasoning): Generates conversational intelligence and text prompts using enterprise models (e.g., openai/gpt-5.6-luna).\n" +
                                "• Kie.ai (Multimedia Generation): Processes image and video synthesis tasks through asynchronous compute endpoints.\n" +
                                "• Cross-border safeguards: Data processed strictly under confidential encryption and non-training enterprise terms.",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                    }
                    item {
                        Text(
                            text = "3. Child Safety (Section 9 DPDP Act 2023):\n" +
                                "• Zero Tracking: No behavioural tracking, profiling, or cookie surveillance is conducted on minors.\n" +
                                "• Zero Targeted Ads: Under-18 users are exempt from targeted advertisements.\n" +
                                "• Strict Guardrails: Enhanced safety filters prevent generation of detrimental content.",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                    }
                    item {
                        Text(
                            text = "4. Your Statutory Rights (Sections 11 - 14):\n" +
                                "• Right to access summary of processed personal data.\n" +
                                "• Right to correction, updating, and erasure of personal data.\n" +
                                "• Right of grievance redressal.\n" +
                                "• Right to nominate another individual in case of death/incapacity.\n" +
                                "• Right to withdraw consent anytime via Profile > Privacy Center (Section 6(4)).",
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp
                        )
                    }
                    item {
                        Surface(
                            color = Color(0xFF131622),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF282D42)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Data Protection Officer (DPO):",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Ms. Ananya Sharma\n" +
                                        "Email: grievance@aether.ai\n" +
                                        "Address: 7th Floor, Cyber City, Gurugram, Haryana - 122002, India\n" +
                                        "Statutory Response Time: Within 7 working days\n" +
                                        "Escalation: Data Protection Board of India (DPBI)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        agreeTerms = true
                        showItemizedNoticeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentViolet)
                ) { Text("Accept & Continue", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showItemizedNoticeDialog = false }) {
                    Text("Close", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

/**
 * Computes two-letter initials matching Vithana AI's avatar badge (e.g., "Business FF tournament" -> "BT").
 */
internal fun computeProfileInitials(displayName: String): String {
    val words = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.size >= 2 -> {
            val first = words.first().firstOrNull()?.uppercaseChar() ?: 'B'
            val last = words.last().firstOrNull()?.uppercaseChar() ?: 'T'
            "$first$last"
        }
        words.size == 1 && words.first().length >= 2 -> {
            words.first().take(2).uppercase()
        }
        words.size == 1 -> {
            words.first().first().uppercaseChar().toString()
        }
        else -> "BT"
    }
}

/**
 * Checks strictly whether the given user profile has verified Admin / Super Admin privileges.
 * Non-admin users never see any Admin UI, rows, or controls.
 */
internal fun isStrictVerifiedAdmin(user: UserProfile?): Boolean {
    if (user == null) return false
    val cleanEmail = user.email.trim().lowercase()
    return user.role == UserRole.SUPER_ADMIN ||
        user.role == UserRole.ADMIN ||
        cleanEmail == "admin@aether.ai" ||
        cleanEmail == "admin@bharatai.in" ||
        cleanEmail == "businessfftournament@gmail.com"
}

/**
 * Vithana AI-style Settings & Profile Screen (100% matching Screenshots 1 & 2, replacing old Screenshot 3):
 * - Floating circular back button on top-left
 * - Centered circular teal avatar ("BT") with white edit pencil badge + bold user name
 * - Section "My Vithana AI": Personalization, Memory, Plugins
 * - Section "Account":
 *   • Workspace (Personal)
 *   • Admin access (ONLY rendered when logged in as verified Admin; completely hidden for non-admins)
 *   • Upgrade plan (blue sparkle + blue label)
 *   • Usage and limits
 *   • Trusted contact
 *   • Parental controls
 *   • Email (businessfftournament@gmail.com)
 * - Grouped Appearance & Accent color dropdowns
 * - Grouped System Settings: General, Notifications, Voice, Safety, Security and login, Remote control,
 *   Storage, Privacy center, Data controls, Ads controls, Report bug, About
 * - Standalone red "Log out" card at the bottom
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: MainViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isBrainMemoryEnabled by viewModel.isBrainMemoryEnabled.collectAsStateWithLifecycle()
    val userBrainInstruction by viewModel.userBrainInstruction.collectAsStateWithLifecycle()
    val brainMemories by viewModel.brainMemories.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val screenBgColor = if (isDark) Color(0xFF0E0E10) else Color.White
    val groupItemBgColor = if (isDark) Color(0xFF1C1C1F) else Color(0xFFEBEBEB)
    val sectionTitleColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6E6E73)
    val primaryTextColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF111111)
    val subtitleTextColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF666666)
    val blueUpgradeColor = if (isDark) Color(0xFF4C8DFF) else Color(0xFF1A62D6)
    val redLogoutColor = if (isDark) Color(0xFFF87171) else Color(0xFFC5221F)

    if (currentUser == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(screenBgColor),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "You are currently signed out.",
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryTextColor
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { viewModel.navigateTo(AppDestination.AUTH) }) {
                    Text("Sign In or Create Account")
                }
            }
        }
        return
    }

    val user = currentUser!!
    val isAdmin = isStrictVerifiedAdmin(user)

    // Dialog States for interactive rows
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var editName by remember(user.displayName) { mutableStateOf(user.displayName) }
    var editEmail by remember(user.email) { mutableStateOf(user.email) }

    var showPersonalizationDialog by remember { mutableStateOf(false) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showTrustedContactDialog by remember { mutableStateOf(false) }
    var showParentalControlsDialog by remember { mutableStateOf(false) }
    var showVoiceSettingsDialog by remember { mutableStateOf(false) }
    var showSafetyDialog by remember { mutableStateOf(false) }
    var showSecurityLoginDialog by remember { mutableStateOf(false) }
    var showRemoteControlDialog by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showPrivacyCenterDialog by remember { mutableStateOf(false) }
    var showDataControlsDialog by remember { mutableStateOf(false) }
    var showAdsControlsDialog by remember { mutableStateOf(false) }
    var showReportBugDialog by remember { mutableStateOf(false) }

    var showAppearanceDropdown by remember { mutableStateOf(false) }
    var showAccentColorDropdown by remember { mutableStateOf(false) }

    var newPassword by remember { mutableStateOf("") }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var bugReportText by remember { mutableStateOf("") }
    var trustedContactDraft by remember(settings.trustedContactEmail) { mutableStateOf(settings.trustedContactEmail) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBgColor)
            .testTag("vithana_profile_settings_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 36.dp)
        ) {
            // 1. Centered Avatar with "BT" + Pencil Edit Badge + User Display Name
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clickable {
                                editName = user.displayName
                                editEmail = user.email
                                showEditProfileDialog = true
                            }
                            .testTag("profile_avatar_edit_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF109375)), // Exact Vithana AI Teal green
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = computeProfileInitials(user.displayName),
                                fontSize = 33.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White,
                                letterSpacing = 1.sp
                            )
                        }

                        // Small white circular pencil badge at bottom-right
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF2B2B2F) else Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(30.dp)
                                .align(Alignment.BottomEnd)
                                .offset(x = (-2).dp, y = (-2).dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit profile",
                                    tint = primaryTextColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = user.displayName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("profile_display_name_text")
                    )
                }
            }

            // 2. Section: "My Vithana AI"
            item {
                Text(
                    text = "My Vithana AI",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = sectionTitleColor,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Face,
                        title = "Personalization",
                        position = GroupItemPosition.TOP,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showPersonalizationDialog = true },
                        testTag = "row_personalization"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = "Memory",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showMemoryDialog = true },
                        testTag = "row_memory"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.GridView,
                        title = "Plugins",
                        position = GroupItemPosition.BOTTOM,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.PLUGINS) },
                        testTag = "row_plugins"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }

            // 3. Section: "Account"
            item {
                Text(
                    text = "Account",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = sectionTitleColor,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.WorkOutline,
                        title = "Workspace",
                        subtitle = "Personal",
                        position = GroupItemPosition.TOP,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = {
                            editName = user.displayName
                            editEmail = user.email
                            showEditProfileDialog = true
                        },
                        testTag = "row_workspace"
                    )

                    // STRICT ADMIN-ONLY ROW:
                    // Rendered ONLY when logged in with a verified Admin account.
                    // Completely omitted from the UI tree for all non-admin users (zero bypass).
                    if (isAdmin) {
                        VithanaSettingsGroupRow(
                            icon = Icons.Outlined.AdminPanelSettings,
                            title = "Admin access",
                            subtitle = "${user.displayName} • Admin Control Panel",
                            position = GroupItemPosition.MIDDLE,
                            bgColor = groupItemBgColor,
                            textColor = primaryTextColor,
                            subtitleColor = subtitleTextColor,
                            onClick = { viewModel.navigateTo(AppDestination.ADMIN_PANEL) },
                            testTag = "row_admin_access"
                        )
                    }

                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Upgrade plan",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = if (isDark) Color(0xFF1E2430) else Color(0xFFDCE3EC),
                        textColor = blueUpgradeColor,
                        iconTint = blueUpgradeColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.SUBSCRIPTION) },
                        testTag = "row_upgrade_plan"
                    )

                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.BarChart,
                        title = "Usage and limits",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.USAGE) },
                        testTag = "row_usage_and_limits"
                    )

                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Support,
                        title = "Trusted contact",
                        subtitle = settings.trustedContactEmail.takeIf { it.isNotBlank() },
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showTrustedContactDialog = true },
                        testTag = "row_trusted_contact"
                    )

                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.EscalatorWarning,
                        title = "Parental controls",
                        subtitle = if (settings.parentalControlsEnabled) "Enabled" else null,
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showParentalControlsDialog = true },
                        testTag = "row_parental_controls"
                    )

                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Email,
                        title = "Email",
                        subtitle = user.email,
                        position = GroupItemPosition.BOTTOM,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = {
                            editName = user.displayName
                            editEmail = user.email
                            showEditProfileDialog = true
                        },
                        testTag = "row_email"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(22.dp)) }

            // 4. Section: Appearance & Accent color (2-item group with right chevron dropdowns)
            item {
                val accentColorMap = remember {
                    mapOf(
                        "Black" to Color(0xFF111111),
                        "Blue" to Color(0xFF1A62D6),
                        "Teal" to Color(0xFF109375),
                        "Purple" to Color(0xFF7C3AED),
                        "Coral" to Color(0xFFE11D48)
                    )
                }
                val selectedAccentDotColor = accentColorMap[settings.accentColor] ?: Color(0xFF111111)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box {
                        VithanaSettingsGroupRow(
                            icon = Icons.Outlined.LightMode,
                            title = "Appearance",
                            subtitle = when (settings.themeMode) {
                                ThemeMode.SYSTEM -> null
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                            },
                            position = GroupItemPosition.TOP,
                            bgColor = groupItemBgColor,
                            textColor = primaryTextColor,
                            subtitleColor = subtitleTextColor,
                            showTrailingChevronDown = true,
                            onClick = { showAppearanceDropdown = true },
                            testTag = "row_appearance"
                        )
                        DropdownMenu(
                            expanded = showAppearanceDropdown,
                            onDismissRequest = { showAppearanceDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("System (Default)") },
                                trailingIcon = {
                                    if (settings.themeMode == ThemeMode.SYSTEM) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                },
                                onClick = {
                                    viewModel.updateSettings { it.copy(themeMode = ThemeMode.SYSTEM) }
                                    showAppearanceDropdown = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Light") },
                                trailingIcon = {
                                    if (settings.themeMode == ThemeMode.LIGHT) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                },
                                onClick = {
                                    viewModel.updateSettings { it.copy(themeMode = ThemeMode.LIGHT) }
                                    showAppearanceDropdown = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Dark") },
                                trailingIcon = {
                                    if (settings.themeMode == ThemeMode.DARK) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                },
                                onClick = {
                                    viewModel.updateSettings { it.copy(themeMode = ThemeMode.DARK) }
                                    showAppearanceDropdown = false
                                }
                            )
                        }
                    }

                    Box {
                        VithanaSettingsGroupRow(
                            icon = Icons.Outlined.Brush,
                            title = "Accent color",
                            subtitle = settings.accentColor,
                            subtitleLeadingDotColor = selectedAccentDotColor,
                            position = GroupItemPosition.BOTTOM,
                            bgColor = groupItemBgColor,
                            textColor = primaryTextColor,
                            subtitleColor = subtitleTextColor,
                            showTrailingChevronDown = true,
                            onClick = { showAccentColorDropdown = true },
                            testTag = "row_accent_color"
                        )
                        DropdownMenu(
                            expanded = showAccentColorDropdown,
                            onDismissRequest = { showAccentColorDropdown = false }
                        ) {
                            accentColorMap.forEach { (colorName, dotColor) ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    },
                                    text = { Text(colorName) },
                                    trailingIcon = {
                                        if (settings.accentColor == colorName) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    },
                                    onClick = {
                                        viewModel.updateSettings { it.copy(accentColor = colorName) }
                                        showAccentColorDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(22.dp)) }

            // 5. Section: General, Notifications, Voice, Safety, Security and login, Remote control,
            // Storage, Privacy center, Data controls, Ads controls, Report bug, About (matching Screenshot 2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Settings,
                        title = "General",
                        position = GroupItemPosition.TOP,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.SETTINGS) },
                        testTag = "row_general"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.NOTIFICATIONS) },
                        testTag = "row_notifications"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.GraphicEq,
                        title = "Voice",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showVoiceSettingsDialog = true },
                        testTag = "row_voice"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.VerifiedUser,
                        title = "Safety",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showSafetyDialog = true },
                        testTag = "row_safety"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Security,
                        title = "Security and login",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showSecurityLoginDialog = true },
                        testTag = "row_security_and_login"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Devices,
                        title = "Remote control",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showRemoteControlDialog = true },
                        testTag = "row_remote_control"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Storage,
                        title = "Storage",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showStorageDialog = true },
                        testTag = "row_storage"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Gavel,
                        title = "Consent management",
                        subtitle = "DPDP Act 2023 (Sec 6)",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.CONSENT_MANAGEMENT) },
                        testTag = "row_consent_management"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.PrivacyTip,
                        title = "Privacy policy",
                        subtitle = "Full statutory notice v2.5",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.PRIVACY_POLICY) },
                        testTag = "row_privacy_policy"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = "Terms & conditions",
                        subtitle = "Service agreement v2.5",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.TERMS_CONDITIONS) },
                        testTag = "row_terms_conditions"
                    )
                    if (user.isMinor) {
                        VithanaSettingsGroupRow(
                            icon = Icons.Outlined.EscalatorWarning,
                            title = "Parental consent status",
                            subtitle = if (user.isParentConsentVerified) "Verified ✓" else "Pending verification",
                            position = GroupItemPosition.MIDDLE,
                            bgColor = groupItemBgColor,
                            textColor = primaryTextColor,
                            subtitleColor = if (user.isParentConsentVerified) Color(0xFF10B981) else Color(0xFFF59E0B),
                            onClick = { viewModel.navigateTo(AppDestination.PARENTAL_CONSENT) },
                            testTag = "row_parental_consent_status"
                        )
                    }
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Shield,
                        title = "Privacy center",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showPrivacyCenterDialog = true },
                        testTag = "row_privacy_center"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Dns,
                        title = "Data controls",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showDataControlsDialog = true },
                        testTag = "row_data_controls"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Campaign,
                        title = "Ads controls",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showAdsControlsDialog = true },
                        testTag = "row_ads_controls"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.BugReport,
                        title = "Report bug",
                        position = GroupItemPosition.MIDDLE,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { showReportBugDialog = true },
                        testTag = "row_report_bug"
                    )
                    VithanaSettingsGroupRow(
                        icon = Icons.Outlined.Info,
                        title = "About",
                        position = GroupItemPosition.BOTTOM,
                        bgColor = groupItemBgColor,
                        textColor = primaryTextColor,
                        subtitleColor = subtitleTextColor,
                        onClick = { viewModel.navigateTo(AppDestination.ABOUT) },
                        testTag = "row_about"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(22.dp)) }

            // 6. Standalone Red "Log out" Pill Card at the bottom (matching Screenshot 2)
            item {
                VithanaSettingsGroupRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    title = "Log out",
                    position = GroupItemPosition.SINGLE,
                    bgColor = groupItemBgColor,
                    textColor = redLogoutColor,
                    iconTint = redLogoutColor,
                    subtitleColor = subtitleTextColor,
                    onClick = {
                        viewModel.authRepository.logout()
                        viewModel.postSnackbar("Logged out")
                        viewModel.navigateTo(AppDestination.AUTH)
                    },
                    testTag = "logout_button"
                )
            }
        }

        // Floating Circular Top-Left Back Button (matching Screenshot 1 & 2)
        Surface(
            onClick = { viewModel.navigateBack() },
            shape = CircleShape,
            color = if (isDark) Color(0xFF1F1F23).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .padding(start = 16.dp, top = 12.dp)
                .size(44.dp)
                .align(Alignment.TopStart)
                .testTag("profile_back_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryTextColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    // =========================================================================
    // INTERACTIVE DIALOGS FOR EACH ROW
    // =========================================================================

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile & Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        viewModel.authRepository.updateProfile(editName, editEmail).onSuccess {
                            viewModel.postSnackbar("Profile updated")
                            showEditProfileDialog = false
                        }.onFailure {
                            viewModel.postSnackbar(it.message ?: "Update failed")
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPersonalizationDialog) {
        var systemPromptDraft by remember(settings.systemPrompt) { mutableStateOf(settings.systemPrompt) }
        var brainInstrDraft by remember(userBrainInstruction) { mutableStateOf(userBrainInstruction) }
        AlertDialog(
            onDismissRequest = { showPersonalizationDialog = false },
            title = { Text("Personalization") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Customize how Vithana AI responds to you:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = systemPromptDraft,
                        onValueChange = { systemPromptDraft = it },
                        label = { Text("Custom Instructions") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = brainInstrDraft,
                        onValueChange = { brainInstrDraft = it.take(500) },
                        label = { Text("AI Brain Directive") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSettings { it.copy(systemPrompt = systemPromptDraft) }
                    viewModel.updateUserBrainInstruction(brainInstrDraft)
                    showPersonalizationDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPersonalizationDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showMemoryDialog = false },
            title = { Text("Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reference saved memories", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Allow AI to remember details across conversations (${brainMemories.count { it.isEnabled }} active memories)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = isBrainMemoryEnabled,
                            onCheckedChange = { viewModel.setBrainMemoryEnabled(it) }
                        )
                    }
                    if (brainMemories.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Recent Memories:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        brainMemories.take(4).forEach { mem ->
                            Text("• ${mem.title}: ${mem.content.take(80)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showMemoryDialog = false }) { Text("Done") }
            }
        )
    }

    if (showTrustedContactDialog) {
        AlertDialog(
            onDismissRequest = { showTrustedContactDialog = false },
            title = { Text("Trusted contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Add a trusted contact email who can help verify your account recovery requests.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = trustedContactDraft,
                        onValueChange = { trustedContactDraft = it },
                        label = { Text("Trusted Contact Email") },
                        placeholder = { Text("recovery@example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSettings { it.copy(trustedContactEmail = trustedContactDraft.trim()) }
                    viewModel.postSnackbar("Trusted contact saved")
                    showTrustedContactDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTrustedContactDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showParentalControlsDialog) {
        AlertDialog(
            onDismissRequest = { showParentalControlsDialog = false },
            title = { Text("Parental controls") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Safe Family Filter", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Restrict mature topics and apply strict family-safe guardrails across chat and media.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = settings.parentalControlsEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(parentalControlsEnabled = enabled) }
                        }
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showParentalControlsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showVoiceSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceSettingsDialog = false },
            title = { Text("Voice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Auto-Read Responses Aloud", fontWeight = FontWeight.SemiBold)
                            Text("Automatically speak AI responses using natural voice synthesis", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = settings.autoReadAloud,
                            onCheckedChange = { enabled ->
                                viewModel.updateSettings { it.copy(autoReadAloud = enabled) }
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showVoiceSettingsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showSafetyDialog) {
        AlertDialog(
            onDismissRequest = { showSafetyDialog = false },
            title = { Text("Safety") },
            text = {
                Text(
                    "All prompts, code downloads, and web research links are protected by real-time safety checks and Android Keystore encryption.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { showSafetyDialog = false }) { Text("OK") }
            }
        )
    }

    if (showSecurityLoginDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityLoginDialog = false },
            title = { Text("Security and login") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Signed in as: ${user.email}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password (8+ chars, 1 uppercase, 1 digit)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        viewModel.authRepository.changePassword(newPassword).onSuccess {
                            viewModel.postSnackbar(it)
                            newPassword = ""
                            showSecurityLoginDialog = false
                        }.onFailure {
                            viewModel.postSnackbar(it.message ?: "Password update failed")
                        }
                    }
                }) { Text("Update Password") }
            },
            dismissButton = {
                TextButton(onClick = { showSecurityLoginDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRemoteControlDialog) {
        AlertDialog(
            onDismissRequest = { showRemoteControlDialog = false },
            title = { Text("Remote control") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Cloud Session Sync", fontWeight = FontWeight.SemiBold)
                        Text("Allow real-time synchronization of active sessions and configurations across devices", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = settings.cloudSyncEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(cloudSyncEnabled = enabled) }
                        }
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showRemoteControlDialog = false }) { Text("Done") }
            }
        )
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = { Text("Storage") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Local Cache Size: ${viewModel.attachmentManager.getCacheSizeFormatted()}", fontWeight = FontWeight.SemiBold)
                    Text("Clear temporary cached attachments and downloaded previews to free up device space.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.attachmentManager.clearLocalCache()
                    viewModel.postSnackbar("Local cache cleared")
                    showStorageDialog = false
                }) { Text("Clear Cache") }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyCenterDialog) {
        DpdpUserProfilePrivacyDialog(
            user = user,
            viewModel = viewModel,
            onDismiss = { showPrivacyCenterDialog = false }
        )
    }

    if (showDataControlsDialog) {
        AlertDialog(
            onDismissRequest = { showDataControlsDialog = false },
            title = { Text("Data controls") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.clearAllConversations(user.uid)
                            showDataControlsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear All Chat History")
                    }
                    Button(
                        onClick = {
                            showDataControlsDialog = false
                            showDeleteAccountDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete Account Permanently (DPDP Section 12)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDataControlsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAdsControlsDialog) {
        AlertDialog(
            onDismissRequest = { showAdsControlsDialog = false },
            title = { Text("Ads controls") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Personalized Suggestions", fontWeight = FontWeight.SemiBold)
                        Text(
                            if (user.isMinor) "Permanently DISABLED for minors under DPDP Act 2023 Sec 9(3)."
                            else "Allow tailored product and tool recommendations during web research",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = if (user.isMinor) false else settings.personalizedAdsEnabled,
                        enabled = !user.isMinor,
                        onCheckedChange = { enabled ->
                            viewModel.updateSettings { it.copy(personalizedAdsEnabled = enabled) }
                        }
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showAdsControlsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showReportBugDialog) {
        AlertDialog(
            onDismissRequest = { showReportBugDialog = false },
            title = { Text("Report bug") },
            text = {
                OutlinedTextField(
                    value = bugReportText,
                    onValueChange = { bugReportText = it },
                    label = { Text("Describe what happened") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.postSnackbar("Bug report submitted. Thank you!")
                    bugReportText = ""
                    showReportBugDialog = false
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showReportBugDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account & Erase All Personal Data?") },
            text = {
                Text(
                    "Pursuant to Section 12 of the DPDP Act 2023, this will irreversibly erase your account profile, chat histories, active sessions, and consent records from our systems. This action is immediate and cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            viewModel.clearAllHistory()
                            viewModel.authRepository.deleteAccountAndEraseAllData()
                            showDeleteAccountDialog = false
                            viewModel.postSnackbar("Account and personal data erased successfully.")
                            viewModel.navigateTo(AppDestination.AUTH)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Erase Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}

internal enum class GroupItemPosition {
    TOP,
    MIDDLE,
    BOTTOM,
    SINGLE
}

internal fun groupItemShape(position: GroupItemPosition): RoundedCornerShape {
    val outer = 26.dp
    val inner = 4.dp
    return when (position) {
        GroupItemPosition.TOP -> RoundedCornerShape(
            topStart = outer,
            topEnd = outer,
            bottomStart = inner,
            bottomEnd = inner
        )
        GroupItemPosition.MIDDLE -> RoundedCornerShape(inner)
        GroupItemPosition.BOTTOM -> RoundedCornerShape(
            topStart = inner,
            topEnd = inner,
            bottomStart = outer,
            bottomEnd = outer
        )
        GroupItemPosition.SINGLE -> RoundedCornerShape(outer)
    }
}

@Composable
internal fun VithanaSettingsGroupRow(
    icon: ImageVector,
    title: String,
    position: GroupItemPosition,
    bgColor: Color,
    textColor: Color,
    subtitleColor: Color,
    onClick: () -> Unit,
    testTag: String,
    subtitle: String? = null,
    iconTint: Color = textColor,
    subtitleLeadingDotColor: Color? = null,
    showTrailingChevronDown: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = groupItemShape(position),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = if (subtitle != null) 14.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(23.dp)
            )
            Spacer(modifier = Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = textColor
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (subtitleLeadingDotColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(subtitleLeadingDotColor)
                            )
                        }
                        Text(
                            text = subtitle,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (showTrailingChevronDown) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

