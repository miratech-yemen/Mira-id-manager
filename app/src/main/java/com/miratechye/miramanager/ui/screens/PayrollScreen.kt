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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PayrollScreen(api: ManagerApiService) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val defaultMonth = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    var periodMonth by remember { mutableStateOf(defaultMonth) }
    var contracts by remember { mutableStateOf<List<PayrollContractDto>>(emptyList()) }
    var adjustments by remember { mutableStateOf<List<PayrollAdjustmentDto>>(emptyList()) }
    var runs by remember { mutableStateOf<List<PayrollRunDto>>(emptyList()) }
    var users by remember { mutableStateOf<List<AdminUserDto>>(emptyList()) }

    var showContractDialog by remember { mutableStateOf(false) }
    var showAdjDialog by remember { mutableStateOf(false) }

    LaunchedEffect(tab, refreshTick, periodMonth) {
        isLoading = true
        withContext(Dispatchers.IO) {
            runCatching { api.getUsers() }.getOrNull()?.body()?.let { users = it.data }
            when (tab) {
                0 -> runCatching { api.getPayrollRuns() }.getOrNull()?.body()?.let { runs = it.runs.ifEmpty { it.data } }
                1 -> runCatching { api.getPayrollContracts() }.getOrNull()?.body()?.let { contracts = it.contracts.ifEmpty { it.data } }
                2 -> runCatching { api.getPayrollAdjustments(periodMonth) }.getOrNull()?.body()?.let { adjustments = it.adjustments.ifEmpty { it.data } }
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
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("مسير الرواتب", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("العقود (${contracts.size})", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("البدلات والخصومات", fontWeight = FontWeight.Bold) })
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = periodMonth, onValueChange = { periodMonth = it }, label = { Text("الشهر (YYYY-MM)") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(
                                onClick = { runAction("تم توليد مسير الرواتب") { api.generatePayrollRun(mapOf("period_month" to periodMonth.trim())) } },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                modifier = Modifier.height(52.dp)
                            ) { Text("توليد مسير", fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                    items(runs) { r ->
                        val stColor = when (r.status) {
                            "paid" -> EmeraldOk
                            "approved" -> GoldPrimary
                            else -> AmberWarn
                        }
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, stColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("مسير شهر ${r.periodMonth}", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                    Text(r.status.uppercase(), color = stColor, fontWeight = FontWeight.Bold)
                                }
                                Text("عدد الموظفين: ${r.employeesCount} • الصافي: ${String.format(Locale.US, "%.0f", r.totalNet)} ${r.currency}", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (r.status == "draft") {
                                        Button(
                                            onClick = { runAction("تم اعتماد مسير الرواتب") { api.approvePayrollRun(r.id) } },
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("اعتماد المسير", fontWeight = FontWeight.Bold) }
                                    } else if (r.status == "approved") {
                                        Button(
                                            onClick = { runAction("تم تأكيد صرف الرواتب") { api.markPaidPayrollRun(r.id) } },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = Color.White),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("صرف الرواتب", fontWeight = FontWeight.Bold) }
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
                        Button(
                            onClick = { showContractDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("إضافة / تحديث عقد راتب موظف", fontWeight = FontWeight.ExtraBold) }
                    }
                    items(contracts) { c ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(c.userName.ifBlank { "موظف #${c.userId}" }, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${String.format(Locale.US, "%.0f", c.baseSalary)} ${c.currency}", fontWeight = FontWeight.ExtraBold, color = EmeraldOk)
                                }
                                Text("بدلات: ${c.allowancesTotal} • عمولة: ${c.commissionRate}% • إضافي/س: ${c.overtimeRate}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(
                            onClick = { showAdjDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("إضافة مكافأة / خصم لشهر $periodMonth", fontWeight = FontWeight.ExtraBold) }
                    }
                    items(adjustments) { a ->
                        val isDed = a.type == "deduction"
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, (if (isDed) CrimsonErr else EmeraldOk).copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${a.userName} • ${a.type}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${a.amount} • ${a.reason ?: ""}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                IconButton(onClick = { runAction("تم حذف التسوية") { api.deletePayrollAdjustment(a.id) } }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = CrimsonErr)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContractDialog) {
        var selectedUserId by remember { mutableStateOf(users.firstOrNull()?.id ?: 0) }
        var baseSalary by remember { mutableStateOf("") }
        var allowances by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showContractDialog = false },
            title = { Text("عقد راتب موظف", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (users.isNotEmpty()) {
                        Text("الموظف:", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            users.take(3).forEach { u ->
                                FilterChip(selected = selectedUserId == u.id, onClick = { selectedUserId = u.id }, label = { Text(u.name.take(12), style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                    }
                    OutlinedTextField(value = baseSalary, onValueChange = { baseSalary = it }, label = { Text("الراتب الأساسي") }, singleLine = true)
                    OutlinedTextField(value = allowances, onValueChange = { allowances = it }, label = { Text("البدلات الثابتة") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showContractDialog = false
                        runAction("تم حفظ العقد") {
                            api.savePayrollContract(mapOf("user_id" to selectedUserId, "base_salary" to (baseSalary.toDoubleOrNull() ?: 0.0), "allowances_total" to (allowances.toDoubleOrNull() ?: 0.0), "currency" to "YER", "status" to "active"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showContractDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showAdjDialog) {
        var selectedUserId by remember { mutableStateOf(users.firstOrNull()?.id ?: 0) }
        var adjType by remember { mutableStateOf("bonus") }
        var amount by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdjDialog = false },
            title = { Text("تسوية راتب ($periodMonth)", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (users.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            users.take(3).forEach { u ->
                                FilterChip(selected = selectedUserId == u.id, onClick = { selectedUserId = u.id }, label = { Text(u.name.take(12), style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = adjType == "bonus", onClick = { adjType = "bonus" }, label = { Text("مكافأة") })
                        FilterChip(selected = adjType == "deduction", onClick = { adjType = "deduction" }, label = { Text("خصم") })
                    }
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("السبب") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAdjDialog = false
                        runAction("تمت إضافة التسوية") {
                            api.createPayrollAdjustment(mapOf("user_id" to selectedUserId, "period_month" to periodMonth, "type" to adjType, "amount" to (amount.toDoubleOrNull() ?: 0.0), "reason" to reason.trim()))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAdjDialog = false }) { Text("إلغاء") } }
        )
    }
}
