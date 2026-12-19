package com.example.ui.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.customer.TransactionRowCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminLedgerTab(
    transactions: List<LedgerTransaction>,
    busy: Boolean,
    onReviewDeposit: (LedgerTransaction, Boolean, String) -> Unit,
    onReviewWithdrawal: (LedgerTransaction, Boolean, String, String, String) -> Unit,
    onToggleVerified: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("DEPOSITS") }
    var payoutTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var utrText by remember { mutableStateOf("") }
    var payoutDt by remember { mutableStateOf("") }
    var remarkText by remember { mutableStateOf("") }
    var receiptPreviewB64 by remember { mutableStateOf<String?>(null) }

    val filtered = remember(transactions, filter) {
        when (filter) {
            "DEPOSITS" -> transactions.filter { it.type == "BUY_USDT" || it.type == "SELL_USDT" }
            "WITHDRAWALS" -> transactions.filter { it.type == "WITHDRAWAL" }
            else -> transactions
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SegmentedChoiceRow(
            options = listOf(
                "DEPOSITS" to "Deposits",
                "WITHDRAWALS" to "Withdrawals",
                "STATEMENTS" to "Statements"
            ),
            selected = filter,
            onSelect = { filter = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "No transactions in this queue",
                        subtitle = "Customer INR deposits, USDT hashes, and withdrawal requests appear in real time."
                    )
                }
            } else {
                items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${tx.userName} (${tx.userEmail})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TransactionRowCard(
                            tx = tx,
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (tx.receiptB64.isNotBlank()) {
                                        TextButton(onClick = { receiptPreviewB64 = tx.receiptB64 }) { Text("Receipt") }
                                    }
                                    if (filter == "STATEMENTS") {
                                        TextButton(
                                            onClick = { onToggleVerified(tx.id, !tx.statementVerified) }
                                        ) {
                                            Text(if (tx.statementVerified) "Unverify" else "Verify")
                                        }
                                    }
                                }
                            }
                        )
                        if (tx.status == "PENDING" && (tx.type == "BUY_USDT" || tx.type == "SELL_USDT")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onReviewDeposit(tx, true, "Verified & credited") },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Approve (+0.3% ref)") }
                                OutlinedButton(
                                    onClick = { onReviewDeposit(tx, false, "Payment not received") },
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Reject") }
                            }
                        } else if (tx.status == "PENDING" && tx.type == "WITHDRAWAL") {
                            Button(
                                onClick = {
                                    payoutTx = tx
                                    utrText = ""
                                    payoutDt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                                    remarkText = "Processed via ${tx.mode}"
                                },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Verify & Upload Payout UTR") }
                        }
                    }
                }
            }
        }
    }

    if (payoutTx != null) {
        val target = payoutTx!!
        AlertDialog(
            onDismissRequest = { payoutTx = null },
            title = { Text("Approve Withdrawal: ${formatInr(target.inrAmount)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = utrText, onValueChange = { utrText = it }, label = { Text("UTR / Reference Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = payoutDt, onValueChange = { payoutDt = it }, label = { Text("Payout Date & Time") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = remarkText, onValueChange = { remarkText = it }, label = { Text("Remark") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReviewWithdrawal(target, true, utrText, payoutDt, remarkText)
                    payoutTx = null
                }, enabled = utrText.trim().length >= 4) { Text("Approve Payout") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onReviewWithdrawal(target, false, "", "", remarkText.ifBlank { "Rejected by Admin" })
                        payoutTx = null
                    }) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { payoutTx = null }) { Text("Cancel") }
                }
            }
        )
    }

    if (receiptPreviewB64 != null) {
        val bmp = remember(receiptPreviewB64) { base64ToImageBitmap(receiptPreviewB64!!) }
        AlertDialog(
            onDismissRequest = { receiptPreviewB64 = null },
            title = { Text("Uploaded Receipt") },
            text = {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Payment receipt",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("Unable to display receipt image.")
                }
            },
            confirmButton = { TextButton(onClick = { receiptPreviewB64 = null }) { Text("Close") } }
        )
    }
}
