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
import com.miratechye.miramanager.core.ui.MiraConfirmDialog
import com.miratechye.miramanager.core.ui.MiraEmptyState
import com.miratechye.miramanager.core.ui.rememberActionGuard
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun OperationsHubScreen(
    apiClient: ManagerApiClient,
    initialSubTab: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 2)) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    var sales by remember { mutableStateOf<List<SaleSummaryDto>>(emptyList()) }
    var refundSearch by remember { mutableStateOf("") }
    var foundSale by remember { mutableStateOf<RefundSaleDto?>(null) }
    var refundMethod by remember { mutableStateOf("cash") }
    var refundCondition by remember { mutableStateOf("in_stock") }

    var searchQuery by remember { mutableStateOf("") }
    val guard = rememberActionGuard()
    var showArchived by remember { mutableStateOf(false) }
    var archivedCatalog by remember { mutableStateOf<List<CatalogItemDto>>(emptyList()) }
    var pendingConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }
    var catalog by remember { mutableStateOf<List<CatalogItemDto>>(emptyList()) }
    var sessions by remember { mutableStateOf<List<InventorySessionDto>>(emptyList()) }
    var purchases by remember { mutableStateOf<List<PurchaseRecordDto>>(emptyList()) }

    var scrapWeight by remember { mutableStateOf("") }
    var scrapKarat by remember { mutableStateOf("21K") }
    var scrapCalc by remember { mutableStateOf<ScrapCalculationDto?>(null) }
    var scrapCustomer by remember { mutableStateOf("") }

    LaunchedEffect(subTab, refreshTick) {
        isLoading = true
        withContext(Dispatchers.IO) {
            when (subTab) {
                0 -> runCatching { apiClient.api.getPosSales() }.getOrNull()?.body()?.let { sales = it.resolvedSales() }
                1 -> {
                    runCatching { apiClient.api.getExpectedCatalog(searchQuery.ifBlank { null }) }.getOrNull()?.body()?.let { catalog = it.resolvedItems() }
                    runCatching { apiClient.api.getArchivedItems(searchQuery.ifBlank { null }) }.getOrNull()?.body()?.let { archivedCatalog = it.resolvedItems() }
                    runCatching { apiClient.api.getInventorySessions() }.getOrNull()?.body()?.let { sessions = it.sessions.ifEmpty { it.data } }
                }
                2 -> runCatching { apiClient.api.getPurchasesList() }.getOrNull()?.body()?.let { purchases = it.data.ifEmpty { it.purchases } }
            }
        }
        isLoading = false
    }

    pendingConfirm?.let { (title, message, onConfirm) ->
        MiraConfirmDialog(
            title = title,
            message = message,
            confirmLabel = "تأكيد التنفيذ",
            destructive = title.contains("أرشفة") || title.contains("حذف") || title.contains("إغلاق"),
            isLoading = guard.isBusy,
            onConfirm = {
                pendingConfirm = null
                onConfirm()
            },
            onDismiss = { pendingConfirm = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab, containerColor = ObsidianCard, contentColor = GoldPrimary) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("المبيعات والمرتجعات", fontWeight = FontWeight.Bold) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("المخزون والجرد", fontWeight = FontWeight.Bold) })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("المشتريات والكسر", fontWeight = FontWeight.Bold) })
        }

        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldPrimary)
        statusBanner?.let {
            Surface(color = GoldPrimary.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                Text(it, color = GoldPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
        }

        when (subTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("معالجة مرتجع فاتورة", fontWeight = FontWeight.ExtraBold, color = AmberWarn)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(value = refundSearch, onValueChange = { refundSearch = it }, label = { Text("رقم الفاتورة أو الهاتف") }, singleLine = true, modifier = Modifier.weight(1f))
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                val res = withContext(Dispatchers.IO) { runCatching { apiClient.api.findSaleForRefund(refundSearch.trim()) }.getOrNull()?.body() }
                                                foundSale = res?.sale
                                                if (res?.sale == null) {
                                                    statusBanner = "لم يتم العثور على فاتورة مطابقة"
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                                    ) { Text("بحث", fontWeight = FontWeight.Bold) }
                                }
                                foundSale?.let { fs ->
                                    Text("فاتورة ${fs.saleNumber} • ${fs.customerName} (${String.format(Locale.US, "%.0f", fs.finalAmountLocal)})", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(selected = refundMethod == "cash", onClick = { refundMethod = "cash" }, label = { Text("استرداد نقدي") })
                                        FilterChip(selected = refundMethod == "credit", onClick = { refundMethod = "credit" }, label = { Text("رصيد للعميل") })
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(selected = refundCondition == "in_stock", onClick = { refundCondition = "in_stock" }, label = { Text("إرجاع للمخزون") })
                                        FilterChip(selected = refundCondition == "scrapped", onClick = { refundCondition = "scrapped" }, label = { Text("تحويل لكسر") })
                                    }
                                    fs.items.filter { !it.isRefunded }.forEach { item ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("${item.itemTitle} (${item.goldKarat} • ${item.netWeightGrams}جم)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                            Button(
                                                onClick = {
                                                    scope.launch {
                                                        val r = withContext(Dispatchers.IO) {
                                                            runCatching {
                                                                apiClient.api.processRefund(
                                                                    mapOf(
                                                                        "sale_number" to fs.saleNumber,
                                                                        "refund_method" to refundMethod,
                                                                        "items" to listOf(mapOf("item_id" to item.itemId, "condition" to refundCondition, "reason" to "مرتجع عبر تطبيق المدير"))
                                                                    )
                                                                )
                                                            }.getOrNull()
                                                        }
                                                        val msg = r?.body()?.message ?: if (r?.isSuccessful == true) "تم اعتماد المرتجع ✓" else "تعذر تنفيذ المرتجع"
                                                        statusBanner = msg
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                        foundSale = null
                                                        refreshTick++
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonErr, contentColor = Color.White),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) { Text("إرجاع", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Text("أحدث فواتير المبيعات (${sales.size})", fontWeight = FontWeight.Bold, color = GoldPrimary) }
                    items(sales.take(30)) { s ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${s.saleNumber} • ${s.customerName ?: "عميل نقدي"}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${s.cashierName ?: ""} • ${s.totalWeightGrams} جم • ${s.createdAt?.take(16) ?: ""}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Text(String.format(Locale.US, "%.0f", s.finalAmountLocal), fontWeight = FontWeight.ExtraBold, color = EmeraldOk)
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
                    if (sessions.isNotEmpty()) {
                        item { Text("جلسات الجرد (${sessions.size})", fontWeight = FontWeight.Bold, color = GoldPrimary) }
                        items(sessions) { sess ->
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldOk.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${sess.sessionCode ?: "#${sess.id}"} • ${sess.branchName ?: ""}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                        Text("مفحوص: ${sess.scannedCount}/${sess.expectedCount} • مفقود: ${sess.missingCount}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    if (sess.status == "open") {
                                        Button(
                                            onClick = {
                                                pendingConfirm = Triple(
                                                    "تأكيد إغلاق جلسة الجرد",
                                                    "هل تريد إغلاق جلسة الجرد ${sess.sessionCode ?: "#${sess.id}"} نهائياً؟"
                                                ) {
                                                    guard.runExclusive(scope, "close_sess_${sess.id}") {
                                                        val r = withContext(Dispatchers.IO) { runCatching { apiClient.api.closeInventorySession(sess.id) }.getOrNull() }
                                                        statusBanner = if (r?.isSuccessful == true && r.body()?.success == true) (r.body()?.message ?: "تم إغلاق الجلسة") else ApiErrorParser.parse(r)
                                                        refreshTick++
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = AmberWarn, contentColor = Color(0xFF0A101D))
                                        ) { Text("إغلاق", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                                    } else {
                                        Text(sess.status, color = EmeraldOk, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, label = { Text(if (showArchived) "بحث في الأرشيف" else "بحث في المخزون (اسم أو EPC)") }, singleLine = true, modifier = Modifier.weight(1f))
                            IconButton(onClick = { refreshTick++ }) { Icon(Icons.Default.Search, contentDescription = null, tint = GoldPrimary) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showArchived,
                                onClick = { showArchived = false },
                                label = { Text("المخزون (${catalog.size})", fontWeight = FontWeight.Bold, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = showArchived,
                                onClick = { showArchived = true; refreshTick++ },
                                label = { Text("الأرشيف (${archivedCatalog.size})", fontWeight = FontWeight.Bold, maxLines = 1) },
                                leadingIcon = { Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (showArchived) {
                        if (!isLoading && archivedCatalog.isEmpty()) {
                            item {
                                MiraEmptyState(
                                    title = "الأرشيف فارغ",
                                    subtitle = "لا توجد قطع مؤرشفة حالياً. أي قطعة تُؤرشف ستظهر هنا ويمكن استعادتها بنقرة واحدة."
                                )
                            }
                        }
                        items(archivedCatalog.take(60)) { item ->
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.itemTitle, fontWeight = FontWeight.Bold, color = AmberWarn)
                                        Text("${item.goldKarat} • ${item.netWeightGrams} جم • ${item.rfidEpc}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    OutlinedButton(
                                        enabled = !guard.isBusy,
                                        onClick = {
                                            pendingConfirm = Triple(
                                                "تأكيد استعادة القطعة",
                                                "هل تريد استعادة «${item.itemTitle}» إلى المخزون النشط؟"
                                            ) {
                                                guard.runExclusive(scope, "restore_${item.id}") {
                                                    val r = withContext(Dispatchers.IO) { runCatching { apiClient.api.restoreItem(item.id) }.getOrNull() }
                                                    statusBanner = if (r?.isSuccessful == true && r.body()?.success == true) (r.body()?.message ?: "تمت استعادة القطعة بنجاح") else ApiErrorParser.parse(r)
                                                    refreshTick++
                                                }
                                            }
                                        },
                                        border = BorderStroke(1.dp, EmeraldOk)
                                    ) {
                                        Icon(Icons.Default.RestoreFromTrash, contentDescription = null, tint = EmeraldOk, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("استعادة", color = EmeraldOk, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        items(catalog.take(40)) { item ->
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.itemTitle, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                        Text("${item.goldKarat} • ${item.netWeightGrams} جم • ${item.rfidEpc}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    IconButton(
                                        enabled = !guard.isBusy,
                                        onClick = {
                                            pendingConfirm = Triple(
                                                "تأكيد أرشفة القطعة",
                                                "هل أنت متأكد من أرشفة «${item.itemTitle}» (${item.rfidEpc})؟ يمكنك استعادتها لاحقاً من تبويب الأرشيف."
                                            ) {
                                                guard.runExclusive(scope, "del_${item.id}") {
                                                    val r = withContext(Dispatchers.IO) { runCatching { apiClient.api.deleteItem(item.id) }.getOrNull() }
                                                    statusBanner = if (r?.isSuccessful == true && r.body()?.success == true) (r.body()?.message ?: "تم أرشفة القطعة بنجاح") else ApiErrorParser.parse(r)
                                                    refreshTick++
                                                }
                                            }
                                        }
                                    ) { Icon(Icons.Default.DeleteOutline, contentDescription = "أرشفة", tint = CrimsonErr) }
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
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("حاسبة وشراء الذهب الكسر", fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = scrapWeight, onValueChange = { scrapWeight = it }, label = { Text("الوزن (جم)") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = scrapKarat, onValueChange = { scrapKarat = it }, label = { Text("العيار (21K)") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(value = scrapCustomer, onValueChange = { scrapCustomer = it }, label = { Text("اسم البائع (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val w = scrapWeight.toDoubleOrNull() ?: return@OutlinedButton
                                            scope.launch {
                                                val res = withContext(Dispatchers.IO) {
                                                    runCatching { apiClient.api.calculateScrap(mapOf("weight_grams" to w, "karat" to scrapKarat.trim())) }.getOrNull()?.body()
                                                }
                                                scrapCalc = res?.data ?: res?.let { ScrapCalculationDto(w, scrapKarat, it.pure24kGrams, it.pricePerGram, it.totalValue, it.currency) }
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("احتساب القيمة", fontWeight = FontWeight.Bold) }
                                    Button(
                                        onClick = {
                                            val w = scrapWeight.toDoubleOrNull() ?: return@Button
                                            scope.launch {
                                                val res = withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        apiClient.api.saveScrapPurchase(mapOf("weight_grams" to w, "karat" to scrapKarat.trim(), "customer_name" to scrapCustomer.trim().ifBlank { null }))
                                                    }.getOrNull()
                                                }
                                                statusBanner = res?.body()?.message ?: "تم تسجيل شراء الكسر ✓"
                                                scrapWeight = ""
                                                scrapCalc = null
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D)),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("اعتماد الشراء", fontWeight = FontWeight.ExtraBold) }
                                }
                                scrapCalc?.let { sc ->
                                    Text("صافي 24K: ${String.format(Locale.US, "%.2f", sc.pure24kGrams)} جم • الإجمالي: ${String.format(Locale.US, "%.0f", sc.totalValue)} ${sc.currency}", color = EmeraldOk, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item { Text("سجل المشتريات (${purchases.size})", fontWeight = FontWeight.Bold, color = GoldPrimary) }
                    items(purchases) { pur ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${pur.invoiceNumber ?: "#${pur.id}"} • ${pur.supplierName ?: "مورد"}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${pur.totalWeightGrams} جم • ${pur.createdAt?.take(10) ?: ""}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Text("${String.format(Locale.US, "%.0f", pur.totalAmount)} ${pur.currency}", fontWeight = FontWeight.ExtraBold, color = EmeraldOk)
                            }
                        }
                    }
                }
            }
        }
    }
}
