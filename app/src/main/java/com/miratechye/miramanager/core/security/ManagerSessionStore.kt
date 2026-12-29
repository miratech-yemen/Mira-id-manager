package com.miratechye.miramanager.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.UUID

data class ManagerSession(
    val token: String = "",
    val username: String = "",
    val displayName: String = "",
    val roleName: String = "",
    val serverUrl: String = "https://jewelry.ibreg.org",
    val selectedBranchId: Int? = null,
    val biometricLockEnabled: Boolean = false
) {
    val isLoggedIn: Boolean get() = token.isNotBlank()
    val canViewAccounting: Boolean
        get() {
            val r = roleName.lowercase()
            val u = username.lowercase()
            if (u == "admin" || u == "owner") return true
            return listOf(
                "finance", "account", "محاسب", "مالي",
                "admin", "owner", "org_admin", "system_admin",
                "مدير عام", "المالك", "مدير النظام"
            ).any { r.contains(it) }
        }
}

class ManagerSessionStore(context: Context) {
    private val prefs: SharedPreferences = createSecurePrefs(context.applicationContext)

    private fun createSecurePrefs(ctx: Context): SharedPreferences {
        val legacy = ctx.getSharedPreferences("mira_manager_session", Context.MODE_PRIVATE)
        return runCatching {
            val masterKey = MasterKey.Builder(ctx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val encrypted = EncryptedSharedPreferences.create(
                ctx,
                "mira_manager_session_enc",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            // One-time seamless migration from legacy plain SharedPreferences
            val encToken = encrypted.getString("token", "").orEmpty()
            val legToken = legacy.getString("token", "").orEmpty()
            if (encToken.isBlank() && legToken.isNotBlank()) {
                encrypted.edit()
                    .putString("token", legToken)
                    .putString("username", legacy.getString("username", ""))
                    .putString("display_name", legacy.getString("display_name", ""))
                    .putString("role_name", legacy.getString("role_name", ""))
                    .putString("server_url", legacy.getString("server_url", "https://jewelry.ibreg.org"))
                    .putInt("branch_id", legacy.getInt("branch_id", -1))
                    .putBoolean("biometric_lock", legacy.getBoolean("biometric_lock", false))
                    .putString("manager_device_uuid", legacy.getString("manager_device_uuid", ""))
                    .apply()
                legacy.edit().clear().apply()
            }
            encrypted
        }.getOrElse { legacy }
    }

    fun loadSession(): ManagerSession {
        val branchRaw = prefs.getInt("branch_id", -1)
        val rawUrl = prefs.getString("server_url", "https://jewelry.ibreg.org") ?: "https://jewelry.ibreg.org"
        return ManagerSession(
            token = prefs.getString("token", "").orEmpty(),
            username = prefs.getString("username", "").orEmpty(),
            displayName = prefs.getString("display_name", "").orEmpty(),
            roleName = prefs.getString("role_name", "").orEmpty(),
            serverUrl = rawUrl.removeSuffix("/api/v1").trimEnd('/'),
            selectedBranchId = if (branchRaw > 0) branchRaw else null,
            biometricLockEnabled = prefs.getBoolean("biometric_lock", false)
        )
    }

    fun saveSession(
        token: String,
        username: String,
        displayName: String,
        roleName: String,
        serverUrl: String,
        branchId: Int?
    ) {
        prefs.edit()
            .putString("token", token)
            .putString("username", username)
            .putString("display_name", displayName)
            .putString("role_name", roleName)
            .putString("server_url", serverUrl.removeSuffix("/api/v1").trimEnd('/'))
            .putInt("branch_id", branchId ?: -1)
            .apply()
    }

    fun setSelectedBranch(branchId: Int?) {
        prefs.edit().putInt("branch_id", branchId ?: -1).apply()
    }

    fun setBiometricLock(enabled: Boolean) {
        prefs.edit().putBoolean("biometric_lock", enabled).apply()
    }

    fun clearSession() {
        val srv = prefs.getString("server_url", "https://jewelry.ibreg.org")
        val dev = prefs.getString("manager_device_uuid", "")
        prefs.edit().clear()
            .putString("server_url", srv)
            .putString("manager_device_uuid", dev)
            .apply()
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString("manager_device_uuid", "").orEmpty()
        if (existing.isNotBlank()) return existing
        val created = "mgr-" + UUID.randomUUID().toString()
        prefs.edit().putString("manager_device_uuid", created).apply()
        return created
    }
}
