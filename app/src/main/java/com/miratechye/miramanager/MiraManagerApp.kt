package com.miratechye.miramanager

import android.app.Application
import com.miratechye.miramanager.core.network.ManagerApiClient
import com.miratechye.miramanager.core.security.ManagerSessionStore

class MiraManagerApp : Application() {
    lateinit var sessionStore: ManagerSessionStore
        private set

    lateinit var apiClient: ManagerApiClient
        private set

    override fun onCreate() {
        super.onCreate()
        sessionStore = ManagerSessionStore(this)
        val saved = sessionStore.loadSession()
        apiClient = ManagerApiClient(saved.serverUrl)
        if (saved.isLoggedIn) {
            apiClient.updateCredentials(saved.serverUrl, saved.token, saved.selectedBranchId)
        }
    }
}
