package com.miratechye.miramanager.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.ApiErrorParser
import com.miratechye.miramanager.core.network.ManagerApiClient
import com.miratechye.miramanager.core.network.WorkforceEmployeeDto
import com.miratechye.miramanager.core.network.WorkforceLeaveDto
import com.miratechye.miramanager.core.network.WorkforcePolicyDto
import com.miratechye.miramanager.core.ui.ActionGuard
import com.miratechye.miramanager.core.ui.MiraBusyProgressBar
import com.miratechye.miramanager.core.ui.MiraConfirmDialog
import com.miratechye.miramanager.core.ui.MiraEmptyState
import com.miratechye.miramanager.core.ui.MiraStatusBanner
import com.miratechye.miramanager.ui.theme.AmberWarn
import com.miratechye.miramanager.ui.theme.CrimsonErr
import com.miratechye.miramanager.ui.theme.EmeraldOk
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WorkforceControlScreen(apiClient: ManagerApiClient) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val guard = remember { ActionGuard() }
    var subTab by remember { mutableIntStateOf(0) } // 0: Approvals, 1: Staff & Devices, 2: Policy
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var leaves by remember { mutableStateOf<List<WorkforceLeaveDto>>(emptyList()) }
    var users by remember { mutableStateOf<List<WorkforceEmployeeDto>>(emptyList()) }
    var policy by remember { mutableStateOf(WorkforcePolicyDto()) }

    // Confirmation dialog state
    var pendingConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    // Editable policy fields
    var enabled by remember(policy) { mutableStateOf(policy.enabled) }
    var enforceGeofence by remember(policy) { mutableStateOf(policy.enforceGeofence) }
    var enforceShiftWindow by remember(policy) { mutableStateOf(policy.enforceShiftWindow) }
    var requireBiometric by remember(policy) { mutableStateOf(policy.requireBiometricAttendance) }
    var enforceDeviceBinding by remember(policy) { mutableStateOf(false) }
    var enable5mWarning by remember(policy) { mutableStateOf(policy.enable5mWarning) }
    var allowExtRequests by remember(policy) { mutableStateOf(policy.allowExtensionRequests) }
    var exemptAdmin by remember(policy) { mutableStateOf(policy.exemptAdmin) }
    var simulationMode by remember(policy) { mutableStateOf(policy.simulationMode) }
    var radiusMeters by remember(policy) { mutableStateOf(policy.radiusMeters.toString()) }
    var shiftStart by remember(policy) { mutableStateOf(policy.shiftStart) }
    var shiftEnd by remember(policy) { mutableStateOf(policy.shiftEnd) }

    LaunchedEffect(refreshTick) {
        isLoading = true
        loadError = null
        withContext(Dispatchers.IO) {
            runCatching { apiClient.api.getWorkforceLeaves() }.onSuccess { r ->
                if (r.isSuccessful && r.body()?.success == true) {
                    leaves = r.body()?.leaves.orEmpty()
                } else if (!r.isSuccessful) {
                    loadError = ApiErrorParser.parse(r)
                }
            }.onFailure { loadError = ApiErrorParser.parse(it) }

            runCatching { apiClient.api.getWorkforcePolicy() }.onSuccess { r ->
                if (r.isSuccessful && r.body()?.success == true) {
                    users = r.body()?.employees.orEmpty()
                    r.body()?.policy?.let { p -> policy = p }
                } else if (!r.isSuccessful && loadError == null) {
                    loadError = ApiErrorParser.parse(r)
                }
            }.onFailure { if (loadError == null) loadError = ApiErrorParser.parse(it) }
        }
        isLoading = false
    }

    fun showServerFeedback(ok: Boolean, msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        if (ok) refreshTick++
    }

    pendingConfirm?.let { (title, message, onConfirm) ->
        MiraConfirmDialog(
            title = title,
            message = message,
            confirmText = "تأكيد",
            destructive = true,
            onConfirm = {
                pendingConfirm = null
                onConfirm()
            },
            onDismiss = { pendingConfirm = null }
        )
    }

    val pendingLeavesCount = leaves.count { it.status == "pending" }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        MiraBusyProgressBar(visible = isLoading || isSubmitting)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "إدارة الدوام والموافقات",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary
                )
                if (pendingLeavesCount > 0) {
                    Text(
                        text = "$pendingLeavesCount طلب بانتظار المراجعة",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberWarn
                    )
                }
            }
            IconButton(onClick = { refreshTick++ }) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldPrimary, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
            }
        }

        loadError?.let { err ->
            Spacer(Modifier.height(6.dp))
            MiraStatusBanner(message = err, isError = true, onDismiss = { loadError = null })
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "الطلبات (${leaves.size})",
                "الموظفون (${users.size})",
                "السياسة"
            ).forEachIndexed { idx, title ->
                val active = subTab == idx
                OutlinedButton(
                    onClick = { subTab = idx },
                    border = BorderStroke(1.dp, if (active) GoldPrimary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = title,
                        color = if (active) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (subTab == 0) {
                if (!isLoading && leaves.isEmpty()) {
                    item {
                        MiraEmptyState(
                            title = "لا توجد طلبات حالياً",
                            subtitle = "ستظهر طلبات التمديد والإجازات والاستئذان هنا فور إرسالها من الموظفين."
                        )
                    }
                }
                items(leaves) { lv ->
                    val statusColor = when (lv.status) {
                        "approved" -> EmeraldOk
                        "rejected" -> CrimsonErr
                        else -> AmberWarn
                    }
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(lv.userName ?: "موظف #${lv.userId}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text(
                                    text = when (lv.status) {
                                        "approved" -> "معتمد"
                                        "rejected" -> "مرفوض / ملغي"
                                        else -> "قيد المراجعة"
                                    },
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val typeText = when (lv.type) {
                                "extension" -> "طلب تمديد (${Math.round((lv.hours ?: 0.5) * 60)} دقيقة)"
                                "permission" -> "استئذان"
                                "sick" -> "مرضية"
                                else -> "إجازة"
                            }
                            Text("$typeText • ${lv.startDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!lv.reason.isNullOrBlank()) {
                                Text(lv.reason, style = MaterialTheme.typography.bodySmall)
                            }

                            if (lv.status == "pending") {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = !isSubmitting,
                                        onClick = {
                                            scope.launch {
                                                guard.run {
                                                    isSubmitting = true
                                                    val res = withContext(Dispatchers.IO) {
                                                        runCatching { apiClient.api.reviewLeave(lv.id, mapOf("status" to "approved")) }
                                                    }
                                                    isSubmitting = false
                                                    val r = res.getOrNull()
                                                    val ok = r?.isSuccessful == true && r.body()?.success == true
                                                    val msg = if (ok) (r?.body()?.message ?: "تم الاعتماد")
                                                        else if (r != null) ApiErrorParser.parse(r)
                                                        else ApiErrorParser.parse(res.exceptionOrNull() ?: Exception("تعذر الاتصال"))
                                                    showServerFeedback(ok, msg)
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = Color.White),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(" موافقة")
                                    }
                                    OutlinedButton(
                                        enabled = !isSubmitting,
                                        onClick = {
                                            pendingConfirm = Triple(
                                                "تأكيد رفض الطلب",
                                                "هل أنت متأكد من رفض طلب ${lv.userName ?: "الموظف"}؟ لا يمكن التراجع بعد الاعتماد."
                                            ) {
                                                scope.launch {
                                                    guard.run {
                                                        isSubmitting = true
                                                        val res = withContext(Dispatchers.IO) {
                                                            runCatching { apiClient.api.reviewLeave(lv.id, mapOf("status" to "rejected")) }
                                                        }
                                                        isSubmitting = false
                                                        val r = res.getOrNull()
                                                        val ok = r?.isSuccessful == true && r.body()?.success == true
                                                        val msg = if (ok) (r?.body()?.message ?: "تم الرفض")
                                                            else if (r != null) ApiErrorParser.parse(r)
                                                            else ApiErrorParser.parse(res.exceptionOrNull() ?: Exception("تعذر الاتصال"))
                                                        showServerFeedback(ok, msg)
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, tint = CrimsonErr, modifier = Modifier.size(16.dp))
                                        Text(" رفض", color = CrimsonErr)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (subTab == 1) {
                if (!isLoading && users.isEmpty()) {
                    item {
                        MiraEmptyState(
                            title = "لا يوجد موظفون ظاهرون حالياً",
                            subtitle = loadError ?: "تحقق من اتصال الخادم وصلاحية الباقة ثم اضغط زر التحديث أعلى الشاشة."
                        )
                    }
                }
                items(users) { u ->
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(u.name, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text(u.username, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (u.activeExtensionMinutes > 0) {
                                    Text("تمديد نشط: ${u.activeExtensionMinutes} د", color = EmeraldOk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(15, 30, 60).forEach { mins ->
                                    OutlinedButton(
                                        enabled = !isSubmitting,
                                        onClick = {
                                            scope.launch {
                                                guard.run {
                                                    isSubmitting = true
                                                    val res = withContext(Dispatchers.IO) {
                                                        runCatching { apiClient.api.grantExtension(mapOf("user_id" to u.id, "minutes" to mins)) }
                                                    }
                                                    isSubmitting = false
                                                    val r = res.getOrNull()
                                                    val ok = r?.isSuccessful == true && r.body()?.success == true
                                                    val msg = if (ok) (r?.body()?.message ?: "تم منح تمديد $mins دقيقة")
                                                        else if (r != null) ApiErrorParser.parse(r)
                                                        else ApiErrorParser.parse(res.exceptionOrNull() ?: Exception("تعذر الاتصال"))
                                                    showServerFeedback(ok, msg)
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(4.dp)
                                    ) {
                                        Text("+${mins}د", color = EmeraldOk, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (u.activeExtensionMinutes > 0) {
                                    Button(
                                        enabled = !isSubmitting,
                                        onClick = {
                                            pendingConfirm = Triple(
                                                "تأكيد إلغاء التمديد",
                                                "هل تريد إلغاء التمديد النشط للموظف ${u.name} الآن؟"
                                            ) {
                                                scope.launch {
                                                    guard.run {
                                                        isSubmitting = true
                                                        val res = withContext(Dispatchers.IO) {
                                                            runCatching { apiClient.api.cancelExtension(mapOf("user_id" to u.id)) }
                                                        }
                                                        isSubmitting = false
                                                        val r = res.getOrNull()
                                                        val ok = r?.isSuccessful == true && r.body()?.success == true
                                                        val msg = if (ok) (r?.body()?.message ?: "تم إلغاء التمديد")
                                                            else if (r != null) ApiErrorParser.parse(r)
                                                            else ApiErrorParser.parse(res.exceptionOrNull() ?: Exception("تعذر الاتصال"))
                                                        showServerFeedback(ok, msg)
                                                    }
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonErr, contentColor = Color.White),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("إلغاء التمديد", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (!u.lastDeviceId.isNullOrBlank()) {
                                    OutlinedButton(
                                        enabled = !isSubmitting,
                                        onClick = {
                                            pendingConfirm = Triple(
                                                "تأكيد فك ربط الجهاز",
                                                "سيتم فك ربط الهاتف الحالي عن حساب ${u.name} والسماح له بتسجيل الدخول من جهاز جديد. هل تريد المتابعة؟"
                                            ) {
                                                scope.launch {
                                                    guard.run {
                                                        isSubmitting = true
                                                        val res = withContext(Dispatchers.IO) {
                                                            runCatching { apiClient.api.unbindDevice(mapOf("user_id" to u.id)) }
                                                        }
                                                        isSubmitting = false
                                                        val r = res.getOrNull()
                                                        val ok = r?.isSuccessful == true && r.body()?.success == true
                                                        val msg = if (ok) (r?.body()?.message ?: "تم فك ربط الجهاز")
                                                            else if (r != null) ApiErrorParser.parse(r)
                                                            else ApiErrorParser.parse(res.exceptionOrNull() ?: Exception("تعذر الاتصال"))
                                                        showServerFeedback(ok, msg)
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("فك ربط الجهاز", color = AmberWarn, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PolicySwitchRow("تفعيل نظام الحضور والدوام الذكي", enabled) { enabled = it }

                            if (enabled) {
                                PolicySwitchRow("تقييد العمليات بالموقع (GPS / Wi-Fi)", enforceGeofence) { enforceGeofence = it }
                                PolicySwitchRow("تقييد العمل بأوقات الدوام المعتمدة", enforceShiftWindow) { enforceShiftWindow = it }
                                PolicySwitchRow("إلزام البصمة للحضور والانصراف", requireBiometric) { requireBiometric = it }
                                PolicySwitchRow("ربط الحساب بجهاز واحد موثق", enforceDeviceBinding) { enforceDeviceBinding = it }
                                PolicySwitchRow("تنبيه صوتي ومرئي قبل انتهاء الدوام بـ 5 دقائق", enable5mWarning) { enable5mWarning = it }
                                PolicySwitchRow("السماح للموظفين بطلب تمديد فترة عمل", allowExtRequests) { allowExtRequests = it }
                                PolicySwitchRow("استثناء المدير العام من القيود", exemptAdmin) { exemptAdmin = it }
                                PolicySwitchRow("وضع المحاكاة (مراقبة بدون حظر)", simulationMode) { simulationMode = it }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = shiftStart, onValueChange = { shiftStart = it }, label = { Text("بداية الدوام") }, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = shiftEnd, onValueChange = { shiftEnd = it }, label = { Text("نهاية الدوام") }, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(value = radiusMeters, onValueChange = { radiusMeters = it }, label = { Text("نصف قطر المعرض (متر)") }, modifier = Modifier.fillMaxWidth())
                            } else {
                                Text(
                                    text = "النظام معطّل حالياً — التطبيق يعمل بحرية كاملة لجميع المستخدمين. فعّل المفتاح أعلاه لإظهار الخيارات.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                enabled = !isSubmitting,
                                onClick = {
                                    scope.launch {
                                        guard.run {
                                            isSubmitting = true
                                            val updatedPolicy = policy.copy(
                                                enabled = enabled,
                                                enforceGeofence = enforceGeofence,
                                                enforceShiftWindow = enforceShiftWindow,
                                                requireBiometricAttendance = requireBiometric,
                                                enable5mWarning = enable5mWarning,
                                                allowExtensionRequests = allowExtRequests,
                                                exemptAdmin = exemptAdmin,
                                                simulationMode = simulationMode,
                                                radiusMeters = radiusMeters.toIntOrNull() ?: 80,
                                                shiftStart = shiftStart.trim(),
                                                shiftEnd = shiftEnd.trim()
                                            )
                                            val res = withContext(Dispatchers.IO) {
                                                runCatching { apiClient.api.saveWorkforcePolicy(updatedPolicy) }
                                            }
                                            isSubmitting = false
                                            val r = res.getOrNull()
                                            val ok = r?.isSuccessful == true && r.body()?.success == true
                                            val msg = if (ok) (r?.body()?.message ?: "تم حفظ السياسة على الخادم")
                                                else if (r != null) ApiErrorParser.parse(r)
                                                else ApiErrorParser.parse(res.exceptionOrNull() ?: Exception("تعذر الاتصال"))
                                            showServerFeedback(ok, msg)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null)
                                Text(" حفظ واعتماد السياسة", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF0A101D), checkedTrackColor = GoldPrimary)
        )
    }
}
