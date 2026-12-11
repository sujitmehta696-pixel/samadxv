package com.example.admin.data.repository

import android.content.Context
import com.example.admin.R
import com.example.admin.data.firestore.OperationType
import com.example.admin.data.firestore.handleFirestoreError
import com.example.admin.data.model.AdminGatewayConfig
import com.example.admin.data.model.AdminLicenseRecord
import com.example.admin.data.model.AdminOrderRecord
import com.example.admin.data.model.AdminPlan
import com.example.admin.data.model.AdminSecrets
import com.example.admin.data.model.AdminVoucherRecord
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.SecureRandom
import java.util.Date
import java.util.concurrent.TimeUnit

class AdminControlRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun requireAdminUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Admin must be signed in")

    suspend fun checkIsAdmin(uid: String, email: String, emailVerified: Boolean): Boolean {
        if (emailVerified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists() && snap.getString("role") == "ADMIN"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$uid")
            false
        }
    }

    suspend fun ensureDefaultsInitialized(adminUid: String, adminEmail: String): Result<Unit> {
        return try {
            // Ensure admin doc exists if bootstrapped admin signed in
            val adminRef = db.collection("admins").document(adminUid)
            if (!adminRef.get().await().exists()) {
                adminRef.set(
                    mapOf(
                        "uid" to adminUid,
                        "email" to adminEmail,
                        "role" to "ADMIN",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Ensure default gateway config doc exists
            val gatewayRef = db.collection("app_config").document("gateway")
            if (!gatewayRef.get().await().exists()) {
                gatewayRef.set(
                    mapOf(
                        "famgatewayApiKey" to "",
                        "backendUrl" to "",
                        "telegramUrl" to "https://t.me/+GjK8Q57gdzMyMmJl",
                        "gatewayEnabled" to false,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Seed the 4 plans idempotently if empty
            val existingPlans = db.collection("subscription_plans").get().await()
            if (existingPlans.isEmpty) {
                seedDefaultPlans().getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "bootstrap_defaults")
            Result.failure(e)
        }
    }

    suspend fun seedDefaultPlans(): Result<Unit> {
        return try {
            requireAdminUid()
            val batch = db.batch()
            DEFAULT_PLANS.forEach { (id, plan) ->
                val ref = db.collection("subscription_plans").document(id)
                batch.set(
                    ref,
                    mapOf(
                        "title" to plan.title,
                        "priceInr" to plan.priceInr,
                        "durationHours" to plan.durationHours,
                        "badge" to plan.badge,
                        "active" to plan.active,
                        "sortOrder" to plan.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "subscription_plans")
            Result.failure(e)
        }
    }

    fun observeGatewayConfig(): Flow<AdminGatewayConfig> =
        db.collection("app_config").document("gateway")
            .snapshots()
            .map { snap ->
                snap.toObject(
                    AdminGatewayConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: AdminGatewayConfig()
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.GET, "app_config/gateway")
                throw error
            }

    fun observeAdminSecrets(): Flow<AdminSecrets> =
        db.collection("app_config").document("admin_secrets")
            .snapshots()
            .map { snap ->
                snap.toObject(
                    AdminSecrets::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: AdminSecrets()
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.GET, "app_config/admin_secrets")
                throw error
            }

    fun observePlans(): Flow<List<AdminPlan>> =
        db.collection("subscription_plans")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AdminPlan::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "subscription_plans")
                throw error
            }

    fun observeLicenses(): Flow<List<AdminLicenseRecord>> =
        db.collection("licenses")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AdminLicenseRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "licenses")
                throw error
            }

    fun observeVouchers(): Flow<List<AdminVoucherRecord>> =
        db.collection("voucher_keys")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AdminVoucherRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "voucher_keys")
                throw error
            }

    fun observeOrders(): Flow<List<AdminOrderRecord>> =
        db.collection("payment_orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AdminOrderRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "payment_orders")
                throw error
            }

    suspend fun saveGatewaySettings(
        apiKey: String,
        secret: String,
        backendUrl: String,
        telegramUrl: String,
        gatewayEnabled: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireAdminUid()
            val gatewayRef = db.collection("app_config").document("gateway")
            val secretsRef = db.collection("app_config").document("admin_secrets")
            val batch = db.batch()
            batch.set(
                gatewayRef,
                mapOf(
                    "famgatewayApiKey" to apiKey.trim().take(300),
                    "backendUrl" to backendUrl.trim().take(500),
                    "telegramUrl" to telegramUrl.trim().ifBlank { "https://t.me/+GjK8Q57gdzMyMmJl" }.take(500),
                    "gatewayEnabled" to gatewayEnabled,
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                secretsRef,
                mapOf(
                    "famgatewaySecret" to secret.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/gateway")
            Result.failure(e)
        }
    }

    suspend fun testBackendConnection(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val url = rawUrl.trim()
            if (url.toHttpUrlOrNull() == null) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid http:// or https:// URL"))
            }
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                Result.success("Endpoint reachable (HTTP ${resp.code})")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePlan(
        planId: String,
        title: String,
        priceInr: Long,
        durationHours: Long,
        badge: String,
        active: Boolean
    ): Result<Unit> {
        val docRef = db.collection("subscription_plans").document(planId)
        return try {
            requireAdminUid()
            require(title.trim().length in 2..60) { "Title must be 2-60 chars" }
            require(priceInr in 1..100000) { "Price must be between 1 and 100000 INR" }
            require(durationHours in 1..87600) { "Duration must be between 1 and 87600 hours" }
            docRef.update(
                mapOf(
                    "title" to title.trim(),
                    "priceInr" to priceInr,
                    "durationHours" to durationHours,
                    "badge" to badge.trim().take(30),
                    "active" to active,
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

    suspend fun generateVoucherKey(plan: AdminPlan, note: String): Result<String> {
        val keyCode = generateKeyCode()
        val docRef = db.collection("voucher_keys").document(keyCode)
        return try {
            requireAdminUid()
            val payload = mapOf(
                "keyCode" to keyCode,
                "planId" to plan.id,
                "durationHours" to plan.durationHours,
                "status" to "UNCLAIMED",
                "note" to note.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(keyCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun revokeVoucherKey(keyCode: String): Result<Unit> {
        val docRef = db.collection("voucher_keys").document(keyCode)
        return try {
            requireAdminUid()
            docRef.update(
                mapOf(
                    "status" to "REVOKED",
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

    suspend fun setLicenseStatus(userId: String, status: String): Result<Unit> {
        val docRef = db.collection("licenses").document(userId)
        return try {
            requireAdminUid()
            docRef.update(
                mapOf(
                    "status" to status,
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

    suspend fun resetLicenseDevice(userId: String): Result<Unit> {
        val docRef = db.collection("licenses").document(userId)
        return try {
            requireAdminUid()
            docRef.update(
                mapOf(
                    "deviceId" to "",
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

    suspend fun extendLicenseHours(license: AdminLicenseRecord, extraHours: Long): Result<Unit> {
        val docRef = db.collection("licenses").document(license.userId)
        return try {
            requireAdminUid()
            val baseMillis = maxOf(
                System.currentTimeMillis(),
                license.expiresAt?.toDate()?.time ?: 0L
            )
            val newExpiry = Timestamp(Date(baseMillis + extraHours * 3_600_000L))
            docRef.update(
                mapOf(
                    "status" to "ACTIVE",
                    "expiresAt" to newExpiry,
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

    private fun generateKeyCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        fun chunk(len: Int) = (1..len).map { chars[random.nextInt(chars.length)] }.joinToString("")
        return "BMW6-${chunk(4)}-${chunk(4)}-${chunk(4)}"
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        if (auth.currentUser != null) {
            handleFirestoreError(fsErr ?: error, op, path)
        }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "sujitmehta696@gmail.com"

        val DEFAULT_PLANS = listOf(
            "plan_1d" to AdminPlan(
                id = "plan_1d",
                title = "1 DAY VIP",
                priceInr = 99L,
                durationHours = 24L,
                badge = "STARTER",
                active = true,
                sortOrder = 1L
            ),
            "plan_2d" to AdminPlan(
                id = "plan_2d",
                title = "2 DAYS VIP",
                priceInr = 149L,
                durationHours = 48L,
                badge = "POPULAR",
                active = true,
                sortOrder = 2L
            ),
            "plan_1w" to AdminPlan(
                id = "plan_1w",
                title = "1 WEEK VIP",
                priceInr = 399L,
                durationHours = 168L,
                badge = "PRO",
                active = true,
                sortOrder = 3L
            ),
            "plan_1m" to AdminPlan(
                id = "plan_1m",
                title = "1 MONTH VIP",
                priceInr = 799L,
                durationHours = 720L,
                badge = "ELITE",
                active = true,
                sortOrder = 4L
            )
        )
    }
}
