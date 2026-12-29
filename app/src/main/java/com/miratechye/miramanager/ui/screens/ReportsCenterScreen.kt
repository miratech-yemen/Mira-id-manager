package com.miratechye.miramanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import android.content.Intent
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.miratechye.miramanager.core.network.ManagerApiService
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ReportDef(val path: String, val label: String)

private val REPORT_CATEGORIES = listOf(
    "المبيعات" to listOf(
        ReportDef("sales/summary", "ملخص المبيعات"),
        ReportDef("sales/by-cashier", "حسب البائع"),
        ReportDef("sales/by-karat", "حسب العيار"),
        ReportDef("sales/by-payment", "طرق الدفع"),
        ReportDef("daily-z", "تقرير Z اليومي"),
        ReportDef("returns", "المرتجعات")
    ),
    "المخزون" to listOf(
        ReportDef("inventory/summary", "ملخص المخزون"),
        ReportDef("inventory/aging", "تقادم المخزون"),
        ReportDef("top-products", "الأكثر مبيعاً"),
        ReportDef("reorder", "إعادة الطلب"),
        ReportDef("inventory/damaged-missing", "التالف والمفقود"),
        ReportDef("inventory/branch-vault", "خزنة الفرع")
    ),
    "الذهب" to listOf(
        ReportDef("gold/balance", "رصيد الذهب"),
        ReportDef("gold/movement", "حركة الذهب"),
        ReportDef("gold/revaluation", "إعادة التقييم"),
        ReportDef("gold/price-impact", "أثر تغير السعر"),
        ReportDef("branch-karat-matrix", "مصفوفة الأعيرة")
    ),
    "المالية" to listOf(
        ReportDef("profitability", "الربحية"),
        ReportDef("zakat", "الزكاة"),
        ReportDef("making-charges", "المصنعية"),
        ReportDef("scrap-purchases", "مشتريات الكسر")
    ),
    "العملاء" to listOf(
        ReportDef("customers/top", "كبار العملاء"),
        ReportDef("customers/receivables", "الذمم المدينة"),
        ReportDef("customers/aging", "أعمار الديون"),
        ReportDef("customers/trust-pledged", "الأمانات والرهن")
    ),
    "العمليات" to listOf(
        ReportDef("operations/audit", "تدقيق العمليات"),
        ReportDef("operations/inventory-sessions", "جلسات الجرد"),
        ReportDef("operations/gates", "نشاط البوابات"),
        ReportDef("branches-comparison", "مقارنة الفروع")
    )
)

@Composable
fun ReportsCenterScreen(api: ManagerApiService) {
    var catIndex by remember { mutableIntStateOf(0) }
    var reportIndex by remember { mutableIntStateOf(0) }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val monthStart = remember { today.substring(0, 8) + "01" }
    var fromDate by remember { mutableStateOf(monthStart) }
    var toDate by remember { mutableStateOf(today) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var reportData by remember { mutableStateOf<JsonElement?>(null) }

    val currentReports = REPORT_CATEGORIES[catIndex].second
    val activeReport = currentReports.getOrElse(reportIndex) { currentReports.first() }
    val ctx = LocalContext.current

    LaunchedEffect(catIndex, reportIndex, refreshTick) {
        isLoading = true
        reportData = withContext(Dispatchers.IO) {
            runCatching {
                api.getReport(activeReport.path, mapOf("from_date" to fromDate, "to_date" to toDate))
            }.getOrNull()?.body()
        }
        isLoading = false
    }

    val scalarPairs = remember(reportData) {
        val obj = reportData?.let { root ->
            if (root.isJsonObject) {
                val o = root.asJsonObject
                if (o.has("data") && o.get("data").isJsonObject) o.getAsJsonObject("data") else o
            } else null
        }
        obj?.entrySet()
            ?.filter { it.value.isJsonPrimitive && it.key != "success" }
            ?.map { it.key to it.value.asString }
            ?: emptyList()
    }

    val listRows = remember(reportData) {
        fun extractArray(el: JsonElement?): List<JsonObject> {
            if (el == null) return emptyList()
            if (el.isJsonArray) return el.asJsonArray.mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
            if (el.isJsonObject) {
                val o = el.asJsonObject
                for (k in listOf("data", "rows", "items", "list", "summary", "branches", "cashiers")) {
                    if (o.has(k)) {
                        val sub = extractArray(o.get(k))
                        if (sub.isNotEmpty()) return sub
                    }
                }
            }
            return emptyList()
        }
        extractArray(reportData)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${activeReport.label} ($fromDate → $toDate)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = GoldPrimary
            )
            OutlinedButton(
                enabled = reportData != null,
                onClick = {
                    val sb = StringBuilder()
                    sb.appendLine("📊 تقرير MIRA ID: ${activeReport.label}")
                    sb.appendLine("الفترة: $fromDate → $toDate")
                    sb.appendLine("────────────────")
                    scalarPairs.forEach { (k, v) -> sb.appendLine("• $k: $v") }
                    if (listRows.isNotEmpty()) {
                        sb.appendLine("")
                        sb.appendLine("التفاصيل (${listRows.size} سجل):")
                        listRows.take(30).forEach { row ->
                            val line = row.entrySet()
                                .filter { it.value.isJsonPrimitive }
                                .joinToString(" | ") { "${it.key}: ${it.value.asString}" }
                            sb.appendLine("- $line")
                        }
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "تقرير ${activeReport.label}")
                        putExtra(Intent.EXTRA_TEXT, sb.toString())
                    }
                    ctx.startActivity(Intent.createChooser(shareIntent, "مشاركة / تصدير التقرير"))
                },
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                Spacer(Modifier.size(6.dp))
                Text("مشاركة / تصدير", color = GoldPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            REPORT_CATEGORIES.forEachIndexed { idx, (title, _) ->
                FilterChip(
                    selected = catIndex == idx,
                    onClick = { catIndex = idx; reportIndex = 0 },
                    label = { Text(title, fontWeight = FontWeight.Bold) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            currentReports.forEachIndexed { idx, rep ->
                AssistChip(
                    onClick = { reportIndex = idx },
                    label = { Text(rep.label, color = if (reportIndex == idx) GoldPrimary else TextMuted, fontWeight = if (reportIndex == idx) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(value = fromDate, onValueChange = { fromDate = it }, label = { Text("من") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = toDate, onValueChange = { toDate = it }, label = { Text("إلى") }, singleLine = true, modifier = Modifier.weight(1f))
            IconButton(onClick = { refreshTick++ }) { Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = GoldPrimary) }
        }

        if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GoldPrimary)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (scalarPairs.isNotEmpty()) {
                item {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(activeReport.label, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                            scalarPairs.forEach { (k, v) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(v, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldOk)
                                }
                            }
                        }
                    }
                }
            }

            items(listRows) { row ->
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        row.entrySet().take(8).forEach { (k, v) ->
                            val txt = if (v.isJsonPrimitive) v.asString else v.toString()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(txt.take(40), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (!isLoading && scalarPairs.isEmpty() && listRows.isEmpty()) {
                item {
                    Text("لا توجد بيانات لهذا التقرير في الفترة المحددة.", color = TextMuted, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}
