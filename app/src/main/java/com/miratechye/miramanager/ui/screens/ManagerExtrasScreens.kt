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
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.AttendanceLogItemDto
import com.miratechye.miramanager.core.network.AttendanceSummaryDto
import com.miratechye.miramanager.core.network.ManagerApiClient
import com.miratechye.miramanager.core.security.ManagerSession
import com.miratechye.miramanager.core.security.ManagerSessionStore
import com.miratechye.miramanager.ui.theme.CrimsonErr
import com.miratechye.miramanager.ui.theme.EmeraldOk
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AttendanceLogsScreen(apiClient: ManagerApiClient) {
    var logs by remember { mutableStateOf<List<AttendanceLogItemDto>>(emptyList()) }
    var summary by remember { mutableStateOf<AttendanceSummaryDto?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching { apiClient.api.getWorkforceLogs() }.getOrNull()?.body()?.let {
                if (it.success) {
                    logs = it.logs
                    summary = AttendanceSummaryDto(totalShifts = it.logs.size, totalWorkedMinutes = it.logs.sumOf { l -> l.workedMinutes }, totalLateMinutes = it.logs.sumOf { l -> l.lateMinutes }, uniqueEmployees = it.logs.map { l -> l.userId }.distinct().size)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("سجل الحضور والانصراف والتقارير", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldPrimary)
        }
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
                        Text("الموظفون: ${s.uniqueEmployees}", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        items(logs) { row ->
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(row.userName.ifBlank { "موظف" }, fontWeight = FontWeight.Bold, color = GoldPrimary)
                        Text(row.workDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = "دخول: ${row.checkInAt ?: "-"} • خروج: ${row.checkOutAt ?: "نشط"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun ManagerSettingsScreen(
    session: ManagerSession,
    sessionStore: ManagerSessionStore,
    onLogout: () -> Unit
) {
    var biometricEnabled by remember { mutableStateOf(session.biometricLockEnabled) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("إعدادات تطبيق المدير", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldPrimary)

        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الحساب: ${session.displayName} (${session.username})", fontWeight = FontWeight.Bold)
                Text("الدور من الخادم: ${session.roleName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("الخادم المركزي: ${session.serverUrl}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Surface(
            color = ObsidianCard,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("قفل التطبيق بالبصمة عند الفتح", fontWeight = FontWeight.Bold)
                    Text("حماية محلية للواجهة فقط — القرار النهائي للخادم دائماً", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = {
                        biometricEnabled = it
                        sessionStore.setBiometricLock(it)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0A101D), checkedTrackColor = GoldPrimary)
                )
            }
        }

        Button(
            onClick = onLogout,
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonErr, contentColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Logout, contentDescription = null)
            Text(" تسجيل الخروج الآمن", fontWeight = FontWeight.Bold)
        }
    }
}
