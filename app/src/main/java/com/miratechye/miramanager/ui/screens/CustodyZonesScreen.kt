package com.miratechye.miramanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.*
import com.miratechye.miramanager.core.ui.*
import com.miratechye.miramanager.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CustodyZonesScreen(api: ManagerApiService) {
    val scope = rememberCoroutineScope()
    var zones by remember { mutableStateOf<List<CustodyZoneDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isErr by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    var editingId by remember { mutableStateOf<Int?>(null) }
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf("0") }
    var summaryById by remember { mutableStateOf<Map<Int, CustodyZoneSummaryItemDto>>(emptyMap()) }
    var unassignedCount by remember { mutableIntStateOf(0) }
    var unassignedWeight by remember { mutableDoubleStateOf(0.0) }
    var inspectingZone by remember { mutableStateOf<CustodyZoneDto?>(null) }
    var zoneItems by remember { mutableStateOf<List<CustodyZoneJewelryItemDto>>(emptyList()) }
    var loadingItems by remember { mutableStateOf(false) }
    var pendingToggleZone by remember { mutableStateOf<CustodyZoneDto?>(null) }

    fun loadZones() {
        scope.launch {
            isLoading = true
            val res = withContext(Dispatchers.IO) {
                runCatching { api.getCustodyZones(includeInactive = 1) }.getOrNull()
            }
            if (res?.isSuccessful == true && res.body()?.success == true) {
                zones = res.body()!!.data
                val sumRes = withContext(Dispatchers.IO) {
                    runCatching { api.getCustodyZonesSummary() }.getOrNull()
                }
                if (sumRes?.isSuccessful == true && sumRes.body()?.success == true) {
                    val sb = sumRes.body()!!
                    summaryById = sb.zones.associateBy { it.id }
                    unassignedCount = sb.unassignedItemsCount
                    unassignedWeight = sb.unassignedNetWeightG
                }
            } else {
                isErr = true
                statusMsg = ApiErrorParser.parse(res, "تعذّر تحميل مواقع العُهد")
            }
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            loadZones()
            kotlinx.coroutines.delay(25_000L)
        }
    }

    val filtered = remember(zones, search) {
        val q = search.trim()
        if (q.isEmpty()) zones
        else zones.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                (it.nameEn?.contains(q, ignoreCase = true) == true) ||
                it.id.toString() == q
        }
    }

    val activeCount = remember(zones) { zones.count { it.isActive } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "إدارة مواقع العُهد والفاترينات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldPrimary
                    )
                    Text(
                        "إضافة وتعديل وتعطيل المواقع النشطة ($activeCount من ${zones.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                IconButton(onClick = { loadZones() }) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldPrimary, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary)
                    }
                }
            }
        }

        // Status banner
        statusMsg?.let { msg ->
            item {
                val c = if (isErr) CrimsonErr else EmeraldOk
                Surface(
                    color = c.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, color = c, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { statusMsg = null }, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = c, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Create / Edit Form
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (editingId != null) AmberWarn.copy(alpha = 0.6f) else EmeraldOk.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (editingId != null) "تعديل الموقع #$editingId" else "إضافة موقع جديد",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (editingId != null) AmberWarn else EmeraldOk
                        )
                        if (editingId != null) {
                            TextButton(onClick = {
                                editingId = null
                                nameAr = ""
                                nameEn = ""
                                sortOrder = "0"
                            }) { Text("إلغاء التعديل", color = TextMuted) }
                        }
                    }

                    OutlinedTextField(
                        value = nameAr,
                        onValueChange = { nameAr = it },
                        label = { Text("اسم الموقع / الفاترينة (عربي)") },
                        placeholder = { Text("مثال: فاترينة العرض الرئيسية") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameEn,
                            onValueChange = { nameEn = it },
                            label = { Text("الاسم الإنجليزي (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.6f)
                        )
                        OutlinedTextField(
                            value = sortOrder,
                            onValueChange = { sortOrder = it.filter { ch -> ch.isDigit() } },
                            label = { Text("الترتيب") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Button(
                        enabled = !isSaving && nameAr.trim().isNotEmpty(),
                        onClick = {
                            scope.launch {
                                isSaving = true
                                val req = CustodyZoneUpsertRequest(
                                    nameAr = nameAr.trim(),
                                    nameEn = nameEn.trim().ifBlank { null },
                                    sortOrder = sortOrder.toIntOrNull() ?: 0,
                                    isActive = true
                                )
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        if (editingId != null) api.updateCustodyZone(editingId!!, req)
                                        else api.createCustodyZone(req)
                                    }.getOrNull()
                                }
                                if (res?.isSuccessful == true && res.body()?.success == true) {
                                    isErr = false
                                    statusMsg = if (editingId != null) "تم تحديث الموقع بنجاح" else "تمت إضافة الموقع بنجاح"
                                    editingId = null
                                    nameAr = ""
                                    nameEn = ""
                                    sortOrder = "0"
                                    loadZones()
                                } else {
                                    isErr = true
                                    statusMsg = "فشل حفظ الموقع (${res?.code() ?: "خطأ اتصال"})"
                                }
                                isSaving = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (editingId != null) AmberWarn else EmeraldOk,
                            contentColor = Color(0xFF0A101D)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(if (editingId != null) Icons.Default.Save else Icons.Default.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (editingId != null) "حفظ التعديل" else "إضافة موقع", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("بحث باسم الموقع أو المعرّف...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldPrimary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Zones list
        items(filtered, key = { it.id }) { z ->
            val badgeColor = if (z.isActive) EmeraldOk else CrimsonErr
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (z.isActive) GoldPrimary.copy(alpha = 0.25f) else CrimsonErr.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(z.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                            if (!z.nameEn.isNullOrBlank()) {
                                Text(z.nameEn, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                        Surface(
                            color = badgeColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                if (z.isActive) "#${z.id} • نشط" else "#${z.id} • معطّل",
                                color = badgeColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val st = summaryById[z.id]
                    Text(
                        "الفرع: ${z.branchId?.let { "$it" } ?: "عام"} • الترتيب: ${z.sortOrder}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    if (st != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = ObsidianBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text("القطع / الوزن الصافي", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        "${st.itemsCount} قطعة • ${"%.2f".format(st.netWeightG)} جم",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldPrimary
                                    )
                                }
                            }
                            Surface(
                                color = ObsidianBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text("العهدة / المكلّف", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        st.scheduledUserName ?: st.currentHolderName ?: "—",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (st.rotationStatus == "completed") EmeraldOk else TextPrimary
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                inspectingZone = z
                                loadingItems = true
                                zoneItems = emptyList()
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) {
                                        runCatching { api.getCustodyZoneItems(z.id) }.getOrNull()
                                    }
                                    if (r?.isSuccessful == true && r.body()?.success == true) {
                                        zoneItems = r.body()!!.items
                                    }
                                    loadingItems = false
                                }
                            },
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                            Spacer(Modifier.size(6.dp))
                            Text("عرض تفاصيل القطع (${st.itemsCount})", color = GoldPrimary, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                editingId = z.id
                                nameAr = z.nameAr
                                nameEn = z.nameEn.orEmpty()
                                sortOrder = z.sortOrder.toString()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                            Spacer(Modifier.size(4.dp))
                            Text("تعديل", color = GoldPrimary, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { pendingToggleZone = z },
                            border = BorderStroke(1.dp, if (z.isActive) CrimsonErr.copy(alpha = 0.5f) else EmeraldOk.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                if (z.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (z.isActive) CrimsonErr else EmeraldOk
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                if (z.isActive) "تعطيل الموقع" else "تفعيل الموقع",
                                color = if (z.isActive) CrimsonErr else EmeraldOk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    pendingToggleZone?.let { z ->
        MiraConfirmDialog(
            title = if (z.isActive) "تأكيد تعطيل الموقع" else "تأكيد تفعيل الموقع",
            message = if (z.isActive)
                "هل أنت متأكد من تعطيل موقع «${z.nameAr}»؟ لن يظهر في التوليد التلقائي للورديات بعد ذلك."
            else
                "هل ترغب في إعادة تفعيل موقع «${z.nameAr}»؟",
            confirmLabel = if (z.isActive) "نعم، تعطيل" else "نعم، تفعيل",
            destructive = z.isActive,
            onDismiss = { pendingToggleZone = null },
            onConfirm = {
                val target = z
                pendingToggleZone = null
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        runCatching {
                            if (target.isActive) api.deleteCustodyZone(target.id)
                            else api.updateCustodyZone(
                                target.id,
                                CustodyZoneUpsertRequest(
                                    nameAr = target.nameAr,
                                    nameEn = target.nameEn,
                                    sortOrder = target.sortOrder,
                                    isActive = true,
                                    branchId = target.branchId
                                )
                            )
                        }.getOrNull()
                    }
                    if (res?.isSuccessful == true) {
                        isErr = false
                        statusMsg = if (target.isActive) "تم تعطيل «${target.nameAr}»" else "تم تفعيل «${target.nameAr}»"
                        loadZones()
                    } else {
                        isErr = true
                        statusMsg = ApiErrorParser.parse(res, "تعذّر تحديث حالة الموقع")
                    }
                }
            }
        )
    }

    inspectingZone?.let { target ->
        AlertDialog(
            onDismissRequest = { inspectingZone = null },
            containerColor = ObsidianCard,
            title = {
                Text(
                    "قطع موقع «${target.nameAr}»",
                    color = GoldPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                if (loadingItems) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldPrimary)
                    }
                } else if (zoneItems.isEmpty()) {
                    Text("لا توجد قطع مسندة لهذا الموقع حالياً.", color = TextMuted)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(zoneItems, key = { it.id }) { item ->
                            Surface(
                                color = ObsidianBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(item.itemTitle, color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${item.goldKarat} • ${"%.3f".format(item.netWeightGrams)} جم صافي • ${item.vaultStatus}",
                                        color = GoldPrimary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    if (!item.holderName.isNullOrBlank()) {
                                        Text("العهدة لدى: ${item.holderName}", color = EmeraldOk, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (!item.rfidEpc.isNullOrBlank()) {
                                        Text("EPC: ${item.rfidEpc}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectingZone = null }) {
                    Text("إغلاق", color = GoldPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
