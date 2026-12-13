package com.miratechye.miramanager.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.*
import com.miratechye.miramanager.core.security.ManagerSession
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun DashboardScreen(
    apiClient: ManagerApiClient,
    session: ManagerSession,
    branches: List<BranchLiteDto>,
    selectedBranchId: Int?,
    onSelectBranch: (Int?) -> Unit,
    onNavigateModule: (String, Int) -> Unit
) {
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var orgProfile by remember { mutableStateOf<OrgProfileDto?>(null) }
    var logoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var wfPolicy by remember { mutableStateOf<WorkforcePolicyResponse?>(null) }
    var pendingLeaves by remember { mutableStateOf<List<WorkforceLeaveDto>>(emptyList()) }
    var goldRates by remember { mutableStateOf<GoldRatesData?>(null) }
    var catalogCount by remember { mutableIntStateOf(0) }
    var salesCount by remember { mutableIntStateOf(0) }
    var gatesCount by remember { mutableIntStateOf(0) }
    var branchMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(refreshTick, selectedBranchId) {
        isLoading = true
        withContext(Dispatchers.IO) {
            runCatching { apiClient.api.getOrgProfile() }.getOrNull()?.body()?.data?.let { op ->
                orgProfile = op
                val url = op.resolvedLogoUrl(session.serverUrl)
                if (url != null && logoBitmap == null) {
                    runCatching { java.net.URL(url).openStream().use { BitmapFactory.decodeStream(it) } }
                        .getOrNull()?.let { logoBitmap = it }
                }
            }
            runCatching { apiClient.api.getGoldRates() }.getOrNull()?.body()?.data?.let { goldRates = it }
            runCatching { apiClient.api.getWorkforcePolicy() }.getOrNull()?.body()?.let { wfPolicy = it }
            runCatching { apiClient.api.getWorkforceLeaves() }.getOrNull()?.body()?.let { lv ->
                pendingLeaves = lv.leaves.filter { it.status == "pending" }
            }
            runCatching { apiClient.api.getExpectedCatalog() }.getOrNull()?.body()?.let {
                if (it.success) catalogCount = it.resolvedItems().size
            }
            runCatching { apiClient.api.getPosSales() }.getOrNull()?.body()?.let {
                if (it.success) salesCount = it.resolvedSales().size
            }
            runCatching { apiClient.api.getGates() }.getOrNull()?.body()?.let {
                gatesCount = it.data.ifEmpty { it.gates }.size
            }
        }
        isLoading = false
    }

    val activeBranchLabel = remember(selectedBranchId, branches) {
        if (selectedBranchId == null) "جميع الفروع"
        else branches.firstOrNull { it.id == selectedBranchId }?.let { it.nameAr.ifBlank { it.name } } ?: "فرع #$selectedBranchId"
    }

    data class HubTile(val title: String, val sub: String, val icon: ImageVector, val color: Color, val route: String, val subTab: Int = 0)
    val modules = listOf(
        HubTile("الحضور والتمديد", "الموافقات والنطاق", Icons.Default.Fingerprint, GoldPrimary, "workforce"),
        HubTile("الرواتب والمستحقات", "العقود والمسير", Icons.Default.Payments, EmeraldOk, "payroll"),
        HubTile("المستخدمون والفروع", "الصلاحيات والتراخيص", Icons.Default.ManageAccounts, AmberWarn, "users_branches"),
        HubTile("المحاسبة والقيود", "الدليل والسندات", Icons.Default.AccountBalance, GoldPrimary, "accounting"),
        HubTile("المبيعات والمرتجعات", "الفواتير والاسترجاع", Icons.Default.PointOfSale, EmeraldOk, "operations", 0),
        HubTile("المخزون والجرد", "القطع والجلسات", Icons.Default.Inventory2, GoldPrimary, "operations", 1),
        HubTile("المشتريات والكسر", "الفواتير والحاسبة", Icons.Default.ShoppingBag, AmberWarn, "operations", 2),
        HubTile("مركز التقارير", "28+ تقرير تحليلي", Icons.Default.Assessment, EmeraldOk, "reports"),
        HubTile("البوابات وRFID", "الأمن والتدقيق", Icons.Default.Security, CrimsonErr, "gates_audit"),
        HubTile("الإعدادات والذهب", "الجهة والربط ERP", Icons.Default.Settings, GoldPrimary, "settings")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.size(50.dp).clip(CircleShape).background(if (logoBitmap != null) Color.White else GoldPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (logoBitmap != null) {
                                Image(bitmap = logoBitmap!!.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GoldPrimary)
                            }
                        }
                        Column {
                            Text(
                                text = orgProfile?.nameAr?.ifBlank { orgProfile?.nameEn ?: "MIRA ID MANAGER" } ?: "MIRA ID MANAGER",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldPrimary
                            )
                            Text("مرحباً ${session.displayName.ifBlank { session.username }}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                    IconButton(onClick = { refreshTick++ }) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldPrimary, strokeWidth = 2.dp)
                        else Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
                    }
                }
            }
        }

        item {
            Box {
                OutlinedButton(onClick = { branchMenuExpanded = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Business, contentDescription = null, tint = GoldPrimary)
                    Spacer(Modifier.size(8.dp))
                    Text("نطاق الإدارة: $activeBranchLabel", color = GoldPrimary, fontWeight = FontWeight.Bold)
                }
                DropdownMenu(expanded = branchMenuExpanded, onDismissRequest = { branchMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("جميع الفروع") }, onClick = { branchMenuExpanded = false; onSelectBranch(null) })
                    branches.forEach { b ->
                        DropdownMenuItem(text = { Text(b.nameAr.ifBlank { b.name }) }, onClick = { branchMenuExpanded = false; onSelectBranch(b.id) })
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DashKpi(Modifier.weight(1f), "طلبات معلقة", "${pendingLeaves.size}", if (pendingLeaves.isNotEmpty()) AmberWarn else EmeraldOk)
                DashKpi(Modifier.weight(1f), "الفواتير", "$salesCount", EmeraldOk)
                DashKpi(Modifier.weight(1f), "المخزون", "$catalogCount", GoldPrimary)
                DashKpi(Modifier.weight(1f), "البوابات", "$gatesCount", EmeraldOk)
            }
        }

        goldRates?.let { gr ->
            item {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("عيار 24: ${gr.rate24k}", fontWeight = FontWeight.Bold, color = GoldPrimary, style = MaterialTheme.typography.labelMedium)
                        Text("22K: ${gr.rate22k}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                        Text("21K: ${gr.rate21k}", color = EmeraldOk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Text("18K: ${gr.rate18k}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item {
            Text("مركز القيادة الإدارية الشامل (${modules.size} وحدات)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
        }

        items(modules.chunked(2).size) { rowIdx ->
            val pair = modules.chunked(2)[rowIdx]
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { tile ->
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tile.color.copy(alpha = 0.32f)),
                        modifier = Modifier.weight(1f).clickable { onNavigateModule(tile.route, tile.subTab) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(tile.icon, contentDescription = null, tint = tile.color, modifier = Modifier.size(22.dp))
                            Text(tile.title, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.bodyMedium)
                            Text(tile.sub, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashKpi(modifier: Modifier, label: String, value: String, color: Color) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = color, style = MaterialTheme.typography.titleMedium)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}
