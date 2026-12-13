package com.miratechye.miramanager.core.security

import android.content.Context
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
}

class ManagerSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("mira_manager_session", Context.MODE_PRIVATE)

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
        prefs.edit().clear().putString("server_url", srv).apply()
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString("manager_device_uuid", "").orEmpty()
        if (existing.isNotBlank()) return existing
        val created = "mgr-" + UUID.randomUUID().toString()
        prefs.edit().putString("manager_device_uuid", created).apply()
        return created
    }
}
