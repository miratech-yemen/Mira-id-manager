package com.miratechye.miramanager.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import com.google.gson.JsonElement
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
fun AccountingScreen(api: ManagerApiService) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    var accounts by remember { mutableStateOf<List<ChartAccountDto>>(emptyList()) }
    var coaSummary by remember { mutableStateOf<ChartSummaryDto?>(null) }
    var entries by remember { mutableStateOf<List<JournalEntryDto>>(emptyList()) }
    var vouchers by remember { mutableStateOf<List<VoucherDto>>(emptyList()) }

    var selectedEntry by remember { mutableStateOf<JournalEntryDetailResponse?>(null) }
    var selectedLedgerTitle by remember { mutableStateOf<String?>(null) }
    var selectedLedgerJson by remember { mutableStateOf<JsonElement?>(null) }
    var showCreateAccount by remember { mutableStateOf(false) }
    var showCreateJournal by remember { mutableStateOf(false) }
    var showCreateVoucher by remember { mutableStateOf(false) }

    LaunchedEffect(tab, refreshTick) {
        isLoading = true
        withContext(Dispatchers.IO) {
            when (tab) {
                0 -> {
                    runCatching { api.getChartOfAccountsFull() }.getOrNull()?.body()?.let { res ->
                        accounts = res.data?.accounts ?: res.accounts
                        coaSummary = res.data?.summary ?: res.summary
                    }
                }
                1 -> {
                    runCatching { api.getChartOfAccountsFull() }.getOrNull()?.body()?.let { res ->
                        accounts = res.data?.accounts ?: res.accounts
                    }
                    runCatching { api.getJournalEntries() }.getOrNull()?.body()?.let { entries = it.data }
                }
                2 -> {
                    runCatching { api.getVouchers() }.getOrNull()?.body()?.let { res ->
                        vouchers = res.vouchers.ifEmpty { res.data }
                    }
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
        TabRow(selectedTabIndex = tab, containerColor = ObsidianCard, contentColor = GoldPrimary) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الدليل المحاسبي", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("القيود (${entries.size})", fontWeight = FontWeight.Bold) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("السندات (${vouchers.size})", fontWeight = FontWeight.Bold) })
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
                    coaSummary?.let { s ->
                        item {
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("ملخص المركز المالي (${s.totalAccounts} حساب)", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                    Text("الأصول: ${String.format(Locale.US, "%.0f", s.assetsCash)} • ذهب 24K: ${String.format(Locale.US, "%.2f", s.assetsGold24k)} جم", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                                    Text("الالتزامات: ${String.format(Locale.US, "%.0f", s.liabilitiesCash)} • الإيرادات: ${String.format(Locale.US, "%.0f", s.revenueCash)} • المصروفات: ${String.format(Locale.US, "%.0f", s.expenseCash)}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showCreateAccount = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                modifier = Modifier.weight(1f)
                            ) { Text("حساب جديد", fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { runAction("تمت تهيئة دليل المجوهرات القياسي") { api.seedJewelryStandardAccounts() } },
                                modifier = Modifier.weight(1f)
                            ) { Text("تهيئة الدليل القياسي", style = MaterialTheme.typography.labelSmall, color = EmeraldOk) }
                        }
                    }
                    items(accounts) { acc ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) { runCatching { api.getAccountLedger(acc.id) }.getOrNull()?.body() }
                                    selectedLedgerTitle = "${acc.accountCode} • ${acc.accountNameAr.ifBlank { acc.accountName }}"
                                    selectedLedgerJson = r
                                }
                            }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${acc.accountCode} — ${acc.accountNameAr.ifBlank { acc.accountName }}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${acc.accountType} • ${acc.nature} • ${acc.currency}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(String.format(Locale.US, "%.0f %s", acc.cashBalance, acc.currency), fontWeight = FontWeight.Bold, color = EmeraldOk)
                                    if (acc.isGoldAccount) {
                                        Text("${String.format(Locale.US, "%.2f", acc.goldBalance24k)} جم 24K", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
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
                            onClick = { showCreateJournal = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PostAdd, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إنشاء قيد يومي يدوي", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    items(entries) { e ->
                        val stColor = when (e.status) {
                            "posted" -> EmeraldOk
                            "reversed", "cancelled" -> CrimsonErr
                            else -> AmberWarn
                        }
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, stColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    val det = withContext(Dispatchers.IO) { runCatching { api.getJournalEntry(e.id) }.getOrNull()?.body() }
                                    if (det != null) selectedEntry = det
                                }
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${e.entryNumber} • ${e.entryDate.take(10)}", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                    Text(e.status.uppercase(), color = stColor, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                                Text(e.description ?: e.sourceType, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("مدين: ${String.format(Locale.US, "%.0f", e.totalDebit)} • دائن: ${String.format(Locale.US, "%.0f", e.totalCredit)} • ذهب: ${e.totalGoldDebitGrams} جم", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (e.status == "draft") {
                                        OutlinedButton(onClick = { runAction("تم اعتماد القيد") { api.postJournalEntry(e.id) } }, modifier = Modifier.weight(1f)) {
                                            Text("ترحيل", style = MaterialTheme.typography.labelSmall, color = EmeraldOk)
                                        }
                                        OutlinedButton(onClick = { runAction("تم إلغاء القيد") { api.cancelJournalEntry(e.id, mapOf("reason" to "إلغاء إداري")) } }, modifier = Modifier.weight(1f)) {
                                            Text("إلغاء", style = MaterialTheme.typography.labelSmall, color = CrimsonErr)
                                        }
                                    } else if (e.status == "posted") {
                                        OutlinedButton(onClick = { runAction("تم عكس القيد") { api.reverseJournalEntry(e.id, mapOf("reason" to "عكس إداري")) } }, modifier = Modifier.weight(1f)) {
                                            Text("عكس القيد", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                                        }
                                    }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Button(
                            onClick = { showCreateVoucher = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إنشاء سند قبض / صرف", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    items(vouchers) { v ->
                        val isReceipt = v.voucherType == "receipt"
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, (if (isReceipt) EmeraldOk else AmberWarn).copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${v.voucherNumber.ifBlank { "#${v.id}" }} • ${if (isReceipt) "سند قبض" else "سند صرف"}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${String.format(Locale.US, "%.0f", v.amount)} ${v.currency}", fontWeight = FontWeight.ExtraBold, color = if (isReceipt) EmeraldOk else AmberWarn)
                                }
                                Text("${v.voucherDate.take(10)} • ${v.partyName ?: ""} • ${v.description ?: ""}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedEntry?.let { det ->
        AlertDialog(
            onDismissRequest = { selectedEntry = null },
            title = { Text("تفاصيل القيد ${det.entry?.entryNumber ?: ""}", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    det.lines.forEach { ln ->
                        Text("• ${ln.accountCode ?: ""} ${ln.accountNameAr ?: ""}: مدين ${ln.debit} / دائن ${ln.credit} (ذهب ${ln.goldDebitGrams}/${ln.goldCreditGrams} جم)", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedEntry = null }) { Text("إغلاق") } }
        )
    }

    selectedLedgerTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { selectedLedgerTitle = null; selectedLedgerJson = null },
            title = { Text("كشف حساب: $title", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Text(selectedLedgerJson?.toString()?.take(1500) ?: "لا توجد حركات", style = MaterialTheme.typography.labelSmall)
            },
            confirmButton = { TextButton(onClick = { selectedLedgerTitle = null; selectedLedgerJson = null }) { Text("إغلاق") } }
        )
    }

    if (showCreateAccount) {
        var code by remember { mutableStateOf("") }
        var nameAr by remember { mutableStateOf("") }
        var accType by remember { mutableStateOf("asset") }
        var isGold by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCreateAccount = false },
            title = { Text("إضافة حساب للدليل", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("رقم الحساب (مثل 1105)") }, singleLine = true)
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("اسم الحساب بالعربية") }, singleLine = true)
                    OutlinedTextField(value = accType, onValueChange = { accType = it }, label = { Text("النوع (asset/liability/equity/revenue/expense)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isGold, onCheckedChange = { isGold = it })
                        Text("حساب ذهب (بالجرام)")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateAccount = false
                        val nat = if (accType in listOf("asset", "expense")) "debit" else "credit"
                        runAction("تم إنشاء الحساب") {
                            api.createChartAccount(
                                mapOf(
                                    "account_code" to code.trim(),
                                    "account_name" to nameAr.trim(),
                                    "account_name_ar" to nameAr.trim(),
                                    "parent_id" to null,
                                    "account_type" to accType.trim(),
                                    "nature" to nat,
                                    "is_gold_account" to isGold,
                                    "is_cash_account" to !isGold,
                                    "currency" to "YER",
                                    "status" to "active"
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showCreateAccount = false }) { Text("إلغاء") } }
        )
    }

    if (showCreateJournal) {
        var debitAccId by remember { mutableStateOf(accounts.firstOrNull()?.id?.toString() ?: "") }
        var creditAccId by remember { mutableStateOf(accounts.getOrNull(1)?.id?.toString() ?: "") }
        var amount by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        AlertDialog(
            onDismissRequest = { showCreateJournal = false },
            title = { Text("قيد يومي جديد", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = debitAccId, onValueChange = { debitAccId = it }, label = { Text("معرّف الحساب المدين (ID)") }, singleLine = true)
                    OutlinedTextField(value = creditAccId, onValueChange = { creditAccId = it }, label = { Text("معرّف الحساب الدائن (ID)") }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("البيان") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        val dId = debitAccId.toIntOrNull() ?: 0
                        val cId = creditAccId.toIntOrNull() ?: 0
                        showCreateJournal = false
                        runAction("تم إنشاء القيد اليومي") {
                            api.createJournalEntry(
                                mapOf(
                                    "entry_date" to today,
                                    "description" to desc.trim(),
                                    "lines" to listOf(
                                        mapOf("account_id" to dId, "debit" to amt, "credit" to 0.0, "description" to desc.trim()),
                                        mapOf("account_id" to cId, "debit" to 0.0, "credit" to amt, "description" to desc.trim())
                                    )
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showCreateJournal = false }) { Text("إلغاء") } }
        )
    }

    if (showCreateVoucher) {
        var vType by remember { mutableStateOf("receipt") }
        var amount by remember { mutableStateOf("") }
        var currency by remember { mutableStateOf("YER") }
        var desc by remember { mutableStateOf("") }
        val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        AlertDialog(
            onDismissRequest = { showCreateVoucher = false },
            title = { Text("سند قبض / صرف جديد", fontWeight = FontWeight.Bold, color = GoldPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = vType == "receipt", onClick = { vType = "receipt" }, label = { Text("سند قبض") })
                        FilterChip(selected = vType == "payment", onClick = { vType = "payment" }, label = { Text("سند صرف") })
                    }
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") }, singleLine = true)
                    OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("العملة (YER/USD/SAR)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("البيان") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        showCreateVoucher = false
                        runAction("تم حفظ السند بنجاح") {
                            api.createVoucher(
                                mapOf(
                                    "voucher_type" to vType,
                                    "voucher_date" to today,
                                    "amount" to amt,
                                    "currency" to currency.trim().uppercase(),
                                    "description" to desc.trim()
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showCreateVoucher = false }) { Text("إلغاء") } }
        )
    }
}
