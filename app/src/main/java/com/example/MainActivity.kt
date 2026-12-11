package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.FamgatewayClient
import com.example.data.repository.PredictorRepository
import com.example.data.repository.VipAuthRepository
import com.example.data.repository.VipLicenseRepository
import com.example.security.DeviceSecurityHelper
import com.example.ui.components.VipBottomNavBar
import com.example.ui.components.VipPrimaryTabs
import com.example.ui.components.VipStatusBar
import com.example.ui.components.VipTab
import com.example.ui.components.VipTopBar
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FamgatewayCheckoutScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.KeySubscriptionGateScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TelegramGateScreen
import com.example.ui.theme.BmwVipTheme
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.CheckoutUiState
import com.example.ui.viewmodel.PredictorViewModel
import com.example.ui.viewmodel.VipAccessViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BmwVipTheme {
                VipAppRoot()
            }
        }
    }
}

@Composable
private fun VipAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authRepository = remember { VipAuthRepository() }
    val currentUser by authRepository.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = FirebaseAuth.getInstance().currentUser)

    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            authRepository.attemptSilentSignIn(context)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthGateScreen(
            isLoading = authLoading,
            errorMessage = authError,
            onGoogleSignIn = { activity ->
                scope.launch {
                    authLoading = true
                    authError = null
                    val result = authRepository.signInInteractive(activity)
                    authLoading = false
                    result.onFailure { err ->
                        authError = if (err is GetCredentialCancellationException) {
                            "Sign-in cancelled. Select a Google account to continue."
                        } else {
                            err.localizedMessage ?: "Sign-in failed"
                        }
                    }
                }
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedVipFlow(
                userId = user.uid,
                userEmail = user.email.orEmpty(),
                displayName = user.displayName.orEmpty(),
                onSignOut = {
                    scope.launch {
                        authRepository.signOut(context)
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedVipFlow(
    userId: String,
    userEmail: String,
    displayName: String,
    onSignOut: () -> Unit
) {
    val accessViewModel: VipAccessViewModel = viewModel(
        key = "access_$userId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                VipAccessViewModel(
                    licenseRepository = VipLicenseRepository(db),
                    famgatewayClient = FamgatewayClient(),
                    deviceSecurityHelper = DeviceSecurityHelper(app),
                    currentUserId = userId,
                    currentUserEmail = userEmail,
                    currentDisplayName = displayName
                )
            }
        }
    )

    val accessState by accessViewModel.uiState.collectAsStateWithLifecycle()

    if (accessState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = CrimsonPrimary)
        }
        return
    }

    val checkout = accessState.checkoutState
    if (checkout is CheckoutUiState.InAppWebView) {
        FamgatewayCheckoutScreen(
            checkout = checkout,
            onVerifyPayment = { accessViewModel.verifyInAppPayment() },
            onClose = { accessViewModel.closeInAppWebView() }
        )
        return
    }

    if (!accessState.telegramPassed) {
        TelegramGateScreen(
            telegramUrl = accessState.gatewayConfig.telegramUrl,
            onContinue = { accessViewModel.markTelegramPassed() }
        )
        return
    }

    if (!accessState.isPredictorAccessible) {
        KeySubscriptionGateScreen(
            uiState = accessState,
            userEmail = userEmail,
            onUnlockExisting = { accessViewModel.unlockWithExistingLicense() },
            onRedeemKey = { key -> accessViewModel.redeemOrVerifyKey(key) },
            onSelectPlanAndPay = { plan -> accessViewModel.startFamgatewayCheckout(plan) },
            onSignOut = onSignOut
        )
        return
    }

    // Licensed & Active Predictor Shell
    val predictorViewModel: PredictorViewModel = viewModel(
        key = "predictor_$userId",
        factory = viewModelFactory {
            initializer {
                PredictorViewModel(PredictorRepository())
            }
        }
    )
    PredictorShell(
        displayName = displayName,
        userEmail = userEmail,
        accessState = accessState,
        predictorViewModel = predictorViewModel,
        onSignOut = onSignOut
    )
}

@Composable
private fun PredictorShell(
    displayName: String,
    userEmail: String,
    accessState: com.example.ui.viewmodel.VipAccessUiState,
    predictorViewModel: PredictorViewModel,
    onSignOut: () -> Unit
) {
    val predictorState by predictorViewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(VipTab.DASHBOARD) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (currentTab != VipTab.DASHBOARD) {
        BackHandler { currentTab = VipTab.DASHBOARD }
    }

    LaunchedEffect(predictorState.toastMessage) {
        val msg = predictorState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            predictorViewModel.clearToast()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Image(
            painter = painterResource(id = R.drawable.bmw_joker_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xEB050307), Color(0x55050307), Color(0xEB050307))
                    )
                )
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isExpanded) {
                    VipBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it }
                    )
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
                        containerColor = Color(0xEB0A050A),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        VipTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = {
                                    Text(
                                        tab.label,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrimsonPrimary,
                                    selectedTextColor = CrimsonPrimary,
                                    indicatorColor = Color(0x28FF164E)
                                )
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
                            .widthIn(max = 580.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        VipTopBar(
                            onToast = { predictorViewModel.showToast(it) },
                            onSignOut = onSignOut
                        )
                        VipStatusBar(remainingMillis = accessState.remainingMillis)

                        if (currentTab == VipTab.DASHBOARD || currentTab == VipTab.HISTORY) {
                            VipPrimaryTabs(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        when (currentTab) {
                            VipTab.DASHBOARD -> DashboardScreen(
                                state = predictorState,
                                onRunPrediction = { predictorViewModel.runPrediction() },
                                onCopyPrediction = { predictorViewModel.showToast(it) }
                            )
                            VipTab.HISTORY -> HistoryScreen(
                                state = predictorState,
                                onSelectFilter = { predictorViewModel.setFilter(it) }
                            )
                            VipTab.STATS -> StatsScreen(
                                state = predictorState,
                                onCyclePeriod = { predictorViewModel.cycleStatsPeriod() }
                            )
                            VipTab.PROFILE -> ProfileScreen(
                                displayName = displayName,
                                userEmail = userEmail,
                                accessState = accessState,
                                predictorState = predictorState,
                                onToggleNotifications = { predictorViewModel.toggleNotifications() },
                                onToggleSound = { predictorViewModel.toggleSound() },
                                onResetSession = { predictorViewModel.resetSessionStats() },
                                onSignOut = onSignOut
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
