package com.example.admin.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.admin.data.model.AdminGatewayConfig
import com.example.admin.data.model.AdminLicenseRecord
import com.example.admin.data.model.AdminOrderRecord
import com.example.admin.data.model.AdminPlan
import com.example.admin.data.model.AdminSecrets
import com.example.admin.data.model.AdminVoucherRecord
import com.example.admin.data.repository.AdminControlRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AdminAccessState {
    data object Checking : AdminAccessState
    data object Authorized : AdminAccessState
    data object Unauthorized : AdminAccessState
}

data class AdminDashboardUiState(
    val accessState: AdminAccessState = AdminAccessState.Checking,
    val gatewayConfig: AdminGatewayConfig = AdminGatewayConfig(),
    val secrets: AdminSecrets = AdminSecrets(),
    val plans: List<AdminPlan> = emptyList(),
    val licenses: List<AdminLicenseRecord> = emptyList(),
    val vouchers: List<AdminVoucherRecord> = emptyList(),
    val orders: List<AdminOrderRecord> = emptyList(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null
)

class AdminViewModel(
    private val repository: AdminControlRepository,
    private val adminUid: String,
    private val adminEmail: String,
    private val emailVerified: Boolean
) : ViewModel() {

    private val accessFlow = MutableStateFlow<AdminAccessState>(AdminAccessState.Checking)
    private val busyFlow = MutableStateFlow(false)
    private val messageFlow = MutableStateFlow<String?>(null)

    private val gatewayFlow = repository.observeGatewayConfig()
        .catch { err -> handleFlowError(err); emit(AdminGatewayConfig()) }
    private val secretsFlow = repository.observeAdminSecrets()
        .catch { err -> handleFlowError(err); emit(AdminSecrets()) }
    private val plansFlow = repository.observePlans()
        .catch { err -> handleFlowError(err); emit(emptyList()) }
    private val licensesFlow = repository.observeLicenses()
        .catch { err -> handleFlowError(err); emit(emptyList()) }
    private val vouchersFlow = repository.observeVouchers()
        .catch { err -> handleFlowError(err); emit(emptyList()) }
    private val ordersFlow = repository.observeOrders()
        .catch { err -> handleFlowError(err); emit(emptyList()) }

    val uiState: StateFlow<AdminDashboardUiState> = combine(
        accessFlow,
        gatewayFlow,
        secretsFlow,
        plansFlow,
        licensesFlow,
        vouchersFlow,
        ordersFlow,
        busyFlow,
        messageFlow
    ) { values ->
        val access = values[0] as AdminAccessState
        val gw = values[1] as AdminGatewayConfig
        val sec = values[2] as AdminSecrets
        @Suppress("UNCHECKED_CAST")
        val plans = values[3] as List<AdminPlan>
        @Suppress("UNCHECKED_CAST")
        val licenses = values[4] as List<AdminLicenseRecord>
        @Suppress("UNCHECKED_CAST")
        val vouchers = values[5] as List<AdminVoucherRecord>
        @Suppress("UNCHECKED_CAST")
        val orders = values[6] as List<AdminOrderRecord>
        val busy = values[7] as Boolean
        val msg = values[8] as String?

        AdminDashboardUiState(
            accessState = access,
            gatewayConfig = gw,
            secrets = sec,
            plans = plans,
            licenses = licenses,
            vouchers = vouchers,
            orders = orders,
            isBusy = busy,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AdminDashboardUiState()
    )

    init {
        viewModelScope.launch {
            val authorized = repository.checkIsAdmin(adminUid, adminEmail, emailVerified)
            if (authorized) {
                repository.ensureDefaultsInitialized(adminUid, adminEmail)
                accessFlow.value = AdminAccessState.Authorized
            } else {
                accessFlow.value = AdminAccessState.Unauthorized
            }
        }
    }

    fun saveGateway(
        apiKey: String,
        secret: String,
        backendUrl: String,
        telegramUrl: String,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            busyFlow.value = true
            val res = repository.saveGatewaySettings(apiKey, secret, backendUrl, telegramUrl, enabled)
            busyFlow.value = false
            messageFlow.value = res.fold(
                onSuccess = { "Gateway & Backend URL saved. Live in User App!" },
                onFailure = { it.localizedMessage ?: "Failed to save gateway config" }
            )
        }
    }

    fun testBackendUrl(url: String) {
        viewModelScope.launch {
            busyFlow.value = true
            val res = repository.testBackendConnection(url)
            busyFlow.value = false
            messageFlow.value = res.fold(
                onSuccess = { it },
                onFailure = { "Connection failed: ${it.localizedMessage}" }
            )
        }
    }

    fun seedDefaultPlans() {
        viewModelScope.launch {
            busyFlow.value = true
            val res = repository.seedDefaultPlans()
            busyFlow.value = false
            messageFlow.value = res.fold(
                onSuccess = { "Default 4 plans restored (99 / 149 / 399 / 799)" },
                onFailure = { it.localizedMessage ?: "Failed to restore plans" }
            )
        }
    }

    fun updatePlan(
        planId: String,
        title: String,
        priceInr: Long,
        durationHours: Long,
        badge: String,
        active: Boolean
    ) {
        viewModelScope.launch {
            busyFlow.value = true
            val res = repository.updatePlan(planId, title, priceInr, durationHours, badge, active)
            busyFlow.value = false
            messageFlow.value = res.fold(
                onSuccess = { "Updated plan $title" },
                onFailure = { it.localizedMessage ?: "Plan update failed" }
            )
        }
    }

    fun generateVoucherKey(plan: AdminPlan, note: String) {
        viewModelScope.launch {
            busyFlow.value = true
            val res = repository.generateVoucherKey(plan, note)
            busyFlow.value = false
            messageFlow.value = res.fold(
                onSuccess = { "Generated single-use key: $it" },
                onFailure = { it.localizedMessage ?: "Failed to generate key" }
            )
        }
    }

    fun revokeVoucherKey(keyCode: String) {
        viewModelScope.launch {
            val res = repository.revokeVoucherKey(keyCode)
            messageFlow.value = res.fold(
                onSuccess = { "Voucher $keyCode revoked" },
                onFailure = { it.localizedMessage ?: "Revoke failed" }
            )
        }
    }

    fun toggleLicenseLock(license: AdminLicenseRecord) {
        viewModelScope.launch {
            val targetStatus = if (license.status == "LOCKED") "ACTIVE" else "LOCKED"
            val res = repository.setLicenseStatus(license.userId, targetStatus)
            messageFlow.value = res.fold(
                onSuccess = { "${license.keyCode} set to $targetStatus" },
                onFailure = { it.localizedMessage ?: "Status update failed" }
            )
        }
    }

    fun resetLicenseDevice(userId: String) {
        viewModelScope.launch {
            val res = repository.resetLicenseDevice(userId)
            messageFlow.value = res.fold(
                onSuccess = { "Device lock cleared for user" },
                onFailure = { it.localizedMessage ?: "Device reset failed" }
            )
        }
    }

    fun extendLicense(license: AdminLicenseRecord, extraHours: Long) {
        viewModelScope.launch {
            val res = repository.extendLicenseHours(license, extraHours)
            messageFlow.value = res.fold(
                onSuccess = { "Extended ${license.keyCode} by +${extraHours}h" },
                onFailure = { it.localizedMessage ?: "Extension failed" }
            )
        }
    }

    fun clearMessage() {
        messageFlow.value = null
    }

    private fun handleFlowError(error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        messageFlow.value = (fsErr ?: error).localizedMessage
    }
}
