package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class GatewayConfig(
    @DocumentId val id: String = "",
    val famgatewayApiKey: String = "",
    val backendUrl: String = "",
    val telegramUrl: String = DEFAULT_TELEGRAM_URL,
    val gatewayEnabled: Boolean = false,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isReadyForCheckout: Boolean
        get() = gatewayEnabled && famgatewayApiKey.isNotBlank() && backendUrl.isNotBlank()

    companion object {
        const val DEFAULT_TELEGRAM_URL = "https://t.me/+GjK8Q57gdzMyMmJl"
    }
}

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val title: String = "",
    val priceInr: Long = 0L,
    val durationHours: Long = 24L,
    val badge: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class LicenseStatus {
    ACTIVE,
    LOCKED,
    EXPIRED;

    companion object {
        fun safeParse(raw: String?): LicenseStatus =
            entries.firstOrNull { it.name == raw } ?: LOCKED
    }
}

@Keep
@IgnoreExtraProperties
data class UserLicense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val keyCode: String = "",
    val planId: String = "",
    val planTitle: String = "",
    val durationHours: Long = 24L,
    val priceInr: Long = 0L,
    val deviceId: String = "",
    val status: String = LicenseStatus.LOCKED.name,
    val source: String = "FAMGATEWAY",
    val paymentOrderId: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: LicenseStatus
        get() = LicenseStatus.safeParse(status)

    fun isValidAt(currentDeviceId: String, nowMillis: Long): Boolean {
        if (parsedStatus != LicenseStatus.ACTIVE) return false
        val expMillis = expiresAt?.toDate()?.time ?: return false
        if (expMillis <= nowMillis) return false
        return deviceId.isBlank() || deviceId == currentDeviceId
    }

    fun isExpiredAt(nowMillis: Long): Boolean {
        val expMillis = expiresAt?.toDate()?.time ?: return true
        return expMillis <= nowMillis
    }

    fun remainingMillis(nowMillis: Long): Long {
        val expMillis = expiresAt?.toDate()?.time ?: return 0L
        return (expMillis - nowMillis).coerceAtLeast(0L)
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val planId: String = "",
    val amountInr: Long = 0L,
    val durationHours: Long = 24L,
    val gateway: String = "FAMGATEWAY",
    val status: String = "PENDING",
    val deviceId: String = "",
    val gatewayOrderId: String = "",
    val paymentUrl: String = "",
    val gatewayTxId: String = "",
    @ServerTimestamp val paidAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoucherKey(
    @DocumentId val id: String = "",
    val keyCode: String = "",
    val planId: String = "",
    val durationHours: Long = 24L,
    val status: String = "UNCLAIMED",
    val claimedByUid: String = "",
    val deviceId: String = "",
    val note: String = "",
    @ServerTimestamp val claimedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PredictionSize { BIG, SMALL }

enum class HistoryFilter(val label: String) {
    ALL("ALL"),
    WINS("WINS"),
    LOSSES("LOSSES")
}

enum class StatsPeriod(val label: String) {
    DAYS_7("7 DAYS"),
    DAYS_30("30 DAYS"),
    DAYS_90("90 DAYS")
}

data class SettledPrediction(
    val period: String,
    val prediction: PredictionSize,
    val number: Int,
    val isWin: Boolean,
    val level: Int,
    val isJackpot: Boolean
) {
    val actualSize: PredictionSize get() = if (number >= 5) PredictionSize.BIG else PredictionSize.SMALL
}
