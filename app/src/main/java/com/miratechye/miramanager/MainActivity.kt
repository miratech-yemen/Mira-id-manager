package com.miratechye.miramanager

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import com.miratechye.miramanager.core.network.BranchLiteDto
import com.miratechye.miramanager.core.security.BiometricUnlockHelper
import com.miratechye.miramanager.ui.screens.DashboardScreen
import com.miratechye.miramanager.ui.screens.LoginScreen
import com.miratechye.miramanager.ui.screens.ManagerSettingsScreen
import com.miratechye.miramanager.ui.screens.OperationsHubScreen
import com.miratechye.miramanager.ui.screens.ReportsAuditScreen
import com.miratechye.miramanager.ui.screens.WorkforceControlScreen
import com.miratechye.miramanager.ui.theme.MiraManagerTheme
import com.miratechye.miramanager.ui.theme.ObsidianSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MiraManagerApp

        setContent {
            MiraManagerTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val scope = rememberCoroutineScope()
                    var session by remember { mutableStateOf(app.sessionStore.loadSession()) }
                    var unlocked by remember { mutableStateOf(!session.biometricLockEnabled) }
                    var currentTab by remember { mutableIntStateOf(0) }
                    var opsSubTab by remember { mutableIntStateOf(0) }
                    var branches by remember { mutableStateOf<List<BranchLiteDto>>(emptyList()) }
                    var selectedBranchId by remember { mutableStateOf(session.selectedBranchId) }

                    LaunchedEffect(session.isLoggedIn, unlocked) {
                        if (session.isLoggedIn && !unlocked && BiometricUnlockHelper.isAvailable(this@MainActivity)) {
                            BiometricUnlockHelper.authenticate(
                                activity = this@MainActivity,
                                title = "فتح تطبيق MIRA ID MANAGER",
                                onSuccess = { unlocked = true },
                                onError = {}
                            )
                        } else if (!session.biometricLockEnabled) {
                            unlocked = true
                        }
                    }

                    LaunchedEffect(session.token, selectedBranchId) {
                        if (session.isLoggedIn) {
                            app.apiClient.updateCredentials(session.serverUrl, session.token, selectedBranchId)
                            withContext(Dispatchers.IO) {
                                runCatching { app.apiClient.api.getMyPermissions() }.getOrNull()?.body()?.data?.let { d ->
                                    branches = d.branches
                                }
                            }
                        }
                    }

                    if (!session.isLoggedIn) {
                        LoginScreen(
                            apiClient = app.apiClient,
                            sessionStore = app.sessionStore,
                            onLoginSuccess = { newSess ->
                                session = newSess
                                selectedBranchId = newSess.selectedBranchId
                                unlocked = true
                            }
                        )
                    } else {
                        Scaffold(
                            containerColor = ObsidianSurface,
                            bottomBar = {
                                NavigationBar(containerColor = ObsidianSurface) {
                                    NavigationBarItem(
                                        selected = currentTab == 0,
                                        onClick = { currentTab = 0 },
                                        icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                                        label = { Text("القيادة") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 1,
                                        onClick = { currentTab = 1 },
                                        icon = { Icon(Icons.Default.VerifiedUser, contentDescription = null) },
                                        label = { Text("الموافقات") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 2,
                                        onClick = { currentTab = 2 },
                                        icon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                                        label = { Text("العمليات") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 3,
                                        onClick = { currentTab = 3 },
                                        icon = { Icon(Icons.Default.Assessment, contentDescription = null) },
                                        label = { Text("التقارير") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == 4,
                                        onClick = { currentTab = 4 },
                                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                        label = { Text("الإعدادات") }
                                    )
                                }
                            }
                        ) { padding ->
                            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                                when (currentTab) {
                                    0 -> DashboardScreen(
                                        apiClient = app.apiClient,
                                        session = session,
                                        branches = branches,
                                        selectedBranchId = selectedBranchId,
                                        onSelectBranch = { b ->
                                            selectedBranchId = b
                                            app.sessionStore.setSelectedBranch(b)
                                        },
                                        onGoToApprovals = { currentTab = 1 },
                                        onOpenOperationModule = { sub ->
                                            opsSubTab = sub
                                            currentTab = 2
                                        },
                                        onOpenReportsAudit = { currentTab = 3 }
                                    )
                                    1 -> WorkforceControlScreen(apiClient = app.apiClient)
                                    2 -> OperationsHubScreen(apiClient = app.apiClient, initialSubTab = opsSubTab)
                                    3 -> ReportsAuditScreen(apiClient = app.apiClient)
                                    4 -> ManagerSettingsScreen(
                                        session = session,
                                        sessionStore = app.sessionStore,
                                        onLogout = {
                                            scope.launch {
                                                withContext(Dispatchers.IO) { runCatching { app.apiClient.api.logout() } }
                                                app.sessionStore.clearSession()
                                                app.apiClient.updateCredentials(session.serverUrl, "")
                                                session = app.sessionStore.loadSession()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
