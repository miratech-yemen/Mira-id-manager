package com.miratechye.miramanager.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.*
import com.miratechye.miramanager.core.ui.*
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GatesRfidAuditScreen(api: ManagerApiService) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    var gates by remember { mutableStateOf<List<GateDto>>(emptyList()) }
    var readers by remember { mutableStateOf<List<GateReaderDto>>(emptyList()) }
    var alerts by remember { mutableStateOf<List<GateAlertDto>>(emptyList()) }
    var auditLogs by remember { mutableStateOf<List<AuditLogDto>>(emptyList()) }
    var showCreateGate by remember { mutableStateOf(false) }

    LaunchedEffect(tab, refreshTick) {
        isLoading = true
        withContext(Dispatchers.IO) {
            when (tab) {
                0 -> runCatching { api.getGates() }.getOrNull()?.body()?.let { gates = it.data.ifEmpty { it.gates } }
                1 -> runCatching { api.getGateMonitor() }.getOrNull()?.body()?.let {
                    readers = it.readers
                    alerts = it.alerts
                }
                2 -> runCatching { api.getAuditLogs() }.getOrNull()?.body()?.let { auditLogs = it.data.ifEmpty { it.logs } }
            }
        }
        isLoading = false
    }

    val actionGuard = rememberActionGuard()
    fun runAction(successText: String, block: suspend () -> retrofit2.Response<GenericResponse>) {
        actionGuard.runExclusive(
            scope = scope,
            key = successText,
            onBlocked = {
                Toast.makeText(context, "يوجد إجراء آخر قيد التنفيذ حالياً — يُرجى الانتظار لحظة", Toast.LENGTH_SHORT).show()
            }
        ) {
            val res = withContext(Dispatchers.IO) { runCatching { block() }.getOrNull() }
            val body = res?.body()
            val ok = res?.isSuccessful == true && body?.success != false
            val msg = if (ok) {
                body?.message ?: successText
            } else {
                ApiErrorParser.parse(res, body?.message ?: body?.error ?: "تعذر تنفيذ العملية")
            }
            statusMsg = msg
            Toast.makeText(context, msg, if (ok) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
            if (ok) refreshTick++
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab, containerColor = ObsidianCard, contentColor = GoldPrimary) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("البوابات (${gates.size})", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("مراقبة RFID", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("سجلات التدقيق", fontWeight = FontWeight.Bold) })
        }

        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldPrimary)
        statusMsg?.let {
            Surface(color = GoldPrimary.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = GoldPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
        }

        when (tab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(
                            onClick = { showCreateGate = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AddModerator, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة بوابة أمنية جديدة", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    items(gates) { g ->
                        val isOnline = g.status == "online" || g.status == "armed"
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, (if (isOnline) EmeraldOk else AmberWarn).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${g.gateName ?: g.name ?: g.gateId} (${g.gateId})", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                    Text(g.status.uppercase(), color = if (isOnline) EmeraldOk else CrimsonErr, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                                Text("الموقع: ${g.gateLocation ?: "—"} • المفتاح: ${g.apiKeyPrefix ?: "—"}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("مرور اليوم: ${g.scansToday} (مسموح ${g.allowedToday} • مرفوض ${g.deniedToday})", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { runAction("تم تجديد مفتاح البوابة") { api.regenerateGateKey(g.id) } }, modifier = Modifier.weight(1f)) {
                                        Text("تجديد المفتاح", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                                    }
                                    OutlinedButton(onClick = { runAction("تم حذف البوابة") { api.deleteGate(g.id) } }, modifier = Modifier.weight(1f)) {
                                        Text("حذف", style = MaterialTheme.typography.labelSmall, color = CrimsonErr)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("أجهزة القراءة المتصلة (${readers.size})", fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                    items(readers) { r ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(r.readerName.ifBlank { r.deviceId }, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text(r.status, color = if (r.status == "online") EmeraldOk else CrimsonErr, fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("PING" to "فحص", "BUZZ" to "تنبيه", "LOCK" to "قفل", "UNLOCK" to "فتح").forEach { (cmd, lbl) ->
                                        OutlinedButton(
                                            onClick = { runAction("تم إرسال أمر $lbl") { api.sendGateReaderCommand(r.deviceId, mapOf("command" to cmd)) } },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                        ) { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }
                    }
                    if (alerts.isNotEmpty()) {
                        item { Text("تنبيهات البوابات الأخيرة", fontWeight = FontWeight.Bold, color = CrimsonErr) }
                        items(alerts) { a ->
                            Surface(color = CrimsonErr.copy(alpha = 0.10f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${a.itemTitle ?: a.epc} • ${a.action}", fontWeight = FontWeight.Bold, color = CrimsonErr)
                                    Text("EPC: ${a.epc} • ${a.createdAt ?: ""}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(auditLogs) { log ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        "${log.action} (${log.entityType ?: "system"})",
                                        fontWeight = FontWeight.Bold,
                                        color = GoldPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2
                                    )
                                    Text(
                                        log.createdAt?.replace('T', ' ')?.take(16) ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                val descClean = log.description?.trim().orEmpty()
                                Text(
                                    if (descClean.isNotBlank()) "${log.userName ?: "النظام"} • $descClean" else (log.userName ?: "النظام"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 3
                                )
                                log.ipAddress?.let { Text("IP: $it", style = MaterialTheme.typography.labelSmall, color = AmberWarn) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGate) {
        var gateId by remember { mutableStateOf("") }
        var gateName by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("البوابة الرئيسية") }
        AlertDialog(
            onDismissRequest = { showCreateGate = false },
            title = { Text("إضافة بوابة أمنية", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gateId, onValueChange = { gateId = it }, label = { Text("معرّف البوابة (مثل GATE-01)") }, singleLine = true)
                    OutlinedTextField(value = gateName, onValueChange = { gateName = it }, label = { Text("اسم البوابة") }, singleLine = true)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("الموقع") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateGate = false
                        runAction("تم إنشاء البوابة") {
                            api.createGate(mapOf("gate_id" to gateId.trim().uppercase(), "gate_name" to gateName.trim(), "gate_location" to location.trim(), "status" to "offline"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showCreateGate = false }) { Text("إلغاء") } }
        )
    }
}
