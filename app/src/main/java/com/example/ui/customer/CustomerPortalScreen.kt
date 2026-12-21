package com.example.ui.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.ui.components.SupportChatThreadPanel
import com.example.viewmodel.PortalViewModel

enum class CustomerTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME("Home", Icons.Outlined.Home, Icons.Filled.Home),
    TRADE("Trade", Icons.Outlined.SwapHoriz, Icons.Filled.SwapHoriz),
    PRODUCTS("Products", Icons.Outlined.Storefront, Icons.Filled.Storefront),
    SUPPORT("Support", Icons.Outlined.SupportAgent, Icons.Filled.SupportAgent),
    PROFILE("Profile", Icons.Outlined.Person, Icons.Filled.Person)
}

sealed interface CustomerSubScreen {
    data object None : CustomerSubScreen
    data object Kyc : CustomerSubScreen
    data object Bank : CustomerSubScreen
    data object Statements : CustomerSubScreen
    data object Referrals : CustomerSubScreen
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPortalScreen(
    viewModel: PortalViewModel,
    profile: UserProfile,
    canSwitchToAdmin: Boolean,
    onSwitchToAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    var currentTab by remember { mutableStateOf(CustomerTab.HOME) }
    var subScreen by remember { mutableStateOf<CustomerSubScreen>(CustomerSubScreen.None) }
    var tradeMode by remember { mutableStateOf("BUY_USDT") }

    val configState by viewModel.paymentConfigState.collectAsStateWithLifecycle()
    val txState by viewModel.myTransactionsState.collectAsStateWithLifecycle()
    val bankReqState by viewModel.myBankRequestsState.collectAsStateWithLifecycle()
    val refState by viewModel.myReferralsState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val appsState by viewModel.myProductAppsState.collectAsStateWithLifecycle()
    val resetsState by viewModel.myPasswordResetsState.collectAsStateWithLifecycle()
    val chatState by viewModel.mySupportChatState.collectAsStateWithLifecycle()
    val msgsState by viewModel.myChatMessagesState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()

    val config = (configState as? UiState.Success)?.data ?: PlatformPaymentConfig()
    val transactions = (txState as? UiState.Success)?.data ?: emptyList()
    val bankRequests = (bankReqState as? UiState.Success)?.data ?: emptyList()
    val referrals = (refState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val productApps = (appsState as? UiState.Success)?.data ?: emptyList()
    val passwordResets = (resetsState as? UiState.Success)?.data ?: emptyList()
    val supportChat = (chatState as? UiState.Success)?.data
    val chatMessages = (msgsState as? UiState.Success)?.data ?: emptyList()
    val unreadSupport = supportChat?.unreadForCustomer ?: 0L

    var chatTopic by remember(supportChat?.topic) { mutableStateOf(supportChat?.topic ?: "KYC") }

    LaunchedEffect(currentTab, unreadSupport) {
        if (currentTab == CustomerTab.SUPPORT && unreadSupport > 0L) {
            viewModel.markCustomerChatRead()
        }
    }

    if (subScreen != CustomerSubScreen.None) {
        BackHandler { subScreen = CustomerSubScreen.None }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useSidebar = maxWidth >= 840.dp
        val useRail = maxWidth >= 600.dp && !useSidebar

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
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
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
                                        text = "Customer Portal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            CustomerTab.entries.forEach { tab ->
                                val selected = currentTab == tab && subScreen == CustomerSubScreen.None
                                NavigationDrawerItem(
                                    label = { Text(tab.label) },
                                    selected = selected,
                                    onClick = {
                                        subScreen = CustomerSubScreen.None
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    badge = if (tab == CustomerTab.SUPPORT && unreadSupport > 0) {
                                        { Badge { Text("$unreadSupport") } }
                                    } else null,
                                    modifier = Modifier
                                        .padding(vertical = 2.dp)
                                        .testTag("customer_sidebar_${tab.name.lowercase()}")
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            if (canSwitchToAdmin) {
                                OutlinedButton(
                                    onClick = onSwitchToAdmin,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("switch_to_admin_button")
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Admin Console")
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            TextButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("customer_sidebar_signout")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sign Out")
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            } else if (useRail && subScreen == CustomerSubScreen.None) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(12.dp))
                    CustomerTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (tab == CustomerTab.SUPPORT && unreadSupport > 0) {
                                            Badge { Text("$unreadSupport") }
                                        }
                                    }
                                ) {
                                    Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("customer_rail_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = when (subScreen) {
                                        CustomerSubScreen.Kyc -> "KYC Verification"
                                        CustomerSubScreen.Bank -> "Bank & UPI Details"
                                        CustomerSubScreen.Statements -> "All Statements"
                                        CustomerSubScreen.Referrals -> "Refer & Earn (0.3%)"
                                        CustomerSubScreen.None -> when (currentTab) {
                                            CustomerTab.HOME -> if (useSidebar) "Dashboard Overview" else "IndiVault"
                                            CustomerTab.TRADE -> "USDT & Withdraw"
                                            CustomerTab.PRODUCTS -> "Financial Products"
                                            CustomerTab.SUPPORT -> "Live Support Chat"
                                            CustomerTab.PROFILE -> "My Profile"
                                        }
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        navigationIcon = {
                            if (subScreen != CustomerSubScreen.None) {
                                IconButton(onClick = { subScreen = CustomerSubScreen.None }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        },
                        actions = {
                            if (!useSidebar && canSwitchToAdmin && subScreen == CustomerSubScreen.None) {
                                TextButton(
                                    onClick = onSwitchToAdmin,
                                    modifier = Modifier.testTag("switch_to_admin_button")
                                ) {
                                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Admin")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useSidebar && !useRail && subScreen == CustomerSubScreen.None) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            CustomerTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (tab == CustomerTab.SUPPORT && unreadSupport > 0) {
                                                    Badge { Text("$unreadSupport") }
                                                }
                                            }
                                        ) {
                                            Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("customer_nav_${tab.name.lowercase()}")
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
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (useSidebar) 1240.dp else 720.dp)
                    val formModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (subScreen) {
                        CustomerSubScreen.Kyc -> CustomerKycScreen(
                            profile = profile,
                            busy = busy,
                            onSubmitKyc = { a, p, f, b, pan -> viewModel.submitKyc(a, p, f, b, pan) },
                            modifier = formModifier
                        )
                        CustomerSubScreen.Bank -> CustomerBankScreen(
                            profile = profile,
                            requests = bankRequests,
                            busy = busy,
                            onSaveBank = { acc, ifsc, name, bank, upi ->
                                viewModel.saveBankDetails(acc, ifsc, name, bank, upi)
                            },
                            onRequestChange = { acc, ifsc, name, bank, upi, reason ->
                                viewModel.requestBankChange(profile.name, acc, ifsc, name, bank, upi, reason)
                            },
                            modifier = contentModifier
                        )
                        CustomerSubScreen.Statements -> CustomerStatementsScreen(
                            transactions = transactions,
                            modifier = contentModifier
                        )
                        CustomerSubScreen.Referrals -> CustomerReferralsScreen(
                            profile = profile,
                            referrals = referrals,
                            modifier = contentModifier
                        )
                        CustomerSubScreen.None -> when (currentTab) {
                            CustomerTab.HOME -> CustomerDashboardTab(
                                profile = profile,
                                config = config,
                                transactions = transactions,
                                referrals = referrals,
                                unreadSupport = unreadSupport,
                                onNavigateTrade = { mode ->
                                    tradeMode = mode
                                    currentTab = CustomerTab.TRADE
                                },
                                onOpenKyc = { subScreen = CustomerSubScreen.Kyc },
                                onOpenBank = { subScreen = CustomerSubScreen.Bank },
                                onOpenStatements = { subScreen = CustomerSubScreen.Statements },
                                onOpenReferrals = { subScreen = CustomerSubScreen.Referrals },
                                onOpenSupport = { currentTab = CustomerTab.SUPPORT },
                                modifier = contentModifier
                            )
                            CustomerTab.TRADE -> CustomerTradeTab(
                                profile = profile,
                                config = config,
                                selectedMode = tradeMode,
                                onModeChange = { tradeMode = it },
                                busy = busy,
                                onSubmitTx = { type, mode, inr, usdt, rate, ref, hash, receipt ->
                                    viewModel.submitTransaction(profile, type, mode, inr, usdt, rate, ref, hash, receipt)
                                },
                                modifier = contentModifier
                            )
                            CustomerTab.PRODUCTS -> CustomerProductsTab(
                                products = products,
                                applications = productApps,
                                busy = busy,
                                onApply = { product -> viewModel.applyForProduct(profile, product) },
                                modifier = contentModifier
                            )
                            CustomerTab.SUPPORT -> SupportChatThreadPanel(
                                messages = chatMessages,
                                viewerRole = "CUSTOMER",
                                selectedTopic = chatTopic,
                                onTopicSelected = { chatTopic = it },
                                quickReplies = listOf(
                                    "Please check my KYC status",
                                    "My deposit receipt is uploaded",
                                    "Withdrawal UTR inquiry"
                                ),
                                onSendMessage = { text ->
                                    viewModel.sendCustomerMessage(profile, chatTopic, text, supportChat)
                                },
                                modifier = contentModifier
                            )
                            CustomerTab.PROFILE -> CustomerProfileTab(
                                profile = profile,
                                passwordResets = passwordResets,
                                busy = busy,
                                onUpdateProfile = { n, m -> viewModel.updateProfile(n, m) },
                                onRequestPasswordReset = { email -> viewModel.requestPasswordReset(profile, email) },
                                onOpenKyc = { subScreen = CustomerSubScreen.Kyc },
                                onOpenBank = { subScreen = CustomerSubScreen.Bank },
                                onOpenReferrals = { subScreen = CustomerSubScreen.Referrals },
                                onSignOut = onSignOut,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }
}
