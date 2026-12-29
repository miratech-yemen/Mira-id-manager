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
import com.miratechye.miramanager.core.security.ManagerSessionStore
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AdminSettingsScreen(
    api: ManagerApiService,
    sessionStore: ManagerSessionStore,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session = remember { sessionStore.loadSession() }

    var tab by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    var goldRates by remember { mutableStateOf<GoldRatesData?>(null) }
    var exRates by remember { mutableStateOf<ExchangeRatesData?>(null) }
    var providers by remember { mutableStateOf<List<GoldProviderDto>>(emptyList()) }

    var orgProfile by remember { mutableStateOf<OrgProfileDto?>(null) }
    var nameAr by remember(orgProfile) { mutableStateOf(orgProfile?.nameAr.orEmpty()) }
    var nameEn by remember(orgProfile) { mutableStateOf(orgProfile?.nameEn.orEmpty()) }
    var phone by remember(orgProfile) { mutableStateOf(orgProfile?.phone.orEmpty()) }
    var email by remember(orgProfile) { mutableStateOf(orgProfile?.email.orEmpty()) }
    var address by remember(orgProfile) { mutableStateOf(orgProfile?.address.orEmpty()) }
    var taxNo by remember(orgProfile) { mutableStateOf(orgProfile?.taxNumber.orEmpty()) }
    var crNo by remember(orgProfile) { mutableStateOf(orgProfile?.commercialRegister.orEmpty()) }
    var tagline by remember(orgProfile) { mutableStateOf(orgProfile?.tagline.orEmpty()) }

    var erpLogs by remember { mutableStateOf<List<ErpSyncLogDto>>(emptyList()) }
    var erpInfo by remember { mutableStateOf<Map<String, Any>?>(null) }
    var bioEnabled by remember { mutableStateOf(session.biometricLockEnabled) }

    LaunchedEffect(tab, refreshTick) {
        isLoading = true
        withContext(Dispatchers.IO) {
            when (tab) {
                0 -> {
                    runCatching { api.getGoldRates() }.getOrNull()?.body()?.data?.let { goldRates = it }
                    runCatching { api.getExchangeRates() }.getOrNull()?.body()?.data?.let { exRates = it }
                    runCatching { api.getGoldProviders() }.getOrNull()?.body()?.data?.let { providers = it }
                }
                1 -> {
                    runCatching { api.getOrgProfile() }.getOrNull()?.body()?.data?.let { orgProfile = it }
                }
                2 -> {
                    runCatching { api.getErpIntegration() }.getOrNull()?.body()?.data?.let { erpInfo = it }
                    runCatching { api.getErpLogs() }.getOrNull()?.body()?.let { erpLogs = it.data.ifEmpty { it.logs } }
                }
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
        ScrollableTabRow(selectedTabIndex = tab, containerColor = ObsidianCard, contentColor = GoldPrimary, edgePadding = 8.dp) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الذهب والصرف", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("هوية الجهة", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("الربط المحاسبي ERP", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("الأمان والحساب", fontWeight = FontWeight.Bold) })
        }

        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldPrimary)
        statusMsg?.let {
            Surface(color = GoldPrimary.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = GoldPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
        }

        when (tab) {
            0 -> {
                var usdYerInput by remember(exRates) { mutableStateOf(exRates?.usdToYer?.takeIf { it > 0 }?.toString() ?: "") }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("أسعار الذهب الحية", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                goldRates?.let { gr ->
                                    Text("24K: ${gr.rate24k} • 22K: ${gr.rate22k} • 21K: ${gr.rate21k} • 18K: ${gr.rate18k} (${gr.currency})", style = MaterialTheme.typography.labelMedium, color = EmeraldOk)
                                }
                                Button(
                                    onClick = { runAction("تم جلب أحدث أسعار الذهب العالمية") { api.fetchGoldPriceNow() } },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("جلب السعر العالمي الآن", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("سعر الصرف (USD -> YER)", fontWeight = FontWeight.Bold, color = EmeraldOk)
                                OutlinedTextField(value = usdYerInput, onValueChange = { usdYerInput = it }, label = { Text("سعر صرف الدولار مقابل الريال") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        val r = usdYerInput.toDoubleOrNull() ?: return@Button
                                        runAction("تم تحديث سعر الصرف") {
                                            api.saveAdminExchangeRates(mapOf("from_currency" to "USD", "to_currency" to "YER", "rate" to r))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("حفظ سعر الصرف", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }

                    item { Text("مزودو أسعار الذهب (${providers.size})", fontWeight = FontWeight.Bold, color = GoldPrimary) }
                    items(providers) { prov ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, (if (prov.isActive) EmeraldOk else GoldPrimary).copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${prov.name} (${prov.type})", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    if (prov.isActive) Text("مفعل ✓", color = EmeraldOk, fontWeight = FontWeight.Bold)
                                }
                                Text("الحالة: ${prov.lastTestStatus ?: "untested"} • ${prov.lastTestMessage ?: ""}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { runAction("تم فحص المزود") { api.testGoldProvider(prov.id) } }, modifier = Modifier.weight(1f)) {
                                        Text("اختبار", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (!prov.isActive) {
                                        Button(
                                            onClick = { runAction("تم تفعيل المزود") { api.activateGoldProvider(mapOf("provider_id" to prov.id)) } },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk, contentColor = Color.White),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("تفعيل", style = MaterialTheme.typography.labelSmall) }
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم الجهة بالعربية") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("اسم الجهة بالإنجليزية") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("الوصف المختصر (Tagline)") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("الهاتف") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = taxNo, onValueChange = { taxNo = it }, label = { Text("الرقم الضريبي") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = crNo, onValueChange = { crNo = it }, label = { Text("السجل التجاري") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Button(
                            onClick = {
                                runAction("تم حفظ هوية الجهة بنجاح") {
                                    api.updateOrgProfile(
                                        mapOf(
                                            "name_ar" to nameAr.trim(),
                                            "name_en" to nameEn.trim(),
                                            "tagline" to tagline.trim(),
                                            "phone" to phone.trim(),
                                            "email" to email.trim(),
                                            "address" to address.trim(),
                                            "tax_number" to taxNo.trim(),
                                            "commercial_register" to crNo.trim()
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("حفظ إعدادات الجهة", fontWeight = FontWeight.ExtraBold) }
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { runAction("تم اختبار اتصال ERP") { api.testErpConnection() } },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                modifier = Modifier.weight(1f)
                            ) { Text("اختبار الاتصال", fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { runAction("تمت إعادة محاولة الترحيل") { api.bulkRetryErpLogs() } },
                                modifier = Modifier.weight(1f)
                            ) { Text("إعادة المعلق", color = EmeraldOk) }
                            OutlinedButton(
                                onClick = { runAction("تمت المطابقة") { api.reconcileErp() } },
                                modifier = Modifier.weight(1f)
                            ) { Text("مطابقة", color = AmberWarn) }
                        }
                    }
                    erpInfo?.let { info ->
                        item {
                            Surface(color = ObsidianCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("حالة الربط: ${info["accounting_mode"] ?: info["status"] ?: "نشط"}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("المزود: ${info["provider_name"] ?: "—"}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                    items(erpLogs) { lg ->
                        Surface(color = ObsidianCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${lg.eventType} #${lg.entityId ?: ""}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${lg.status} • ${lg.errorMessage ?: lg.createdAt ?: ""}", style = MaterialTheme.typography.labelSmall, color = if (lg.status == "failed") CrimsonErr else TextMuted)
                                }
                                if (lg.status == "failed") {
                                    OutlinedButton(onClick = { runAction("تمت إعادة إرسال السجل") { api.retryErpLog(lg.id) } }) {
                                        Text("إعادة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("بيانات المدير", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                            Text("الاسم: ${session.displayName.ifBlank { session.username }}", style = MaterialTheme.typography.bodyMedium)
                            Text("الدور: ${session.roleName} • السيرفر: ${session.serverUrl}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                    Surface(color = ObsidianCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("قفل التطبيق بالبصمة عند الفتح", fontWeight = FontWeight.Bold)
                                Text("طلب بصمة المدير قبل فتح لوحة الإدارة", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Switch(
                                checked = bioEnabled,
                                onCheckedChange = { enabled ->
                                    bioEnabled = enabled
                                    sessionStore.setBiometricLock(enabled)
                                }
                            )
                        }
                    }
                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonErr, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الخروج من التطبيق", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
