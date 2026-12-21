package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.auth.OnboardingStatusBanner
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun CustomerDashboardTab(
    profile: UserProfile,
    config: PlatformPaymentConfig,
    transactions: List<LedgerTransaction>,
    referrals: List<ReferralRecord>,
    unreadSupport: Long,
    onNavigateTrade: (String) -> Unit,
    onOpenKyc: () -> Unit,
    onOpenBank: () -> Unit,
    onOpenStatements: () -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBonus = referrals.sumOf { it.bonusInrAmount }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 780.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isDesktop) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isDesktop) 18.dp else 14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Welcome back,",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = profile.name.ifBlank { "Customer" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    StatusPill(profile.kycStatus)
                }
            }

            if (profile.onboardingStatus != "APPROVED") {
                item { OnboardingStatusBanner(profile) }
            }

            if (isDesktop) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            VaultHeroCard(
                                title = "Available INR Balance",
                                primaryValue = formatInr(profile.inrBalance),
                                secondaryLabel = "USDT Wallet",
                                secondaryValue = formatUsdt(profile.usdtBalance),
                                badge = "BUY ₹${config.usdtBuyRate} • SELL ₹${config.usdtSellRate}"
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HeroActionPill("Buy USDT", Icons.Outlined.ArrowDownward, Modifier.weight(1f).testTag("hero_buy_usdt")) {
                                        onNavigateTrade("BUY_USDT")
                                    }
                                    HeroActionPill("Sell USDT", Icons.Outlined.ArrowUpward, Modifier.weight(1f).testTag("hero_sell_usdt")) {
                                        onNavigateTrade("SELL_USDT")
                                    }
                                    HeroActionPill("Withdraw", Icons.Outlined.AccountBalance, Modifier.weight(1f).testTag("hero_withdraw")) {
                                        onNavigateTrade("WITHDRAWAL")
                                    }
                                }
                            }

                            SectionHeader("Quick Services")
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    QuickTile("KYC Status", profile.kycStatus.replace("_", " "), Icons.Outlined.Badge, Modifier.weight(1f), onOpenKyc)
                                    QuickTile("Bank & UPI", if (profile.upiId.isNotBlank() || profile.bankAccountNumber.isNotBlank()) "Linked" else "Setup now", Icons.Outlined.AccountBalanceWallet, Modifier.weight(1f), onOpenBank)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    QuickTile("Statements", "Full date/time log", Icons.Outlined.Description, Modifier.weight(1f), onOpenStatements)
                                    QuickTile(
                                        "Live Support",
                                        if (unreadSupport > 0) "$unreadSupport new reply" else "KYC • Deposit • Payout",
                                        Icons.Outlined.SupportAgent,
                                        Modifier.weight(1f),
                                        onOpenSupport
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MetricCard(
                                    label = "Referral Bonus (0.3%)",
                                    value = formatInr(totalBonus),
                                    icon = Icons.Outlined.CardGiftcard,
                                    accent = GoldDeep,
                                    modifier = Modifier.weight(1f).clickable { onOpenReferrals() }
                                )
                                MetricCard(
                                    label = "Total Transactions",
                                    value = "${transactions.size}",
                                    icon = Icons.Outlined.ReceiptLong,
                                    accent = EmeraldPrimary,
                                    modifier = Modifier.weight(1f).clickable { onOpenStatements() }
                                )
                            }

                            SectionHeader("Recent Statements", actionText = "View All", onAction = onOpenStatements)
                            if (transactions.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.SwapHoriz,
                                    title = "No transactions yet",
                                    subtitle = "Buy or sell USDT using INR/UPI/Bank to see your live verified ledger here."
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    transactions.take(6).forEach { tx ->
                                        TransactionRowCard(tx)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    VaultHeroCard(
                        title = "Available INR Balance",
                        primaryValue = formatInr(profile.inrBalance),
                        secondaryLabel = "USDT Wallet",
                        secondaryValue = formatUsdt(profile.usdtBalance),
                        badge = "BUY ₹${config.usdtBuyRate} • SELL ₹${config.usdtSellRate}"
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroActionPill("Buy USDT", Icons.Outlined.ArrowDownward, Modifier.weight(1f).testTag("hero_buy_usdt")) {
                                onNavigateTrade("BUY_USDT")
                            }
                            HeroActionPill("Sell USDT", Icons.Outlined.ArrowUpward, Modifier.weight(1f).testTag("hero_sell_usdt")) {
                                onNavigateTrade("SELL_USDT")
                            }
                            HeroActionPill("Withdraw", Icons.Outlined.AccountBalance, Modifier.weight(1f).testTag("hero_withdraw")) {
                                onNavigateTrade("WITHDRAWAL")
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(
                            label = "Referral Bonus (0.3%)",
                            value = formatInr(totalBonus),
                            icon = Icons.Outlined.CardGiftcard,
                            accent = GoldDeep,
                            modifier = Modifier.weight(1f).clickable { onOpenReferrals() }
                        )
                        MetricCard(
                            label = "Total Transactions",
                            value = "${transactions.size}",
                            icon = Icons.Outlined.ReceiptLong,
                            accent = EmeraldPrimary,
                            modifier = Modifier.weight(1f).clickable { onOpenStatements() }
                        )
                    }
                }

                item { SectionHeader("Quick Services") }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickTile("KYC Status", profile.kycStatus.replace("_", " "), Icons.Outlined.Badge, Modifier.weight(1f), onOpenKyc)
                            QuickTile("Bank & UPI", if (profile.upiId.isNotBlank() || profile.bankAccountNumber.isNotBlank()) "Linked" else "Setup now", Icons.Outlined.AccountBalanceWallet, Modifier.weight(1f), onOpenBank)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickTile("Statements", "Full date/time log", Icons.Outlined.Description, Modifier.weight(1f), onOpenStatements)
                            QuickTile(
                                "Live Support",
                                if (unreadSupport > 0) "$unreadSupport new reply" else "KYC • Deposit • Payout",
                                Icons.Outlined.SupportAgent,
                                Modifier.weight(1f),
                                onOpenSupport
                            )
                        }
                    }
                }

                item {
                    SectionHeader("Recent Statements", actionText = "View All", onAction = onOpenStatements)
                }

                if (transactions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.SwapHoriz,
                            title = "No transactions yet",
                            subtitle = "Buy or sell USDT using INR/UPI/Bank to see your live verified ledger here."
                        )
                    }
                } else {
                    items(transactions.take(5), key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                        TransactionRowCard(tx)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = SovereignGold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TransactionRowCard(tx: LedgerTransaction, trailing: @Composable (() -> Unit)? = null) {
    val icon = when (tx.type) {
        "BUY_USDT" -> Icons.Outlined.ArrowDownward
        "SELL_USDT" -> Icons.Outlined.ArrowUpward
        "WITHDRAWAL" -> Icons.Outlined.AccountBalance
        else -> Icons.Outlined.CardGiftcard
    }
    val title = when (tx.type) {
        "BUY_USDT" -> "Buy USDT (${tx.mode})"
        "SELL_USDT" -> "Sell USDT (${tx.mode})"
        "WITHDRAWAL" -> "INR Withdrawal (${tx.mode})"
        else -> "Referral Bonus (0.3%)"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        formatDateTime(tx.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (tx.inrAmount > 0) formatInr(tx.inrAmount) else formatUsdt(tx.usdtAmount),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(tx.status)
                }
            }
            if (tx.usdtAmount > 0 && tx.inrAmount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                KeyValueRow("USDT Equivalent", formatUsdt(tx.usdtAmount), monospace = true)
            }
            if (tx.referenceNo.isNotBlank()) KeyValueRow("Reference / UTR", tx.referenceNo, monospace = true)
            if (tx.txHash.isNotBlank()) KeyValueRow("TX Hash", tx.txHash, monospace = true)
            if (tx.payoutUtr.isNotBlank()) KeyValueRow("Payout UTR", tx.payoutUtr, monospace = true)
            if (tx.payoutTimestampText.isNotBlank()) KeyValueRow("Payout Time", tx.payoutTimestampText)
            if (tx.adminRemark.isNotBlank()) KeyValueRow("Remark", tx.adminRemark)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (tx.statementVerified) "Statement Verified by Admin" else "Pending Statement Verification",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tx.statementVerified) StatusApproved else MaterialTheme.colorScheme.onSurfaceVariant
                )
                trailing?.invoke()
            }
        }
    }
}
