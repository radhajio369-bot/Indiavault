package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.round

@Composable
fun CustomerTradeTab(
    profile: UserProfile,
    config: PlatformPaymentConfig,
    selectedMode: String,
    onModeChange: (String) -> Unit,
    busy: Boolean,
    onSubmitTx: (
        type: String,
        mode: String,
        inrAmount: Double,
        usdtAmount: Double,
        rate: Double,
        referenceNo: String,
        txHash: String,
        receiptB64: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var payMethod by remember { mutableStateOf("UPI") }
    var amountText by remember { mutableStateOf("") }
    var referenceNo by remember { mutableStateOf("") }
    var txHash by remember { mutableStateOf("") }
    var receiptB64 by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val buyUsdtEst = if (config.usdtBuyRate > 0) round((parsedAmount / config.usdtBuyRate) * 100.0) / 100.0 else 0.0
    val sellInrEst = round((parsedAmount * config.usdtSellRate) * 100.0) / 100.0

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 780.dp

        val leftPanel: @Composable () -> Unit = {
            when (selectedMode) {
                "BUY_USDT" -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader("Pay Company via INR Only", actionText = "Copy UPI") {
                                copyToClipboard(context, "Company UPI", config.companyUpiId)
                            }
                            Text(
                                "Live Rate: 1 USDT = ${formatInr(config.usdtBuyRate)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            SegmentedChoiceRow(
                                options = listOf("UPI" to "UPI Transfer", "BANK" to "Bank Transfer"),
                                selected = payMethod,
                                onSelect = { payMethod = it }
                            )
                            if (payMethod == "UPI") {
                                KeyValueRow("Company UPI ID", config.companyUpiId, monospace = true)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    QrCodeCard(
                                        data = "upi://pay?pa=${config.companyUpiId}&pn=${config.companyAccountName}",
                                        customQrB64 = "",
                                        caption = "Scan to pay INR via UPI",
                                        sizeDp = if (isDesktop) 180.dp else 148.dp
                                    )
                                }
                            } else {
                                KeyValueRow("Bank Name", config.companyBankName)
                                KeyValueRow("Account Name", config.companyAccountName)
                                KeyValueRow("Account No.", config.companyAccountNumber, monospace = true)
                                KeyValueRow("IFSC Code", config.companyIfsc, monospace = true)
                                OutlinedButton(
                                    onClick = {
                                        copyToClipboard(context, "Account Number", config.companyAccountNumber)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Account Number")
                                }
                            }
                        }
                    }
                }

                "SELL_USDT" -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("USDT Receive Scanner", style = MaterialTheme.typography.titleMedium)
                                StatusPill(config.usdtNetwork)
                            }
                            Text(
                                "Rate: 1 USDT = ${formatInr(config.usdtSellRate)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            QrCodeCard(
                                data = config.usdtAddress,
                                customQrB64 = config.usdtQrB64,
                                caption = "Send ${config.usdtNetwork} USDT only",
                                sizeDp = if (isDesktop) 196.dp else 176.dp
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = config.usdtAddress,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { copyToClipboard(context, "USDT Address", config.usdtAddress) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy USDT address")
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Withdrawable Balance", style = MaterialTheme.typography.labelMedium)
                            Text(
                                formatInr(profile.inrBalance),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            KeyValueRow("Registered UPI", profile.upiId.ifBlank { "Not added yet" }, monospace = true)
                            KeyValueRow("Bank Account", profile.bankAccountNumber.ifBlank { "Not added yet" }, monospace = true)
                            KeyValueRow("IFSC Code", profile.bankIfsc.ifBlank { "Not added yet" }, monospace = true)
                        }
                    }
                }
            }
        }

        val submitButton: @Composable () -> Unit = {
            if (formError != null) {
                Text(formError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    when (selectedMode) {
                        "BUY_USDT" -> {
                            if (parsedAmount <= 0) { formError = "Enter a valid INR amount."; return@Button }
                            if (referenceNo.trim().length < 4) { formError = "Enter payment UTR / reference number."; return@Button }
                            formError = null
                            onSubmitTx("BUY_USDT", payMethod, parsedAmount, buyUsdtEst, config.usdtBuyRate, referenceNo, "", receiptB64)
                        }
                        "SELL_USDT" -> {
                            if (parsedAmount <= 0) { formError = "Enter a valid USDT amount."; return@Button }
                            if (txHash.trim().length < 6) { formError = "Upload your USDT transaction hash."; return@Button }
                            formError = null
                            onSubmitTx("SELL_USDT", "USDT", sellInrEst, parsedAmount, config.usdtSellRate, "", txHash, receiptB64)
                        }
                        else -> {
                            if (parsedAmount <= 0) { formError = "Enter a valid withdrawal amount."; return@Button }
                            if (parsedAmount > profile.inrBalance) { formError = "Amount exceeds available INR balance."; return@Button }
                            if (payMethod == "UPI" && profile.upiId.isBlank()) { formError = "Add your UPI ID in Profile first."; return@Button }
                            if (payMethod == "BANK" && profile.bankAccountNumber.isBlank()) { formError = "Add your bank account in Profile first."; return@Button }
                            formError = null
                            onSubmitTx("WITHDRAWAL", payMethod, parsedAmount, 0.0, 0.0, "", "", "")
                        }
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("trade_submit_button")
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text(
                    when (selectedMode) {
                        "BUY_USDT" -> "Submit INR Deposit & Buy USDT"
                        "SELL_USDT" -> "Submit USDT Hash for Verification"
                        else -> "Request INR Withdrawal"
                    }
                )
            }
        }

        val rightPanel: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (selectedMode) {
                    "BUY_USDT" -> Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                label = { Text("INR Deposit Amount (₹)") },
                                supportingText = {
                                    Text("Estimated Credit: ${formatUsdt(buyUsdtEst)} • Referrer earns 0.3%")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("buy_inr_amount_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = referenceNo,
                                onValueChange = { referenceNo = it },
                                label = { Text("UPI Ref / Bank UTR Number") },
                                modifier = Modifier.fillMaxWidth().testTag("buy_utr_input"),
                                singleLine = true
                            )
                            PhotoUploadField(
                                label = "Upload Payment Receipt",
                                base64Value = receiptB64,
                                onImagePicked = { receiptB64 = it },
                                onError = { formError = it }
                            )
                        }
                    }

                    "SELL_USDT" -> Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                label = { Text("USDT Amount to Sell") },
                                supportingText = { Text("Estimated INR Payout: ${formatInr(sellInrEst)}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("sell_usdt_amount_input"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = txHash,
                                onValueChange = { txHash = it },
                                label = { Text("Blockchain Transaction Hash (TXID)") },
                                modifier = Modifier.fillMaxWidth().testTag("sell_txhash_input"),
                                singleLine = true
                            )
                            PhotoUploadField(
                                label = "Optional Transfer Screenshot",
                                base64Value = receiptB64,
                                onImagePicked = { receiptB64 = it },
                                onError = { formError = it }
                            )
                        }
                    }

                    else -> Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SegmentedChoiceRow(
                                options = listOf("UPI" to "Withdraw via UPI", "BANK" to "Withdraw to Bank"),
                                selected = payMethod,
                                onSelect = { payMethod = it }
                            )
                            if (payMethod == "UPI") {
                                KeyValueRow("Registered UPI ID", profile.upiId.ifBlank { "Not added yet" }, monospace = true)
                            } else {
                                KeyValueRow("Bank", profile.bankName.ifBlank { "Not added yet" })
                                KeyValueRow("Account No.", profile.bankAccountNumber.ifBlank { "Not added yet" }, monospace = true)
                                KeyValueRow("IFSC", profile.bankIfsc.ifBlank { "Not added yet" }, monospace = true)
                            }
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                label = { Text("Withdrawal Amount (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input"),
                                singleLine = true
                            )
                        }
                    }
                }
                submitButton()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (isDesktop) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isDesktop) 18.dp else 14.dp)
        ) {
            SegmentedChoiceRow(
                options = listOf(
                    "BUY_USDT" to "Buy USDT",
                    "SELL_USDT" to "Sell USDT",
                    "WITHDRAWAL" to "Withdraw"
                ),
                selected = selectedMode,
                onSelect = {
                    onModeChange(it)
                    amountText = ""
                    referenceNo = ""
                    txHash = ""
                    receiptB64 = ""
                    formError = null
                },
                modifier = if (isDesktop) Modifier.widthIn(max = 560.dp) else Modifier.fillMaxWidth()
            )

            if (isDesktop) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1f)) { leftPanel() }
                    Box(modifier = Modifier.weight(1f)) { rightPanel() }
                }
            } else {
                leftPanel()
                rightPanel()
            }
        }
    }
}
