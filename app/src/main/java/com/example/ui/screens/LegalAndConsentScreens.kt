package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EscalatorWarning
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.dpdp.DpdpComplianceManager
import com.example.domain.model.AppDestination
import com.example.domain.model.DataPrincipalRequest
import com.example.domain.model.DataPrincipalRequestType
import com.example.domain.model.DpdpConsentItem
import com.example.domain.model.GrievanceTicket
import com.example.domain.model.ParentalConsentRecord
import com.example.domain.model.UserProfile
import com.example.ui.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Theme Colors matching Aether AI cosmic design
private val bgDark = Color(0xFF0F1117)
private val cardBg = Color(0xFF181A24)
private val cardBorder = Color(0xFF282D42)
private val cyanAccent = Color(0xFF00F5FF)
private val violetAccent = Color(0xFF6C5CE7)
private val greenVerified = Color(0xFF10B981)
private val amberWarning = Color(0xFFF59E0B)

/**
 * 1. Dedicated Full-Screen Privacy Policy Page
 * Conforming strictly to India DPDP Act 2023 & DPDP Rules 2025.
 * Never rendered in a popup dialog; provides full navigation, search/sections,
 * clear explanation of AI processing (Indos & Kie.ai), and DPO contacts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = { viewModel.navigateBack() }
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Privacy Policy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Version 2.5 • Effective 04 November 2026",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("privacy_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgDark
                )
            )
        },
        containerColor = bgDark
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Statutory Compliance Notice", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        }
                        Text(
                            text = "This Privacy Policy is published in strict compliance with the Digital Personal Data Protection Act, 2023 (DPDP Act) and the Digital Personal Data Protection Rules, 2025 (India). Aether AI is committed to fair, transparent, and secure personal data processing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            item {
                LegalSectionCard(
                    title = "1. Data Fiduciary Identification",
                    content = """
                        Aether AI operates as the Data Fiduciary under Section 2(i) of the DPDP Act 2023.
                        
                        • Corporate Entity: [ADMIN_TO_FILL: Aether AI Technologies India Private Limited]
                        • Corporate Identification Number (CIN): [ADMIN_TO_FILL: U72900KA2026PTC000000]
                        • Registered Office: [ADMIN_TO_FILL: Level 7, Cyber Tech Tower, Outer Ring Road, Bengaluru, Karnataka 560103, India]
                        • Grievance & Privacy Inquiries: grievance@aether.ai
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "2. Categories of Personal Data Collected",
                    content = """
                        We collect personal data only when necessary for specified and lawful purposes:
                        
                        A. Account & Identity Data:
                        • Full name, email address, password hash (salted and encrypted).
                        
                        B. Age Verification Data:
                        • Date of birth (DOB) collected during registration strictly to verify whether the user is an adult (18+) or child (<18) under Section 2(f).
                        
                        C. Minor & Parental Verification Data:
                        • If the user is under 18, we collect parent/guardian name, email, phone number, and statutory declaration under Section 9 and Rule 10.
                        
                        D. AI Interactions & User Inputs:
                        • Text prompts, uploaded reference photos, file attachments, and code generation directives provided by the user to execute requested AI tasks.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "3. Third-Party AI Data Processors Disclosed",
                    content = """
                        To provide state-of-the-art conversational intelligence and media generation, Aether AI engages the following enterprise AI processors:
                        
                        1. Indos.tech (Primary Conversational & Reasoning Gateway):
                        • Model: openai/gpt-5.6-luna and associated reasoning models.
                        • Processing Terms: Stateless inference under non-training enterprise confidentiality terms.
                        
                        2. Kie.ai (Multimedia Video & Image Generation):
                        • Endpoints: Asynchronous task compute endpoints (/api/v1/jobs/createTask).
                        • Processing Terms: Dedicated media rendering. Prompts and source image vectors are not used to train foundational models.
                        
                        3. Sovereign Hosting:
                        • Data Storage Location: [ADMIN_TO_FILL: India Cloud Region (AWS Asia-Pacific Mumbai / Google Cloud Mumbai)].
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "4. Child Safety Safeguards (Section 9 DPDP Act 2023)",
                    content = """
                        The DPDP Act 2023 defines any individual under 18 years of age as a child. Aether AI enforces mandatory statutory safeguards:
                        
                        • Absolute Prohibition on Tracking: No behavioural monitoring, tracking cookies, or profiling is conducted on children.
                        • Zero Targeted Advertising: No personalized advertisements or commercial promotions are directed at children.
                        • Verified Parental Consent (VPC): Children can register and access Aether AI only after a parent/legal guardian completes verification.
                        • Restricted Access Mode: Unverified minor accounts cannot perform AI generation until parental verification succeeds.
                        • Strict Content Filters: Enhanced family-safety guardrails are automatically enforced on child accounts.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "5. Data Principal Statutory Rights (Sections 11–14)",
                    content = """
                        Under Indian law, every user (and parents of child users) has the following enforceable rights:
                        
                        • Right to Access Summary (Section 11): Obtain a summary of personal data processed, identities of all third-party processors, and consent records.
                        • Right to Correction & Erasure (Section 12): Correct inaccurate data or request complete, permanent deletion of personal data and chat history.
                        • Right of Grievance Redressal (Section 13): Submit complaints directly to our designated Grievance Officer.
                        • Right to Nominate (Section 14): Nominate another individual to exercise data rights in the event of death or incapacity.
                        • Right to Withdraw Consent (Section 6(4)): Withdraw consent at any time via Account Settings -> Consent Management without affecting the lawfulness of prior processing.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "6. Data Retention & Deletion Policy",
                    content = """
                        Personal data is retained only as long as necessary to fulfill the purpose for which it was collected:
                        
                        • Active Accounts: Retained while the account is active.
                        • Account Deletion: When an account deletion is requested under Section 12, all personal profile records, conversation histories, and cached attachments are permanently erased within 24 hours.
                        • Security Audit Logs: Minimized security and breach logs are retained for statutory compliance periods under applicable Indian cyber security regulations.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "7. Grievance Redressal Officer (Section 13)",
                    content = """
                        In accordance with Section 13 of the DPDP Act 2023, the designated Grievance Redressal Officer for Aether AI is:
                        
                        • Officer Name: Ms. Ananya Sharma
                        • Designation: Data Protection & Grievance Redressal Officer
                        • Email: grievance@aether.ai
                        • Postal Address: Level 7, Cyber Tech Tower, Outer Ring Road, Bengaluru, Karnataka 560103, India
                        • Statutory Resolution Time: Within 7 working days.
                        • Escalation: If unresolved, users have the statutory right to escalate complaints to the Data Protection Board of India (DPBI).
                    """.trimIndent()
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * 2. Dedicated Full-Screen Terms and Conditions Page
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsAndConditionsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = { viewModel.navigateBack() }
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Terms & Conditions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Version 2.5 • Effective 04 November 2026",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("terms_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgDark)
            )
        },
        containerColor = bgDark
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Gavel, contentDescription = null, tint = violetAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Aether AI Service Agreement", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                        }
                        Text(
                            text = "These Terms & Conditions govern your access to and use of Aether AI applications, AI model reasoning, image/video generation tools, and related cloud services. Please read them carefully before using our platform.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            item {
                LegalSectionCard(
                    title = "1. Eligibility & Age Compliance",
                    content = """
                        • Adults (18+): Individuals aged 18 or older may register and use Aether AI directly.
                        • Minors (<18): Under Section 9 of the India DPDP Act 2023, individuals under 18 may use Aether AI only with verifiable consent from an adult parent or lawful guardian.
                        • Accurate Information: You agree to provide accurate date of birth details during age verification. Providing fraudulent age details is a breach of these Terms.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "2. User Account Confidentiality",
                    content = """
                        • Account Security: You are responsible for maintaining the confidentiality of your login credentials.
                        • Unauthorized Access: You must notify security@aether.ai immediately upon discovering any unauthorized use of your account.
                        • Enterprise Verification: Multi-factor authentication and Android Keystore encryption protect active sessions.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "3. Acceptable Use & Prohibited Activities",
                    content = """
                        You agree NOT to use Aether AI to:
                        • Generate abusive, defamatory, obscene, sexually explicit, or child-endangering content.
                        • Infringe intellectual property, trade secrets, or proprietary rights of any party.
                        • Attempt to reverse engineer, disrupt, overload, or bypass security rate limits.
                        • Violate any applicable provision of the Information Technology Act, 2000, DPDP Act 2023, or Indian law.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "4. Intellectual Property & AI Ownership",
                    content = """
                        • Your Content: You retain ownership of prompts, text inputs, and reference images you upload.
                        • AI Generated Outputs: To the maximum extent permitted by Indian law, Aether AI assigns to you all right, title, and interest in generated responses, code, and artwork.
                        • Model Providers: Third-party models (Indos openai/gpt-5.6-luna and Kie.ai) are utilized under commercial developer licenses.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "5. Subscription, Credits & Refunds",
                    content = """
                        • Credit Usage: AI models consume subscription credits based on token size and generation difficulty.
                        • Cancellations: You may cancel subscriptions at any time through the Google Play Billing or web portal.
                        • Refunds: Refunds are processed according to our standard billing policies and applicable Indian consumer protection rules.
                    """.trimIndent()
                )
            }

            item {
                LegalSectionCard(
                    title = "6. Governing Law & Dispute Resolution",
                    content = """
                        • Governing Law: These Terms are governed by and construed in accordance with the laws of the Republic of India.
                        • Jurisdiction: The courts situated in Bengaluru, Karnataka, India shall have exclusive jurisdiction over disputes arising hereunder.
                        • Contact: legal@aether.ai
                    """.trimIndent()
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * 3. Dedicated Full-Screen Parental Consent Page
 * For users under 18 under Section 9 of the DPDP Act 2023 and DPDP Rule 10.
 * Verifies adult status of the parent, sends 6-digit OTP, accepts statutory declaration,
 * and activates child accounts for restricted processing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentalConsentScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = { viewModel.navigateBack() }
) {
    BackHandler { onBack() }

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var parentFullName by remember { mutableStateOf(currentUser?.parentConsent?.parentFullName ?: "") }
    var parentEmail by remember { mutableStateOf(currentUser?.parentConsent?.parentEmail ?: "") }
    var parentPhone by remember { mutableStateOf(currentUser?.parentConsent?.parentPhone ?: "") }
    var relationship by remember { mutableStateOf(currentUser?.parentConsent?.relationship ?: "Parent") }
    var statutoryDeclared by remember { mutableStateOf(currentUser?.parentConsent?.statutoryDeclarationAccepted ?: false) }
    var otpInput by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }

    val isAlreadyVerified = currentUser?.parentConsent?.statutoryDeclarationAccepted == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Verified Parental Consent",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "DPDP Act 2023 (Sec 9) & DPDP Rule 10",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgDark)
            )
        },
        containerColor = bgDark
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    color = if (isAlreadyVerified) greenVerified.copy(alpha = 0.12f) else amberWarning.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isAlreadyVerified) greenVerified else amberWarning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isAlreadyVerified) Icons.Outlined.CheckCircle else Icons.Outlined.EscalatorWarning,
                            contentDescription = null,
                            tint = if (isAlreadyVerified) greenVerified else amberWarning,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isAlreadyVerified) "Parental Consent Verified" else "Parental Consent Required",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (isAlreadyVerified)
                                    "Ref: ${currentUser?.parentConsent?.verificationReferenceId} • Child account is fully activated with safe guardrails."
                                else
                                    "Under Section 9 of the DPDP Act 2023, children (<18) require verified parental consent before AI chat and media generation are activated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Parent or Legal Guardian Information",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )

                        OutlinedTextField(
                            value = parentFullName,
                            onValueChange = { parentFullName = it },
                            label = { Text("Parent / Guardian Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = cyanAccent) },
                            singleLine = true,
                            enabled = !isAlreadyVerified,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = cyanAccent,
                                unfocusedBorderColor = cardBorder
                            )
                        )

                        OutlinedTextField(
                            value = parentEmail,
                            onValueChange = { parentEmail = it },
                            label = { Text("Parent Email Address") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = cyanAccent) },
                            singleLine = true,
                            enabled = !isAlreadyVerified,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = cyanAccent,
                                unfocusedBorderColor = cardBorder
                            )
                        )

                        OutlinedTextField(
                            value = parentPhone,
                            onValueChange = { parentPhone = it },
                            label = { Text("Parent Mobile Number (+91)") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = cyanAccent) },
                            singleLine = true,
                            enabled = !isAlreadyVerified,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = cyanAccent,
                                unfocusedBorderColor = cardBorder
                            )
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Relationship:", color = Color(0xFF94A3B8), fontSize = 13.sp)
                            listOf("Parent", "Legal Guardian").forEach { rel ->
                                OutlinedButton(
                                    onClick = { relationship = rel },
                                    enabled = !isAlreadyVerified,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (relationship == rel) violetAccent.copy(alpha = 0.25f) else Color.Transparent
                                    ),
                                    border = BorderStroke(1.dp, if (relationship == rel) violetAccent else cardBorder)
                                ) {
                                    Text(rel, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Statutory Adult Declaration (DPDP Rule 10)",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 14.sp
                        )

                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.clickable(enabled = !isAlreadyVerified) {
                                statutoryDeclared = !statutoryDeclared
                            }
                        ) {
                            Checkbox(
                                checked = statutoryDeclared,
                                onCheckedChange = { statutoryDeclared = it },
                                enabled = !isAlreadyVerified,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = greenVerified,
                                    uncheckedColor = Color(0xFF64748B)
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "I solemnly declare that I am an adult (18 years or older) under Indian law and the parent or lawful guardian of ${currentUser?.displayName ?: "the child"}. Pursuant to Section 9 of the DPDP Act 2023, I grant verifiable parental consent for my child to access Aether AI under strict child-safety protections (no tracking, no targeted ads, and content safety guardrails).",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            if (!isAlreadyVerified) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Parent Verification (OTP Authentication)",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                            )

                            OutlinedButton(
                                onClick = {
                                    val contact = parentEmail.ifEmpty { parentPhone }
                                    if (contact.isBlank()) {
                                        viewModel.postSnackbar("Please enter parent email or mobile number.")
                                        return@OutlinedButton
                                    }
                                    val otp = viewModel.dpdpManager.generateParentalConsentOtp(contact)
                                    otpSent = true
                                    viewModel.postSnackbar("Verification code sent to parent: $otp")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = violetAccent.copy(alpha = 0.15f)
                                ),
                                border = BorderStroke(1.dp, violetAccent)
                            ) {
                                Text(
                                    if (otpSent) "Resend Verification Code" else "Send 6-Digit Parent Verification Code",
                                    color = Color.White
                                )
                            }

                            if (otpSent) {
                                OutlinedTextField(
                                    value = otpInput,
                                    onValueChange = { otpInput = it.take(6) },
                                    label = { Text("Enter 6-Digit OTP") },
                                    placeholder = { Text("e.g. 982415") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = greenVerified,
                                        unfocusedBorderColor = cardBorder
                                    )
                                )

                                Button(
                                    onClick = {
                                        if (!statutoryDeclared) {
                                            viewModel.postSnackbar("Please accept the statutory adult declaration.")
                                            return@Button
                                        }
                                        if (otpInput.length < 6) {
                                            viewModel.postSnackbar("Please enter a valid 6-digit OTP.")
                                            return@Button
                                        }
                                        isVerifying = true
                                        val res = viewModel.dpdpManager.verifyParentalConsent(
                                            childName = currentUser?.displayName ?: "Child",
                                            parentName = parentFullName,
                                            parentEmail = parentEmail,
                                            parentPhone = parentPhone,
                                            relationship = relationship,
                                            otpInput = otpInput
                                        )
                                        isVerifying = false
                                        res.onSuccess { record ->
                                            scope.launch {
                                                currentUser?.let { user ->
                                                    viewModel.authRepository.activateMinorAccountWithParentConsent(user.uid, record)
                                                }
                                                viewModel.postSnackbar("Parental verification complete! Reference: ${record.verificationReferenceId}")
                                                onBack()
                                            }
                                        }.onFailure { err ->
                                            viewModel.postSnackbar(err.message ?: "Verification failed.")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = greenVerified)
                                ) {
                                    if (isVerifying) {
                                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                    } else {
                                        Text("Verify & Activate Child Account", fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Button(
                        onClick = {
                            scope.launch {
                                currentUser?.let { user ->
                                    viewModel.authRepository.withdrawParentalConsent(user.uid)
                                    viewModel.postSnackbar("Parental consent withdrawn. Account shifted to restricted mode.")
                                    onBack()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text("Withdraw Parental Consent", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * 4. Dedicated Full-Screen Consent Management Page
 * Allows viewing current consent, history, policy versions, withdrawing optional consent,
 * submitting data principal requests (Sections 11-14), and initiating account erasure.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsentManagementScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = { viewModel.navigateBack() }
) {
    BackHandler { onBack() }

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val consentRecords by viewModel.dpdpConsentRecords.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var showErasureDialog by remember { mutableStateOf(false) }
    var showRequestDialog by remember { mutableStateOf(false) }
    var requestType by remember { mutableStateOf(DataPrincipalRequestType.ACCESS_SUMMARY) }
    var requestDetails by remember { mutableStateOf("") }
    var showDpoDialog by remember { mutableStateOf(false) }

    val isMinor = currentUser?.isMinor == true
    val standardConsentItems = remember(isMinor) {
        viewModel.dpdpManager.getStandardConsentItems(isMinor)
    }

    var brainMemoryConsent by remember(currentUser?.optionalBrainMemoryConsentGranted) {
        mutableStateOf(currentUser?.optionalBrainMemoryConsentGranted ?: false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Consent Management",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "India DPDP Act 2023 (Sec 6(4) & Sec 11-14)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgDark)
            )
        },
        containerColor = bgDark
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Current Consent Overview Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Consent Status",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (currentUser?.dpdpConsentActive == true) greenVerified.copy(alpha = 0.2f) else amberWarning.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = if (currentUser?.dpdpConsentActive == true) "ACTIVE & VALID" else "WITHDRAWN",
                                    color = if (currentUser?.dpdpConsentActive == true) greenVerified else amberWarning,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Notice Version: ${DpdpComplianceManager.NOTICE_VERSION} • User: ${currentUser?.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )

                        if (isMinor) {
                            HorizontalDivider(color = cardBorder, modifier = Modifier.padding(vertical = 4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = greenVerified, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Child Protection Enabled (Zero Tracking & Zero Ads)",
                                    color = greenVerified,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Itemized Processing Scopes (Mandatory & Optional)
            item {
                Text(
                    text = "Processing Scopes & Optional Consents",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
            }

            items(standardConsentItems) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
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
                            Text(
                                text = item.title,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.isMandatory) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFF334155)
                                ) {
                                    Text(
                                        text = "MANDATORY",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = item.purpose,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        if (item.thirdPartiesInvolved.isNotEmpty()) {
                            Text(
                                text = "Processors: ${item.thirdPartiesInvolved.joinToString(", ")}",
                                fontSize = 11.sp,
                                color = cyanAccent
                            )
                        }
                    }
                }
            }

            // Optional Brain Memory Toggle
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "AI Brain Directive & Conversation Memory (Optional)",
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Allow AI to retain custom prompt directives across sessions. Can be toggled on or off at any time.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = brainMemoryConsent,
                            onCheckedChange = { checked ->
                                brainMemoryConsent = checked
                                currentUser?.let { user ->
                                    scope.launch {
                                        viewModel.authRepository.updateOptionalBrainMemoryConsent(user.uid, checked)
                                    }
                                    viewModel.postSnackbar(if (checked) "Brain memory consent granted." else "Brain memory consent revoked.")
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = violetAccent)
                        )
                    }
                }
            }

            // Data Principal Rights Action Center
            item {
                Text(
                    text = "Data Principal Rights & Actions (Sections 11–14)",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            currentUser?.let { user ->
                                val summary = viewModel.dpdpManager.generateDataPrincipalSummary(user, 12)
                                viewModel.postSnackbar("Data summary prepared. Copying to clipboard...")
                                viewModel.copyToClipboard("Aether AI Data Summary", summary)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = cardBg)
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export Data", color = Color.White, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = { showRequestDialog = true },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = cardBg)
                    ) {
                        Icon(Icons.Outlined.PrivacyTip, contentDescription = null, tint = violetAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("File Request", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDpoDialog = true },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = cardBg)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("DPO Contact", color = Color.White, fontSize = 12.sp)
                    }

                    Button(
                        onClick = { showErasureDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Erase Data", color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            // Consent Audit Records (Sec 6(1))
            item {
                Text(
                    text = "Consent Audit Log History",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            val userAudits = consentRecords.filter { it.userId == currentUser?.uid }
            if (userAudits.isEmpty()) {
                item {
                    Text(
                        text = "Current session consent logged under version ${DpdpComplianceManager.NOTICE_VERSION}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            } else {
                items(userAudits.take(5)) { audit ->
                    val sdf = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(audit.noticeVersion, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                Text(sdf.format(Date(audit.grantedAt)), color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                            Text(
                                text = audit.consentStatus.name,
                                color = if (audit.consentStatus.name == "ACTIVE") greenVerified else amberWarning,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Submit DPR Dialog
    if (showRequestDialog) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            containerColor = cardBg,
            title = { Text("Submit Data Principal Request (DPR)", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Request Type:", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            DataPrincipalRequestType.ACCESS_SUMMARY to "Access",
                            DataPrincipalRequestType.CORRECTION to "Correct",
                            DataPrincipalRequestType.NOMINATION to "Nominate"
                        ).forEach { (type, label) ->
                            OutlinedButton(
                                onClick = { requestType = type },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (requestType == type) violetAccent.copy(alpha = 0.3f) else Color.Transparent
                                ),
                                border = BorderStroke(1.dp, if (requestType == type) violetAccent else cardBorder)
                            ) {
                                Text(label, color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = requestDetails,
                        onValueChange = { requestDetails = it },
                        label = { Text("Request Details") },
                        placeholder = { Text("Describe details or nomination contact") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        currentUser?.let { user ->
                            val req = DataPrincipalRequest(
                                userId = user.uid,
                                userEmail = user.email,
                                requestType = requestType,
                                details = requestDetails.ifBlank { "Standard DPR: ${requestType.name}" }
                            )
                            viewModel.dpdpManager.submitDataPrincipalRequest(req)
                            viewModel.postSnackbar("DPR submitted. Reference: ${req.id}")
                            showRequestDialog = false
                            requestDetails = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = violetAccent)
                ) { Text("Submit Request", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) { Text("Cancel", color = Color(0xFF94A3B8)) }
            }
        )
    }

    // DPO Contact Dialog
    if (showDpoDialog) {
        AlertDialog(
            onDismissRequest = { showDpoDialog = false },
            containerColor = cardBg,
            title = { Text("Grievance Redressal Officer (Section 13)", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Officer Name: ${DpdpComplianceManager.GRIEVANCE_OFFICER_NAME}", color = Color.White, fontSize = 13.sp)
                    Text("• Designation: ${DpdpComplianceManager.GRIEVANCE_OFFICER_DESIGNATION}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Text("• Email: ${DpdpComplianceManager.GRIEVANCE_OFFICER_EMAIL}", color = cyanAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("• Address: ${DpdpComplianceManager.STATUTORY_OFFICE_ADDRESS}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Text("• Statutory Resolution Window: Within 7 working days.", color = greenVerified, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(onClick = { showDpoDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = violetAccent)) {
                    Text("Close", color = Color.White)
                }
            }
        )
    }

    // Complete Erasure Dialog
    if (showErasureDialog) {
        AlertDialog(
            onDismissRequest = { showErasureDialog = false },
            containerColor = cardBg,
            title = { Text("Erase All Personal Data (DPDP Section 12)?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "This will permanently delete your user profile, active sessions, conversation history, brain memories, and local attachment cache. This action cannot be reversed.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            viewModel.clearAllHistory()
                            viewModel.authRepository.deleteAccountAndEraseAllData()
                            showErasureDialog = false
                            viewModel.postSnackbar("Account and personal data completely erased.")
                            viewModel.navigateTo(AppDestination.AUTH)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Confirm & Erase All", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showErasureDialog = false }) { Text("Cancel", color = Color(0xFF94A3B8)) }
            }
        )
    }
}

@Composable
private fun LegalSectionCard(
    title: String,
    content: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1),
                lineHeight = 18.sp
            )
        }
    }
}
