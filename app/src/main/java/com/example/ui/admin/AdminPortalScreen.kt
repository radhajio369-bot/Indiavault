package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.viewmodel.PortalViewModel

enum class AdminTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    OVERVIEW("Dashboard", Icons.Outlined.Analytics, Icons.Filled.Analytics),
    APPROVALS("Approvals", Icons.Outlined.VerifiedUser, Icons.Filled.VerifiedUser),
    LEDGER("Ledger", Icons.Outlined.ReceiptLong, Icons.Filled.ReceiptLong),
    SUPPORT("Support", Icons.Outlined.Forum, Icons.Filled.Forum),
    MANAGE("Manage", Icons.Outlined.Tune, Icons.Filled.Tune)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    viewModel: PortalViewModel,
    onSwitchToCustomer: () -> Unit,
    onSignOut: () -> Unit
) {
    var currentTab by remember { mutableStateOf(AdminTab.OVERVIEW) }

    val usersState by viewModel.allUsersState.collectAsStateWithLifecycle()
    val txState by viewModel.allTransactionsState.collectAsStateWithLifecycle()
    val bankReqsState by viewModel.allBankRequestsState.collectAsStateWithLifecycle()
    val referralsState by viewModel.allReferralsState.collectAsStateWithLifecycle()
    val productsState by viewModel.allProductsState.collectAsStateWithLifecycle()
    val resetsState by viewModel.allPasswordResetsState.collectAsStateWithLifecycle()
    val configState by viewModel.paymentConfigState.collectAsStateWithLifecycle()
    val chatsState by viewModel.allSupportChatsState.collectAsStateWithLifecycle()
    val activeChatUid by viewModel.activeAdminChatUserId.collectAsStateWithLifecycle()
    val adminMsgsState by viewModel.adminChatMessagesState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val transactions = (txState as? UiState.Success)?.data ?: emptyList()
    val bankRequests = (bankReqsState as? UiState.Success)?.data ?: emptyList()
    val referrals = (referralsState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val passwordResets = (resetsState as? UiState.Success)?.data ?: emptyList()
    val config = (configState as? UiState.Success)?.data ?: PlatformPaymentConfig()
    val chats = (chatsState as? UiState.Success)?.data ?: emptyList()
    val activeMessages = (adminMsgsState as? UiState.Success)?.data ?: emptyList()

    val pendingApprovals = users.count { it.onboardingStatus == "PENDING" } +
        users.count { it.kycStatus == "PENDING" } +
        bankRequests.count { it.status == "PENDING" } +
        passwordResets.count { it.status == "REQUESTED" }
    val pendingLedger = transactions.count { it.status == "PENDING" }
    val unreadChats = chats.sumOf { it.unreadForAdmin }

    val inChatThread = currentTab == AdminTab.SUPPORT && activeChatUid != null
    if (inChatThread) {
        BackHandler { viewModel.selectAdminChat(null) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useSidebar = maxWidth >= 840.dp
        val useRail = maxWidth >= 600.dp && !useSidebar
        val showSinglePaneChat = inChatThread && !useSidebar

        Row(modifier = Modifier.fillMaxSize()) {
            if (useSidebar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .width(248.dp)
                        .fillMaxHeight()
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .safeDrawingPadding()
                                .padding(horizontal = 12.dp, vertical = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "IndiVault",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Admin Console",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            AdminTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val badgeCount = when (tab) {
                                    AdminTab.APPROVALS -> pendingApprovals.toLong()
                                    AdminTab.LEDGER -> pendingLedger.toLong()
                                    AdminTab.SUPPORT -> unreadChats
                                    else -> 0L
                                }
                                NavigationDrawerItem(
                                    label = { Text(tab.label) },
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    badge = if (badgeCount > 0) {
                                        { Badge { Text("$badgeCount") } }
                                    } else null,
                                    modifier = Modifier
                                        .padding(vertical = 2.dp)
                                        .testTag("admin_sidebar_${tab.name.lowercase()}")
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            OutlinedButton(
                                onClick = onSwitchToCustomer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_to_customer_button")
                            ) {
                                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Customer Portal")
                            }
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_sidebar_signout")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sign Out")
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            } else if (useRail && !showSinglePaneChat) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(Modifier.height(12.dp))
                    AdminTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val badgeCount = when (tab) {
                            AdminTab.APPROVALS -> pendingApprovals.toLong()
                            AdminTab.LEDGER -> pendingLedger.toLong()
                            AdminTab.SUPPORT -> unreadChats
                            else -> 0L
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                BadgedBox(badge = { if (badgeCount > 0) Badge { Text("$badgeCount") } }) {
                                    Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("admin_rail_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when {
                                    showSinglePaneChat -> {
                                        val chat = chats.firstOrNull { it.userId == activeChatUid }
                                        chat?.userName ?: "Support Thread"
                                    }
                                    currentTab == AdminTab.OVERVIEW -> "Admin Command"
                                    currentTab == AdminTab.APPROVALS -> "Approvals & KYC"
                                    currentTab == AdminTab.LEDGER -> "Deposits & Payouts"
                                    currentTab == AdminTab.SUPPORT -> "Support Inbox"
                                    else -> "Company & Products"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (showSinglePaneChat) {
                                IconButton(onClick = { viewModel.selectAdminChat(null) }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to inbox")
                                }
                            }
                        },
                        actions = {
                            if (!useSidebar) {
                                TextButton(
                                    onClick = onSwitchToCustomer,
                                    modifier = Modifier.testTag("switch_to_customer_button")
                                ) {
                                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Customer")
                                }
                                IconButton(onClick = onSignOut) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useSidebar && !useRail && !showSinglePaneChat) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                            AdminTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val badgeCount = when (tab) {
                                    AdminTab.APPROVALS -> pendingApprovals.toLong()
                                    AdminTab.LEDGER -> pendingLedger.toLong()
                                    AdminTab.SUPPORT -> unreadChats
                                    else -> 0L
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        BadgedBox(badge = { if (badgeCount > 0) Badge { Text("$badgeCount") } }) {
                                            Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.background
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier.fillMaxSize().widthIn(max = if (useSidebar) 1280.dp else 760.dp)
                    when (currentTab) {
                        AdminTab.OVERVIEW -> AdminOverviewTab(
                            users = users,
                            transactions = transactions,
                            referrals = referrals,
                            pendingApprovals = pendingApprovals,
                            pendingLedger = pendingLedger,
                            openChats = chats.count { it.status == "OPEN" },
                            modifier = contentMod
                        )
                        AdminTab.APPROVALS -> AdminApprovalsTab(
                            users = users,
                            bankRequests = bankRequests,
                            passwordResets = passwordResets,
                            busy = busy,
                            onApproveOnboarding = { uid, st -> viewModel.adminUpdateOnboarding(uid, st) },
                            onReviewKyc = { uid, st, remark -> viewModel.adminUpdateKyc(uid, st, remark) },
                            onResolveBank = { req, ok, remark -> viewModel.adminResolveBankChange(req, ok, remark) },
                            onSendResetLink = { reqId, note -> viewModel.adminSendResetLink(reqId, note) },
                            modifier = contentMod
                        )
                        AdminTab.LEDGER -> AdminLedgerTab(
                            transactions = transactions,
                            busy = busy,
                            onReviewDeposit = { tx, ok, remark -> viewModel.adminReviewDeposit(tx, ok, remark) },
                            onReviewWithdrawal = { tx, ok, utr, dt, remark ->
                                viewModel.adminReviewWithdrawal(tx, ok, utr, dt, remark)
                            },
                            onToggleVerified = { txId, v -> viewModel.adminToggleStatementVerified(txId, v) },
                            modifier = contentMod
                        )
                        AdminTab.SUPPORT -> AdminSupportInboxTab(
                            chats = chats,
                            activeChatUid = activeChatUid,
                            messages = activeMessages,
                            onSelectChat = { viewModel.selectAdminChat(it) },
                            onReply = { chat, text -> viewModel.adminReplyChat(chat, text) },
                            onSetStatus = { uid, st -> viewModel.adminSetChatStatus(uid, st) },
                            modifier = contentMod
                        )
                        AdminTab.MANAGE -> AdminManageTab(
                            config = config,
                            products = products,
                            busy = busy,
                            onSaveConfig = { viewModel.adminSaveConfig(it) },
                            onSaveProduct = { viewModel.adminSaveProduct(it) },
                            onDeleteProduct = { viewModel.adminDeleteProduct(it) },
                            modifier = contentMod
                        )
                    }
                }
            }
        }
    }
}
