package com.miratechye.miramanager

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
                    var lastBackPressMs by remember { mutableLongStateOf(0L) }
                    var pendingLeavesBadge by remember { mutableIntStateOf(0) }
                    var pendingCustodyBadge by remember { mutableIntStateOf(0) }

                    // Wire centralized 401 unauthorized auto-logout
                    LaunchedEffect(Unit) {
                        app.apiClient.onUnauthorized = {
                            runOnUiThread {
                                app.sessionStore.clearSession()
                                app.apiClient.updateCredentials(session.serverUrl, "", null)
                                session = app.sessionStore.loadSession()
                                unlocked = false
                                Toast.makeText(
                                    this@MainActivity,
                                    "انتهت صلاحية الجلسة — يُرجى تسجيل الدخول مجدداً",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }

                    // Auto-lock with biometrics when returning from background
                    val mainLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    DisposableEffect(mainLifecycle, session.biometricLockEnabled, session.isLoggedIn) {
                        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP && session.isLoggedIn && session.biometricLockEnabled) {
                                unlocked = false
                            }
                        }
                        mainLifecycle.lifecycle.addObserver(obs)
                        onDispose { mainLifecycle.lifecycle.removeObserver(obs) }
                    }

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
                                runCatching { app.apiClient.api.getWorkforceLeaves() }.getOrNull()?.body()?.let { lv ->
                                    pendingLeavesBadge = lv.leaves.count { it.status == "pending" }
                                }
                                runCatching { app.apiClient.api.getCustodyMonitor() }.getOrNull()?.body()?.stats?.let { st ->
                                    pendingCustodyBadge = st.pendingCount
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
                        BackHandler(enabled = true) {
                            if (activeRoute != "dashboard") {
                                activeRoute = "dashboard"
                            } else {
                                val now = System.currentTimeMillis()
                                if (now - lastBackPressMs < 2000L) {
                                    finish()
                                } else {
                                    lastBackPressMs = now
                                    Toast.makeText(this@MainActivity, "اضغط رجوع مرة أخرى للخروج", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }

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
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        color = Color(0xFF10192B),
                                        shape = RoundedCornerShape(28.dp),
                                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                                        shadowElevation = 12.dp,
                                        modifier = Modifier.fillMaxWidth().height(68.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            data class NavItemSpec(val idx: Int, val route: String, val label: String, val icon: ImageVector, val badge: Int = 0)
                                            val navItems = listOf(
                                                NavItemSpec(0, "dashboard", "القيادة", Icons.Default.Dashboard),
                                                NavItemSpec(1, "workforce", "الفريق", Icons.Default.Groups, pendingLeavesBadge),
                                                NavItemSpec(2, "operations", "العمليات", Icons.Default.SwapHoriz, pendingCustodyBadge),
                                                NavItemSpec(3, "reports", "التقارير", Icons.Default.Assessment),
                                                NavItemSpec(4, "settings", "الإعدادات", Icons.Default.Settings)
                                            )
                                            navItems.forEach { ni ->
                                                val sel = bottomTabIndex == ni.idx
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(20.dp))
                                                        .background(if (sel) GoldPrimary.copy(alpha = 0.16f) else Color.Transparent)
                                                        .clickable { activeRoute = ni.route }
                                                        .padding(vertical = 6.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.TopEnd) {
                                                        Icon(
                                                            ni.icon,
                                                            contentDescription = ni.label,
                                                            tint = if (sel) GoldPrimary else Color(0xFF94A3B8),
                                                            modifier = Modifier.size(if (sel) 23.dp else 21.dp)
                                                        )
                                                        if (ni.badge > 0) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .offset(x = 6.dp, y = (-4).dp)
                                                                    .size(16.dp)
                                                                    .clip(CircleShape)
                                                                    .background(Color(0xFFEF4444)),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Text(
                                                                    if (ni.badge > 9) "9+" else "${ni.badge}",
                                                                    color = Color.White,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        ni.label,
                                                        color = if (sel) GoldPrimary else Color(0xFF94A3B8),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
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
                                        if (session.canViewAccounting) {
                                            FilterChip(
                                                selected = activeRoute == "accounting",
                                                onClick = { activeRoute = "accounting" },
                                                label = { Text("المحاسبة والقيود", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                            )
                                        }
                                    }
                                } else if (bottomTabIndex == 3) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(selected = activeRoute == "reports", onClick = { activeRoute = "reports" }, label = { Text("مركز التقارير", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) })
                                        FilterChip(selected = activeRoute == "gates_audit", onClick = { activeRoute = "gates_audit" }, label = { Text("البوابات والتدقيق", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) })
                                    }
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    AnimatedContent(
                                        targetState = activeRoute,
                                        transitionSpec = {
                                            (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 14 })
                                                .togetherWith(fadeOut(tween(130)) + slideOutHorizontally(tween(130)) { -it / 14 })
                                        },
                                        label = "route_transition"
                                    ) { currentRoute ->
                                    when (currentRoute) {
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
                                        "accounting" -> {
                                            if (session.canViewAccounting) {
                                                AccountingScreen(api = app.apiClient.api)
                                            } else {
                                                com.miratechye.miramanager.ui.screens.RestrictedAccessCard(
                                                    title = "قسم المحاسبة مقيّد الصلاحية",
                                                    message = "هذا القسم مخصص لصلاحيات المحاسب أو المدير المالي أو المدير العام فقط."
                                                )
                                            }
                                        }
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
}
