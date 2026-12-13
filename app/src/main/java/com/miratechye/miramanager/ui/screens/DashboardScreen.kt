package com.miratechye.miramanager.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.BranchLiteDto
import com.miratechye.miramanager.core.network.ManagerApiClient
import com.miratechye.miramanager.core.network.OrgProfileDto
import com.miratechye.miramanager.core.network.WorkforceLeaveDto
import com.miratechye.miramanager.core.network.WorkforcePolicyResponse
import com.miratechye.miramanager.core.security.ManagerSession
import com.miratechye.miramanager.ui.theme.AmberWarn
import com.miratechye.miramanager.ui.theme.EmeraldOk
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DashboardScreen(
    apiClient: ManagerApiClient,
    session: ManagerSession,
    branches: List<BranchLiteDto>,
    selectedBranchId: Int?,
    onSelectBranch: (Int?) -> Unit,
    onGoToApprovals: () -> Unit
) {
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var orgProfile by remember { mutableStateOf<OrgProfileDto?>(null) }
    var logoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var wfPolicy by remember { mutableStateOf<WorkforcePolicyResponse?>(null) }
    var pendingLeaves by remember { mutableStateOf<List<WorkforceLeaveDto>>(emptyList()) }
    var dashboardData by remember { mutableStateOf<Map<String, Any>>(emptyMap()) }
    var branchMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTick, selectedBranchId) {
        isLoading = true
        withContext(Dispatchers.IO) {
            runCatching { apiClient.api.getOrgProfile() }.getOrNull()?.body()?.data?.let { op ->
                orgProfile = op
                val url = op.resolvedLogoUrl()
                if (url != null && logoBitmap == null) {
                    runCatching { java.net.URL(url).openStream().use { BitmapFactory.decodeStream(it) } }
                        .getOrNull()?.let { logoBitmap = it }
                }
            }
            runCatching { apiClient.api.getDashboard() }.getOrNull()?.body()?.data?.let { d ->
                dashboardData = d
            }
            runCatching { apiClient.api.getWorkforcePolicy() }.getOrNull()?.body()?.let { wf ->
                wfPolicy = wf
            }
            runCatching { apiClient.api.getWorkforceLeaves() }.getOrNull()?.body()?.let { lv ->
                pendingLeaves = lv.leaves.filter { it.status == "pending" }
            }
        }
        isLoading = false
    }

    val activeExtensionsCount = wfPolicy?.users?.count { it.activeExtensionMinutesLeft > 0 } ?: 0
    val boundDevicesCount = wfPolicy?.users?.count { !it.boundDeviceId.isNullOrBlank() } ?: 0
    val totalUsersCount = wfPolicy?.users?.size ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = logoBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Icon(Icons.Default.Business, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                                }
                            }
                            Column {
                                Text(
                                    text = orgProfile?.nameAr?.ifBlank { orgProfile?.nameEn } ?: "MIRA ID MANAGER",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldPrimary
                                )
                                Text(
                                    text = "${session.displayName} • ${session.roleName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { refreshTick++ }) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = GoldPrimary)
                            }
                        }
                    }

                    if (branches.isNotEmpty()) {
                        Box {
                            val currentBranchName = branches.firstOrNull { it.id == selectedBranchId }?.let { it.nameAr ?: it.name }
                                ?: "جميع الفروع المصرح بها"
                            OutlinedButton(
                                onClick = { branchMenuExpanded = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("نطاق الفرع: $currentBranchName", color = GoldPrimary, fontWeight = FontWeight.Bold)
                            }
                            DropdownMenu(
                                expanded = branchMenuExpanded,
                                onDismissRequest = { branchMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("جميع الفروع المصرح بها") },
                                    onClick = { branchMenuExpanded = false; onSelectBranch(null) }
                                )
                                branches.forEach { br ->
                                    DropdownMenuItem(
                                        text = { Text(br.nameAr ?: br.name) },
                                        onClick = { branchMenuExpanded = false; onSelectBranch(br.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.PendingActions,
                    label = "طلبات بانتظار القرار",
                    value = "${pendingLeaves.size}",
                    accent = if (pendingLeaves.isNotEmpty()) AmberWarn else EmeraldOk
                )
                KpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.AccessTime,
                    label = "تمديدات نشطة الآن",
                    value = "$activeExtensionsCount",
                    accent = if (activeExtensionsCount > 0) EmeraldOk else GoldPrimary
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Groups,
                    label = "الموظفون",
                    value = "$totalUsersCount",
                    accent = GoldPrimary
                )
                KpiCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.VerifiedUser,
                    label = "الأجهزة المربوطة",
                    value = "$boundDevicesCount",
                    accent = EmeraldOk
                )
            }
        }

        item {
            val policyActive = wfPolicy?.policy?.enabled == true
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, (if (policyActive) EmeraldOk else AmberWarn).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (policyActive) "نظام الحضور والدوام الذكي مفعّل" else "نظام الحضور والدوام معطّل حالياً",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (policyActive) EmeraldOk else AmberWarn
                        )
                        Text(
                            text = if (policyActive) "نطاق الموقع والدوام يخضع لقراراتك في تبويب الإدارة" else "التطبيق يعمل بحرية كاملة للموظفين",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (policyActive) EmeraldOk else AmberWarn
                    )
                }
            }
        }

        if (pendingLeaves.isNotEmpty()) {
            item {
                Text(
                    text = "طلبات عاجلة بانتظار موافقة الخادم وقرارك",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AmberWarn
                )
            }
            items(pendingLeaves.take(5)) { lv ->
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lv.userName ?: "موظف #${lv.userId}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                            val typeLabel = when (lv.type) {
                                "extension" -> "تمديد دوام (${Math.round((lv.hours ?: 0.5) * 60)} د)"
                                "permission" -> "استئذان"
                                "sick" -> "إجازة مرضية"
                                else -> "إجازة"
                            }
                            Text("$typeLabel • ${lv.reason}", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = onGoToApprovals,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("مراجعة", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
