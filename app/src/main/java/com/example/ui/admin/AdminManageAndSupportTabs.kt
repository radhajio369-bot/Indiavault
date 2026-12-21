package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.example.data.*
import com.example.ui.components.*

@Composable
fun AdminSupportInboxTab(
    chats: List<SupportChat>,
    activeChatUid: String?,
    messages: List<SupportMessage>,
    onSelectChat: (String?) -> Unit,
    onReply: (SupportChat, String) -> Unit,
    onSetStatus: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeChat = chats.firstOrNull { it.userId == activeChatUid }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 780.dp

        val chatThreadPane: @Composable (SupportChat, Modifier) -> Unit = { chat, paneMod ->
            SupportChatThreadPanel(
                messages = messages,
                viewerRole = "ADMIN",
                selectedTopic = chat.topic,
                quickReplies = listOf(
                    "KYC approved successfully.",
                    "Deposit verified and credited.",
                    "Withdrawal UTR uploaded to statement.",
                    "Please re-upload a clearer document."
                ),
                onSendMessage = { text -> onReply(chat, text) },
                headerContent = {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (isDesktop) {
                                    Text(chat.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("${chat.userEmail} • ${chat.topic}", style = MaterialTheme.typography.labelSmall)
                            }
                            StatusPill(chat.status)
                            Spacer(Modifier.width(6.dp))
                            TextButton(
                                onClick = {
                                    onSetStatus(chat.userId, if (chat.status == "OPEN") "RESOLVED" else "OPEN")
                                }
                            ) {
                                Text(if (chat.status == "OPEN") "Resolve" else "Reopen")
                            }
                        }
                    }
                },
                modifier = paneMod
            )
        }

        val chatListPane: @Composable (Modifier) -> Unit = { listMod ->
            LazyColumn(
                modifier = listMod,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isDesktop) {
                    item {
                        Text(
                            text = "Tickets (${chats.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
                if (chats.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Forum,
                            title = "No support tickets yet",
                            subtitle = "Customer chats about KYC, deposits, and withdrawals appear here in real time."
                        )
                    }
                } else {
                    items(chats, key = { it.userId }) { chat ->
                        val isSelected = isDesktop && chat.userId == activeChatUid
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectChat(chat.userId) }
                                .testTag("admin_chat_row_${chat.userId}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Text(chat.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (chat.unreadForAdmin > 0) {
                                            Badge { Text("${chat.unreadForAdmin}") }
                                        }
                                        StatusPill(chat.status)
                                    }
                                }
                                Text(
                                    text = "${chat.topic} • ${chat.lastMessage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                                Text(formatDateTime(chat.updatedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (isDesktop) {
            Row(modifier = Modifier.fillMaxSize()) {
                chatListPane(Modifier.width(340.dp).fillMaxHeight())
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (activeChat != null) {
                    chatThreadPane(activeChat, Modifier.weight(1f).fillMaxHeight())
                } else {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Forum,
                            title = "Select a conversation",
                            subtitle = "Choose a customer ticket from the left list to view messages, send quick replies, or resolve the issue."
                        )
                    }
                }
            }
        } else {
            if (activeChat != null) {
                chatThreadPane(activeChat, Modifier.fillMaxSize())
            } else {
                chatListPane(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun AdminManageTab(
    config: PlatformPaymentConfig,
    products: List<FinancialProduct>,
    busy: Boolean,
    onSaveConfig: (PlatformPaymentConfig) -> Unit,
    onSaveProduct: (FinancialProduct) -> Unit,
    onDeleteProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("COMPANY") }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 800.dp

        Column(modifier = Modifier.fillMaxSize()) {
            SegmentedChoiceRow(
                options = listOf("COMPANY" to "Company Bank/USDT", "PRODUCTS" to "3rd-Party Products"),
                selected = mode,
                onSelect = { mode = it },
                modifier = Modifier
                    .padding(horizontal = if (isDesktop) 24.dp else 16.dp, vertical = 10.dp)
                    .then(if (isDesktop) Modifier.widthIn(max = 460.dp) else Modifier.fillMaxWidth())
            )

            if (mode == "COMPANY") {
                var bankName by remember(config.companyBankName) { mutableStateOf(config.companyBankName) }
                var accName by remember(config.companyAccountName) { mutableStateOf(config.companyAccountName) }
                var accNo by remember(config.companyAccountNumber) { mutableStateOf(config.companyAccountNumber) }
                var ifsc by remember(config.companyIfsc) { mutableStateOf(config.companyIfsc) }
                var upiId by remember(config.companyUpiId) { mutableStateOf(config.companyUpiId) }
                var usdtAddr by remember(config.usdtAddress) { mutableStateOf(config.usdtAddress) }
                var usdtNet by remember(config.usdtNetwork) { mutableStateOf(config.usdtNetwork) }
                var usdtQrB64 by remember(config.usdtQrB64) { mutableStateOf(config.usdtQrB64) }
                var buyRate by remember(config.usdtBuyRate) { mutableStateOf(config.usdtBuyRate.toString()) }
                var sellRate by remember(config.usdtSellRate) { mutableStateOf(config.usdtSellRate.toString()) }

                val bankCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Surface(
                        modifier = cardMod,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Company INR Bank & UPI", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(bankName, { bankName = it }, label = { Text("Bank Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(accName, { accName = it }, label = { Text("Account Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(accNo, { accNo = it }, label = { Text("Account Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(ifsc, { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(upiId, { upiId = it }, label = { Text("Company UPI ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        }
                    }
                }

                val usdtCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Surface(
                        modifier = cardMod,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("USDT Scanner & Live Rates", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(usdtNet, { usdtNet = it.uppercase() }, label = { Text("Network (TRC20 / ERC20)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(usdtAddr, { usdtAddr = it }, label = { Text("Company USDT Receive Address") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(buyRate, { buyRate = it }, label = { Text("Buy Rate (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(sellRate, { sellRate = it }, label = { Text("Sell Rate (₹)") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            PhotoUploadField("Upload USDT QR Scanner Image", usdtQrB64, { usdtQrB64 = it })
                            Button(
                                onClick = {
                                    onSaveConfig(
                                        PlatformPaymentConfig(
                                            companyBankName = bankName,
                                            companyAccountName = accName,
                                            companyAccountNumber = accNo,
                                            companyIfsc = ifsc,
                                            companyUpiId = upiId,
                                            usdtAddress = usdtAddr,
                                            usdtNetwork = usdtNet,
                                            usdtQrB64 = usdtQrB64,
                                            usdtBuyRate = buyRate.toDoubleOrNull() ?: 91.50,
                                            usdtSellRate = sellRate.toDoubleOrNull() ?: 89.20
                                        )
                                    )
                                },
                                enabled = !busy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_config_button")
                            ) { Text("Save Company Deposit Details") }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (isDesktop) 24.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isDesktop) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            bankCard(Modifier.weight(1f))
                            usdtCard(Modifier.weight(1f))
                        }
                    } else {
                        bankCard(Modifier.fillMaxWidth())
                        usdtCard(Modifier.fillMaxWidth())
                    }
                }
            } else {
                var editingProduct by remember { mutableStateOf<FinancialProduct?>(null) }

                val productCard: @Composable (FinancialProduct, Modifier) -> Unit = { prod, cardMod ->
                    Surface(
                        modifier = cardMod,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                StatusPill(productCategoryLabel(prod.category))
                                StatusPill(if (prod.active) "ACTIVE" else "CLOSED")
                            }
                            Text(prod.title, style = MaterialTheme.typography.titleMedium)
                            Text("${prod.providerName} • ${prod.interestOrBenefit}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { editingProduct = prod }) { Text("Edit") }
                                TextButton(onClick = { onDeleteProduct(prod.id) }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(if (isDesktop) 24.dp else 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (products.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Storefront,
                                    title = "No products yet",
                                    subtitle = "Tap + Add Product to publish Savings Accounts, Personal Loans, Health Insurance, or Credit Cards."
                                )
                            }
                        } else if (isDesktop) {
                            items(products.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { prod ->
                                        productCard(prod, Modifier.weight(1f))
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(products, key = { it.id }) { prod ->
                                productCard(prod, Modifier.fillMaxWidth())
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }

                    FloatingActionButton(
                        onClick = { editingProduct = FinancialProduct() },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("admin_add_product_fab")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add product")
                    }
                }

                if (editingProduct != null) {
                    ProductEditorDialog(
                        initial = editingProduct!!,
                        onDismiss = { editingProduct = null },
                        onSave = {
                            onSaveProduct(it)
                            editingProduct = null
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initial: FinancialProduct,
    onDismiss: () -> Unit,
    onSave: (FinancialProduct) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var provider by remember { mutableStateOf(initial.providerName) }
    var benefit by remember { mutableStateOf(initial.interestOrBenefit) }
    var highlight by remember { mutableStateOf(initial.highlightText) }
    var description by remember { mutableStateOf(initial.description) }
    var active by remember { mutableStateOf(initial.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Product" else "Edit Product") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentedChoiceRow(
                    options = listOf("SAVINGS_ACCOUNT" to "Savings", "PERSONAL_LOAN" to "Loan"),
                    selected = category,
                    onSelect = { category = it }
                )
                SegmentedChoiceRow(
                    options = listOf("HEALTH_INSURANCE" to "Health", "CREDIT_CARD" to "Card"),
                    selected = category,
                    onSelect = { category = it }
                )
                OutlinedTextField(title, { title = it }, label = { Text("Product Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(provider, { provider = it }, label = { Text("Provider / Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(benefit, { benefit = it }, label = { Text("Interest / Key Benefit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(highlight, { highlight = it }, label = { Text("Highlight Line") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Visible to customers")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title,
                            category = category,
                            providerName = provider,
                            interestOrBenefit = benefit,
                            highlightText = highlight,
                            description = description,
                            active = active
                        )
                    )
                },
                enabled = title.trim().length >= 2 && provider.trim().length >= 2
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
