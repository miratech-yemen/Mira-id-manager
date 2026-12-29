package com.miratechye.miramanager.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import com.miratechye.miramanager.core.ui.MiraBusyProgressBar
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
    var custodyPendingCount by remember { mutableIntStateOf(0) }
    var custodyPinRate by remember { mutableStateOf(0.0) }
    var custodyRejectedCount by remember { mutableIntStateOf(0) }
    var ratesUpdatedAt by remember { mutableStateOf("") }
    var ratesRefreshing by remember { mutableStateOf(false) }
    var totalTrackedItems by remember { mutableIntStateOf(0) }
    var totalTrackedGrams by remember { mutableDoubleStateOf(0.0) }
    var unassignedItemsCount by remember { mutableIntStateOf(0) }
    var lastSyncLabel by remember { mutableStateOf("") }
    var liveFeed by remember { mutableStateOf<List<AuditLogDto>>(emptyList()) }

    LaunchedEffect(selectedBranchId) {
        while (true) {
            kotlinx.coroutines.delay(15_000L)
            refreshTick++
        }
    }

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
            runCatching { apiClient.api.getGoldRates() }.getOrNull()?.body()?.data?.let {
                goldRates = it
                ratesUpdatedAt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date())
            }
            runCatching { apiClient.api.getCustodyMonitor() }.getOrNull()?.body()?.stats?.let { st ->
                custodyPendingCount = st.pendingCount
                custodyRejectedCount = st.rejectedCount
                custodyPinRate = st.pinVerificationRate
            }
            runCatching { apiClient.api.getCustodyZonesSummary() }.getOrNull()?.body()?.let { zs ->
                if (zs.success) {
                    totalTrackedItems = zs.zones.sumOf { it.itemsCount }
                    totalTrackedGrams = zs.zones.sumOf { it.netWeightG }
                    unassignedItemsCount = zs.unassignedItemsCount
                }
            }
            lastSyncLabel = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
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
            runCatching { apiClient.api.getAuditLogs(mapOf("per_page" to "6")) }.getOrNull()?.body()?.let {
                val items = it.data.ifEmpty { it.logs }
                if (items.isNotEmpty()) liveFeed = items.take(6)
            }
        }
        isLoading = false
    }

    val activeBranchLabel = remember(selectedBranchId, branches) {
        if (selectedBranchId == null) "جميع الفروع"
        else branches.firstOrNull { it.id == selectedBranchId }?.let { it.nameAr.ifBlank { it.name } } ?: "فرع #$selectedBranchId"
    }

    data class HubTile(val title: String, val sub: String, val icon: ImageVector, val color: Color, val route: String, val subTab: Int = 0)
    val modules = listOfNotNull(
        // الصف 1 — نبض الصالة اليومي
        HubTile("العُهد والتدوير", "الورديات والاستلام والتسليم", Icons.Default.SwapHoriz, GoldPrimary, "custody_rotation"),
        HubTile("المبيعات والمرتجعات", "الفواتير والاسترجاع", Icons.Default.PointOfSale, EmeraldOk, "operations", 0),
        // الصف 2 — الذهب والأمن
        HubTile("المخزون والجرد", "القطع والجلسات", Icons.Default.Inventory2, GoldPrimary, "operations", 1),
        HubTile("البوابات وRFID", "الأمن والتدقيق", Icons.Default.Security, CrimsonErr, "gates_audit"),
        // الصف 3 — الحركة اليومية
        HubTile("المشتريات والكسر", "الفواتير والحاسبة", Icons.Default.ShoppingBag, AmberWarn, "operations", 2),
        if (session.canViewAccounting) HubTile("المحاسبة والقيود", "الدليل والسندات", Icons.Default.AccountBalance, GoldPrimary, "accounting") else null,
        // الصف 4 — الفريق والإدارة
        HubTile("الحضور والتمديد", "الموافقات والنطاق", Icons.Default.Fingerprint, GoldPrimary, "workforce"),
        HubTile("المستخدمون والفروع", "الصلاحيات والتراخيص", Icons.Default.ManageAccounts, AmberWarn, "users_branches"),
        // الصف 5 — المراجعة والرواتب
        HubTile("الرواتب والمستحقات", "العقود والمسير", Icons.Default.Payments, EmeraldOk, "payroll"),
        HubTile("مركز التقارير", "+28 تقرير تحليلي", Icons.Default.Assessment, EmeraldOk, "reports")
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
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateModule("custody_zones", 0) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "نبض العُهد والمواقع الحي" + if (lastSyncLabel.isNotBlank()) " • $lastSyncLabel" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$totalTrackedItems قطعة موزّعة • ${"%.2f".format(totalTrackedGrams)} جم صافي",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (unassignedItemsCount > 0) {
                            Text(
                                "تنبيه: $unassignedItemsCount قطعة بدون موقع عهدة محدد",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarn
                            )
                        }
                    }
                    Surface(
                        color = GoldPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "التفاصيل",
                            color = GoldPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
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
                DashKpi(Modifier.weight(1f), "طلبات معلقة", "${pendingLeaves.size}", if (pendingLeaves.isNotEmpty()) AmberWarn else EmeraldOk) { onNavigateModule("workforce", 0) }
                DashKpi(Modifier.weight(1f), "الفواتير", "$salesCount", EmeraldOk) { onNavigateModule("operations", 0) }
                DashKpi(Modifier.weight(1f), "المخزون", "$catalogCount", GoldPrimary) { onNavigateModule("operations", 1) }
                DashKpi(Modifier.weight(1f), "البوابات", "$gatesCount", EmeraldOk) { onNavigateModule("gates_audit", 0) }
            }
        }

        item {
            MiraBusyProgressBar(visible = isLoading)
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickPill("التقارير / PDF", Icons.Default.PictureAsPdf, GoldPrimary) { onNavigateModule("reports", 0) }
                QuickPill("العُهد والتدوير", Icons.Default.SwapHoriz, EmeraldOk) { onNavigateModule("custody_rotation", 0) }
                QuickPill("البوابات والتدقيق", Icons.Default.Security, CrimsonErr) { onNavigateModule("gates_audit", 0) }
                QuickPill("الدوام والموافقات", Icons.Default.Fingerprint, AmberWarn) { onNavigateModule("workforce", 0) }
                if (session.canViewAccounting) {
                    QuickPill("المحاسبة", Icons.Default.AccountBalance, GoldPrimary) { onNavigateModule("accounting", 0) }
                }
            }
        }

        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().clickable { onNavigateModule("gates_audit", 2) }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(EmeraldOk))
                            Text("المراقبة الحية للمعرض", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = EmeraldOk)
                        }
                        Text(
                            if (lastSyncLabel.isNotBlank()) "تحديث حي • $lastSyncLabel" else "كل 15 ثانية",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    if (liveFeed.isEmpty()) {
                        Text("لا توجد حركات مسجلة مؤخراً في السجل الحي.", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    } else {
                        liveFeed.take(4).forEach { ev ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ev.description?.takeIf { it.isNotBlank() } ?: ev.action,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = (ev.createdAt ?: "").takeLast(8).ifBlank { ev.userName.orEmpty() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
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
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "أسعار الذهب العالمية (${gr.currency})" + if (ratesUpdatedAt.isNotBlank()) " • \u200E$ratesUpdatedAt" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                if (ratesRefreshing) "جارٍ الجلب..." else "↻ تحديث الآن",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldOk,
                                modifier = Modifier.clickable {
                                    ratesRefreshing = true
                                    refreshTick++
                                    ratesRefreshing = false
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoldRateChip(Modifier.weight(1f), "24K", gr.rate24k, GoldPrimary)
                            GoldRateChip(Modifier.weight(1f), "22K", gr.rate22k, TextPrimary)
                            GoldRateChip(Modifier.weight(1f), "21K", gr.rate21k, EmeraldOk)
                            GoldRateChip(Modifier.weight(1f), "18K", gr.rate18k, TextMuted)
                        }
                    }
                }
            }
        }

        // Smart Executive Decision Radar
        item {
            val alerts = buildList {
                if (custodyPendingCount > 0) add(Triple("عُهد معلّقة", "$custodyPendingCount سند بانتظار الاستلام — راجعها لتجنب تأخر الجرد", "custody_rotation"))
                if (pendingLeaves.isNotEmpty()) add(Triple("طلبات موظفين", "${pendingLeaves.size} طلب إجازة/استئذان بانتظار قرارك", "workforce"))
                if (custodyRejectedCount > 0) add(Triple("سندات مرفوضة", "$custodyRejectedCount سند مرفوض يحتاج إعادة فحص وتدقيق", "custody_rotation"))
                if (custodyPinRate < 50.0 && custodyPendingCount > 0) add(Triple("انضباط أمني", "توثيق PIN عند ${String.format(Locale.US, "%.0f", custodyPinRate)}% — يُنصح بتفعيله إلزامياً", "custody_rotation"))
            }
            if (alerts.isNotEmpty()) {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("رادار القرار الذكي (${alerts.size} تنبيه)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = AmberWarn)
                        alerts.forEach { (title, desc, route) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AmberWarn.copy(alpha = 0.08f))
                                    .clickable { onNavigateModule(route, 0) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                                    Text(desc, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(18.dp))
                            }
                        }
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
private fun DashKpi(modifier: Modifier, label: String, value: String, color: Color, onClick: () -> Unit = {}) {
    Surface(
        modifier = modifier.clickable { onClick() },
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = color, style = MaterialTheme.typography.titleMedium)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun GoldRateChip(modifier: Modifier, karat: String, rate: Double, color: Color) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(karat, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Text(
            String.format(Locale.US, "%.2f", rate),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = color,
            maxLines = 1
        )
    }
}


@Composable
private fun QuickPill(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.40f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun RestrictedAccessCard(title: String, message: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CrimsonErr.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = CrimsonErr, modifier = Modifier.size(40.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = CrimsonErr)
                Text(message, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
    }
}
