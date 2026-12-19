package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CustomerStatementsScreen(
    transactions: List<LedgerTransaction>,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(transactions, filter) {
        if (filter == "ALL") transactions else transactions.filter { it.type == filter }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to "All",
                "BUY_USDT" to "Buy USDT",
                "SELL_USDT" to "Sell USDT",
                "WITHDRAWAL" to "Withdrawals",
                "REFERRAL_BONUS" to "Referral 0.3%"
            ).forEach { (key, label) ->
                FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.ReceiptLong,
                        title = "No matching statements",
                        subtitle = "All deposits, withdrawals, and referral bonuses appear with date and time."
                    )
                }
            } else {
                items(filtered, key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                    TransactionRowCard(tx)
                }
            }
        }
    }
}

@Composable
fun CustomerReferralsScreen(
    profile: UserProfile,
    referrals: List<ReferralRecord>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalBonus = referrals.sumOf { it.bonusInrAmount }
    val uniqueCustomers = referrals.map { it.referredUid }.distinct().size
    val groupedByDate = referrals.groupBy { it.dateKey }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultHeroCard(
                title = "Total 0.3% Referral Earnings",
                primaryValue = formatInr(totalBonus),
                secondaryLabel = "Referred Active Users",
                secondaryValue = "$uniqueCustomers",
                badge = "0.3% PER DEPOSIT"
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = profile.referralCode,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.surface
                    )
                    Button(
                        onClick = { copyToClipboard(context, "Referral Code", profile.referralCode) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldDeep,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Code")
                    }
                }
            }
        }

        item {
            SectionHeader("Daily Referral Transactions (Date & Time Wise)")
        }

        if (referrals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CardGiftcard,
                    title = "No referral bonuses yet",
                    subtitle = "Share your code ${profile.referralCode}. Earn 0.3% automatically on every approved deposit."
                )
            }
        } else {
            groupedByDate.forEach { (dateKey, dayList) ->
                item {
                    val dayTotal = dayList.sumOf { it.bonusInrAmount }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(dateKey, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Day Total: ${formatInr(dayTotal)}", style = MaterialTheme.typography.labelLarge)
                    }
                }
                items(dayList, key = { it.id.ifBlank { it.sourceTxId } }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                Text(rec.referredName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "+${formatInr(rec.bonusInrAmount)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            KeyValueRow("Deposit Amount", formatInr(rec.depositInrAmount), monospace = true)
                            KeyValueRow("Date & Time", formatDateTime(rec.createdAt))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProductsTab(
    products: List<FinancialProduct>,
    applications: List<ProductApplication>,
    busy: Boolean,
    onApply: (FinancialProduct) -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf("ALL") }
    val filtered = remember(products, category) {
        if (category == "ALL") products else products.filter { it.category == category }
    }
    val appliedIds = remember(applications) { applications.map { it.productId }.toSet() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Image(
                painter = painterResource(id = R.drawable.img_products_banner),
                contentDescription = "Third-party financial products banner",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = category == "ALL", onClick = { category = "ALL" }, label = { Text("All") })
                PRODUCT_CATEGORIES.forEach { (code, label) ->
                    FilterChip(selected = category == code, onClick = { category = code }, label = { Text(label) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Storefront,
                    title = "No products published yet",
                    subtitle = "Admin publishes verified Savings Accounts, Personal Loans, Health Insurance, and Credit Cards here."
                )
            }
        } else {
            items(filtered, key = { it.id }) { prod ->
                val isApplied = prod.id in appliedIds
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            StatusPill(productCategoryLabel(prod.category))
                            Text(prod.interestOrBenefit, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(prod.title, style = MaterialTheme.typography.titleMedium)
                        Text(prod.providerName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (prod.highlightText.isNotBlank()) {
                            Text(prod.highlightText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Text(prod.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { onApply(prod) },
                            enabled = !busy && !isApplied,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isApplied) "Application Submitted" else "Apply Now")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProfileTab(
    profile: UserProfile,
    passwordResets: List<PasswordResetRequest>,
    busy: Boolean,
    onUpdateProfile: (name: String, mobile: String) -> Unit,
    onRequestPasswordReset: (email: String) -> Unit,
    onOpenKyc: () -> Unit,
    onOpenBank: () -> Unit,
    onOpenReferrals: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var mobile by remember(profile.mobile) { mutableStateOf(profile.mobile) }
    var resetEmail by remember(profile.email) { mutableStateOf(profile.email) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Profile Management", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                KeyValueRow("Email Address", profile.email)
                KeyValueRow("Onboarding Status", profile.onboardingStatus)
                KeyValueRow("Referral Code", profile.referralCode, monospace = true)
                Button(
                    onClick = { onUpdateProfile(name, mobile) },
                    enabled = !busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Profile Changes")
                }
            }
        }

        // Quick Profile Links
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                ListItem(
                    headlineContent = { Text("KYC Documents & Status") },
                    supportingContent = { Text("Aadhaar front/back & PAN card") },
                    leadingContent = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                    trailingContent = { StatusPill(profile.kycStatus) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
                )
                HorizontalDivider()
                TextButton(onClick = onOpenKyc, modifier = Modifier.fillMaxWidth()) { Text("Manage KYC") }
                HorizontalDivider()
                TextButton(onClick = onOpenBank, modifier = Modifier.fillMaxWidth()) { Text("Manage Bank Account & UPI ID") }
                HorizontalDivider()
                TextButton(onClick = onOpenReferrals, modifier = Modifier.fillMaxWidth()) { Text("View Referrals & 0.3% History") }
            }
        }

        // Password Reset via Email Verification Request
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Password Change (Email Verification)", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Request an email verification reset link. Your account uses Google Sign-In for protection; Admin can also send a reset link directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Registered Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedButton(
                    onClick = { onRequestPasswordReset(resetEmail) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("request_password_reset_button")
                ) {
                    Icon(Icons.Outlined.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Request Reset Link")
                }
                passwordResets.take(2).forEach { req ->
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(formatDateTime(req.createdAt), style = MaterialTheme.typography.labelSmall)
                        StatusPill(req.status)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("customer_sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Sign Out")
        }
    }
}
