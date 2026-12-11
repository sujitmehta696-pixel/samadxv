package com.example.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.util.UUID

private val Context.securityDataStore by preferencesDataStore(name = "vip_security_store")

class DeviceSecurityHelper(private val appContext: Context) {

    private val installSeedKey = stringPreferencesKey("install_seed")

    @SuppressLint("HardwareIds")
    suspend fun getOrCreateBoundDeviceId(): String {
        val existingSeed = appContext.securityDataStore.data
            .map { prefs -> prefs[installSeedKey] }
            .first()
        val seed = if (!existingSeed.isNullOrBlank()) {
            existingSeed
        } else {
            val fresh = UUID.randomUUID().toString()
            appContext.securityDataStore.edit { prefs -> prefs[installSeedKey] = fresh }
            fresh
        }
        val androidId = Settings.Secure.getString(
            appContext.contentResolver,
            Settings.Secure.ANDROID_ID
        ).orEmpty()
        val raw = "$androidId|${appContext.packageName}|${Build.BOARD}|${Build.BRAND}|$seed"
        return sha256Hex(raw).take(24).uppercase()
    }

    fun getAppSigningDigest(): String {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) "UNKNOWN" else sha256Bytes(certBytes).take(16).uppercase()
        } catch (_: Exception) {
            "UNKNOWN"
        }
    }

    private fun sha256Hex(input: String): String = sha256Bytes(input.toByteArray(Charsets.UTF_8))

    private fun sha256Bytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
