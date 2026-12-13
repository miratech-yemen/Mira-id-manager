package com.miratechye.miramanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.AttendanceLogItemDto
import com.miratechye.miramanager.core.network.AttendanceSummaryDto
import com.miratechye.miramanager.core.network.ManagerApiClient
import com.miratechye.miramanager.core.network.PosSaleItemDto
import com.miratechye.miramanager.core.network.WorkforceLeaveDto
import com.miratechye.miramanager.ui.theme.AmberWarn
import com.miratechye.miramanager.ui.theme.EmeraldOk
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class AuditTimelineItem(
    val title: String,
    val detail: String,
    val timestamp: String,
    val category: String
)

@Composable
fun ReportsAuditScreen(apiClient: ManagerApiClient) {
    var subTab by remember { mutableIntStateOf(0) } // 0: Attendance Reports, 1: Audit Logs
    var refreshTick by remember { mutableIntStateOf(0) }
    var logs by remember { mutableStateOf<List<AttendanceLogItemDto>>(emptyList()) }
    var summary by remember { mutableStateOf<AttendanceSummaryDto?>(null) }
    var auditItems by remember { mutableStateOf<List<AuditTimelineItem>>(emptyList()) }

    LaunchedEffect(refreshTick) {
        withContext(Dispatchers.IO) {
            var attLogs: List<AttendanceLogItemDto> = emptyList()
            var sales: List<PosSaleItemDto> = emptyList()
            var leaves: List<WorkforceLeaveDto> = emptyList()

            runCatching { apiClient.api.getWorkforceLogs() }.getOrNull()?.body()?.let {
                if (it.success) {
                    attLogs = it.logs
                    logs = it.logs
                    summary = AttendanceSummaryDto(totalShifts = it.logs.size, totalWorkedMinutes = it.logs.sumOf { l -> l.workedMinutes }, totalLateMinutes = it.logs.sumOf { l -> l.lateMinutes }, uniqueEmployees = it.logs.map { l -> l.userId }.distinct().size)
                }
            }
            runCatching { apiClient.api.getPosSales() }.getOrNull()?.body()?.let {
                if (it.success) sales = emptyList()
            }
            runCatching { apiClient.api.getWorkforceLeaves() }.getOrNull()?.body()?.let {
                if (it.success) leaves = it.leaves
            }

            val combined = buildList {
                sales.take(20).forEach { s ->
                    add(
                        AuditTimelineItem(
                            title = "عملية بيع #${s.saleNumber}",
                            detail = "البائع: ${s.cashierName ?: "-"} • $${String.format(Locale.US, "%.2f", s.finalAmountUsd)} • ${s.status}",
                            timestamp = s.createdAt ?: "",
                            category = "مبيعات"
                        )
                    )
                }
                leaves.take(20).forEach { l ->
                    add(
                        AuditTimelineItem(
                            title = "قرار إداري (${l.type}) — ${l.userName ?: "#${l.userId}"}",
                            detail = "${l.reason} • الحالة: ${l.status}",
                            timestamp = l.startDate,
                            category = "موافقات"
                        )
                    )
                }
                attLogs.take(20).forEach { a ->
                    add(
                        AuditTimelineItem(
                            title = "حركة بصمة — ${a.userName.ifBlank { "موظف" }}",
                            detail = "دخول: ${a.checkInAt ?: "-"} • خروج: ${a.checkOutAt ?: "نشط"}",
                            timestamp = a.workDate,
                            category = "حضور"
                        )
                    )
                }
            }
            auditItems = combined
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("التقارير وسجل التدقيق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldPrimary)
            IconButton(onClick = { refreshTick++ }) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("تقارير الحضور والدوام", "سجل التدقيق والعمليات").forEachIndexed { idx, title ->
                val active = subTab == idx
                OutlinedButton(
                    onClick = { subTab = idx },
                    border = BorderStroke(1.dp, if (active) GoldPrimary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(title, color = if (active) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (subTab == 0) {
                summary?.let { s ->
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("الورديات: ${s.totalShifts}", color = GoldPrimary, fontWeight = FontWeight.Bold)
                                Text("الساعات: ${s.totalWorkedMinutes / 60}", color = EmeraldOk, fontWeight = FontWeight.Bold)
                                Text("تأخير: ${s.totalLateMinutes} د", color = AmberWarn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                items(logs) { row ->
                    Surface(color = ObsidianCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(row.userName.ifBlank { "موظف" }, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text(row.workDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("دخول: ${row.checkInAt ?: "-"} • خروج: ${row.checkOutAt ?: "نشط"} • تأخير: ${row.lateMinutes} د", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                items(auditItems) { item ->
                    Surface(color = ObsidianCard, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.2f)), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.title, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text(item.category, style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                            }
                            Text(item.detail, style = MaterialTheme.typography.bodySmall)
                            Text(item.timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
