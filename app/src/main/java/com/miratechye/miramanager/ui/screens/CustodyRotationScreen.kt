package com.miratechye.miramanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.CustodyMonitorItemDto
import com.miratechye.miramanager.core.network.CustodyRotationRowDto
import com.miratechye.miramanager.core.network.CustodyRotationStaffDto
import com.miratechye.miramanager.core.network.CustodyRotationStatsDto
import com.miratechye.miramanager.core.network.ManagerApiService
import com.miratechye.miramanager.ui.theme.AmberWarn
import com.miratechye.miramanager.ui.theme.CrimsonErr
import com.miratechye.miramanager.ui.theme.EmeraldOk
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianCard
import com.miratechye.miramanager.ui.theme.TextMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CustodyRotationScreen(api: ManagerApiService) {
    val scope = rememberCoroutineScope()
    var subTab by remember { mutableIntStateOf(0) }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var shiftDate by remember { mutableStateOf(today) }
    var shiftName by remember { mutableStateOf("morning") }

    var loading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }

    var stats by remember { mutableStateOf(CustodyRotationStatsDto()) }
    var schedules by remember { mutableStateOf<List<CustodyRotationRowDto>>(emptyList()) }
    var staffList by remember { mutableStateOf<List<CustodyRotationStaffDto>>(emptyList()) }

    var monitorItems by remember { mutableStateOf<List<CustodyMonitorItemDto>>(emptyList()) }
    var monitorFilter by remember { mutableStateOf("all") }

    var editingRow by remember { mutableStateOf<CustodyRotationRowDto?>(null) }
    var selectedStaffId by remember { mutableIntStateOf(0) }
    var overrideReason by remember { mutableStateOf("") }

    fun loadRotation() {
        scope.launch {
            loading = true
            isErr = false
            val res = withContext(Dispatchers.IO) {
                runCatching { api.getCustodyRotation(date = shiftDate, shift = shiftName) }.getOrNull()
            }
            if (res?.isSuccessful == true && res.body() != null) {
                val b = res.body()!!
                stats = b.stats ?: CustodyRotationStatsDto()
                schedules = b.schedules.orEmpty()
                staffList = b.staff.orEmpty()
            } else {
                isErr = true
                statusMsg = "تعذّر تحميل جدول التدوير (${res?.code() ?: "خطأ شبكة"})"
            }
            loading = false
        }
    }

    fun loadMonitor() {
        scope.launch {
            loading = true
            val res = withContext(Dispatchers.IO) {
                runCatching { api.getCustodyMonitor() }.getOrNull()
            }
            if (res?.isSuccessful == true && res.body() != null) {
                monitorItems = res.body()!!.transfers.orEmpty()
            }
            loading = false
        }
    }

    LaunchedEffect(subTab, shiftDate, shiftName) {
        if (subTab == 0) loadRotation() else loadMonitor()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = GoldPrimary)
                Text("إدارة تدوير البائعين والعُهد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { if (subTab == 0) loadRotation() else loadMonitor() }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("جدول التدوير", fontWeight = FontWeight.Bold) }
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("متابعة العُهد (${monitorItems.size})", fontWeight = FontWeight.Bold) }
            )
        }

        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldPrimary)
        }

        statusMsg?.let {
            Text(it, color = if (isErr) CrimsonErr else EmeraldOk, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }

        if (subTab == 0) {
            // Shift & date controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = shiftName == "morning",
                    onClick = { shiftName = "morning" },
                    label = { Text("وردية صباحية") }
                )
                FilterChip(
                    selected = shiftName == "evening",
                    onClick = { shiftName = "evening" },
                    label = { Text("وردية مسائية") }
                )
                Spacer(Modifier.weight(1f))
                Text(shiftDate, style = MaterialTheme.typography.labelMedium, color = GoldPrimary, fontWeight = FontWeight.Bold)
            }

            // KPI Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianCard, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${stats.complianceRate}%", fontWeight = FontWeight.ExtraBold, color = EmeraldOk)
                        Text("الالتزام", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianCard, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${stats.repeatedCount}", fontWeight = FontWeight.ExtraBold, color = if (stats.repeatedCount > 0) CrimsonErr else EmeraldOk)
                        Text("تكرار", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianCard, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${stats.completedCount}", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                        Text("مكتمل", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = ObsidianCard, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${stats.pendingCount}", fontWeight = FontWeight.ExtraBold, color = AmberWarn)
                        Text("معلّق", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        val res = withContext(Dispatchers.IO) {
                            runCatching {
                                api.autoGenerateRotation(
                                    mapOf("date" to shiftDate, "shift" to shiftName)
                                )
                            }.getOrNull()
                        }
                        if (res?.isSuccessful == true) {
                            isErr = false
                            statusMsg = res.body()?.message ?: "تم توليد التدوير التلقائي بنجاح"
                            loadRotation()
                        } else {
                            isErr = true
                            statusMsg = "فشل التوليد التلقائي (${res?.code() ?: "خطأ"})"
                            loading = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Autorenew, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("توليد تدوير تلقائي ذكي للوردية", fontWeight = FontWeight.Bold)
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(schedules, key = { it.id }) { row ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        border = BorderStroke(
                            1.dp,
                            if (row.isRepeatViolation) CrimsonErr.copy(alpha = 0.65f) else GoldPrimary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(row.zoneLabel, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text("المكلَّف: ${row.assignedUserName}", style = MaterialTheme.typography.bodyMedium)
                                if (!row.previousUserName.isNullOrBlank()) {
                                    Text("الوردية السابقة: ${row.previousUserName}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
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
                                }
                            }
                            IconButton(onClick = {
                                editingRow = row
                                selectedStaffId = row.assignedUserId
                                overrideReason = row.overrideReason.orEmpty()
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = GoldPrimary)
                            }
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "الكل", "pending" to "معلّق", "accepted" to "مكتمل", "rejected" to "مرفوض").forEach { (k, label) ->
                    FilterChip(
                        selected = monitorFilter == k,
                        onClick = { monitorFilter = k },
                        label = { Text(label) }
                    )
                }
            }
            val filtered = monitorItems.filter { item ->
                val st = item.status.uppercase(Locale.US)
                when (monitorFilter) {
                    "pending" -> st in listOf("APPROVED", "PENDING", "IN_TRANSIT")
                    "accepted" -> st in listOf("ACCEPTED", "COMPLETED")
                    "rejected" -> st == "REJECTED"
                    else -> true
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { doc ->
                    val st = doc.status.uppercase(Locale.US)
                    val stColor = when {
                        st in listOf("ACCEPTED", "COMPLETED") -> EmeraldOk
                        st == "REJECTED" -> CrimsonErr
                        else -> AmberWarn
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, stColor.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(doc.transferNumber, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text(st, style = MaterialTheme.typography.labelSmall, color = stColor, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${doc.meta?.fromZone ?: "—"} ← ${doc.meta?.toZone ?: "—"} • ${doc.itemCount} قطعة",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "المسلِّم: ${doc.meta?.fromStaff ?: "—"} | المستلِم: ${doc.meta?.toStaff ?: "—"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    editingRow?.let { target ->
        AlertDialog(
            onDismissRequest = { editingRow = null },
            title = { Text("إعادة إسناد: ${target.zoneLabel}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        staffList.forEach { u ->
                            FilterChip(
                                selected = selectedStaffId == u.id,
                                onClick = { selectedStaffId = u.id },
                                label = { Text(u.name) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = overrideReason,
                        onValueChange = { overrideReason = it },
                        label = { Text("سبب الاستثناء (إلزامي عند التكرار)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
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
                            statusMsg = "يتطلب سبب استثناء عند تكرار نفس العامل على نفس الفاترينة"
                        }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingRow = null }) { Text("إلغاء") }
            }
        )
    }
}
