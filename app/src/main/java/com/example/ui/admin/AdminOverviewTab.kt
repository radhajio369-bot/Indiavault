package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun AdminOverviewTab(
    users: List<UserProfile>,
    transactions: List<LedgerTransaction>,
    referrals: List<ReferralRecord>,
    pendingApprovals: Int,
    pendingLedger: Int,
    openChats: Int,
    modifier: Modifier = Modifier
) {
    var reportView by remember { mutableStateOf("MODE") }

    val approvedBuy = transactions.filter { it.type == "BUY_USDT" && it.status == "APPROVED" }
    val approvedSell = transactions.filter { it.type == "SELL_USDT" && it.status == "APPROVED" }
    val approvedWithdraw = transactions.filter { it.type == "WITHDRAWAL" && it.status == "APPROVED" }

    val totalInrDeposits = approvedBuy.sumOf { it.inrAmount }
    val totalUsdtVolume = (approvedBuy + approvedSell).sumOf { it.usdtAmount }
    val totalWithdrawals = approvedWithdraw.sumOf { it.inrAmount }
    val totalReferralBonus = referrals.sumOf { it.bonusInrAmount }

    val upiTxCount = transactions.count { it.mode == "UPI" }
    val bankTxCount = transactions.count { it.mode == "BANK" }
    val usdtTxCount = transactions.count { it.mode == "USDT" }
    val totalTxCount = maxOf(1, upiTxCount + bankTxCount + usdtTxCount)

    val byCustomer = transactions
        .filter { it.type == "BUY_USDT" && it.status == "APPROVED" }
        .groupBy { it.userName.ifBlank { it.userEmail } }
    val byDate = transactions
        .filter { it.type == "BUY_USDT" && it.status == "APPROVED" }
        .groupBy { it.dateKey }
        .toSortedMap(compareByDescending { it })

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 800.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isDesktop) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isDesktop) 18.dp else 12.dp)
        ) {
            if (isDesktop) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1.1f)) {
                            VaultHeroCard(
                                title = "Total Approved INR Deposits",
                                primaryValue = formatInr(totalInrDeposits),
                                secondaryLabel = "Total USDT Volume",
                                secondaryValue = formatUsdt(totalUsdtVolume),
                                badge = "${users.size} CUSTOMERS"
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard("Total Withdrawals", formatInr(totalWithdrawals), Icons.Outlined.AccountBalance, Modifier.weight(1f), StatusRejected)
                                MetricCard("Referral Paid", formatInr(totalReferralBonus), Icons.Outlined.CardGiftcard, Modifier.weight(1f), GoldDeep)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard("Pending Approvals", "$pendingApprovals", Icons.Outlined.VerifiedUser, Modifier.weight(1f), StatusPending)
                                MetricCard("Pending Ledger", "$pendingLedger", Icons.Outlined.ReceiptLong, Modifier.weight(1f), EmeraldPrimary)
                                MetricCard("Open Chats", "$openChats", Icons.Outlined.Forum, Modifier.weight(1f), TealAccent)
                            }
                        }
                    }
                }

                item {
                    val referredUsersCount = users.count { it.referredByUid.isNotBlank() }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(0.92f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text("Transactions by Payment Mode", style = MaterialTheme.typography.titleMedium)
                                    ModeBarRow("UPI Transactions", upiTxCount, upiTxCount.toFloat() / totalTxCount, EmeraldPrimary)
                                    ModeBarRow("Bank Transfer Transactions", bankTxCount, bankTxCount.toFloat() / totalTxCount, TealAccent)
                                    ModeBarRow("USDT Crypto Transactions", usdtTxCount, usdtTxCount.toFloat() / totalTxCount, GoldDeep)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Referral Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    KeyValueRow("Total Referred Customers", "$referredUsersCount")
                                    KeyValueRow("Total Bonus Payouts (0.3%)", formatInr(totalReferralBonus), monospace = true)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1.08f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val activeDesktopReport = if (reportView == "MODE") "CUSTOMER" else reportView
                            SegmentedChoiceRow(
                                options = listOf(
                                    "CUSTOMER" to "Customer",
                                    "DATE" to "Date Wise",
                                    "REFERRAL" to "Referrals"
                                ),
                                selected = activeDesktopReport,
                                onSelect = { reportView = it }
                            )

                            when (activeDesktopReport) {
                                "CUSTOMER" -> {
                                    if (byCustomer.isEmpty()) {
                                        EmptyStateCard(Icons.Outlined.People, "No deposits yet", "Customer-wise totals appear once deposits are approved.")
                                    } else {
                                        byCustomer.entries.forEach { (customer, list) ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp)) {
                                                    KeyValueRow(customer, formatInr(list.sumOf { it.inrAmount }), monospace = true)
                                                    KeyValueRow("Approved Deposits", "${list.size} • ${formatUsdt(list.sumOf { it.usdtAmount })}")
                                                }
                                            }
                                        }
                                    }
                                }
                                "DATE" -> {
                                    if (byDate.isEmpty()) {
                                        EmptyStateCard(Icons.Outlined.DateRange, "No date-wise data yet", "Daily INR & USDT deposit totals populate automatically.")
                                    } else {
                                        byDate.entries.forEach { (dateKey, list) ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp)) {
                                                    KeyValueRow(dateKey, formatInr(list.sumOf { it.inrAmount }), monospace = true)
                                                    KeyValueRow("Count & USDT", "${list.size} tx • ${formatUsdt(list.sumOf { it.usdtAmount })}")
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    if (referrals.isEmpty()) {
                                        EmptyStateCard(Icons.Outlined.CardGiftcard, "No referral history yet", "0.3% bonuses record here whenever a referred customer's deposit is approved.")
                                    } else {
                                        referrals.forEach { rec ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp)) {
                                                    KeyValueRow("${rec.referredName} -> ${rec.referrerCode}", "+${formatInr(rec.bonusInrAmount)}", monospace = true)
                                                    KeyValueRow("Deposit • Date", "${formatInr(rec.depositInrAmount)} • ${formatDateTime(rec.createdAt)}")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    VaultHeroCard(
                        title = "Total Approved INR Deposits",
                        primaryValue = formatInr(totalInrDeposits),
                        secondaryLabel = "Total USDT Volume",
                        secondaryValue = formatUsdt(totalUsdtVolume),
                        badge = "${users.size} CUSTOMERS"
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard("Total Withdrawals", formatInr(totalWithdrawals), Icons.Outlined.AccountBalance, Modifier.weight(1f), StatusRejected)
                        MetricCard("Referral Paid", formatInr(totalReferralBonus), Icons.Outlined.CardGiftcard, Modifier.weight(1f), GoldDeep)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard("Pending Approvals", "$pendingApprovals", Icons.Outlined.VerifiedUser, Modifier.weight(1f), StatusPending)
                        MetricCard("Pending Ledger", "$pendingLedger", Icons.Outlined.ReceiptLong, Modifier.weight(1f), EmeraldPrimary)
                        MetricCard("Open Chats", "$openChats", Icons.Outlined.Forum, Modifier.weight(1f), TealAccent)
                    }
                }

                item {
                    SegmentedChoiceRow(
                        options = listOf(
                            "MODE" to "Mode Split",
                            "CUSTOMER" to "Customer",
                            "DATE" to "Date Wise",
                            "REFERRAL" to "Referrals"
                        ),
                        selected = reportView,
                        onSelect = { reportView = it }
                    )
                }

                when (reportView) {
                    "MODE" -> item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Transactions by Payment Mode", style = MaterialTheme.typography.titleMedium)
                                ModeBarRow("UPI Transactions", upiTxCount, upiTxCount.toFloat() / totalTxCount, EmeraldPrimary)
                                ModeBarRow("Bank Transfer Transactions", bankTxCount, bankTxCount.toFloat() / totalTxCount, TealAccent)
                                ModeBarRow("USDT Crypto Transactions", usdtTxCount, usdtTxCount.toFloat() / totalTxCount, GoldDeep)
                            }
                        }
                    }

                    "CUSTOMER" -> {
                        if (byCustomer.isEmpty()) {
                            item { EmptyStateCard(Icons.Outlined.People, "No deposits yet", "Customer-wise totals appear once deposits are approved.") }
                        } else {
                            items(byCustomer.entries.toList(), key = { it.key }) { (customer, list) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        KeyValueRow(customer, formatInr(list.sumOf { it.inrAmount }), monospace = true)
                                        KeyValueRow("Approved Deposits", "${list.size} • ${formatUsdt(list.sumOf { it.usdtAmount })}")
                                    }
                                }
                            }
                        }
                    }

                    "DATE" -> {
                        if (byDate.isEmpty()) {
                            item { EmptyStateCard(Icons.Outlined.DateRange, "No date-wise data yet", "Daily INR & USDT deposit totals populate automatically.") }
                        } else {
                            items(byDate.entries.toList(), key = { it.key }) { (dateKey, list) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        KeyValueRow(dateKey, formatInr(list.sumOf { it.inrAmount }), monospace = true)
                                        KeyValueRow("Count & USDT", "${list.size} tx • ${formatUsdt(list.sumOf { it.usdtAmount })}")
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            val referredUsersCount = users.count { it.referredByUid.isNotBlank() }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    KeyValueRow("Total Referred Customers", "$referredUsersCount")
                                    KeyValueRow("Total Bonus Payouts (0.3%)", formatInr(totalReferralBonus), monospace = true)
                                }
                            }
                        }
                        if (referrals.isEmpty()) {
                            item { EmptyStateCard(Icons.Outlined.CardGiftcard, "No referral history yet", "0.3% bonuses record here whenever a referred customer's deposit is approved.") }
                        } else {
                            items(referrals, key = { it.id.ifBlank { it.sourceTxId } }) { rec ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        KeyValueRow("${rec.referredName} -> ${rec.referrerCode}", "+${formatInr(rec.bonusInrAmount)}", monospace = true)
                                        KeyValueRow("Deposit • Date", "${formatInr(rec.depositInrAmount)} • ${formatDateTime(rec.createdAt)}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeBarRow(label: String, count: Int, ratio: Float, color: androidx.compose.ui.graphics.Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text("$count tx", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
    }
}
