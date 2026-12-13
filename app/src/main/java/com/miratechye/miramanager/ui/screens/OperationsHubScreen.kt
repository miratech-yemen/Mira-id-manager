package com.miratechye.miramanager.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.miratechye.miramanager.core.network.CatalogItemDto
import com.miratechye.miramanager.core.network.InventorySessionDto
import com.miratechye.miramanager.core.network.ManagerApiClient
import com.miratechye.miramanager.core.network.PosSaleDto
import com.miratechye.miramanager.core.network.PurchaseDto
import com.miratechye.miramanager.ui.theme.AmberWarn
import com.miratechye.miramanager.ui.theme.CrimsonErr
import com.miratechye.miramanager.ui.theme.EmeraldOk
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianCard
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
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var catalogItems by remember { mutableStateOf<List<CatalogItemDto>>(emptyList()) }
    var salesList by remember { mutableStateOf<List<PosSaleDto>>(emptyList()) }
    var sessions by remember { mutableStateOf<List<InventorySessionDto>>(emptyList()) }
    var pendingEncoding by remember { mutableStateOf<List<CatalogItemDto>>(emptyList()) }
    var purchases by remember { mutableStateOf<List<PurchaseDto>>(emptyList()) }
    var gateReadersCount by remember { mutableIntStateOf(0) }

    var refundTargetSale by remember { mutableStateOf<PosSaleDto?>(null) }
    var refundReason by remember { mutableStateOf("اعتماد إرجاع من تطبيق المدير") }

    LaunchedEffect(refreshTick, subTab) {
        isLoading = true
        withContext(Dispatchers.IO) {
            when (subTab) {
                0 -> {
                    runCatching { apiClient.api.getExpectedCatalog(searchQuery.ifBlank { null }) }.getOrNull()?.body()?.let {
                        if (it.success) catalogItems = it.resolvedItems()
                    }
                }
                1, 2 -> {
                    runCatching { apiClient.api.getPosSales() }.getOrNull()?.body()?.let {
                        if (it.success) salesList = it.resolvedSales()
                    }
                }
                3 -> {
                    runCatching { apiClient.api.getInventorySessions() }.getOrNull()?.body()?.let {
                        if (it.success) sessions = it.resolvedSessions()
                    }
                    runCatching { apiClient.api.getGateMonitor() }.getOrNull()?.body()?.let {
                        if (it.success) gateReadersCount = it.readers.size
                    }
                }
                4 -> {
                    runCatching { apiClient.api.getPendingEncoding() }.getOrNull()?.body()?.let {
                        if (it.success) pendingEncoding = it.resolvedItems()
                    }
                    runCatching { apiClient.api.getPurchasesList() }.getOrNull()?.body()?.let {
                        if (it.success) purchases = it.resolvedPurchases()
                    }
                }
            }
        }
        isLoading = false
    }

    if (refundTargetSale != null) {
        val target = refundTargetSale!!
        AlertDialog(
            onDismissRequest = { refundTargetSale = null },
            title = { Text("اعتماد إرجاع فاتورة #${target.saleNumber}", color = GoldPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("سيتم إرسال طلب الإرجاع إلى الخادم المركزي للتحقق المحاسبي وإعادة القطع للمخزون.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { refundReason = it },
                        label = { Text("سبب الإرجاع") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        scope.launch {
                            isSubmitting = true
                            val r = withContext(Dispatchers.IO) {
                                runCatching {
                                    apiClient.api.processRefund(
                                        mapOf(
                                            "sale_id" to target.id,
                                            "sale_number" to target.saleNumber,
                                            "reason" to refundReason.trim().ifBlank { "اعتماد إرجاع إداري" }
                                        )
                                    )
                                }.getOrNull()
                            }
                            isSubmitting = false
                            val ok = r?.isSuccessful == true && r.body()?.success == true
                            Toast.makeText(
                                context,
                                r?.body()?.message ?: if (ok) "تم اعتماد الإرجاع من الخادم" else "رفض الخادم طلب الإرجاع",
                                Toast.LENGTH_LONG
                            ).show()
                            refundTargetSale = null
                            if (ok) refreshTick++
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonErr, contentColor = Color.White)
                ) {
                    Text("تأكيد وإرسال للخادم")
                }
            },
            dismissButton = {
                TextButton(onClick = { refundTargetSale = null }) { Text("إلغاء") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("العمليات والمخزون والمبيعات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldPrimary)
            IconButton(onClick = { refreshTick++ }) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldPrimary, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("المخزون", "المبيعات", "المرتجعات", "RFID والجرد", "التكويد والمشتريات").forEachIndexed { idx, title ->
                val active = subTab == idx
                OutlinedButton(
                    onClick = { subTab = idx },
                    border = BorderStroke(1.dp, if (active) GoldPrimary else MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(title, color = if (active) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (subTab == 0) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("بحث بالباركود أو الاسم أو العيار") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { refreshTick++ }) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = GoldPrimary)
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            when (subTab) {
                0 -> {
                    val filtered = if (searchQuery.isBlank()) catalogItems else catalogItems.filter {
                        (it.nameAr ?: it.name ?: "").contains(searchQuery, true) ||
                            it.serialNumber.contains(searchQuery, true) ||
                            (it.karat ?: "").contains(searchQuery, true)
                    }
                    items(filtered.take(100)) { item ->
                        Surface(color = ObsidianCard, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.nameAr ?: item.name ?: item.serialNumber, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("${item.karat ?: "-"} • ${String.format(Locale.US, "%.2f", item.netWeightGrams)} جم", color = EmeraldOk, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("سيريال: ${item.serialNumber} • الموقع: ${item.currentLocation ?: "-"} • الفئة: ${item.jewelryCategory ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                1, 2 -> {
                    val list = if (subTab == 2) salesList.filter { it.status.contains("refund", true) || it.status.contains("return", true) } else salesList
                    items(list) { s ->
                        val isRefunded = s.status.contains("refund", true) || s.status.contains("return", true)
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, (if (isRefunded) CrimsonErr else EmeraldOk).copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("فاتورة #${s.saleNumber}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("$${String.format(Locale.US, "%.2f", s.finalAmountUsd)}", fontWeight = FontWeight.Bold, color = if (isRefunded) CrimsonErr else EmeraldOk)
                                }
                                Text("العميل: ${s.customerName ?: "نقدي"} • البائع: ${s.cashierName ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("الحالة: ${if (isRefunded) "مرتجع" else "مكتمل"}", style = MaterialTheme.typography.labelSmall, color = if (isRefunded) CrimsonErr else EmeraldOk)
                                    if (!isRefunded) {
                                        OutlinedButton(
                                            onClick = { refundTargetSale = s },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("اعتماد إرجاع", color = CrimsonErr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        Surface(color = ObsidianCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.3f)), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("بوابات وقارئات RFID المتصلة", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text("$gateReadersCount قارئ", fontWeight = FontWeight.Bold, color = EmeraldOk)
                            }
                        }
                    }
                    items(sessions) { sess ->
                        val active = sess.status == "active"
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, (if (active) AmberWarn else EmeraldOk).copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("جلسة #${sess.id} • ${sess.location}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text(if (active) "نشطة" else sess.status, color = if (active) AmberWarn else EmeraldOk, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("المطابقة: ${sess.foundCount} / ${sess.expectedCount} (${String.format(Locale.US, "%.1f%%", sess.accuracy)})", style = MaterialTheme.typography.bodySmall)
                                if (active) {
                                    Button(
                                        enabled = !isSubmitting,
                                        onClick = {
                                            scope.launch {
                                                isSubmitting = true
                                                val r = withContext(Dispatchers.IO) { runCatching { apiClient.api.closeInventorySession(sess.id) }.getOrNull() }
                                                isSubmitting = false
                                                val ok = r?.isSuccessful == true && r.body()?.success == true
                                                Toast.makeText(context, r?.body()?.message ?: if (ok) "تم اعتماد إغلاق الجلسة" else "تعذر الإغلاق", Toast.LENGTH_SHORT).show()
                                                if (ok) refreshTick++
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = Color(0xFF0A101D))
                                    ) {
                                        Text("اعتماد إغلاق الجلسة", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        Text("القطع بانتظار التكويد (${pendingEncoding.size})", fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                    items(pendingEncoding.take(30)) { it ->
                        Surface(color = ObsidianCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(it.nameAr ?: it.name ?: it.serialNumber, fontWeight = FontWeight.Bold)
                                Text("${it.karat ?: "-"} • ${it.netWeightGrams} جم", color = GoldPrimary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("فواتير المشتريات الأخيرة (${purchases.size})", fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                    items(purchases.take(30)) { pr ->
                        Surface(color = ObsidianCard, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("مورد: ${pr.supplierName ?: "-"}", fontWeight = FontWeight.Bold)
                                    Text("$${String.format(Locale.US, "%.2f", pr.totalAmountUsd)}", color = EmeraldOk, fontWeight = FontWeight.Bold)
                                }
                                Text("الوزن: ${pr.totalWeight} جم • ${pr.createdAt ?: ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
