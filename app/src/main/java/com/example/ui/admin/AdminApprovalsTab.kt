package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*

@Composable
fun AdminApprovalsTab(
    users: List<UserProfile>,
    bankRequests: List<BankChangeRequest>,
    passwordResets: List<PasswordResetRequest>,
    busy: Boolean,
    onApproveOnboarding: (String, String) -> Unit,
    onReviewKyc: (String, String, String) -> Unit,
    onResolveBank: (BankChangeRequest, Boolean, String) -> Unit,
    onSendResetLink: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember { mutableStateOf("ONBOARD") }
    var kycDialogUser by remember { mutableStateOf<UserProfile?>(null) }
    var kycRemark by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        SegmentedChoiceRow(
            options = listOf(
                "ONBOARD" to "Users",
                "KYC" to "KYC",
                "BANK" to "Bank Req",
                "RESET" to "Resets"
            ),
            selected = section,
            onSelect = { section = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                "ONBOARD" -> {
                    if (users.isEmpty()) {
                        item { EmptyStateCard(Icons.Outlined.PersonAdd, "No customers yet", "Newly registered customers appear here for onboarding approval.") }
                    } else {
                        items(users, key = { it.userId }) { user ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(user.name, style = MaterialTheme.typography.titleMedium)
                                        StatusPill(user.onboardingStatus)
                                    }
                                    KeyValueRow("Email", user.email)
                                    KeyValueRow("Mobile", user.mobile)
                                    KeyValueRow("Referral Code", user.referralCode, monospace = true)
                                    if (user.referredByCode.isNotBlank()) KeyValueRow("Referred By", user.referredByCode, monospace = true)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onApproveOnboarding(user.userId, "APPROVED") },
                                            enabled = !busy && user.onboardingStatus != "APPROVED",
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Approve") }
                                        OutlinedButton(
                                            onClick = { onApproveOnboarding(user.userId, "REJECTED") },
                                            enabled = !busy && user.onboardingStatus != "REJECTED",
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }

                "KYC" -> {
                    val kycUsers = users.filter { it.kycStatus != "NOT_SUBMITTED" }
                    if (kycUsers.isEmpty()) {
                        item { EmptyStateCard(Icons.Outlined.Badge, "No KYC submissions", "Submitted Aadhaar & PAN documents appear here for review.") }
                    } else {
                        items(kycUsers, key = { it.userId }) { user ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(user.name, style = MaterialTheme.typography.titleMedium)
                                        StatusPill(user.kycStatus)
                                    }
                                    KeyValueRow("Aadhaar", user.aadhaarNumber, monospace = true)
                                    KeyValueRow("PAN", user.panNumber, monospace = true)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DocThumb("Front", user.aadhaarFrontB64, Modifier.weight(1f))
                                        DocThumb("Back", user.aadhaarBackB64, Modifier.weight(1f))
                                        DocThumb("PAN", user.panCardB64, Modifier.weight(1f))
                                    }
                                    Button(
                                        onClick = {
                                            kycRemark = user.kycRemark
                                            kycDialogUser = user
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Review / Approve / Modify / Reject") }
                                }
                            }
                        }
                    }
                }

                "BANK" -> {
                    if (bankRequests.isEmpty()) {
                        item { EmptyStateCard(Icons.Outlined.AccountBalance, "No bank change requests", "Customer bank & UPI change requests appear here.") }
                    } else {
                        items(bankRequests, key = { it.id }) { req ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text(req.userName, style = MaterialTheme.typography.titleSmall)
                                        StatusPill(req.status)
                                    }
                                    KeyValueRow("New Bank / Acc", "${req.newBankName} • ${req.newAccountNumber}")
                                    KeyValueRow("IFSC / UPI", "${req.newIfsc} • ${req.newUpiId}")
                                    Text("Reason: ${req.reason}", style = MaterialTheme.typography.bodySmall)
                                    if (req.status == "PENDING") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onResolveBank(req, true, "Updated as requested") }, modifier = Modifier.weight(1f)) { Text("Approve") }
                                            OutlinedButton(onClick = { onResolveBank(req, false, "Details mismatch") }, modifier = Modifier.weight(1f)) { Text("Reject") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (passwordResets.isEmpty()) {
                        item { EmptyStateCard(Icons.Outlined.LockReset, "No password reset requests", "Send verified password reset links to customers here.") }
                    } else {
                        items(passwordResets, key = { it.id }) { req ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text(req.userName, style = MaterialTheme.typography.titleSmall)
                                        StatusPill(req.status)
                                    }
                                    KeyValueRow("Email", req.email)
                                    KeyValueRow("Requested", formatDateTime(req.createdAt))
                                    if (req.status == "REQUESTED") {
                                        Button(
                                            onClick = { onSendResetLink(req.id, "Verification link sent to ${req.email}") },
                                            enabled = !busy,
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Send Reset Password Link") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (kycDialogUser != null) {
        val target = kycDialogUser!!
        AlertDialog(
            onDismissRequest = { kycDialogUser = null },
            title = { Text("KYC Review: ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kycRemark,
                        onValueChange = { kycRemark = it },
                        label = { Text("Admin Remark / Modify Instructions") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                onReviewKyc(target.userId, "VERIFIED", kycRemark)
                                kycDialogUser = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Approve") }
                        OutlinedButton(
                            onClick = {
                                onReviewKyc(target.userId, "MODIFY_REQUIRED", kycRemark.ifBlank { "Please re-upload clearer documents" })
                                kycDialogUser = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Modify") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onReviewKyc(target.userId, "REJECTED", kycRemark.ifBlank { "KYC rejected" })
                    kycDialogUser = null
                }) { Text("Reject KYC", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { kycDialogUser = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DocThumb(label: String, b64: String, modifier: Modifier = Modifier) {
    val bmp = remember(b64) { base64ToImageBitmap(b64) }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(10.dp)),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            if (bmp != null) {
                Image(bitmap = bmp, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Text("No img", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
