package com.miratechye.miramanager.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miratechye.miramanager.core.network.CustodyDailyTrendDto
import com.miratechye.miramanager.core.network.CustodyMonitorItemDto
import com.miratechye.miramanager.core.network.CustodyMonitorStatsDto
import com.miratechye.miramanager.core.network.CustodyRotationRowDto
import com.miratechye.miramanager.core.network.CustodyRotationStaffDto
import com.miratechye.miramanager.core.network.CustodyRotationStatsDto
import com.miratechye.miramanager.core.network.CustodyRotationSummary7dDto
import com.miratechye.miramanager.core.network.CustodyRotationWorkloadDto
import com.miratechye.miramanager.core.network.CustodyStaffActivityDto
import com.miratechye.miramanager.core.network.CustodyZoneBreakdownDto
import com.miratechye.miramanager.core.network.ManagerApiService
import com.miratechye.miramanager.ui.theme.AmberWarn
import com.miratechye.miramanager.ui.theme.CrimsonErr
import com.miratechye.miramanager.ui.theme.EmeraldOk
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianCard
import com.miratechye.miramanager.ui.theme.ObsidianSurface
import com.miratechye.miramanager.ui.theme.TextMuted
import com.miratechye.miramanager.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun shiftDateByDays(dateStr: String, deltaDays: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val base = runCatching { fmt.parse(dateStr) }.getOrNull() ?: Date()
    val cal = Calendar.getInstance().apply {
        time = base
        add(Calendar.DAY_OF_MONTH, deltaDays)
    }
    return fmt.format(cal.time)
}

private fun parseServerError(rawBody: String?, fallback: String): String {
    if (rawBody.isNullOrBlank()) return fallback
    return runCatching { JSONObject(rawBody).optString("message").takeIf { it.isNotBlank() } }.getOrNull() ?: fallback
}

private fun shiftLabelAr(shift: String?): String = when (shift?.lowercase(Locale.US)) {
    "morning" -> "صباحية"
    "evening" -> "مسائية"
    "full_day" -> "يوم كامل"
    "all" -> "كل الورديات"
    else -> "—"
}

private fun rotationStatusAr(status: String): Pair<String, Color> = when (status.lowercase(Locale.US)) {
    "completed" -> "مكتملة" to EmeraldOk
    "pending_accept" -> "بانتظار الاستلام" to AmberWarn
    "cancelled" -> "ملغاة" to CrimsonErr
    else -> "مجدولة" to GoldPrimary
}

private fun transferStatusInfo(status: String, statusGroup: String?): Triple<String, Color, String> {
    val grp = statusGroup?.lowercase(Locale.US) ?: when (status.uppercase(Locale.US)) {
        "ACCEPTED", "COMPLETED" -> "accepted"
        "REJECTED" -> "rejected"
        else -> "pending"
    }
    return when (grp) {
        "accepted" -> Triple("مكتمل", EmeraldOk, "accepted")
        "rejected" -> Triple("مرفوض", CrimsonErr, "rejected")
        else -> Triple("معلّق", AmberWarn, "pending")
    }
}

@Composable
fun CustodyRotationScreen(api: ManagerApiService) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var subTab by remember { mutableIntStateOf(0) }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var shiftDate by remember { mutableStateOf(today) }
    var shiftName by remember { mutableStateOf("morning") }
    var activeShift by remember { mutableStateOf("morning") }

    var loadingRotation by remember { mutableStateOf(false) }
    var loadingMonitor by remember { mutableStateOf(false) }
    val isLoading = loadingRotation || loadingMonitor

    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }

    // Rotation state
    var stats by remember { mutableStateOf(CustodyRotationStatsDto()) }
    var summary7d by remember { mutableStateOf(CustodyRotationSummary7dDto()) }
    var workload by remember { mutableStateOf<List<CustodyRotationWorkloadDto>>(emptyList()) }
    var schedules by remember { mutableStateOf<List<CustodyRotationRowDto>>(emptyList()) }
    var staffList by remember { mutableStateOf<List<CustodyRotationStaffDto>>(emptyList()) }

    // Monitor & Analytics state
    var monitorStats by remember { mutableStateOf(CustodyMonitorStatsDto()) }
    var monitorItems by remember { mutableStateOf<List<CustodyMonitorItemDto>>(emptyList()) }
    var zoneBreakdown by remember { mutableStateOf<List<CustodyZoneBreakdownDto>>(emptyList()) }
    var staffActivity by remember { mutableStateOf<List<CustodyStaffActivityDto>>(emptyList()) }
    var dailyTrend by remember { mutableStateOf<List<CustodyDailyTrendDto>>(emptyList()) }

    var monitorFilter by remember { mutableStateOf("all") }
    var monitorSearch by remember { mutableStateOf("") }

    // Dialog states
    var editingRow by remember { mutableStateOf<CustodyRotationRowDto?>(null) }
    var selectedStaffId by remember { mutableIntStateOf(0) }
    var overrideReason by remember { mutableStateOf("") }
    var showAutoGenDialog by remember { mutableStateOf(false) }
    var autoGenMode by remember { mutableStateOf("shift") }
    var onlyStockedZones by remember { mutableStateOf(true) }
    var rejectingDoc by remember { mutableStateOf<CustodyMonitorItemDto?>(null) }
    var rejectReasonText by remember { mutableStateOf("") }

    fun loadRotation() {
        scope.launch {
            loadingRotation = true
            isErr = false
            val res = withContext(Dispatchers.IO) {
                runCatching { api.getCustodyRotation(date = shiftDate, shift = shiftName) }.getOrNull()
            }
            if (res?.isSuccessful == true && res.body() != null) {
                val b = res.body()!!
                activeShift = b.activeShift
                stats = b.stats ?: CustodyRotationStatsDto()
                summary7d = b.summary7d ?: CustodyRotationSummary7dDto()
                workload = b.workload.orEmpty()
                schedules = b.schedules.orEmpty()
                staffList = b.staff.orEmpty()
            } else {
                isErr = true
                statusMsg = "تعذّر تحميل جدول التدوير (${res?.code() ?: "خطأ شبكة"})"
            }
            loadingRotation = false
        }
    }

    fun loadMonitor() {
        scope.launch {
            loadingMonitor = true
            val res = withContext(Dispatchers.IO) {
                runCatching { api.getCustodyMonitor() }.getOrNull()
            }
            if (res?.isSuccessful == true && res.body() != null) {
                val b = res.body()!!
                monitorStats = b.stats ?: CustodyMonitorStatsDto()
                monitorItems = b.transfers.orEmpty()
                zoneBreakdown = b.zoneBreakdown.orEmpty()
                staffActivity = b.staffActivity.orEmpty()
                dailyTrend = b.dailyTrend.orEmpty()
            }
            loadingMonitor = false
        }
    }

    // Load both immediately so tab badges & reports always show real numbers
    LaunchedEffect(Unit) {
        loadMonitor()
    }
    LaunchedEffect(shiftDate, shiftName) {
        loadRotation()
    }

    fun shareCsv(title: String, csvBody: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, csvBody)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة التقرير"))
    }

    fun exportRotationCsv() {
        val csv = buildString {
            appendLine("تقرير جدول تدوير البائعين والعُهد — MIRA ID GOLD")
            appendLine("التاريخ: $shiftDate | الوردية: ${shiftLabelAr(shiftName)}")
            appendLine("نسبة الالتزام: ${stats.complianceRate}% | مكتمل: ${stats.completedCount} | معلّق: ${stats.pendingCount} | تكرار: ${stats.repeatedCount}")
            appendLine("---")
            appendLine("المنطقة,الوردية,الموظف المكلّف,الوردية السابقة,الحالة,مخالفة تكرار,سبب الاستثناء")
            schedules.forEach { r ->
                appendLine(
                    "\"${r.zoneLabel}\",${shiftLabelAr(r.shiftName)},\"${r.assignedUserName}\",\"${r.previousUserName ?: "-"}\",${rotationStatusAr(r.status).first},${if (r.isRepeatViolation) "نعم" else "لا"},\"${r.overrideReason ?: ""}\""
                )
            }
        }
        shareCsv("MIRA Rotation $shiftDate", csv)
    }

    fun exportMonitorCsv() {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val csv = buildString {
            appendLine("تقرير حركة العُهد والاستلام والتسليم — MIRA ID GOLD")
            appendLine("تاريخ التصدير: $stamp")
            appendLine("إجمالي السندات: ${monitorStats.totalDocs} | القطع المنقولة: ${monitorStats.totalItemsMoved} | الوزن الكلي: ${String.format(Locale.US, "%.2f", monitorStats.totalWeightMoved)} جم")
            appendLine("نسبة الإنجاز: ${monitorStats.completionRate}% | نسبة توثيق PIN: ${monitorStats.pinVerificationRate}% | المعلّق: ${monitorStats.pendingCount} | المرفوض: ${monitorStats.rejectedCount}")
            appendLine("---")
            appendLine("رقم السند,الحالة,من منطقة,إلى منطقة,المسلِّم,المستلِم,القطع,الوزن_جم,الوردية,توثيق_PIN,التاريخ,ملاحظة")
            monitorItems.forEach { d ->
                val (stLabel, _, _) = transferStatusInfo(d.status, d.statusGroup)
                appendLine(
                    "${d.transferNumber},$stLabel,\"${d.meta?.fromZone ?: "-"}\",\"${d.meta?.toZone ?: "-"}\",\"${d.meta?.fromStaff ?: "-"}\",\"${d.meta?.toStaff ?: "-"}\",${d.itemCount},${String.format(Locale.US, "%.2f", d.totalWeight)},${shiftLabelAr(d.shift)},${if (d.pinVerified || d.meta?.pinVerified == true) "نعم" else "لا"},\"${d.createdAt ?: ""}\",\"${(d.meta?.note ?: "").replace("\"", "'")}\""
                )
            }
        }
        shareCsv("MIRA Custody Report $today", csv)
    }

    val pendingMonitorCount = monitorItems.count {
        val (_, _, grp) = transferStatusInfo(it.status, it.statusGroup)
        grp == "pending"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = GoldPrimary)
                Column {
                    Text(
                        "إدارة العُهد والتدوير",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        "الوردية الحالية: ${shiftLabelAr(activeShift)} • \u200E$shiftDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = {
                    if (subTab == 0) exportRotationCsv() else exportMonitorCsv()
                }) {
                    Icon(Icons.Default.Share, contentDescription = "تصدير", tint = GoldPrimary)
                }
                IconButton(onClick = {
                    loadRotation()
                    loadMonitor()
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = GoldPrimary)
                }
            }
        }

        // Main 3 Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("جدول التدوير", fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = subTab == 1,
                onClick = {
                    subTab = 1
                    loadMonitor()
                },
                leadingIcon = { Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = {
                    val badge = if (pendingMonitorCount > 0) " ($pendingMonitorCount معلّق)" else " (${monitorItems.size})"
                    Text("متابعة العُهد$badge", fontWeight = FontWeight.Bold)
                }
            )
            FilterChip(
                selected = subTab == 2,
                onClick = {
                    subTab = 2
                    loadMonitor()
                    loadRotation()
                },
                leadingIcon = { Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("التقارير والإحصائيات", fontWeight = FontWeight.Bold) }
            )
        }

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldPrimary)
        }

        statusMsg?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = (if (isErr) CrimsonErr else EmeraldOk).copy(alpha = 0.14f),
                border = BorderStroke(1.dp, (if (isErr) CrimsonErr else EmeraldOk).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        msg,
                        color = if (isErr) CrimsonErr else EmeraldOk,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "إغلاق",
                        tint = if (isErr) CrimsonErr else EmeraldOk,
                        modifier = Modifier.size(16.dp).clickable { statusMsg = null }
                    )
                }
            }
        }

        when (subTab) {
            // ═══════════════════════ TAB 0: ROTATION SCHEDULE ═══════════════════════
            0 -> {
                // Date Navigation Strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { shiftDate = shiftDateByDays(shiftDate, -1) }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "اليوم السابق", tint = GoldPrimary)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                shiftDate,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldPrimary
                            )
                            if (shiftDate != today) {
                                TextButton(onClick = { shiftDate = today }) {
                                    Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(14.dp), tint = EmeraldOk)
                                    Spacer(Modifier.width(3.dp))
                                    Text("اليوم", color = EmeraldOk, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        IconButton(onClick = { shiftDate = shiftDateByDays(shiftDate, 1) }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "اليوم التالي", tint = GoldPrimary)
                        }
                    }
                }

                // Shift selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("morning" to "صباحية", "evening" to "مسائية", "all" to "الكل").forEach { (k, label) ->
                        FilterChip(
                            selected = shiftName == k,
                            onClick = { shiftName = k },
                            label = {
                                val mark = if (k == activeShift) " • الآن" else ""
                                Text(
                                    "$label$mark",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // KPI Strip
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CustodyMiniKpi("${stats.complianceRate}%", "الالتزام", EmeraldOk, Modifier.weight(1f))
                    CustodyMiniKpi("${stats.completedCount}", "مكتمل", GoldPrimary, Modifier.weight(1f))
                    CustodyMiniKpi("${stats.pendingAcceptCount}", "قيد الاستلام", AmberWarn, Modifier.weight(1f))
                    CustodyMiniKpi("${stats.pendingCount}", "معلّق", TextPrimary, Modifier.weight(1f))
                    CustodyMiniKpi(
                        "${stats.repeatedCount}",
                        "تكرار",
                        if (stats.repeatedCount > 0) CrimsonErr else EmeraldOk,
                        Modifier.weight(1f)
                    )
                }

                // Smart Auto-Generate Button (opens mode dialog)
                Button(
                    onClick = { showAutoGenDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Autorenew, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("توليد تدوير تلقائي ذكي (وردية / يوم / أسبوع)", fontWeight = FontWeight.Bold)
                }

                if (schedules.isEmpty() && !loadingRotation) {
                    CustodyEmptyCard(
                        title = "لا يوجد جدول تدوير لهذا اليوم",
                        subtitle = "اضغط على زر التوليد التلقائي الذكي لإنشاء توزيع متوازن بدون تكرار."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(schedules, key = { it.id }) { row ->
                            val (stText, stColor) = rotationStatusAr(row.status)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (row.isRepeatViolation) CrimsonErr.copy(alpha = 0.7f) else GoldPrimary.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(row.zoneLabel, fontWeight = FontWeight.ExtraBold, color = GoldPrimary, fontSize = 15.sp)
                                            StatusBadge(stText, stColor)
                                            if (shiftName == "all") {
                                                StatusBadge(shiftLabelAr(row.shiftName), TextMuted)
                                            }
                                        }
                                        Text(
                                            "المكلَّف: ${row.assignedUserName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (!row.previousUserName.isNullOrBlank()) {
                                            Text(
                                                "الوردية السابقة: ${row.previousUserName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                        if (row.isRepeatViolation) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Default.Warning, contentDescription = null, tint = CrimsonErr, modifier = Modifier.size(14.dp))
                                                Text(
                                                    "مخالفة تدوير${if (!row.overrideReason.isNullOrBlank()) " • ${row.overrideReason}" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CrimsonErr
                                                )
                                            }
                                        } else if (!row.overrideReason.isNullOrBlank()) {
                                            Text(
                                                "استثناء: ${row.overrideReason}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberWarn
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        editingRow = row
                                        selectedStaffId = row.assignedUserId
                                        overrideReason = row.overrideReason.orEmpty()
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "إعادة إسناد", tint = GoldPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ═══════════════════════ TAB 1: CUSTODY OVERSIGHT ═══════════════════════
            1 -> {
                OutlinedTextField(
                    value = monitorSearch,
                    onValueChange = { monitorSearch = it },
                    placeholder = { Text("بحث برقم السند HDV أو المنطقة أو الموظف...", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldPrimary) },
                    trailingIcon = {
                        if (monitorSearch.isNotEmpty()) {
                            IconButton(onClick = { monitorSearch = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                val allCount = monitorItems.size
                val pendCnt = monitorItems.count { transferStatusInfo(it.status, it.statusGroup).third == "pending" }
                val accCnt = monitorItems.count { transferStatusInfo(it.status, it.statusGroup).third == "accepted" }
                val rejCnt = monitorItems.count { transferStatusInfo(it.status, it.statusGroup).third == "rejected" }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "all" to "الكل ($allCount)",
                        "pending" to "معلّق ($pendCnt)",
                        "accepted" to "مكتمل ($accCnt)",
                        "rejected" to "مرفوض ($rejCnt)"
                    ).forEach { (k, label) ->
                        FilterChip(
                            selected = monitorFilter == k,
                            onClick = { monitorFilter = k },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                val filtered = remember(monitorItems, monitorFilter, monitorSearch) {
                    monitorItems.filter { item ->
                        val grp = transferStatusInfo(item.status, item.statusGroup).third
                        val statusOk = monitorFilter == "all" || grp == monitorFilter
                        val q = monitorSearch.trim()
                        val searchOk = q.isEmpty() || listOfNotNull(
                            item.transferNumber,
                            item.meta?.fromZone,
                            item.meta?.toZone,
                            item.meta?.fromStaff,
                            item.meta?.toStaff,
                            item.meta?.note
                        ).any { it.contains(q, ignoreCase = true) }
                        statusOk && searchOk
                    }
                }

                if (filtered.isEmpty() && !loadingMonitor) {
                    CustodyEmptyCard(
                        title = "لا توجد سندات عُهد مطابقة",
                        subtitle = "ستظهر هنا جميع سندات التسليم والاستلام (HDV) فور إرسالها من تطبيق الموظفين."
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { doc ->
                            val (stLabel, stColor, grp) = transferStatusInfo(doc.status, doc.statusGroup)
                            val pinOk = doc.pinVerified || doc.meta?.pinVerified == true
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianCard,
                                border = BorderStroke(1.dp, stColor.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(doc.transferNumber, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (pinOk) {
                                                StatusBadge("PIN موثّق", EmeraldOk)
                                            }
                                            StatusBadge(stLabel, stColor)
                                        }
                                    }
                                    Text(
                                        "${doc.meta?.fromZone ?: "—"} ← ${doc.meta?.toZone ?: "—"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        "المسلِّم: ${doc.meta?.fromStaff ?: "—"}  |  المستلِم: ${doc.meta?.toStaff ?: "—"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${doc.itemCount} قطعة • ${String.format(Locale.US, "%.2f جم", doc.totalWeight)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldPrimary
                                        )
                                        Text(
                                            "${shiftLabelAr(doc.shift)} • ${(doc.createdAt ?: "").take(16)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    doc.meta?.note?.takeIf { it.isNotBlank() }?.let { note ->
                                        Text("ملاحظة: $note", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                    }
                                    (doc.overrideReason ?: doc.meta?.overrideReason)?.takeIf { it.isNotBlank() }?.let { ov ->
                                        Text("استثناء إداري: $ov", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                                    }
                                    (doc.rejectReason ?: doc.meta?.rejectReason)?.takeIf { it.isNotBlank() }?.let { rr ->
                                        Text("سبب الرفض: $rr", style = MaterialTheme.typography.labelSmall, color = CrimsonErr)
                                    }
                                    if (grp == "pending" && doc.canAccept) {
                                        Spacer(Modifier.height(2.dp))
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    scope.launch {
                                                        val res = withContext(Dispatchers.IO) {
                                                            runCatching { api.custodyAccept(doc.id) }.getOrNull()
                                                        }
                                                        if (res?.isSuccessful == true) {
                                                            isErr = false
                                                            statusMsg = "تم اعتماد السند ${doc.transferNumber} ونقل العهدة بنجاح"
                                                            loadMonitor()
                                                            loadRotation()
                                                        } else {
                                                            isErr = true
                                                            val err = parseServerError(res?.errorBody()?.string(), "تعذّر اعتماد السند")
                                                            statusMsg = err
                                                        }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("اعتماد", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    rejectingDoc = doc
                                                    rejectReasonText = ""
                                                },
                                                border = BorderStroke(1.dp, CrimsonErr.copy(alpha = 0.6f)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Cancel, contentDescription = null, tint = CrimsonErr, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("رفض", color = CrimsonErr, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ═══════════════════════ TAB 2: ANALYTICS & REPORTS ═══════════════════════
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Executive KPI Grid
                    item {
                        SectionCard("ملخص الأداء التنفيذي للعُهد") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CustodyMiniKpi("${monitorStats.totalDocs}", "إجمالي السندات", GoldPrimary, Modifier.weight(1f))
                                CustodyMiniKpi("${monitorStats.totalItemsMoved}", "القطع المنقولة", EmeraldOk, Modifier.weight(1f))
                                CustodyMiniKpi(
                                    String.format(Locale.US, "%.1f", monitorStats.totalWeightMoved),
                                    "الوزن (جم)",
                                    GoldPrimary,
                                    Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CustodyMiniKpi("${monitorStats.completionRate}%", "نسبة الإنجاز", EmeraldOk, Modifier.weight(1f))
                                CustodyMiniKpi("${monitorStats.pinVerificationRate}%", "توثيق PIN", GoldPrimary, Modifier.weight(1f))
                                CustodyMiniKpi(
                                    "${monitorStats.rejectionRate}%",
                                    "نسبة الرفض",
                                    if (monitorStats.rejectionRate > 0) CrimsonErr else EmeraldOk,
                                    Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 7-day Rotation Compliance Summary
                    item {
                        SectionCard("الالتزام بالتدوير (آخر 7 أيام)") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CustodyMiniKpi("${summary7d.complianceRate}%", "الالتزام", EmeraldOk, Modifier.weight(1f))
                                CustodyMiniKpi("${summary7d.totalScheduled}", "إجمالي التكليفات", TextPrimary, Modifier.weight(1f))
                                CustodyMiniKpi("${summary7d.completed}", "المكتملة", GoldPrimary, Modifier.weight(1f))
                                CustodyMiniKpi(
                                    "${summary7d.repeated}",
                                    "تكرارات",
                                    if (summary7d.repeated > 0) CrimsonErr else EmeraldOk,
                                    Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            val pct = (summary7d.complianceRate / 100.0).toFloat().coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { pct },
                                color = if (pct >= 0.9f) EmeraldOk else if (pct >= 0.7f) AmberWarn else CrimsonErr,
                                trackColor = ObsidianSurface,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }

                    // Status Breakdown Bar Chart
                    item {
                        SectionCard("توزيع السندات حسب الحالة") {
                            val total = maxOf(1, monitorStats.totalDocs)
                            HorizontalBarRow("مكتمل ومعتمد", monitorStats.completedCount, total, EmeraldOk)
                            HorizontalBarRow("معلّق بانتظار الاستلام", monitorStats.pendingCount, total, AmberWarn)
                            HorizontalBarRow("مرفوض", monitorStats.rejectedCount, total, CrimsonErr)
                        }
                    }

                    // 7-day Daily Activity Trend
                    if (dailyTrend.isNotEmpty()) {
                        item {
                            SectionCard("النشاط اليومي (آخر 7 أيام)") {
                                val maxDay = maxOf(1, dailyTrend.maxOf { it.total })
                                dailyTrend.forEach { d ->
                                    val shortDate = if (d.date.length >= 10) d.date.substring(5) else d.date
                                    HorizontalBarRow(
                                        label = "$shortDate  (${d.items} قطعة)",
                                        value = d.total,
                                        maxValue = maxDay,
                                        barColor = GoldPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Zone Breakdown
                    if (zoneBreakdown.isNotEmpty()) {
                        item {
                            SectionCard("حركة العُهد حسب المناطق") {
                                val maxItems = maxOf(1, zoneBreakdown.maxOf { it.itemsCount })
                                zoneBreakdown.take(8).forEach { z ->
                                    HorizontalBarRow(
                                        label = "${z.zone} (${String.format(Locale.US, "%.1f جم", z.totalWeight)})",
                                        value = z.itemsCount,
                                        maxValue = maxItems,
                                        barColor = EmeraldOk
                                    )
                                }
                            }
                        }
                    }

                    // Staff Activity Scorecard
                    if (staffActivity.isNotEmpty()) {
                        item {
                            SectionCard("تقرير أداء الموظفين في العُهد") {
                                staffActivity.take(10).forEach { s ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ObsidianSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                s.name,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("سلّم: ${s.sentCount}", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                                                Text("استلم: ${s.receivedCount}", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                                                if (s.pendingCount > 0) {
                                                    Text("معلّق: ${s.pendingCount}", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                                                }
                                                if (s.rejectedCount > 0) {
                                                    Text("رفض: ${s.rejectedCount}", style = MaterialTheme.typography.labelSmall, color = CrimsonErr)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                            }
                        }
                    }

                    // Export Actions
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { exportMonitorCsv() },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تصدير سجل العُهد CSV", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { exportRotationCsv() },
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تصدير التدوير CSV", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    // ─── Auto-Generate Rotation Dialog ───────────────────────────────────────
    if (showAutoGenDialog) {
        AlertDialog(
            onDismissRequest = { showAutoGenDialog = false },
            containerColor = ObsidianCard,
            title = { Text("خيارات التوليد التلقائي الذكي", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "يتم التوزيع بشكل متوازن مع منع تكرار نفس البائع على نفس المنطقة في الوردية المتتالية واستبعاد الإدارة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("المواقع التي تحتوي قطعاً فقط", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("يستبعد الخزنة والفاترينات الفارغة تلقائياً", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Switch(checked = onlyStockedZones, onCheckedChange = { onlyStockedZones = it })
                    }
                    listOf(
                        Triple("shift", "الوردية الحالية فقط", "${shiftLabelAr(if (shiftName == "all") "morning" else shiftName)} • \u200E$shiftDate"),
                        Triple("day", "اليوم كامل", "صباحية + مسائية • \u200E$shiftDate"),
                        Triple("range", "أسبوع كامل (7 أيام)", "من \u200E$shiftDate إلى \u200E${shiftDateByDays(shiftDate, 6)}")
                    ).forEach { (mode, title, desc) ->
                        val selected = autoGenMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GoldPrimary.copy(alpha = 0.16f) else ObsidianSurface,
                            border = BorderStroke(1.dp, if (selected) GoldPrimary else Color(0xFF334155)),
                            modifier = Modifier.fillMaxWidth().clickable { autoGenMode = mode }
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(title, fontWeight = FontWeight.Bold, color = if (selected) GoldPrimary else TextPrimary)
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                    onClick = {
                        showAutoGenDialog = false
                        scope.launch {
                            loadingRotation = true
                            val payload = mutableMapOf<String, Any>(
                                "date" to shiftDate,
                                "mode" to autoGenMode,
                                "shift" to if (shiftName == "all") "morning" else shiftName,
                                "only_stocked" to onlyStockedZones
                            )
                            if (autoGenMode == "range") {
                                payload["end_date"] = shiftDateByDays(shiftDate, 6)
                            }
                            val res = withContext(Dispatchers.IO) {
                                runCatching { api.autoGenerateRotation(payload) }.getOrNull()
                            }
                            if (res?.isSuccessful == true) {
                                isErr = false
                                statusMsg = res.body()?.message ?: "تم توليد جدول التدوير بنجاح"
                                loadRotation()
                            } else {
                                isErr = true
                                statusMsg = parseServerError(res?.errorBody()?.string(), "فشل التوليد التلقائي (${res?.code() ?: "خطأ"})")
                            }
                            loadingRotation = false
                        }
                    }
                ) { Text("توليد الآن", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAutoGenDialog = false }) { Text("إلغاء", color = TextMuted) }
            }
        )
    }

    // ─── Reassign Staff Dialog ───────────────────────────────────────────────
    editingRow?.let { target ->
        val workloadById = remember(workload) { workload.associateBy { it.userId } }
        val isPickingRepeat = target.previousUserId != null && selectedStaffId == target.previousUserId

        AlertDialog(
            onDismissRequest = { editingRow = null },
            containerColor = ObsidianCard,
            title = { Text("إعادة إسناد: ${target.zoneLabel}", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "اختر الموظف المكلّف (${shiftLabelAr(target.shiftName)} • ${target.shiftDate}):",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(staffList, key = { it.id }) { u ->
                                val selected = selectedStaffId == u.id
                                val isPrev = target.previousUserId != null && target.previousUserId == u.id
                                val assignedNow = workloadById[u.id]?.assignedCount ?: 0
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) GoldPrimary.copy(alpha = 0.18f) else ObsidianSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            selected && isPrev -> CrimsonErr
                                            selected -> GoldPrimary
                                            isPrev -> AmberWarn.copy(alpha = 0.5f)
                                            else -> Color(0xFF334155)
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth().clickable { selectedStaffId = u.id }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(u.name, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = TextPrimary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            if (isPrev) {
                                                StatusBadge("الوردية السابقة", CrimsonErr)
                                            }
                                            Text("$assignedNow مهام", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (isPickingRepeat) {
                        Text(
                            "⚠️ تنبيه: هذا الموظف كان مكلّفاً بنفس المنطقة في الوردية السابقة، كتابة سبب الاستثناء إلزامية.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrimsonErr
                        )
                    }
                    OutlinedTextField(
                        value = overrideReason,
                        onValueChange = { overrideReason = it },
                        label = { Text(if (isPickingRepeat) "سبب الاستثناء (إلزامي)" else "سبب الاستثناء (اختياري)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                    onClick = {
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                runCatching {
                                    api.assignRotation(
                                        mapOf(
                                            "zone_label" to target.zoneLabel,
                                            "shift_date" to target.shiftDate,
                                            "shift_name" to target.shiftName,
                                            "assigned_user_id" to selectedStaffId,
                                            "override_reason" to overrideReason.trim()
                                        )
                                    )
                                }.getOrNull()
                            }
                            if (res?.isSuccessful == true) {
                                isErr = false
                                statusMsg = res.body()?.message ?: "تم تحديث الإسناد"
                                editingRow = null
                                loadRotation()
                            } else {
                                isErr = true
                                statusMsg = parseServerError(
                                    res?.errorBody()?.string(),
                                    "يتطلب سبب استثناء عند تكرار نفس العامل على نفس الفاترينة"
                                )
                            }
                        }
                    }
                ) { Text("حفظ", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { editingRow = null }) { Text("إلغاء", color = TextMuted) }
            }
        )
    }

    // ─── Reject Handover Dialog ──────────────────────────────────────────────
    rejectingDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { rejectingDoc = null },
            containerColor = ObsidianCard,
            title = { Text("رفض سند العهدة ${doc.transferNumber}", fontWeight = FontWeight.Bold, color = CrimsonErr) },
            text = {
                OutlinedTextField(
                    value = rejectReasonText,
                    onValueChange = { rejectReasonText = it },
                    label = { Text("سبب الرفض (مطلوب للتوثيق)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonErr),
                    enabled = rejectReasonText.isNotBlank(),
                    onClick = {
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                runCatching {
                                    api.custodyReject(doc.id, mapOf("reason" to rejectReasonText.trim()))
                                }.getOrNull()
                            }
                            if (res?.isSuccessful == true) {
                                isErr = false
                                statusMsg = "تم رفض السند ${doc.transferNumber} وتوثيق السبب"
                                rejectingDoc = null
                                loadMonitor()
                                loadRotation()
                            } else {
                                isErr = true
                                statusMsg = parseServerError(res?.errorBody()?.string(), "تعذّر رفض السند")
                            }
                        }
                    }
                ) { Text("تأكيد الرفض", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { rejectingDoc = null }) { Text("إلغاء", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun CustodyMiniKpi(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = color, fontSize = 15.sp, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, fontSize = 10.sp)
        }
    }
}

@Composable
private fun StatusBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GoldPrimary)
            content()
        }
    }
}

@Composable
private fun HorizontalBarRow(label: String, value: Int, maxValue: Int, barColor: Color) {
    val fraction = (value.toFloat() / maxOf(1, maxValue).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text("$value", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = barColor)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(ObsidianSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun CustodyEmptyCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(GoldPrimary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = GoldPrimary)
            }
            Text(title, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
    }
}
