package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BankChangeRequest
import com.example.data.UserProfile
import com.example.ui.components.*
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected

@Composable
fun CustomerKycScreen(
    profile: UserProfile,
    busy: Boolean,
    onSubmitKyc: (aadhaar: String, pan: String, frontB64: String, backB64: String, panB64: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var aadhaar by remember(profile.aadhaarNumber) { mutableStateOf(profile.aadhaarNumber) }
    var pan by remember(profile.panNumber) { mutableStateOf(profile.panNumber) }
    var frontB64 by remember(profile.aadhaarFrontB64) { mutableStateOf(profile.aadhaarFrontB64) }
    var backB64 by remember(profile.aadhaarBackB64) { mutableStateOf(profile.aadhaarBackB64) }
    var panB64 by remember(profile.panCardB64) { mutableStateOf(profile.panCardB64) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KYC Progress Tracker Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Verification Progress", style = MaterialTheme.typography.titleMedium)
                    StatusPill(profile.kycStatus)
                }
                KycStepRow("1. Documents Submitted", profile.kycStatus != "NOT_SUBMITTED")
                KycStepRow("2. Admin Review", profile.kycStatus in listOf("PENDING", "MODIFY_REQUIRED", "VERIFIED", "REJECTED"))
                KycStepRow(
                    when (profile.kycStatus) {
                        "MODIFY_REQUIRED" -> "3. Modification Requested"
                        "REJECTED" -> "3. KYC Rejected"
                        else -> "3. KYC Verified"
                    },
                    done = profile.kycStatus == "VERIFIED",
                    isError = profile.kycStatus == "REJECTED"
                )
                if (profile.kycRemark.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Admin Note: ${profile.kycRemark}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp).fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Document Upload Form
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Upload Identity Documents", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = aadhaar,
                    onValueChange = { if (it.length <= 16) aadhaar = it },
                    label = { Text("Aadhaar Number (12 digits)") },
                    modifier = Modifier.fillMaxWidth().testTag("kyc_aadhaar_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = pan,
                    onValueChange = { if (it.length <= 12) pan = it.uppercase() },
                    label = { Text("PAN Card Number") },
                    modifier = Modifier.fillMaxWidth().testTag("kyc_pan_input"),
                    singleLine = true
                )
                PhotoUploadField(
                    label = "Aadhaar Card — Front Side",
                    base64Value = frontB64,
                    onImagePicked = { frontB64 = it },
                    onError = { error = it }
                )
                PhotoUploadField(
                    label = "Aadhaar Card — Back Side",
                    base64Value = backB64,
                    onImagePicked = { backB64 = it },
                    onError = { error = it }
                )
                PhotoUploadField(
                    label = "PAN Card Image",
                    base64Value = panB64,
                    onImagePicked = { panB64 = it },
                    onError = { error = it }
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        when {
                            aadhaar.trim().length < 12 -> error = "Enter valid 12-digit Aadhaar number."
                            pan.trim().length < 10 -> error = "Enter valid 10-character PAN number."
                            else -> {
                                error = null
                                onSubmitKyc(aadhaar, pan, frontB64, backB64, panB64)
                            }
                        }
                    },
                    enabled = !busy && profile.kycStatus != "VERIFIED",
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("kyc_submit_button")
                ) {
                    Text(if (profile.kycStatus == "VERIFIED") "KYC Verified" else "Submit KYC Documents")
                }
            }
        }
    }
}

@Composable
private fun KycStepRow(label: String, done: Boolean, isError: Boolean = false) {
    val color = when {
        isError -> StatusRejected
        done -> StatusApproved
        else -> StatusPending
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isError) Icons.Outlined.Close else if (done) Icons.Outlined.Check else Icons.Outlined.Schedule,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun CustomerBankScreen(
    profile: UserProfile,
    requests: List<BankChangeRequest>,
    busy: Boolean,
    onSaveBank: (accNo: String, ifsc: String, accName: String, bankName: String, upiId: String) -> Unit,
    onRequestChange: (accNo: String, ifsc: String, accName: String, bankName: String, upiId: String, reason: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("EDIT") }
    var accNo by remember(profile.bankAccountNumber) { mutableStateOf(profile.bankAccountNumber) }
    var ifsc by remember(profile.bankIfsc) { mutableStateOf(profile.bankIfsc) }
    var accName by remember(profile.bankAccountName) { mutableStateOf(profile.bankAccountName) }
    var bankName by remember(profile.bankName) { mutableStateOf(profile.bankName) }
    var upiId by remember(profile.upiId) { mutableStateOf(profile.upiId) }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SegmentedChoiceRow(
            options = listOf("EDIT" to "My Bank & UPI", "CHANGE" to "Request Change"),
            selected = mode,
            onSelect = { mode = it; error = null }
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (mode == "EDIT") "Update Bank Account & UPI ID" else "Submit Bank / UPI Change Request",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = accName, onValueChange = { accName = it }, label = { Text("Account Holder Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = accNo, onValueChange = { accNo = it }, label = { Text("Account Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID (e.g. name@upi)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (mode == "CHANGE") {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason for change request") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (mode == "EDIT") {
                            onSaveBank(accNo, ifsc, accName, bankName, upiId)
                        } else {
                            if (reason.trim().isEmpty()) {
                                error = "Please provide a reason for your change request."
                            } else {
                                error = null
                                onRequestChange(accNo, ifsc, accName, bankName, upiId, reason)
                                reason = ""
                            }
                        }
                    },
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("bank_save_button")
                ) {
                    Text(if (mode == "EDIT") "Save Bank & UPI Details" else "Send Change Request to Admin")
                }
            }
        }

        if (requests.isNotEmpty()) {
            SectionHeader("Change Request History")
            requests.forEach { req ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(req.newBankName.ifBlank { req.newUpiId }, style = MaterialTheme.typography.titleSmall)
                            StatusPill(req.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Reason: ${req.reason}", style = MaterialTheme.typography.bodySmall)
                        if (req.adminRemark.isNotBlank()) {
                            Text("Admin Remark: ${req.adminRemark}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
