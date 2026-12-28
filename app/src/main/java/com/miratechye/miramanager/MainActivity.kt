package com.miratechye.miramanager

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.miratechye.miramanager.core.network.BranchLiteDto
import com.miratechye.miramanager.core.security.BiometricUnlockHelper
import com.miratechye.miramanager.ui.screens.*
import com.miratechye.miramanager.ui.theme.GoldPrimary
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
                    var activeRoute by remember { mutableStateOf("dashboard") }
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
                        val bottomTabIndex = when (activeRoute) {
                            "dashboard" -> 0
                            "workforce", "payroll", "users_branches" -> 1
                            "operations", "accounting", "custody_rotation", "custody_zones" -> 2
                            "reports", "gates_audit" -> 3
                            "settings" -> 4
                            else -> 0
                        }

                        Scaffold(
                            containerColor = ObsidianSurface,
                            bottomBar = {
                                NavigationBar(containerColor = ObsidianSurface) {
                                    NavigationBarItem(
                                        selected = bottomTabIndex == 0,
                                        onClick = { activeRoute = "dashboard" },
                                        icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                                        label = { Text("القيادة") }
                                    )
                                    NavigationBarItem(
                                        selected = bottomTabIndex == 1,
                                        onClick = { activeRoute = "workforce" },
                                        icon = { Icon(Icons.Default.Groups, contentDescription = null) },
                                        label = { Text("الفريق") }
                                    )
                                    NavigationBarItem(
                                        selected = bottomTabIndex == 2,
                                        onClick = { activeRoute = "operations" },
                                        icon = { Icon(Icons.Default.AccountBalance, contentDescription = null) },
                                        label = { Text("العمليات") }
                                    )
                                    NavigationBarItem(
                                        selected = bottomTabIndex == 3,
                                        onClick = { activeRoute = "reports" },
                                        icon = { Icon(Icons.Default.Assessment, contentDescription = null) },
                                        label = { Text("التقارير") }
                                    )
                                    NavigationBarItem(
                                        selected = bottomTabIndex == 4,
                                        onClick = { activeRoute = "settings" },
                                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                        label = { Text("الإعدادات") }
                                    )
                                }
                            }
                        ) { padding ->
                            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                                if (bottomTabIndex == 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FilterChip(selected = activeRoute == "workforce", onClick = { activeRoute = "workforce" }, label = { Text("الحضور والدوام", fontWeight = FontWeight.Bold) })
                                        FilterChip(selected = activeRoute == "payroll", onClick = { activeRoute = "payroll" }, label = { Text("الرواتب", fontWeight = FontWeight.Bold) })
                                        FilterChip(selected = activeRoute == "users_branches", onClick = { activeRoute = "users_branches" }, label = { Text("المستخدمون والفروع", fontWeight = FontWeight.Bold) })
                                    }
                                } else if (bottomTabIndex == 2) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = activeRoute == "custody_rotation",
                                            onClick = { activeRoute = "custody_rotation" },
                                            label = { Text("العُهد والتدوير", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                        )
                                        FilterChip(
                                            selected = activeRoute == "custody_zones",
                                            onClick = { activeRoute = "custody_zones" },
                                            label = { Text("مواقع العُهد", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                        )
                                        FilterChip(
                                            selected = activeRoute == "operations",
                                            onClick = { activeRoute = "operations" },
                                            label = { Text("المبيعات والمخزون", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                        )
                                        FilterChip(
                                            selected = activeRoute == "accounting",
                                            onClick = { activeRoute = "accounting" },
                                            label = { Text("المحاسبة والقيود", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                } else if (bottomTabIndex == 3) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(selected = activeRoute == "reports", onClick = { activeRoute = "reports" }, label = { Text("مركز التقارير (28+)", fontWeight = FontWeight.Bold) })
                                        FilterChip(selected = activeRoute == "gates_audit", onClick = { activeRoute = "gates_audit" }, label = { Text("البوابات وRFID والتدقيق", fontWeight = FontWeight.Bold) })
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (activeRoute) {
                                        "dashboard" -> DashboardScreen(
                                            apiClient = app.apiClient,
                                            session = session,
                                            branches = branches,
                                            selectedBranchId = selectedBranchId,
                                            onSelectBranch = { b ->
                                                selectedBranchId = b
                                                app.sessionStore.setSelectedBranch(b)
                                            },
                                            onNavigateModule = { route, sub ->
                                                opsSubTab = sub
                                                activeRoute = route
                                            }
                                        )
                                        "workforce" -> WorkforceControlScreen(apiClient = app.apiClient)
                                        "payroll" -> PayrollScreen(api = app.apiClient.api)
                                        "users_branches" -> UsersBranchesScreen(api = app.apiClient.api)
                                        "operations" -> OperationsHubScreen(apiClient = app.apiClient, initialSubTab = opsSubTab)
                                        "accounting" -> AccountingScreen(api = app.apiClient.api)
                                        "custody_rotation" -> CustodyRotationScreen(api = app.apiClient.api)
                                        "custody_zones" -> CustodyZonesScreen(api = app.apiClient.api)
                                        "reports" -> ReportsCenterScreen(api = app.apiClient.api)
                                        "gates_audit" -> GatesRfidAuditScreen(api = app.apiClient.api)
                                        "settings" -> AdminSettingsScreen(
                                            api = app.apiClient.api,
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
}
