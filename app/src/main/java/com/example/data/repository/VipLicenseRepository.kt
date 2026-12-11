package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.GatewayConfig
import com.example.data.model.LicenseStatus
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserLicense
import com.example.data.model.VoucherKey
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date

class VipLicenseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required")

    fun observeGatewayConfig(): Flow<GatewayConfig> {
        val path = "app_config/gateway"
        return db.collection("app_config").document("gateway")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    GatewayConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: GatewayConfig()
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observePlans(): Flow<List<SubscriptionPlan>> {
        val path = "subscription_plans"
        return db.collection(path)
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SubscriptionPlan::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { it.active }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeUserLicense(userId: String): Flow<UserLicense?> {
        val path = "licenses/$userId"
        return db.collection("licenses").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserLicense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun syncUserProfile(
        userId: String,
        displayName: String,
        email: String,
        deviceId: String
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "VIP Operator" }.take(120),
                    "email" to email.take(200),
                    "deviceId" to deviceId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to displayName.ifBlank { "VIP Operator" }.take(120),
                        "email" to email.take(200),
                        "deviceId" to deviceId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun bindDeviceIfUnbound(userId: String, deviceId: String): Result<Unit> {
        val docRef = db.collection("licenses").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            docRef.update(
                mapOf(
                    "deviceId" to deviceId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun redeemOrVerifyKey(
        userId: String,
        userEmail: String,
        rawKeyCode: String,
        deviceId: String
    ): Result<UserLicense> {
        val keyCode = rawKeyCode.trim().uppercase()
        if (!Regex("^[a-zA-Z0-9_\\-]{4,64}$").matches(keyCode)) {
            return Result.failure(IllegalArgumentException("INVALID KEY FORMAT"))
        }

        val licenseRef = db.collection("licenses").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)

            val existingSnap = licenseRef.get().await()
            val existingLicense = existingSnap.toObject(
                UserLicense::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            // 1. If the entered key matches user's own license, verify status, device, and expiry
            if (existingLicense != null && existingLicense.keyCode.equals(keyCode, ignoreCase = true)) {
                if (existingLicense.parsedStatus == LicenseStatus.LOCKED) {
                    return Result.failure(IllegalStateException("KEY LOCKED BY ADMIN"))
                }
                if (existingLicense.isExpiredAt(System.currentTimeMillis())) {
                    return Result.failure(IllegalStateException("KEY EXPIRED · RENEW PLAN"))
                }
                if (existingLicense.deviceId.isNotBlank() && existingLicense.deviceId != deviceId) {
                    return Result.failure(IllegalStateException("KEY BOUND TO ANOTHER DEVICE"))
                }
                if (existingLicense.deviceId.isBlank()) {
                    bindDeviceIfUnbound(uid, deviceId).getOrThrow()
                }
                return Result.success(existingLicense.copy(deviceId = deviceId))
            }

            if (existingLicense?.parsedStatus == LicenseStatus.LOCKED) {
                return Result.failure(IllegalStateException("ACCOUNT LOCKED BY ADMIN"))
            }

            // 2. Otherwise check Admin-issued voucher key
            val voucherRef = db.collection("voucher_keys").document(keyCode)
            val voucherSnap = voucherRef.get().await()
            if (!voucherSnap.exists()) {
                return Result.failure(IllegalStateException("INVALID OR UNREGISTERED ACCESS KEY"))
            }
            val voucher = voucherSnap.toObject(
                VoucherKey::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("INVALID ACCESS KEY"))

            if (voucher.status != "UNCLAIMED") {
                return Result.failure(IllegalStateException("KEY ALREADY USED ON ANOTHER ACCOUNT"))
            }

            val planSnap = db.collection("subscription_plans").document(voucher.planId).get().await()
            val plan = planSnap.toObject(SubscriptionPlan::class.java)
            val planTitle = plan?.title?.ifBlank { "VIP KEY" } ?: "${voucher.durationHours}H VIP"
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + voucher.durationHours * 3_600_000L))

            val batch = db.batch()
            batch.update(
                voucherRef,
                mapOf(
                    "status" to "CLAIMED",
                    "claimedByUid" to uid,
                    "deviceId" to deviceId,
                    "claimedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (existingSnap.exists()) {
                batch.update(
                    licenseRef,
                    mapOf(
                        "userEmail" to userEmail.take(200),
                        "keyCode" to keyCode,
                        "planId" to voucher.planId,
                        "planTitle" to planTitle,
                        "durationHours" to voucher.durationHours,
                        "priceInr" to 0L,
                        "deviceId" to deviceId,
                        "status" to LicenseStatus.ACTIVE.name,
                        "source" to "VOUCHER",
                        "expiresAt" to expiresAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    licenseRef,
                    mapOf(
                        "userId" to uid,
                        "userEmail" to userEmail.take(200),
                        "keyCode" to keyCode,
                        "planId" to voucher.planId,
                        "planTitle" to planTitle,
                        "durationHours" to voucher.durationHours,
                        "priceInr" to 0L,
                        "deviceId" to deviceId,
                        "status" to LicenseStatus.ACTIVE.name,
                        "source" to "VOUCHER",
                        "expiresAt" to expiresAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            val updated = licenseRef.get().await().toObject(
                UserLicense::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )!!
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, licenseRef.path)
            Result.failure(e)
        }
    }

    suspend fun createPendingOrder(
        userId: String,
        userEmail: String,
        plan: SubscriptionPlan,
        deviceId: String
    ): Result<String> {
        val orderRef = db.collection("payment_orders").document()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to userEmail.take(200),
                "planId" to plan.id,
                "amountInr" to plan.priceInr,
                "durationHours" to plan.durationHours,
                "gateway" to "FAMGATEWAY",
                "status" to "PENDING",
                "deviceId" to deviceId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            orderRef.set(payload).await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun attachGatewayCheckoutInfo(
        orderId: String,
        gatewayOrderId: String,
        paymentUrl: String
    ): Result<Unit> {
        val orderRef = db.collection("payment_orders").document(orderId)
        return try {
            orderRef.update(
                mapOf(
                    "gatewayOrderId" to gatewayOrderId.take(128),
                    "paymentUrl" to paymentUrl.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun completePaidOrderAndActivateKey(
        userId: String,
        userEmail: String,
        orderId: String,
        plan: SubscriptionPlan,
        deviceId: String,
        gatewayOrderId: String,
        gatewayTxId: String
    ): Result<UserLicense> {
        val orderRef = db.collection("payment_orders").document(orderId)
        val licenseRef = db.collection("licenses").document(userId)
        val userRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)

            val existingSnap = licenseRef.get().await()
            val generatedKey = generateUniqueKeyCode()
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + plan.durationHours * 3_600_000L))

            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to "PAID",
                    "gatewayOrderId" to gatewayOrderId.ifBlank { orderId }.take(128),
                    "gatewayTxId" to gatewayTxId.take(128),
                    "paidAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (existingSnap.exists()) {
                batch.update(
                    licenseRef,
                    mapOf(
                        "userEmail" to userEmail.take(200),
                        "keyCode" to generatedKey,
                        "planId" to plan.id,
                        "planTitle" to plan.title,
                        "durationHours" to plan.durationHours,
                        "priceInr" to plan.priceInr,
                        "deviceId" to deviceId,
                        "status" to LicenseStatus.ACTIVE.name,
                        "source" to "FAMGATEWAY",
                        "paymentOrderId" to orderId,
                        "expiresAt" to expiresAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    licenseRef,
                    mapOf(
                        "userId" to uid,
                        "userEmail" to userEmail.take(200),
                        "keyCode" to generatedKey,
                        "planId" to plan.id,
                        "planTitle" to plan.title,
                        "durationHours" to plan.durationHours,
                        "priceInr" to plan.priceInr,
                        "deviceId" to deviceId,
                        "status" to LicenseStatus.ACTIVE.name,
                        "source" to "FAMGATEWAY",
                        "paymentOrderId" to orderId,
                        "expiresAt" to expiresAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userRef,
                mapOf(
                    "activeKeyCode" to generatedKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            val license = licenseRef.get().await().toObject(
                UserLicense::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )!!
            Result.success(license)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, licenseRef.path)
            Result.failure(e)
        }
    }

    private fun generateUniqueKeyCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        fun chunk(len: Int) = (1..len).map { chars[random.nextInt(chars.length)] }.joinToString("")
        return "BMW6-${chunk(4)}-${chunk(4)}-${chunk(4)}"
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
