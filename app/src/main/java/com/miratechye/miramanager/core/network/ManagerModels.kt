package com.miratechye.miramanager.core.network

import com.google.gson.annotations.SerializedName

data class ManagerLoginRequest(
    val username: String,
    val password: String,
    @SerializedName("device_id") val deviceId: String
)

data class ManagerLoginResponse(
    val success: Boolean = false,
    val message: String? = null,
    val token: String? = null,
    @SerializedName("access_token") val accessToken: String? = null,
    val user: ManagerUserDto? = null,
    val data: ManagerLoginDataDto? = null
) {
    fun resolvedToken(): String = token?.takeIf { it.isNotBlank() }
        ?: accessToken?.takeIf { it.isNotBlank() }
        ?: data?.token?.takeIf { it.isNotBlank() }
        ?: data?.accessToken.orEmpty()

    fun resolvedUser(): ManagerUserDto? = user ?: data?.user
}

data class ManagerLoginDataDto(
    val token: String? = null,
    @SerializedName("access_token") val accessToken: String? = null,
    val user: ManagerUserDto? = null
)

data class ManagerUserDto(
    val id: Int = 0,
    val name: String = "",
    val username: String = "",
    @SerializedName("branch_id") val branchId: Int? = null,
    @SerializedName("role_name") val roleName: String? = null,
    @SerializedName("role_name_ar") val roleNameAr: String? = null
)

data class MePermissionsResponse(
    val success: Boolean = false,
    val data: MePermissionsData? = null
)

data class MePermissionsData(
    val permissions: List<String> = emptyList(),
    @SerializedName("role_codes") val roleCodes: List<String> = emptyList(),
    @SerializedName("branch_id") val branchId: Int? = null,
    @SerializedName("branches") val branches: List<BranchLiteDto> = emptyList()
)

data class BranchLiteDto(
    val id: Int = 0,
    val name: String = "",
    @SerializedName("name_ar") val nameAr: String? = null
)

data class OrgProfileResponse(
    val success: Boolean = false,
    val data: OrgProfileDto? = null
)

data class OrgProfileDto(
    @SerializedName("name_ar") val nameAr: String = "",
    @SerializedName("name_en") val nameEn: String = "",
    val phone: String? = null,
    val email: String? = null,
    val address: String? = null,
    @SerializedName("tax_number") val taxNumber: String? = null,
    val tagline: String? = null,
    @SerializedName("plan_name") val planName: String? = null,
    @SerializedName("subscription_status") val subscriptionStatus: String? = null,
    @SerializedName("valid_until") val validUntil: String? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    val logo: String? = null
) {
    fun resolvedLogoUrl(): String? {
        val raw = logoUrl?.trim()?.takeIf { it.isNotBlank() } ?: logo?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return if (raw.startsWith("http://") || raw.startsWith("https://")) raw
        else "https://jewelry.ibreg.org/" + raw.trimStart('/')
    }
}

data class DashboardResponse(
    val success: Boolean = false,
    val data: Map<String, Any>? = null
)

data class GoldRatesResponse(
    val success: Boolean = false,
    val data: GoldRatesData? = null
)

data class GoldRatesData(
    val currency: String = "USD",
    @SerializedName("local_currency") val localCurrency: String = "YER",
    @SerializedName("exchange_rate") val exchangeRate: Double = 0.0,
    val rates: Map<String, Double> = emptyMap()
)

data class WorkforcePolicyResponse(
    val success: Boolean = false,
    val message: String? = null,
    val policy: WorkforcePolicyDto? = null,
    val users: List<WorkforceUserRuleDto> = emptyList()
)

data class WorkforcePolicyDto(
    @SerializedName("branch_id") val branchId: Int = 1,
    val enabled: Boolean = false,
    @SerializedName("shop_lat") val shopLat: Double? = null,
    @SerializedName("shop_lng") val shopLng: Double? = null,
    @SerializedName("radius_meters") val radiusMeters: Int = 80,
    @SerializedName("shop_wifi_bssid") val shopWifiBssid: String? = null,
    @SerializedName("shift_start") val shiftStart: String = "09:00",
    @SerializedName("shift_end") val shiftEnd: String = "22:00",
    @SerializedName("require_biometric_attendance") val requireBiometricAttendance: Boolean = true,
    @SerializedName("exempt_admin") val exemptAdmin: Boolean = true,
    @SerializedName("enforcement_scope") val enforcementScope: String = "operations",
    @SerializedName("enforce_device_binding") val enforceDeviceBinding: Boolean = true,
    @SerializedName("simulation_mode") val simulationMode: Boolean = false,
    @SerializedName("enforce_geofence") val enforceGeofence: Boolean = true,
    @SerializedName("enforce_shift_window") val enforceShiftWindow: Boolean = true,
    @SerializedName("enable_5m_warning") val enable5mWarning: Boolean = true,
    @SerializedName("allow_extension_requests") val allowExtensionRequests: Boolean = true
)

data class WorkforceUserRuleDto(
    val id: Int = 0,
    val name: String = "",
    val username: String = "",
    @SerializedName("role_name_ar") val roleNameAr: String? = null,
    val mode: String? = "inherit",
    @SerializedName("custom_scope") val customScope: String? = null,
    @SerializedName("bound_device_id") val boundDeviceId: String? = null,
    @SerializedName("active_extension_minutes_left") val activeExtensionMinutesLeft: Int = 0,
    @SerializedName("active_extension_until") val activeExtensionUntil: String? = null
)

data class WorkforceLeavesResponse(
    val success: Boolean = false,
    val leaves: List<WorkforceLeaveDto> = emptyList()
)

data class WorkforceLeaveDto(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("user_name") val userName: String? = null,
    val type: String = "permission",
    @SerializedName("start_date") val startDate: String = "",
    @SerializedName("end_date") val endDate: String = "",
    val hours: Double? = null,
    val reason: String = "",
    val status: String = "pending"
)

data class WorkforceLogsResponse(
    val success: Boolean = false,
    val logs: List<AttendanceLogDto> = emptyList(),
    val summary: AttendanceSummaryDto? = null
)

data class AttendanceLogDto(
    val id: Int = 0,
    @SerializedName("user_name") val userName: String? = null,
    @SerializedName("work_date") val workDate: String = "",
    @SerializedName("check_in_at") val checkInAt: String? = null,
    @SerializedName("check_out_at") val checkOutAt: String? = null,
    @SerializedName("worked_minutes") val workedMinutes: Int = 0,
    @SerializedName("late_minutes") val lateMinutes: Int = 0
)

data class AttendanceSummaryDto(
    @SerializedName("total_shifts") val totalShifts: Int = 0,
    @SerializedName("total_worked_minutes") val totalWorkedMinutes: Int = 0,
    @SerializedName("total_late_minutes") val totalLateMinutes: Int = 0,
    @SerializedName("unique_employees") val uniqueEmployees: Int = 0
)

// ─── Inventory, RFID, Sales, Refunds, Purchases ─────────────────────────────
data class ExpectedCatalogResponse(
    val success: Boolean = false,
    val items: List<CatalogItemDto> = emptyList(),
    val data: List<CatalogItemDto> = emptyList()
) {
    fun resolvedItems(): List<CatalogItemDto> = items.ifEmpty { data }
}

data class CatalogItemDto(
    val id: Int = 0,
    @SerializedName("serial_number") val serialNumber: String = "",
    @SerializedName("rfid_epc") val rfidEpc: String? = null,
    @SerializedName("name_ar") val nameAr: String? = null,
    val name: String? = null,
    val karat: String? = null,
    @SerializedName("jewelry_category") val jewelryCategory: String? = null,
    @SerializedName("current_location") val currentLocation: String? = null,
    @SerializedName("net_weight_grams") val netWeightGrams: Double = 0.0,
    val status: String? = null
)

data class InventorySessionsResponse(
    val success: Boolean = false,
    val sessions: List<InventorySessionDto> = emptyList(),
    val data: List<InventorySessionDto> = emptyList()
) {
    fun resolvedSessions(): List<InventorySessionDto> = sessions.ifEmpty { data }
}

data class InventorySessionDto(
    val id: Int = 0,
    val location: String = "",
    val status: String = "active",
    @SerializedName("expected_count") val expectedCount: Int = 0,
    @SerializedName("found_count") val foundCount: Int = 0,
    val accuracy: Double = 0.0,
    @SerializedName("created_at") val createdAt: String? = null
)

data class RfidTagStatsResponse(
    val success: Boolean = false,
    val data: Map<String, Any>? = null
)

data class GateMonitorResponse(
    val success: Boolean = false,
    val readers: List<Map<String, Any>> = emptyList(),
    val alerts: List<Map<String, Any>> = emptyList()
)

data class PosSalesResponse(
    val success: Boolean = false,
    val sales: List<PosSaleDto> = emptyList(),
    val data: List<PosSaleDto> = emptyList()
) {
    fun resolvedSales(): List<PosSaleDto> = sales.ifEmpty { data }
}

data class PosSaleDto(
    val id: Int = 0,
    @SerializedName("sale_number") val saleNumber: String = "",
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("final_amount_usd") val finalAmountUsd: Double = 0.0,
    @SerializedName("final_amount_local") val finalAmountLocal: Double = 0.0,
    val status: String = "completed",
    @SerializedName("cashier_name") val cashierName: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class PendingEncodingResponse(
    val success: Boolean = false,
    val items: List<CatalogItemDto> = emptyList(),
    val data: List<CatalogItemDto> = emptyList()
) {
    fun resolvedItems(): List<CatalogItemDto> = items.ifEmpty { data }
}

data class PurchasesListResponse(
    val success: Boolean = false,
    val purchases: List<PurchaseDto> = emptyList(),
    val data: List<PurchaseDto> = emptyList()
) {
    fun resolvedPurchases(): List<PurchaseDto> = purchases.ifEmpty { data }
}

data class PurchaseDto(
    val id: Int = 0,
    @SerializedName("supplier_name") val supplierName: String? = null,
    @SerializedName("total_weight") val totalWeight: Double = 0.0,
    @SerializedName("total_amount_usd") val totalAmountUsd: Double = 0.0,
    val status: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class GenericActionResponse(
    val success: Boolean = false,
    val message: String? = null
)
