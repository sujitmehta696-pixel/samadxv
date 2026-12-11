package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class FamgatewayCheckoutSession(
    val gatewayOrderId: String,
    val paymentUrl: String,
    val inlineHtml: String? = null
)

data class FamgatewayVerificationResult(
    val paid: Boolean,
    val gatewayTxId: String,
    val statusLabel: String,
    val message: String
)

class FamgatewayClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun createCheckoutOrder(
        backendUrl: String,
        apiKey: String,
        orderId: String,
        amountInr: Long,
        planId: String,
        userId: String,
        userEmail: String,
        deviceId: String
    ): Result<FamgatewayCheckoutSession> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = backendUrl.trim()
            if (cleanUrl.toHttpUrlOrNull() == null) {
                return@withContext Result.failure(IllegalArgumentException("Invalid Admin backend URL"))
            }
            if (apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Famgateway API key is not configured by Admin"))
            }

            val endpoint = resolveCreateEndpoint(cleanUrl)
            val payload = JSONObject().apply {
                put("api_key", apiKey.trim())
                put("order_id", orderId)
                put("amount", amountInr)
                put("currency", "INR")
                put("plan_id", planId)
                put("user_id", userId)
                put("customer_email", userEmail)
                put("device_id", deviceId)
                put("redirect_url", CALLBACK_URL)
                put("callback_url", CALLBACK_URL)
            }.toString()

            val request = Request.Builder()
                .url(endpoint)
                .post(payload.toRequestBody(jsonMediaType))
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("x-api-key", apiKey.trim())
                .addHeader("Accept", "application/json, text/html")
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = extractJsonString(bodyStr, "message", "error", "msg")
                        ?: "Gateway HTTP ${response.code}"
                    return@withContext Result.failure(IllegalStateException(errMsg))
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html") || bodyStr.trimStart().startsWith("<")) {
                    return@withContext Result.success(
                        FamgatewayCheckoutSession(
                            gatewayOrderId = orderId,
                            paymentUrl = endpoint,
                            inlineHtml = bodyStr
                        )
                    )
                }

                val paymentUrl = extractJsonString(
                    bodyStr,
                    "payment_url",
                    "checkout_url",
                    "paymentUrl",
                    "checkoutUrl",
                    "redirect_url",
                    "url",
                    "link"
                )
                if (paymentUrl.isNullOrBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Backend did not return a payment_url for in-app WebView")
                    )
                }
                val gwOrderId = extractJsonString(
                    bodyStr,
                    "gateway_order_id",
                    "gatewayOrderId",
                    "order_id",
                    "orderId",
                    "id"
                ) ?: orderId

                Result.success(
                    FamgatewayCheckoutSession(
                        gatewayOrderId = gwOrderId,
                        paymentUrl = paymentUrl
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyOrderStatus(
        backendUrl: String,
        apiKey: String,
        orderId: String,
        gatewayOrderId: String
    ): Result<FamgatewayVerificationResult> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = backendUrl.trim()
            if (cleanUrl.toHttpUrlOrNull() == null) {
                return@withContext Result.failure(IllegalArgumentException("Invalid Admin backend URL"))
            }

            val endpoint = resolveVerifyEndpoint(cleanUrl)
            val payload = JSONObject().apply {
                put("api_key", apiKey.trim())
                put("order_id", orderId)
                put("gateway_order_id", gatewayOrderId.ifBlank { orderId })
            }.toString()

            val request = Request.Builder()
                .url(endpoint)
                .post(payload.toRequestBody(jsonMediaType))
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("x-api-key", apiKey.trim())
                .addHeader("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = extractJsonString(bodyStr, "message", "error", "msg")
                        ?: "Verification HTTP ${response.code}"
                    return@withContext Result.failure(IllegalStateException(errMsg))
                }

                val rawStatus = extractJsonString(
                    bodyStr,
                    "status",
                    "payment_status",
                    "txn_status",
                    "order_status",
                    "state"
                ).orEmpty().uppercase()

                val isPaidFlag = extractJsonBoolean(bodyStr, "paid", "verified", "success")
                val paid = isPaidFlag == true || rawStatus in setOf(
                    "PAID",
                    "SUCCESS",
                    "SUCCEEDED",
                    "COMPLETED",
                    "CAPTURED",
                    "SETTLED"
                )

                val txId = extractJsonString(
                    bodyStr,
                    "gateway_tx_id",
                    "transaction_id",
                    "txn_id",
                    "utr",
                    "reference_id",
                    "payment_id"
                ) ?: if (paid) "FG-${gatewayOrderId.ifBlank { orderId }}" else ""

                val msg = extractJsonString(bodyStr, "message", "msg")
                    ?: if (paid) "Payment verified" else "Status: ${rawStatus.ifBlank { "PENDING" }}"

                Result.success(
                    FamgatewayVerificationResult(
                        paid = paid,
                        gatewayTxId = txId,
                        statusLabel = rawStatus.ifBlank { if (paid) "PAID" else "PENDING" },
                        message = msg
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveCreateEndpoint(rawUrl: String): String {
        val lower = rawUrl.lowercase()
        return if (lower.contains("create") || lower.contains("checkout") || lower.contains("pay")) {
            rawUrl
        } else {
            rawUrl.trimEnd('/') + "/create-order"
        }
    }

    private fun resolveVerifyEndpoint(rawUrl: String): String {
        return when {
            rawUrl.contains("create-order", ignoreCase = true) ->
                rawUrl.replace("create-order", "verify-order", ignoreCase = true)
            rawUrl.contains("create", ignoreCase = true) ->
                rawUrl.replace("create", "verify", ignoreCase = true)
            rawUrl.contains("checkout", ignoreCase = true) ->
                rawUrl.replace("checkout", "verify", ignoreCase = true)
            else -> rawUrl.trimEnd('/') + "/verify-order"
        }
    }

    private fun extractJsonString(rawJson: String, vararg keys: String): String? {
        return runCatching {
            val root = JSONObject(rawJson)
            val containers = listOfNotNull(
                root,
                root.optJSONObject("data"),
                root.optJSONObject("result"),
                root.optJSONObject("order")
            )
            for (container in containers) {
                for (key in keys) {
                    if (container.has(key) && !container.isNull(key)) {
                        val value = container.optString(key).trim()
                        if (value.isNotEmpty() && value != "null") return@runCatching value
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun extractJsonBoolean(rawJson: String, vararg keys: String): Boolean? {
        return runCatching {
            val root = JSONObject(rawJson)
            val containers = listOfNotNull(
                root,
                root.optJSONObject("data"),
                root.optJSONObject("result")
            )
            for (container in containers) {
                for (key in keys) {
                    if (container.has(key) && container.opt(key) is Boolean) {
                        return@runCatching container.getBoolean(key)
                    }
                }
            }
            null
        }.getOrNull()
    }

    companion object {
        const val CALLBACK_URL = "https://bmwv6vip.callback/payment-result"
    }
}
