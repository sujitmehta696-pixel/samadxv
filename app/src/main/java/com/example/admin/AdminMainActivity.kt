package com.example.admin

import com.example.R

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.admin.data.repository.AdminAuthRepository
import com.example.admin.data.repository.AdminControlRepository
import com.example.admin.ui.screens.AdminAuthScreen
import com.example.admin.ui.screens.AdminUnauthorizedScreen
import com.example.admin.ui.screens.GatewayControlTab
import com.example.admin.ui.screens.KeysControlTab
import com.example.admin.ui.screens.OrdersControlTab
import com.example.admin.ui.screens.PlansControlTab
import com.example.admin.ui.theme.AdminBg
import com.example.admin.ui.theme.AdminCrimson
import com.example.admin.ui.theme.AdminGold
import com.example.admin.ui.theme.AdminMono
import com.example.admin.ui.theme.AdminMuted
import com.example.admin.ui.theme.AdminPanel
import com.example.admin.ui.theme.AdminPanelBorder
import com.example.admin.ui.theme.AdminRajdhani
import com.example.admin.ui.theme.BmwAdminTheme
import com.example.admin.ui.viewmodel.AdminAccessState
import com.example.admin.ui.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class AdminTab(val label: String, val icon: ImageVector) {
    GATEWAY("GATEWAY", Icons.Default.Payments),
    PLANS("PLANS", Icons.Default.AttachMoney),
    KEYS("KEYS", Icons.Default.Key),
    ORDERS("ORDERS", Icons.Default.ReceiptLong)
}

class AdminMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BmwAdminTheme {
                AdminAppRoot()
            }
        }
    }
}

@Composable
private fun AdminAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authRepo = remember { AdminAuthRepository() }
    val currentUser by authRepo.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = FirebaseAuth.getInstance().currentUser)

    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            authRepo.attemptSilentSignIn(context)
        }
    }

    val user = currentUser
    if (user == null) {
        AdminAuthScreen(
            isLoading = loading,
            errorMessage = errorMsg,
            onGoogleSignIn = { activity ->
                scope.launch {
                    loading = true
                    errorMsg = null
                    val res = authRepo.signInInteractive(activity)
                    loading = false
                    res.onFailure { err ->
                        errorMsg = if (err is GetCredentialCancellationException) {
                            "Sign-in cancelled. Select your admin Google account."
                        } else {
                            err.localizedMessage ?: "Admin sign-in failed"
                        }
                    }
                }
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedAdminShell(
                uid = user.uid,
                email = user.email.orEmpty(),
                emailVerified = user.isEmailVerified,
                onSignOut = {
                    scope.launch { authRepo.signOut(context) }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAdminShell(
    uid: String,
    email: String,
    emailVerified: Boolean,
    onSignOut: () -> Unit
) {
    val viewModel: AdminViewModel = viewModel(
        key = "admin_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AdminViewModel(
                    repository = AdminControlRepository(db),
                    adminUid = uid,
                    adminEmail = email,
                    emailVerified = emailVerified
                )
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (state.accessState) {
        AdminAccessState.Checking -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminBg),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AdminGold)
            }
        }
        AdminAccessState.Unauthorized -> {
            AdminUnauthorizedScreen(email = email, uid = uid, onSignOut = onSignOut)
        }
        AdminAccessState.Authorized -> {
            var currentTab by rememberSaveable { mutableStateOf(AdminTab.GATEWAY) }
            val snackbarHostState = remember { SnackbarHostState() }
            val uiScope = rememberCoroutineScope()

            if (currentTab != AdminTab.GATEWAY) {
                BackHandler { currentTab = AdminTab.GATEWAY }
            }

            LaunchedEffect(state.statusMessage) {
                val msg = state.statusMessage
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearMessage()
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AdminBg)
            ) {
                val isExpanded = maxWidth >= 600.dp

                Scaffold(
                    containerColor = AdminBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!isExpanded) {
                            NavigationBar(containerColor = Color(0xFF120A18)) {
                                AdminTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = {
                                            Text(
                                                tab.label,
                                                fontFamily = AdminMono,
                                                fontSize = 9.sp
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AdminGold,
                                            selectedTextColor = AdminGold,
                                            indicatorColor = AdminGold.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isExpanded) {
                            NavigationRail(
                                containerColor = Color(0xFF120A18),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                AdminTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = {
                                            Text(tab.label, fontFamily = AdminMono, fontSize = 9.sp)
                                        }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 640.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AdminPanel,
                                    border = BorderStroke(1.dp, AdminPanelBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "BMW V6 ADMIN",
                                                fontFamily = AdminRajdhani,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp,
                                                color = AdminGold
                                            )
                                            Text(
                                                text = email,
                                                fontFamily = AdminMono,
                                                fontSize = 9.sp,
                                                color = AdminMuted
                                            )
                                        }
                                        IconButton(
                                            onClick = onSignOut,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("admin_sign_out_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = "Sign Out",
                                                tint = AdminCrimson
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))

                                when (currentTab) {
                                    AdminTab.GATEWAY -> GatewayControlTab(
                                        state = state,
                                        onSave = { k, s, u, tg, en ->
                                            viewModel.saveGateway(k, s, u, tg, en)
                                        },
                                        onTestUrl = { u -> viewModel.testBackendUrl(u) }
                                    )
                                    AdminTab.PLANS -> PlansControlTab(
                                        plans = state.plans,
                                        isBusy = state.isBusy,
                                        onUpdatePlan = { id, title, price, hours, badge, active ->
                                            viewModel.updatePlan(id, title, price, hours, badge, active)
                                        },
                                        onRestoreDefaults = { viewModel.seedDefaultPlans() }
                                    )
                                    AdminTab.KEYS -> KeysControlTab(
                                        plans = state.plans,
                                        vouchers = state.vouchers,
                                        licenses = state.licenses,
                                        isBusy = state.isBusy,
                                        onGenerateVoucher = { p, n -> viewModel.generateVoucherKey(p, n) },
                                        onRevokeVoucher = { k -> viewModel.revokeVoucherKey(k) },
                                        onToggleLicenseLock = { l -> viewModel.toggleLicenseLock(l) },
                                        onResetDevice = { u -> viewModel.resetLicenseDevice(u) },
                                        onExtendHours = { l, h -> viewModel.extendLicense(l, h) },
                                        onCopiedMessage = { msg ->
                                            uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                    AdminTab.ORDERS -> OrdersControlTab(orders = state.orders)
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
