package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GatewayConfig
import com.example.data.model.LicenseStatus
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserLicense
import com.example.data.remote.FamgatewayClient
import com.example.data.repository.VipLicenseRepository
import com.example.security.DeviceSecurityHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CheckoutUiState {
    data object Idle : CheckoutUiState
    data class CreatingOrder(val plan: SubscriptionPlan) : CheckoutUiState
    data class InAppWebView(
        val orderId: String,
        val gatewayOrderId: String,
        val paymentUrl: String,
        val inlineHtml: String?,
        val plan: SubscriptionPlan,
        val isVerifying: Boolean = false,
        val statusMessage: String? = null
    ) : CheckoutUiState
}

data class VipAccessUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val gatewayConfig: GatewayConfig = GatewayConfig(),
    val plans: List<SubscriptionPlan> = emptyList(),
    val license: UserLicense? = null,
    val deviceId: String = "",
    val nowMillis: Long = System.currentTimeMillis(),
    val telegramPassed: Boolean = false,
    val sessionUnlocked: Boolean = false,
    val keyActionMessage: String? = null,
    val keyActionError: Boolean = false,
    val isRedeemingKey: Boolean = false,
    val checkoutState: CheckoutUiState = CheckoutUiState.Idle
) {
    val hasValidLicense: Boolean
        get() = deviceId.isNotBlank() && (license?.isValidAt(deviceId, nowMillis) == true)

    val isPredictorAccessible: Boolean
        get() = hasValidLicense && sessionUnlocked

    val remainingMillis: Long
        get() = license?.remainingMillis(nowMillis) ?: 0L

    val lockReason: String?
        get() {
            val lic = license ?: return null
            return when {
                lic.parsedStatus == LicenseStatus.LOCKED -> "ACCESS LOCKED BY ADMIN"
                lic.isExpiredAt(nowMillis) -> "SUBSCRIPTION EXPIRED · RENEW PLAN TO CONTINUE"
                lic.deviceId.isNotBlank() && deviceId.isNotBlank() && lic.deviceId != deviceId ->
                    "KEY BOUND TO ANOTHER DEVICE"
                else -> null
            }
        }
}

class VipAccessViewModel(
    private val licenseRepository: VipLicenseRepository,
    private val famgatewayClient: FamgatewayClient,
    private val deviceSecurityHelper: DeviceSecurityHelper,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val currentDisplayName: String
) : ViewModel() {

    private val deviceIdFlow = MutableStateFlow("")
    private val telegramPassedFlow = MutableStateFlow(false)
    private val sessionUnlockedFlow = MutableStateFlow(false)
    private val keyFeedbackFlow = MutableStateFlow<Pair<String?, Boolean>>(null to false)
    private val isRedeemingFlow = MutableStateFlow(false)
    private val checkoutFlow = MutableStateFlow<CheckoutUiState>(CheckoutUiState.Idle)
    private val streamErrorFlow = MutableStateFlow<String?>(null)

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    private val gatewayFlow = licenseRepository.observeGatewayConfig()
        .catch { err ->
            handleStreamError(err)
            emit(GatewayConfig())
        }

    private val plansFlow = licenseRepository.observePlans()
        .catch { err ->
            handleStreamError(err)
            emit(emptyList())
        }

    private val licenseFlow = licenseRepository.observeUserLicense(currentUserId)
        .catch { err ->
            handleStreamError(err)
            emit(null)
        }

    val uiState: StateFlow<VipAccessUiState> = combine(
        gatewayFlow,
        plansFlow,
        licenseFlow,
        deviceIdFlow,
        tickerFlow,
        telegramPassedFlow,
        sessionUnlockedFlow,
        keyFeedbackFlow,
        isRedeemingFlow,
        checkoutFlow,
        streamErrorFlow
    ) { values ->
        val gateway = values[0] as GatewayConfig
        @Suppress("UNCHECKED_CAST")
        val plans = values[1] as List<SubscriptionPlan>
        val license = values[2] as UserLicense?
        val devId = values[3] as String
        val now = values[4] as Long
        val tgPassed = values[5] as Boolean
        val unlocked = values[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val feedback = values[7] as Pair<String?, Boolean>
        val redeeming = values[8] as Boolean
        val checkout = values[9] as CheckoutUiState
        val errMsg = values[10] as String?

        val validNow = devId.isNotBlank() && (license?.isValidAt(devId, now) == true)
        if (!validNow && unlocked) {
            sessionUnlockedFlow.value = false
        }

        VipAccessUiState(
            isLoading = devId.isBlank(),
            errorMessage = errMsg,
            gatewayConfig = gateway,
            plans = plans,
            license = license,
            deviceId = devId,
            nowMillis = now,
            telegramPassed = tgPassed,
            sessionUnlocked = unlocked && validNow,
            keyActionMessage = feedback.first,
            keyActionError = feedback.second,
            isRedeemingKey = redeeming,
            checkoutState = checkout
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = VipAccessUiState()
    )

    init {
        viewModelScope.launch {
            val id = deviceSecurityHelper.getOrCreateBoundDeviceId()
            deviceIdFlow.value = id
            licenseRepository.syncUserProfile(
                userId = currentUserId,
                displayName = currentDisplayName,
                email = currentUserEmail,
                deviceId = id
            )
        }
    }

    fun markTelegramPassed() {
        telegramPassedFlow.value = true
    }

    fun unlockWithExistingLicense() {
        val state = uiState.value
        val lic = state.license
        if (lic != null && state.deviceId.isNotBlank()) {
            if (lic.deviceId.isBlank()) {
                viewModelScope.launch {
                    isRedeemingFlow.value = true
                    val res = licenseRepository.bindDeviceIfUnbound(currentUserId, state.deviceId)
                    isRedeemingFlow.value = false
                    res.onSuccess {
                        sessionUnlockedFlow.value = true
                        keyFeedbackFlow.value = "ACCESS GRANTED" to false
                    }.onFailure {
                        keyFeedbackFlow.value = (it.localizedMessage ?: "FAILED TO BIND DEVICE") to true
                    }
                }
            } else if (state.hasValidLicense) {
                sessionUnlockedFlow.value = true
                keyFeedbackFlow.value = "ACCESS GRANTED" to false
            } else {
                keyFeedbackFlow.value = (state.lockReason ?: "SUBSCRIPTION REQUIRED") to true
            }
        }
    }

    fun redeemOrVerifyKey(rawKey: String) {
        val devId = deviceIdFlow.value
        if (devId.isBlank()) return
        viewModelScope.launch {
            isRedeemingFlow.value = true
            keyFeedbackFlow.value = null to false
            val result = licenseRepository.redeemOrVerifyKey(
                userId = currentUserId,
                userEmail = currentUserEmail,
                rawKeyCode = rawKey,
                deviceId = devId
            )
            isRedeemingFlow.value = false
            result.onSuccess {
                keyFeedbackFlow.value = "ACCESS GRANTED · KEY BOUND TO DEVICE" to false
                sessionUnlockedFlow.value = true
            }.onFailure { err ->
                keyFeedbackFlow.value = (err.message ?: "INVALID ACCESS KEY") to true
            }
        }
    }

    fun startFamgatewayCheckout(plan: SubscriptionPlan) {
        val state = uiState.value
        val gateway = state.gatewayConfig
        if (!gateway.gatewayEnabled) {
            keyFeedbackFlow.value = "PAYMENT GATEWAY PAUSED BY ADMIN" to true
            return
        }
        if (gateway.backendUrl.isBlank() || gateway.famgatewayApiKey.isBlank()) {
            keyFeedbackFlow.value = "ADMIN HAS NOT CONFIGURED FAMGATEWAY URL / API KEY YET" to true
            return
        }
        if (state.license?.parsedStatus == LicenseStatus.LOCKED) {
            keyFeedbackFlow.value = "ACCOUNT LOCKED BY ADMIN · CONTACT SUPPORT" to true
            return
        }

        val devId = state.deviceId
        if (devId.isBlank()) return

        viewModelScope.launch {
            keyFeedbackFlow.value = null to false
            checkoutFlow.value = CheckoutUiState.CreatingOrder(plan)

            val orderResult = licenseRepository.createPendingOrder(
                userId = currentUserId,
                userEmail = currentUserEmail,
                plan = plan,
                deviceId = devId
            )

            orderResult.onFailure { err ->
                checkoutFlow.value = CheckoutUiState.Idle
                keyFeedbackFlow.value = (err.localizedMessage ?: "ORDER CREATION FAILED") to true
                return@launch
            }

            val orderId = orderResult.getOrThrow()
            val gwResult = famgatewayClient.createCheckoutOrder(
                backendUrl = gateway.backendUrl,
                apiKey = gateway.famgatewayApiKey,
                orderId = orderId,
                amountInr = plan.priceInr,
                planId = plan.id,
                userId = currentUserId,
                userEmail = currentUserEmail,
                deviceId = devId
            )

            gwResult.onFailure { err ->
                checkoutFlow.value = CheckoutUiState.Idle
                keyFeedbackFlow.value = (err.message ?: "GATEWAY CONNECTION FAILED") to true
                return@launch
            }

            val session = gwResult.getOrThrow()
            licenseRepository.attachGatewayCheckoutInfo(
                orderId = orderId,
                gatewayOrderId = session.gatewayOrderId,
                paymentUrl = session.paymentUrl
            )

            checkoutFlow.value = CheckoutUiState.InAppWebView(
                orderId = orderId,
                gatewayOrderId = session.gatewayOrderId,
                paymentUrl = session.paymentUrl,
                inlineHtml = session.inlineHtml,
                plan = plan
            )
        }
    }

    fun verifyInAppPayment() {
        val current = checkoutFlow.value as? CheckoutUiState.InAppWebView ?: return
        if (current.isVerifying) return
        val gateway = uiState.value.gatewayConfig
        val devId = deviceIdFlow.value
        if (devId.isBlank()) return

        viewModelScope.launch {
            checkoutFlow.value = current.copy(
                isVerifying = true,
                statusMessage = "VERIFYING PAYMENT WITH GATEWAY..."
            )

            val verifyResult = famgatewayClient.verifyOrderStatus(
                backendUrl = gateway.backendUrl,
                apiKey = gateway.famgatewayApiKey,
                orderId = current.orderId,
                gatewayOrderId = current.gatewayOrderId
            )

            verifyResult.onFailure { err ->
                checkoutFlow.value = current.copy(
                    isVerifying = false,
                    statusMessage = err.message ?: "Verification check failed"
                )
                return@launch
            }

            val verification = verifyResult.getOrThrow()
            if (!verification.paid) {
                checkoutFlow.value = current.copy(
                    isVerifying = false,
                    statusMessage = "Payment not confirmed yet (${verification.statusLabel}). Complete payment inside checkout and tap Verify."
                )
                return@launch
            }

            val activateResult = licenseRepository.completePaidOrderAndActivateKey(
                userId = currentUserId,
                userEmail = currentUserEmail,
                orderId = current.orderId,
                plan = current.plan,
                deviceId = devId,
                gatewayOrderId = current.gatewayOrderId,
                gatewayTxId = verification.gatewayTxId
            )

            activateResult.onSuccess { license ->
                checkoutFlow.value = CheckoutUiState.Idle
                keyFeedbackFlow.value = "KEY ACTIVATED: ${license.keyCode}" to false
                sessionUnlockedFlow.value = true
            }.onFailure { err ->
                checkoutFlow.value = current.copy(
                    isVerifying = false,
                    statusMessage = err.message ?: "Key activation failed"
                )
            }
        }
    }

    fun closeInAppWebView() {
        checkoutFlow.value = CheckoutUiState.Idle
    }

    fun clearFeedback() {
        keyFeedbackFlow.value = null to false
    }

    private fun handleStreamError(error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        streamErrorFlow.value = root.message ?: "Connection error"
    }
}
