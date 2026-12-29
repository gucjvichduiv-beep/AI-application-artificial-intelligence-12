package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.dpdp.DpdpComplianceManager
import com.example.domain.model.DataPrincipalRequest
import com.example.domain.model.DataPrincipalRequestStatus
import com.example.domain.model.DataPrincipalRequestType
import com.example.domain.model.DpdpConsentAuditRecord
import com.example.domain.model.GrievanceTicket
import com.example.domain.model.SecurityIncidentRecord
import com.example.domain.model.UserProfile
import com.example.ui.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * DPDP Act 2023 & DPDP Rules 2025 Admin Panel Section.
 * Provides authorized administrators with complete audit oversight over:
 * 1. Age Verification & Verified Parental Consent (VPC) records (Section 9)
 * 2. Data Principal Rights Requests (Sections 11-14: Access, Correction, Erasure, Nomination)
 * 3. Grievance Redressal Tickets (Section 13)
 * 4. Personal Data Breach / Security Incidents (Section 8(6))
 */
@Composable
fun DpdpAdminDashboardTab(viewModel: MainViewModel) {
    val consents by viewModel.dpdpConsentRecords.collectAsStateWithLifecycle()
    val requests by viewModel.dataPrincipalRequests.collectAsStateWithLifecycle()
    val grievances by viewModel.grievanceTickets.collectAsStateWithLifecycle()
    val incidents by viewModel.securityIncidents.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var selectedSubSection by remember { mutableIntStateOf(0) }
    var showIncidentDialog by remember { mutableStateOf(false) }
    var showGrievanceResponseDialog by remember { mutableStateOf<GrievanceTicket?>(null) }
    var showResolveRequestDialog by remember { mutableStateOf<DataPrincipalRequest?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Statutory Header
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "India DPDP Act 2023 & DPDP Rules 2025 Oversight",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Statutory regulatory compliance engine protecting both minors (<18) and adults (18+) across India with zero child tracking, verified parental consent, and data principal rights enforcement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Metrics Summary Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Total Principals", style = MaterialTheme.typography.labelSmall)
                    Text("${consents.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Minors (VPC)", style = MaterialTheme.typography.labelSmall)
                    Text("${consents.count { it.isMinor }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                }
            }
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Pending Requests", style = MaterialTheme.typography.labelSmall)
                    Text("${requests.count { it.status == DataPrincipalRequestStatus.PENDING }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                }
            }
            Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Open Grievances", style = MaterialTheme.typography.labelSmall)
                    Text("${grievances.count { it.status == "OPEN" }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF8B5CF6))
                }
            }
        }

        // Navigation Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedSubSection == 0,
                onClick = { selectedSubSection = 0 },
                label = { Text("Age & VPC (${consents.size})") }
            )
            FilterChip(
                selected = selectedSubSection == 1,
                onClick = { selectedSubSection = 1 },
                label = { Text("Requests (${requests.size})") }
            )
            FilterChip(
                selected = selectedSubSection == 2,
                onClick = { selectedSubSection = 2 },
                label = { Text("Grievances (${grievances.size})") }
            )
            FilterChip(
                selected = selectedSubSection == 3,
                onClick = { selectedSubSection = 3 },
                label = { Text("Incidents (${incidents.size})") }
            )
        }

        // Section Content
        when (selectedSubSection) {
            0 -> {
                // Age Verification & Parental Consent Audit Logs
                Text("Age Verification & Verified Parental Consent (VPC) Logs", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                if (consents.isEmpty()) {
                    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("No age verification records logged yet.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    consents.forEach { record ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (record.isMinor) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(record.userEmail, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(if (record.isMinor) "Minor (Age ${record.age})" else "Adult (Age ${record.age})") }
                                    )
                                }
                                Text("User ID: ${record.userId}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)

                                if (record.isMinor && record.parentConsent != null) {
                                    val p = record.parentConsent
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Verified Parental Consent (Section 9 DPDP Act):", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = Color(0xFFD97706))
                                            Text("• Parent: ${p.parentFullName} (${p.relationship})", fontSize = 12.sp)
                                            Text("• Contact: ${p.parentEmail.ifEmpty { p.parentPhone }}", fontSize = 12.sp)
                                            Text("• Verification Method: ${p.verificationMethod} (${p.verificationReferenceId})", fontSize = 12.sp)
                                        }
                                    }
                                } else if (record.isMinor) {
                                    Text("⚠️ Verified Parental Consent: Processing / Pending OTP verification", color = Color(0xFFEF4444), fontSize = 12.sp)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Status: ${record.consentStatus}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    Text("Notice: ${record.noticeVersion}", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Data Principal Rights Requests (Access, Correction, Erasure)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Data Principal Rights Requests (Sec 11-14)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }

                if (requests.isEmpty()) {
                    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("No pending data principal requests.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    requests.forEach { req ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(req.requestType.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    AssistChip(onClick = {}, label = { Text(req.status.name) })
                                }
                                Text("User: ${req.userEmail} (${req.userId})", style = MaterialTheme.typography.bodySmall)
                                Text("Details: ${req.details}", style = MaterialTheme.typography.bodyMedium)

                                if (req.resolutionNotes != null) {
                                    Text("Resolution: ${req.resolutionNotes}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }

                                if (req.status == DataPrincipalRequestStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { showResolveRequestDialog = req },
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Text("Approve & Fulfill", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Grievance Redressal Tickets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Statutory Grievance Redressal (Sec 13)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                }

                grievances.forEach { grv ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(grv.ticketId, fontWeight = FontWeight.Bold)
                                AssistChip(onClick = {}, label = { Text(grv.status) })
                            }
                            Text("Subject: ${grv.subject}", fontWeight = FontWeight.SemiBold)
                            Text("From: ${grv.userEmail}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            Text("Description: ${grv.description}", style = MaterialTheme.typography.bodyMedium)
                            Text("Officer: ${grv.officerName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

                            if (grv.response != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Official Resolution: ${grv.response}", modifier = Modifier.padding(8.dp), fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = { showGrievanceResponseDialog = grv },
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Respond & Resolve", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // Personal Data Breach & Incident Registry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Security Incidents & Breach Registry (Sec 8(6))", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    OutlinedButton(onClick = { showIncidentDialog = true }, modifier = Modifier.height(36.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log Incident", fontSize = 12.sp)
                    }
                }

                incidents.forEach { inc ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(inc.title, fontWeight = FontWeight.Bold)
                                AssistChip(onClick = {}, label = { Text(inc.severity) })
                            }
                            Text("Scope: ${inc.affectedScope}", style = MaterialTheme.typography.bodySmall)
                            Text("Remediation: ${inc.remediationSummary}", style = MaterialTheme.typography.bodyMedium)
                            Text("Status: ${inc.status} • Board Intimated: ${inc.notifiedToBoard}", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }

    // Dialog for Logging Security Incident
    if (showIncidentDialog) {
        var incTitle by remember { mutableStateOf("") }
        var incScope by remember { mutableStateOf("User Chat Database") }
        var incSummary by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showIncidentDialog = false },
            title = { Text("Log Personal Data Breach / Incident") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = incTitle,
                        onValueChange = { incTitle = it },
                        label = { Text("Incident Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = incScope,
                        onValueChange = { incScope = it },
                        label = { Text("Affected Scope") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = incSummary,
                        onValueChange = { incSummary = it },
                        label = { Text("Remediation Summary") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (incTitle.isNotBlank()) {
                        viewModel.dpdpManager.logSecurityIncident(
                            SecurityIncidentRecord(
                                title = incTitle.trim(),
                                affectedScope = incScope.trim(),
                                remediationSummary = incSummary.trim().ifEmpty { "Contained and mitigated." }
                            )
                        )
                        showIncidentDialog = false
                    }
                }) { Text("Save & Log") }
            },
            dismissButton = {
                TextButton(onClick = { showIncidentDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog for Responding to Grievance Ticket
    showGrievanceResponseDialog?.let { grv ->
        var responseText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showGrievanceResponseDialog = null },
            title = { Text("Resolve Grievance: ${grv.ticketId}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("User: ${grv.userEmail}", style = MaterialTheme.typography.bodySmall)
                    Text("Issue: ${grv.description}", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = responseText,
                        onValueChange = { responseText = it },
                        label = { Text("Official DPO Resolution Response") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.dpdpManager.resolveGrievance(
                        ticketId = grv.ticketId,
                        response = responseText.trim().ifEmpty { "Your grievance has been formally investigated and resolved in accordance with the India DPDP Act 2023." }
                    )
                    showGrievanceResponseDialog = null
                }) { Text("Submit Resolution") }
            },
            dismissButton = {
                TextButton(onClick = { showGrievanceResponseDialog = null }) { Text("Cancel") }
            }
        )
    }

    // Dialog for Fulfilling Data Principal Request
    showResolveRequestDialog?.let { req ->
        var resolutionNotes by remember { mutableStateOf("Request fulfilled per DPDP rules.") }

        AlertDialog(
            onDismissRequest = { showResolveRequestDialog = null },
            title = { Text("Fulfill ${req.requestType.name} Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("User: ${req.userEmail}", style = MaterialTheme.typography.bodySmall)
                    Text("Request Details: ${req.details}", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = resolutionNotes,
                        onValueChange = { resolutionNotes = it },
                        label = { Text("Resolution Notes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.dpdpManager.resolveDataPrincipalRequest(
                        requestId = req.id,
                        status = DataPrincipalRequestStatus.FULFILLED,
                        notes = resolutionNotes
                    )
                    showResolveRequestDialog = null
                }) { Text("Confirm & Fulfill") }
            },
            dismissButton = {
                TextButton(onClick = { showResolveRequestDialog = null }) { Text("Cancel") }
            }
        )
    }
}

/**
 * User-facing DPDP Privacy, Age & Protection Dialog for Profile & Settings Screen.
 */
@Composable
fun DpdpUserProfilePrivacyDialog(
    user: UserProfile,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showDataSummaryDialog by remember { mutableStateOf(false) }
    var showGrievanceDialog by remember { mutableStateOf(false) }
    var showNominateDialog by remember { mutableStateOf(false) }
    var dataSummaryText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("India DPDP Act 2023 Privacy Portal")
            }
        },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    // Age & Status Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (user.isMinor) Color(0xFFF59E0B).copy(alpha = 0.15f) else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (user.isMinor) "👶 Minor Protected Profile (<18)" else "🛡️ Adult Data Principal Profile (18+)",
                                fontWeight = FontWeight.Bold,
                                color = if (user.isMinor) Color(0xFFD97706) else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (user.isMinor) {
                                Text(
                                    "Under Section 9 of the India DPDP Act 2023, behavioural tracking and targeted ads are permanently disabled for your account.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF92400E)
                                )
                                user.parentConsent?.let { p ->
                                    Text("Verified Parent/Guardian: ${p.parentFullName} (${p.relationship})", fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                }
                            } else {
                                Text("Full adult autonomous processing consent active under Section 6 of DPDP Act 2023.", fontSize = 12.sp)
                            }
                        }
                    }
                }

                item {
                    // Protection Toggles summary
                    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Statutory Protections Active:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("✔ Behavioural Tracking: STRICTLY DISABLED", fontSize = 12.sp, color = Color(0xFF10B981))
                            Text("✔ Targeted Advertising: STRICTLY DISABLED", fontSize = 12.sp, color = Color(0xFF10B981))
                            Text("✔ Storage Encryption: AES-256 GCM Authenticated", fontSize = 12.sp, color = Color(0xFF10B981))
                            Text("✔ Third-Party AI Processors: Indos & Kie AI only", fontSize = 12.sp, color = Color(0xFF10B981))
                        }
                    }
                }

                item {
                    // Rights Action Buttons
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                dataSummaryText = viewModel.dpdpManager.generateDataPrincipalSummary(user, 12)
                                showDataSummaryDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View / Export Data Summary (Sec 11)")
                        }

                        OutlinedButton(
                            onClick = { showGrievanceDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("File Grievance to DPO (Sec 13)")
                        }

                        OutlinedButton(
                            onClick = { showNominateDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nominate Representative (Sec 14)")
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val res = viewModel.authRepository.withdrawDpdpConsent()
                                    res.onSuccess {
                                        viewModel.postSnackbar("Consent withdrawn under Section 6(4).")
                                        onDismiss()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Withdraw Data Processing Consent (Sec 6(4))")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )

    // Data Summary Dialog
    if (showDataSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showDataSummaryDialog = false },
            title = { Text("Your Personal Data Summary") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    item {
                        Text(dataSummaryText, fontSize = 12.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showDataSummaryDialog = false }) { Text("Done") }
            }
        )
    }

    // Submit Grievance Dialog
    if (showGrievanceDialog) {
        var subject by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showGrievanceDialog = false },
            title = { Text("Submit Grievance to DPO") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Grievance Redressal Officer: ${DpdpComplianceManager.GRIEVANCE_OFFICER_NAME} (${DpdpComplianceManager.GRIEVANCE_OFFICER_EMAIL})", fontSize = 12.sp)
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Complaint / Issue Description") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.isNotBlank()) {
                        scope.launch {
                            viewModel.authRepository.submitGrievance(subject.trim(), description.trim())
                            viewModel.postSnackbar("Grievance submitted. Ticket will be resolved within statutory timeline.")
                            showGrievanceDialog = false
                        }
                    }
                }) { Text("Submit Grievance") }
            },
            dismissButton = {
                TextButton(onClick = { showGrievanceDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Nominate Dialog
    if (showNominateDialog) {
        var nomineeName by remember { mutableStateOf(user.nomineeName ?: "") }
        var nomineeContact by remember { mutableStateOf(user.nomineeContact ?: "") }

        AlertDialog(
            onDismissRequest = { showNominateDialog = false },
            title = { Text("Nominate Individual (Sec 14)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("In accordance with Section 14 of the DPDP Act 2023, you may nominate an individual who will exercise data rights on your behalf in the event of death or incapacity.", fontSize = 12.sp)
                    OutlinedTextField(
                        value = nomineeName,
                        onValueChange = { nomineeName = it },
                        label = { Text("Nominee Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nomineeContact,
                        onValueChange = { nomineeContact = it },
                        label = { Text("Nominee Email / Mobile") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        viewModel.authRepository.submitDataPrincipalRequest(
                            DataPrincipalRequestType.NOMINATION,
                            "Nominee: $nomineeName ($nomineeContact)"
                        )
                        viewModel.postSnackbar("Nominee registered successfully.")
                        showNominateDialog = false
                    }
                }) { Text("Save Nominee") }
            },
            dismissButton = {
                TextButton(onClick = { showNominateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
