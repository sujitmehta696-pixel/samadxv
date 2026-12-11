package com.example.admin.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AdminGatewayConfig(
    @DocumentId val id: String = "",
    val famgatewayApiKey: String = "",
    val backendUrl: String = "",
    val telegramUrl: String = "https://t.me/+GjK8Q57gdzMyMmJl",
    val gatewayEnabled: Boolean = false,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSecrets(
    @DocumentId val id: String = "",
    val famgatewaySecret: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminPlan(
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

@Keep
@IgnoreExtraProperties
data class AdminLicenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val keyCode: String = "",
    val planId: String = "",
    val planTitle: String = "",
    val durationHours: Long = 24L,
    val priceInr: Long = 0L,
    val deviceId: String = "",
    val status: String = "ACTIVE",
    val source: String = "FAMGATEWAY",
    val paymentOrderId: String = "",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminVoucherRecord(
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

@Keep
@IgnoreExtraProperties
data class AdminOrderRecord(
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
    val gatewayTxId: String = "",
    @ServerTimestamp val paidAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
