package com.miratechye.miramanager.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import android.widget.Toast
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableChart
import com.miratechye.miramanager.core.export.ReportExporter
import com.miratechye.miramanager.core.network.ApiErrorParser
import com.miratechye.miramanager.core.network.ManagerApiService
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class ReportDef(val path: String, val label: String)
private data class ReportSection(val key: String, val title: String, val rows: List<JsonObject>)

private val REPORT_CATEGORIES = listOf(
    "المبيعات" to listOf(
        ReportDef("sales/summary", "ملخص المبيعات"),
        ReportDef("sales/by-cashier", "حسب البائع"),
        ReportDef("sales/by-karat", "حسب العيار"),
        ReportDef("sales/by-payment", "طرق الدفع"),
        ReportDef("sales/daily", "المبيعات اليومية"),
        ReportDef("returns", "المرتجعات")
    ),
    "المخزون" to listOf(
        ReportDef("inventory/summary", "ملخص المخزون"),
        ReportDef("inventory/aging", "تقادم المخزون"),
        ReportDef("inventory/by-branch", "حسب الفرع"),
        ReportDef("inventory/stagnant", "القطع الراكدة"),
        ReportDef("inventory/high-value", "عالية القيمة"),
        ReportDef("inventory/damaged-missing", "التالف والمفقود"),
        ReportDef("inventory/branch-vault", "خزنة الفرع")
    ),
    "الذهب" to listOf(
        ReportDef("gold/balance", "رصيد الذهب"),
        ReportDef("gold/summary", "ملخص الذهب"),
        ReportDef("gold/movement", "حركة الذهب"),
        ReportDef("gold/revaluation", "إعادة التقييم"),
        ReportDef("gold/price-impact", "أثر تغير السعر"),
        ReportDef("gold-weight-sold", "الوزن المباع")
    ),
    "المالية" to listOf(
        ReportDef("profitability", "الربحية"),
        ReportDef("zakat", "الزكاة"),
        ReportDef("making-charges", "المصنعية"),
        ReportDef("gold/purchase-cost", "تكلفة الشراء")
    ),
    "العملاء" to listOf(
        ReportDef("customers/top", "كبار العملاء"),
        ReportDef("customers/receivables", "الذمم المدينة"),
        ReportDef("customers/aging", "أعمار الديون"),
        ReportDef("customers/trust-pledged", "الأمانات والرهن")
    ),
    "العمليات" to listOf(
        ReportDef("kpis", "المؤشرات الرئيسية"),
        ReportDef("branches-comparison", "مقارنة الفروع"),
        ReportDef("operations/audit", "تدقيق العمليات"),
        ReportDef("operations/inventory-sessions", "جلسات الجرد"),
        ReportDef("operations/gates", "نشاط البوابات"),
        ReportDef("operations/transfers", "التحويلات")
    )
)

private val AR_LABELS = mapOf(
    "count" to "العدد",
    "total_count" to "إجمالي العدد",
    "items_count" to "عدد القطع",
    "sales_count" to "عدد الفواتير",
    "total_weight" to "إجمالي الوزن (جم)",
    "weight" to "الوزن (جم)",
    "net_weight" to "الوزن الصافي (جم)",
    "net_weight_grams" to "الوزن الصافي (جم)",
    "gross_weight" to "الوزن القائم (جم)",
    "total_usd" to "القيمة ($)",
    "value_usd" to "القيمة ($)",
    "total_local" to "القيمة (محلي)",
    "revenue" to "الإيرادات",
    "total_sales" to "إجمالي المبيعات",
    "total_revenue" to "إجمالي الإيرادات",
    "profit" to "صافي الربح",
    "total_profit" to "إجمالي الربح",
    "margin" to "الهامش",
    "cost" to "التكلفة",
    "total_cost" to "إجمالي التكلفة",
    "making_charge" to "المصنعية",
    "karat" to "العيار",
    "gold_karat" to "العيار",
    "branch_name" to "الفرع",
    "branch_id" to "رقم الفرع",
    "cashier" to "البائع",
    "cashier_name" to "البائع",
    "user_name" to "المستخدم",
    "payment_method" to "طريقة الدفع",
    "method" to "الطريقة",
    "name" to "الاسم",
    "item_title" to "القطعة",
    "serial_number" to "الرقم التسلسلي",
    "status" to "الحالة",
    "days" to "عدد الأيام",
    "date" to "التاريخ",
    "avg_order" to "متوسط الفاتورة",
    "average" to "المتوسط",
    "total" to "الإجمالي",
    "amount" to "المبلغ",
    "balance" to "الرصيد",
    "zakat_due" to "الزكاة المستحقة",
    "zakat" to "الزكاة",
    "0_30" to "0–30 يوماً",
    "31_60" to "31–60 يوماً",
    "61_90" to "61–90 يوماً",
    "over_90" to "أكثر من 90 يوماً",
    "over_180" to "أكثر من 180 يوماً"
)

private val SECTION_LABELS = mapOf(
    "by_karat" to "التوزيع حسب العيار",
    "by_branch" to "التوزيع حسب الفرع",
    "by_cashier" to "الأداء حسب البائع",
    "by_payment" to "التوزيع حسب طريقة الدفع",
    "branches" to "مقارنة الفروع",
    "cashiers" to "البائعون",
    "slow_items" to "القطع الراكدة (تجاوزت 90 يوماً)",
    "items" to "القطع",
    "rows" to "التفاصيل",
    "data" to "السجلات",
    "list" to "القائمة",
    "sessions" to "جلسات الجرد",
    "alerts" to "التنبيهات",
    "events" to "الأحداث",
    "buckets" to "تقادم المخزون (أعمار القطع)",
    "aging" to "التقادم",
    "top_products" to "الأكثر مبيعاً",
    "customers" to "العملاء"
)

private fun arLabel(key: String): String = AR_LABELS[key] ?: key.replace('_', ' ')

private fun fmtValue(v: String): String {
    val d = v.toDoubleOrNull() ?: return v
    return if (v.contains('.') && d % 1.0 != 0.0) {
        String.format(Locale.US, "%,.2f", d)
    } else if (d >= 1000.0 && !v.contains('-')) {
        String.format(Locale.US, "%,.0f", d)
    } else v
}

private fun extractMetricNumeric(row: JsonObject): Double? {
    for (k in listOf("value_usd", "total_usd", "total_sales", "revenue", "total_revenue", "total", "amount", "weight", "total_weight", "net_weight_grams", "count")) {
        if (row.has(k) && row.get(k).isJsonPrimitive) {
            row.get(k).asString.toDoubleOrNull()?.let { return it }
        }
    }
    return null
}

private fun extractRowTitle(row: JsonObject): String {
    for (k in listOf("karat", "gold_karat", "branch_name", "cashier_name", "cashier", "user_name", "item_title", "payment_method", "method", "name", "label", "date", "serial_number")) {
        if (row.has(k) && row.get(k).isJsonPrimitive) {
            val s = row.get(k).asString
            if (s.isNotBlank()) return s
        }
    }
    return ""
}

@Composable
fun ReportsCenterScreen(api: ManagerApiService) {
    val ctx = LocalContext.current
    var catIndex by remember { mutableIntStateOf(1) } // Default to Inventory or Sales cleanly
    var reportIndex by remember { mutableIntStateOf(0) }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val today = remember { fmt.format(Date()) }
    val monthStart = remember { today.substring(0, 8) + "01" }
    var fromDate by remember { mutableStateOf(monthStart) }
    var toDate by remember { mutableStateOf(today) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var reportData by remember { mutableStateOf<JsonElement?>(null) }

    val currentReports = REPORT_CATEGORIES[catIndex].second
    val activeReport = currentReports.getOrElse(reportIndex) { currentReports.first() }

    fun applyPreset(daysBack: Int?) {
        val cal = Calendar.getInstance()
        val end = fmt.format(cal.time)
        val start = when (daysBack) {
            null -> end.substring(0, 8) + "01"
            0 -> end
            else -> {
                cal.add(Calendar.DAY_OF_YEAR, -daysBack)
                fmt.format(cal.time)
            }
        }
        fromDate = start
        toDate = end
        refreshTick++
    }

    LaunchedEffect(catIndex, reportIndex, refreshTick) {
        isLoading = true
        errorMsg = null
        val res = withContext(Dispatchers.IO) {
            runCatching {
                api.getReport(activeReport.path, mapOf("from_date" to fromDate, "to_date" to toDate))
            }.getOrNull()
        }
        if (res != null && res.isSuccessful && res.body() != null) {
            reportData = res.body()
        } else {
            reportData = null
            errorMsg = ApiErrorParser.parse(res, "تعذّر تحميل تقرير ${activeReport.label}")
        }
        isLoading = false
    }

    // Universal KPI extractor: checks kpis, totals, summary, and root primitives
    val kpiPairs = remember(reportData) {
        val out = mutableListOf<Pair<String, String>>()
        val root = reportData?.takeIf { it.isJsonObject }?.asJsonObject ?: return@remember out
        for (objKey in listOf("kpis", "totals", "summary", "metrics")) {
            val sub = root.get(objKey)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            sub.entrySet().forEach { (k, v) ->
                if (v.isJsonPrimitive && k != "success") {
                    out.add(k to v.asString)
                }
            }
        }
        if (out.isEmpty()) {
            root.entrySet().forEach { (k, v) ->
                if (v.isJsonPrimitive && k != "success" && k != "message" && k != "date" && k != "from_date" && k != "to_date") {
                    out.add(k to v.asString)
                }
            }
        }
        out
    }

    // Universal Section/Array extractor: catches EVERY nested array or bucket map!
    val sections = remember(reportData) {
        val result = mutableListOf<ReportSection>()
        val root = reportData
        if (root == null) return@remember result
        if (root.isJsonArray) {
            val arr = root.asJsonArray.mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
            if (arr.isNotEmpty()) result.add(ReportSection("rows", "التفاصيل", arr))
            return@remember result
        }
        if (!root.isJsonObject) return@remember result
        val o = root.asJsonObject
        for ((k, v) in o.entrySet()) {
            if (k == "success" || k == "kpis" || k == "totals" || k == "metrics") continue
            when {
                v.isJsonArray -> {
                    val arr = v.asJsonArray.mapNotNull { if (it.isJsonObject) it.asJsonObject else null }
                    if (arr.isNotEmpty()) {
                        result.add(ReportSection(k, SECTION_LABELS[k] ?: arLabel(k), arr))
                    }
                }
                v.isJsonObject && (k == "buckets" || k == "aging") -> {
                    val bucketRows = v.asJsonObject.entrySet()
                        .filter { it.value.isJsonPrimitive }
                        .map { (bk, bv) ->
                            JsonObject().apply {
                                addProperty("name", arLabel(bk))
                                addProperty("amount", bv.asString)
                            }
                        }
                    if (bucketRows.isNotEmpty()) {
                        result.add(ReportSection(k, SECTION_LABELS[k] ?: arLabel(k), bucketRows))
                    }
                }
            }
        }
        result
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Clean single-line executive header + Export button
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    activeReport.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$fromDate ← $toDate",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    enabled = reportData != null,
                    onClick = {
                        runCatching {
                            val secPairs = sections.map { s ->
                                s.title to s.rows.map { r ->
                                    r.entrySet().filter { it.value.isJsonPrimitive }
                                        .joinToString(" | ") { "${arLabel(it.key)}: ${fmtValue(it.value.asString)}" }
                                }
                            }
                            val file = ReportExporter.generatePdf(
                                ctx, activeReport.label, "$fromDate → $toDate",
                                kpiPairs.map { (k, v) -> arLabel(k) to fmtValue(v) }, secPairs
                            )
                            ReportExporter.shareFile(ctx, file, "application/pdf", "مشاركة تقرير PDF")
                        }.onFailure {
                            Toast.makeText(ctx, "تعذّر إنشاء PDF: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = if (reportData != null) CrimsonErr else TextMuted) }

                IconButton(
                    enabled = reportData != null,
                    onClick = {
                        runCatching {
                            val secPairs = sections.map { s ->
                                s.title to s.rows.map { r ->
                                    r.entrySet().filter { it.value.isJsonPrimitive }
                                        .joinToString(" | ") { "${arLabel(it.key)}: ${fmtValue(it.value.asString)}" }
                                }
                            }
                            val file = ReportExporter.generateCsv(
                                ctx, activeReport.label, "$fromDate → $toDate",
                                kpiPairs.map { (k, v) -> arLabel(k) to fmtValue(v) }, secPairs
                            )
                            ReportExporter.shareFile(ctx, file, "text/csv", "تصدير ملف CSV")
                        }.onFailure {
                            Toast.makeText(ctx, "تعذّر إنشاء CSV: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Icon(Icons.Default.TableChart, contentDescription = "CSV", tint = if (reportData != null) EmeraldOk else TextMuted) }

                IconButton(
                    enabled = reportData != null,
                    onClick = {
                        runCatching {
                            val secPairs = sections.map { s ->
                                s.title to s.rows.map { r ->
                                    r.entrySet().filter { it.value.isJsonPrimitive }
                                        .joinToString(" | ") { "${arLabel(it.key)}: ${fmtValue(it.value.asString)}" }
                                }
                            }
                            val file = ReportExporter.generatePdf(
                                ctx, activeReport.label, "$fromDate → $toDate",
                                kpiPairs.map { (k, v) -> arLabel(k) to fmtValue(v) }, secPairs
                            )
                            ReportExporter.printPdf(ctx, file, "تقرير ${activeReport.label}")
                        }.onFailure {
                            Toast.makeText(ctx, "تعذّرت الطباعة: ${it.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Icon(Icons.Default.Print, contentDescription = "Print", tint = if (reportData != null) GoldPrimary else TextMuted) }
            }
        }

        // Category pills
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            REPORT_CATEGORIES.forEachIndexed { idx, (title, _) ->
                FilterChip(
                    selected = catIndex == idx,
                    onClick = { catIndex = idx; reportIndex = 0 },
                    label = { Text(title, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                )
            }
        }

        // Sub-report pills
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            currentReports.forEachIndexed { idx, def ->
                AssistChip(
                    onClick = { reportIndex = idx },
                    label = {
                        Text(
                            def.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (reportIndex == idx) FontWeight.ExtraBold else FontWeight.Normal,
                            color = if (reportIndex == idx) GoldPrimary else TextPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    border = BorderStroke(1.dp, if (reportIndex == idx) GoldPrimary else TextMuted.copy(alpha = 0.35f))
                )
            }
        }

        // Quick date presets + Refresh
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(onClick = { applyPreset(0) }, label = { Text("اليوم", style = MaterialTheme.typography.labelSmall) })
            AssistChip(onClick = { applyPreset(7) }, label = { Text("7 أيام", style = MaterialTheme.typography.labelSmall) })
            AssistChip(onClick = { applyPreset(null) }, label = { Text("هذا الشهر", style = MaterialTheme.typography.labelSmall) })
            AssistChip(onClick = { applyPreset(365) }, label = { Text("سنة كاملة", style = MaterialTheme.typography.labelSmall) })
            IconButton(onClick = { refreshTick++ }) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldPrimary, strokeWidth = 2.dp)
                else Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
            }
        }

        // Body
        if (isLoading && reportData == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GoldPrimary)
            }
        } else if (errorMsg != null) {
            Surface(
                color = CrimsonErr.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CrimsonErr.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().padding(14.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CrimsonErr)
                    Text(errorMsg!!, color = CrimsonErr, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        } else if (kpiPairs.isEmpty() && sections.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("لا توجد بيانات لهذا التقرير في الفترة المحددة.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 2-column Executive KPI Grid
                if (kpiPairs.isNotEmpty()) {
                    items(kpiPairs.chunked(2)) { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (k, v) ->
                                Surface(
                                    color = ObsidianCard,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.30f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(arLabel(k), style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(fmtValue(v), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = GoldPrimary, maxLines = 1)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Named breakdown sections with proportional horizontal bar chart!
                sections.forEach { sec ->
                    item(key = "hdr_${sec.key}") {
                        Text(
                            "${sec.title} (${sec.rows.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldOk,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    val maxMetric = sec.rows.mapNotNull { extractMetricNumeric(it) }.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
                    items(sec.rows) { row ->
                        val title = extractRowTitle(row)
                        val metric = extractMetricNumeric(row)
                        val ratio = if (metric != null && maxMetric > 0.0) (metric / maxMetric).toFloat().coerceIn(0.03f, 1f) else 0f
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TextMuted.copy(alpha = 0.18f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (title.isNotBlank()) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        if (metric != null) {
                                            Text(fmtValue(metric.toString()), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                                        }
                                    }
                                }
                                if (ratio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(ObsidianBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(GoldPrimary)
                                        )
                                    }
                                }
                                val details = row.entrySet()
                                    .filter { it.value.isJsonPrimitive }
                                    .map { (dk, dv) -> "${arLabel(dk)}: ${fmtValue(dv.asString)}" }
                                    .joinToString("  •  ")
                                if (details.isNotBlank()) {
                                    Text(details, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
