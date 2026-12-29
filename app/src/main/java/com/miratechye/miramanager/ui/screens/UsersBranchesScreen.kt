package com.miratechye.miramanager.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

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
fun UsersBranchesScreen(api: ManagerApiService) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    var users by remember { mutableStateOf<List<AdminUserDto>>(emptyList()) }
    var roles by remember { mutableStateOf<List<RoleDto>>(emptyList()) }
    var branches by remember { mutableStateOf<List<BranchDto>>(emptyList()) }
    var licenses by remember { mutableStateOf<List<LicenseDto>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }

    var showCreateUser by remember { mutableStateOf(false) }
    var resetPassUser by remember { mutableStateOf<AdminUserDto?>(null) }
    var deleteConfirmUser by remember { mutableStateOf<AdminUserDto?>(null) }
    var showCreateBranch by remember { mutableStateOf(false) }
    var showCreateLicense by remember { mutableStateOf(false) }

    LaunchedEffect(tab, refreshTick) {
        isLoading = true
        withContext(Dispatchers.IO) {
            runCatching { api.getUsers() }.getOrNull()?.body()?.let { users = it.data }
            runCatching { api.getRoles() }.getOrNull()?.body()?.let { roles = it.data }
            runCatching { api.getBranches() }.getOrNull()?.body()?.let { b ->
                branches = b.data.ifEmpty { b.branches }
            }
            if (tab == 2) {
                runCatching { api.getLicenses() }.getOrNull()?.body()?.let { licenses = it.data }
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
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("المستخدمون (${users.size})", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الفروع (${branches.size})", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("التراخيص", fontWeight = FontWeight.Bold) })
        }

        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldPrimary)

        statusMsg?.let {
            Surface(color = GoldPrimary.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = GoldPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
        }

        when (tab) {
            0 -> {
                val filtered = users.filter {
                    searchQuery.isBlank() ||
                        it.name.contains(searchQuery, ignoreCase = true) ||
                        it.username.contains(searchQuery, ignoreCase = true)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("بحث بالاسم أو اسم المستخدم") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { showCreateUser = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("إضافة", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    items(filtered) { u ->
                        val isActive = u.status == "active"
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, (if (isActive) EmeraldOk else CrimsonErr).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.name.ifBlank { u.username }, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                        Text("@${u.username} • ${u.roleNames.joinToString(", ").ifBlank { "موظف" }}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        Text("الفرع: ${u.branchNameAr ?: u.branchName ?: "الكل"}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    Surface(color = (if (isActive) EmeraldOk else CrimsonErr).copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = if (isActive) "نشط" else u.status,
                                            color = if (isActive) EmeraldOk else CrimsonErr,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (!u.lastDeviceId.isNullOrBlank()) {
                                    Text("الجهاز المرتبط: ${u.lastDeviceId.take(18)}...", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val nextStatus = if (isActive) "suspended" else "active"
                                            runAction("تم تغيير حالة المستخدم") { api.updateUserStatus(u.id, mapOf("status" to nextStatus)) }
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (isActive) "إيقاف" else "تفعيل", style = MaterialTheme.typography.labelSmall, color = if (isActive) CrimsonErr else EmeraldOk)
                                    }
                                    OutlinedButton(
                                        onClick = { resetPassUser = u },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) {
                                        Text("كلمة المرور", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { runAction("تم إنهاء جلسات المستخدم") { api.forceLogoutUser(u.id) } },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) {
                                        Text("طرد جلسة", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!u.lastDeviceId.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = { runAction("تم فك ربط الجهاز") { api.unbindUserDevice(u.id) } },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                        ) {
                                            Text("فك ربط الجهاز", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { deleteConfirmUser = u },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) {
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
                        Button(
                            onClick = { showCreateBranch = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة فرع / خزنة جديدة", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    items(branches) { b ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${b.nameAr.ifBlank { b.name }} (${b.code})", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text(if (b.status == "active") "نشط" else b.status, color = if (b.status == "active") EmeraldOk else CrimsonErr, fontWeight = FontWeight.Bold)
                                }
                                Text("النوع: ${b.type} • المدينة: ${b.city ?: "—"} • العملة: ${b.currency ?: "YER"}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("القطع: ${b.itemsCount} • الموظفون: ${b.usersCount}", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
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
                            onClick = { showCreateLicense = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.VpnKey, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إصدار خطة ترخيص جديدة", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    items(licenses) { lic ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${lic.type.uppercase()} • ${lic.licenseKeyPrefix}••••", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                    Text(lic.status, color = if (lic.status == "active") EmeraldOk else CrimsonErr, fontWeight = FontWeight.Bold)
                                }
                                Text("المستخدمون: ${lic.activeUsers}/${lic.maxUsers} • الأجهزة: ${lic.activeDevices}/${lic.maxDevices}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("صالح حتى: ${lic.validUntil.take(10)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { runAction("تم تجديد مفتاح الترخيص") { api.regenerateLicenseKey(lic.id) } },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("إعادة إصدار المفتاح", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val next = if (lic.status == "active") "suspended" else "active"
                                            runAction("تم تحديث حالة الترخيص") { api.updateLicense(lic.id, mapOf("status" to next)) }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (lic.status == "active") "تعليق" else "تفعيل", style = MaterialTheme.typography.labelSmall, color = if (lic.status == "active") CrimsonErr else EmeraldOk)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateUser) {
        var name by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var selectedBranchId by remember { mutableStateOf(branches.firstOrNull()?.id) }
        var selectedRoleId by remember { mutableStateOf(roles.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { showCreateUser = false },
            title = { Text("إنشاء مستخدم جديد", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم الكامل") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("اسم المستخدم") }, singleLine = true)
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("كلمة المرور") }, singleLine = true)
                    if (roles.isNotEmpty()) {
                        Text("الدور:", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            roles.take(3).forEach { r ->
                                FilterChip(
                                    selected = selectedRoleId == r.id,
                                    onClick = { selectedRoleId = r.id },
                                    label = { Text(r.nameAr ?: r.name, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                    if (branches.isNotEmpty()) {
                        Text("الفرع:", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            branches.forEach { b ->
                                FilterChip(
                                    selected = selectedBranchId == b.id,
                                    onClick = { selectedBranchId = b.id },
                                    label = { Text(b.nameAr.ifBlank { b.name }, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateUser = false
                        runAction("تم إنشاء المستخدم بنجاح") {
                            api.createUser(
                                mapOf(
                                    "name" to name.trim(),
                                    "username" to username.trim(),
                                    "password" to password,
                                    "branch_id" to selectedBranchId,
                                    "role_ids" to listOfNotNull(selectedRoleId),
                                    "status" to "active"
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCreateUser = false }) { Text("إلغاء") } }
        )
    }

    resetPassUser?.let { target ->
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resetPassUser = null },
            title = { Text("تعيين كلمة مرور: ${target.name}", fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("كلمة المرور الجديدة") }, singleLine = true) },
            confirmButton = {
                Button(
                    onClick = {
                        val p = newPass
                        resetPassUser = null
                        runAction("تم تحديث كلمة المرور") { api.resetUserPassword(target.id, mapOf("password" to p)) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("تحديث") }
            },
            dismissButton = { TextButton(onClick = { resetPassUser = null }) { Text("إلغاء") } }
        )
    }

    deleteConfirmUser?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmUser = null },
            title = { Text("تأكيد الحذف", color = CrimsonErr, fontWeight = FontWeight.Bold) },
            text = { Text("هل تريد حذف المستخدم ${target.name} (@${target.username}) نهائياً؟") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmUser = null
                        runAction("تم حذف المستخدم") { api.deleteUser(target.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonErr, contentColor = Color.White)
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmUser = null }) { Text("إلغاء") } }
        )
    }

    if (showCreateBranch) {
        var code by remember { mutableStateOf("") }
        var nameAr by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("صنعاء") }
        AlertDialog(
            onDismissRequest = { showCreateBranch = false },
            title = { Text("إضافة فرع جديد", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("رمز الفرع (مثل BR-02)") }, singleLine = true)
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم الفرع بالعربية") }, singleLine = true)
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("المدينة") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateBranch = false
                        runAction("تم إنشاء الفرع") {
                            api.createBranch(mapOf("code" to code.trim().uppercase(), "name_ar" to nameAr.trim(), "name" to nameAr.trim(), "city" to city.trim(), "type" to "branch", "currency" to "YER", "status" to "active"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showCreateBranch = false }) { Text("إلغاء") } }
        )
    }

    if (showCreateLicense) {
        var type by remember { mutableStateOf("enterprise") }
        var maxUsers by remember { mutableStateOf("15") }
        var maxDevices by remember { mutableStateOf("10") }
        var validUntil by remember { mutableStateOf("2027-12-31") }
        AlertDialog(
            onDismissRequest = { showCreateLicense = false },
            title = { Text("إصدار خطة ترخيص", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text("النوع (standard/enterprise)") }, singleLine = true)
                    OutlinedTextField(value = maxUsers, onValueChange = { maxUsers = it }, label = { Text("أقصى عدد مستخدمين") }, singleLine = true)
                    OutlinedTextField(value = maxDevices, onValueChange = { maxDevices = it }, label = { Text("أقصى عدد أجهزة") }, singleLine = true)
                    OutlinedTextField(value = validUntil, onValueChange = { validUntil = it }, label = { Text("تاريخ الانتهاء (YYYY-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateLicense = false
                        runAction("تم إصدار الترخيص") {
                            api.createLicense(mapOf("type" to type.trim(), "max_users" to (maxUsers.toIntOrNull() ?: 10), "max_devices" to (maxDevices.toIntOrNull() ?: 5), "valid_until" to validUntil.trim(), "status" to "active"))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("إصدار") }
            },
            dismissButton = { TextButton(onClick = { showCreateLicense = false }) { Text("إلغاء") } }
        )
    }
}
