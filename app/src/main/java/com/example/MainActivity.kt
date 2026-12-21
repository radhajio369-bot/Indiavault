package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.*
import com.example.ui.admin.AdminPortalScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.CustomerOnboardingScreen
import com.example.ui.customer.CustomerPortalScreen
import com.example.ui.theme.IndiVaultTheme
import com.example.ui.theme.MidnightEmerald
import com.example.ui.theme.SovereignGold
import com.example.viewmodel.PortalViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IndiVaultTheme {
                IndiVaultApp()
            }
        }
    }
}

@Composable
private fun IndiVaultApp() {
    val context = LocalContext.current
    var firebaseReady by remember { mutableStateOf(isFirebaseReady(context)) }

    if (!firebaseReady) {
        FirebaseSetupRequiredScreen(
            onRetry = { firebaseReady = isFirebaseReady(context) }
        )
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        val uid = user.uid
        key(uid) {
            AuthenticatedPortalRoot(
                uid = uid,
                email = user.email.orEmpty(),
                displayName = user.displayName.orEmpty(),
                isVerifiedAdmin = user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
            )
        }
    }
}

@Composable
private fun FirebaseSetupRequiredScreen(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightEmerald)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = "Firebase configuration missing",
                    tint = SovereignGold,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "IndiVault Setup Needed",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "This APK was built without Firebase configuration (app/google-services.json), so login and live data are turned off.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "1. Open app/google-services.json in AI Studio and copy its text.\n2. In GitHub → Settings → Secrets and variables → Actions, add a secret named GOOGLE_SERVICES_JSON.\n3. Re-run Build Debug APK and install the new APK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SovereignGold,
                        contentColor = MidnightEmerald
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Check Again", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedPortalRoot(
    uid: String,
    email: String,
    displayName: String,
    isVerifiedAdmin: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: PortalViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                PortalViewModel(
                    currentUserId = uid,
                    authEmail = email,
                    authDisplayName = displayName,
                    isAdminUser = isVerifiedAdmin,
                    customerRepo = CustomerRepository(db),
                    adminRepo = AdminRepository(db)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Default admin users to Admin Portal with instant switch to Customer Portal
    var activePortal by remember(isVerifiedAdmin) {
        mutableStateOf(if (isVerifiedAdmin) "ADMIN" else "CUSTOMER")
    }

    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val doSignOut: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activePortal == "ADMIN" && isVerifiedAdmin) {
            AdminPortalScreen(
                viewModel = viewModel,
                onSwitchToCustomer = { activePortal = "CUSTOMER" },
                onSignOut = doSignOut
            )
        } else {
            when (val state = profileState) {
                UiState.Loading -> {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(state.message, color = MaterialTheme.colorScheme.error)
                            Button(onClick = doSignOut) { Text("Sign Out") }
                        }
                    }
                }
                is UiState.Success -> {
                    val profile = state.data
                    if (profile == null) {
                        CustomerOnboardingScreen(
                            defaultName = displayName,
                            defaultEmail = email,
                            busy = busy,
                            onSubmit = { n, m, e, r -> viewModel.submitOnboarding(n, m, e, r) },
                            onSignOut = doSignOut
                        )
                    } else {
                        CustomerPortalScreen(
                            viewModel = viewModel,
                            profile = profile,
                            canSwitchToAdmin = isVerifiedAdmin,
                            onSwitchToAdmin = { activePortal = "ADMIN" },
                            onSignOut = doSignOut
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}
