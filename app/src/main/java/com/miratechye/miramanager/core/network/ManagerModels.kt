package com.miratechye.miramanager.core.network

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

// ─── Auth & Profile ──────────────────────────────────────────────────────────
data class LoginRequest(
    val username: String,
    val password: String,
    @SerializedName("client_type") val clientType: String = "mobile",
    @SerializedName("device_name") val deviceName: String = "MIRA-Manager",
    @SerializedName("device_id") val deviceId: String = ""
)

data class LoginResponse(
    val success: Boolean = false,
    val message: String? = null,
    val token: String? = null,
    @SerializedName("user_id") val userId: Int = 0,
    val username: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    val role: String? = null,
    @SerializedName("branch_id") val branchId: Int = 0,
    @SerializedName("branch_name") val branchName: String? = null,
    val data: LoginDataDto? = null
)

data class LoginDataDto(
    val token: String? = null,
    @SerializedName("user_id") val userId: Int = 0,
    val username: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    val role: String? = null,
    @SerializedName("branch_id") val branchId: Int = 0,
    @SerializedName("branch_name") val branchName: String? = null
)

data class GenericResponse(
    val success: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val data: JsonElement? = null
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
    @SerializedName("commercial_register") val commercialRegister: String? = null,
    val tagline: String? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    val logo: String? = null,
    @SerializedName("logo_path") val logoPath: String? = null
) {
    fun resolvedLogoUrl(baseUrl: String = "https://jewelry.ibreg.org"): String? {
        val raw = listOf(logoUrl, logo, logoPath).firstOrNull { !it.isNullOrBlank() }?.trim() ?: return null
        return if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("data:image")) raw
        else baseUrl.trimEnd('/') + "/" + raw.trimStart('/')
    }
}

// ─── Dashboard & Rates ───────────────────────────────────────────────────────
data class DashboardAppResponse(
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
    @SerializedName("rate_24k_per_gram") val rate24k: Double = 0.0,
    @SerializedName("rate_22k_per_gram") val rate22k: Double = 0.0,
    @SerializedName("rate_21k_per_gram") val rate21k: Double = 0.0,
    @SerializedName("rate_18k_per_gram") val rate18k: Double = 0.0
)

data class ExchangeRatesResponse(
    val success: Boolean = false,
    val data: ExchangeRatesData? = null
)

data class ExchangeRatesData(
    @SerializedName("usd_to_yer") val usdToYer: Double = 0.0,
    @SerializedName("usd_to_sar") val usdToSar: Double = 0.0,
    @SerializedName("sar_to_yer") val sarToYer: Double = 0.0
)

// ─── Users, Roles, Branches & Licenses ───────────────────────────────────────
data class UsersListResponse(
    val success: Boolean = false,
    val data: List<AdminUserDto> = emptyList(),
    val total: Int = 0
)

data class AdminUserDto(
    val id: Int = 0,
    val name: String = "",
    val username: String = "",
    val email: String? = null,
    val phone: String? = null,
    @SerializedName("employee_id") val employeeId: String? = null,
    @SerializedName("branch_id") val branchId: Int? = null,
    @SerializedName("branch_name_ar") val branchNameAr: String? = null,
    @SerializedName("branch_name") val branchName: String? = null,
    val status: String = "active",
    @SerializedName("last_login") val lastLogin: String? = null,
    @SerializedName(value = "last_device_id", alternate = ["bound_device_id"]) val lastDeviceId: String? = null,
    @SerializedName("role_names") val roleNames: List<String> = emptyList(),
    @SerializedName("role_ids") val roleIds: List<Int> = emptyList()
)

data class RolesListResponse(
    val success: Boolean = false,
    val data: List<RoleDto> = emptyList()
)

data class RoleDto(
    val id: Int = 0,
    val code: String? = null,
    val name: String = "",
    @SerializedName("name_ar") val nameAr: String? = null,
    val level: Int = 0
)

data class BranchesListResponse(
    val success: Boolean = false,
    val data: List<BranchDto> = emptyList(),
    val branches: List<BranchDto> = emptyList()
)

data class BranchDto(
    val id: Int = 0,
    val code: String = "",
    val name: String = "",
    @SerializedName("name_ar") val nameAr: String = "",
    val city: String? = null,
    val country: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val status: String = "active",
    val type: String = "branch",
    val currency: String? = "YER",
    @SerializedName("items_count") val itemsCount: Int = 0,
    @SerializedName("users_count") val usersCount: Int = 0
)

data class LicensesListResponse(
    val success: Boolean = false,
    val data: List<LicenseDto> = emptyList()
)

data class LicenseDto(
    val id: Int = 0,
    @SerializedName("license_key_prefix") val licenseKeyPrefix: String = "",
    val type: String = "standard",
    @SerializedName("plan_label") val planLabel: String? = null,
    @SerializedName("valid_from") val validFrom: String = "",
    @SerializedName("valid_until") val validUntil: String = "",
    @SerializedName("max_devices") val maxDevices: Int = 1,
    @SerializedName("max_users") val maxUsers: Int = 5,
    val status: String = "active",
    @SerializedName("active_users") val activeUsers: Int = 0,
    @SerializedName("active_devices") val activeDevices: Int = 0
)

// ─── Workforce & Payroll ─────────────────────────────────────────────────────
data class ShiftWindowDto(
    val start: String = "09:00",
    val end: String = "22:00"
)

data class DayScheduleDto(
    val enabled: Boolean = true,
    val shifts: List<ShiftWindowDto> = listOf(ShiftWindowDto("09:00", "22:00"))
)

data class WorkforcePolicyDto(
    val enabled: Boolean = false,
    @SerializedName("enforce_geofence") val enforceGeofence: Boolean = true,
    @SerializedName("enforce_shift_window") val enforceShiftWindow: Boolean = true,
    @SerializedName("enable_5m_warning") val enable5mWarning: Boolean = true,
    @SerializedName("allow_extension_requests") val allowExtensionRequests: Boolean = true,
    @SerializedName("shop_lat") val shopLat: Double? = null,
    @SerializedName("shop_lng") val shopLng: Double? = null,
    @SerializedName("radius_meters") val radiusMeters: Int = 80,
    @SerializedName("shop_wifi_bssid") val shopWifiBssid: String? = null,
    @SerializedName("shift_start") val shiftStart: String = "09:00",
    @SerializedName("shift_end") val shiftEnd: String = "22:00",
    @SerializedName("working_days") val workingDays: List<String> = listOf("sun", "mon", "tue", "wed", "thu", "sat"),
    @SerializedName("require_biometric_attendance") val requireBiometricAttendance: Boolean = true,
    @SerializedName("exempt_admin") val exemptAdmin: Boolean = true,
    @SerializedName("simulation_mode") val simulationMode: Boolean = false,
    val schedule: Map<String, DayScheduleDto>? = null
)

data class WorkforcePolicyResponse(
    val success: Boolean = false,
    val policy: WorkforcePolicyDto? = null,
    @SerializedName(value = "employees", alternate = ["users"]) val employees: List<WorkforceEmployeeDto> = emptyList(),
    val message: String? = null
)

data class WorkforceEmployeeDto(
    val id: Int = 0,
    val name: String = "",
    val username: String = "",
    @SerializedName("branch_id") val branchId: Int? = null,
    @SerializedName("last_device_id") val lastDeviceId: String? = null,
    @SerializedName("checked_in") val checkedIn: Boolean = false,
    @SerializedName("checked_in_at") val checkedInAt: String? = null,
    @SerializedName("checked_out_at") val checkedOutAt: String? = null,
    @SerializedName("active_extension_until") val activeExtensionUntil: String? = null,
    @SerializedName(value = "active_extension_minutes", alternate = ["active_extension_minutes_left"]) val activeExtensionMinutes: Int = 0
)

data class WorkforceLogsResponse(
    val success: Boolean = false,
    val logs: List<AttendanceLogItemDto> = emptyList()
)

data class AttendanceLogItemDto(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("user_name") val userName: String = "",
    val username: String = "",
    @SerializedName("work_date") val workDate: String = "",
    @SerializedName("check_in_at") val checkInAt: String? = null,
    @SerializedName("check_out_at") val checkOutAt: String? = null,
    @SerializedName("worked_minutes") val workedMinutes: Int = 0,
    @SerializedName("late_minutes") val lateMinutes: Int = 0,
    val status: String = ""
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
    val reason: String? = null,
    val status: String = "pending"
)

data class PayrollContractsResponse(
    val success: Boolean = false,
    val contracts: List<PayrollContractDto> = emptyList(),
    val data: List<PayrollContractDto> = emptyList()
)

data class PayrollContractDto(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("user_name") val userName: String = "",
    @SerializedName("base_salary") val baseSalary: Double = 0.0,
    val currency: String = "YER",
    @SerializedName("allowances_total") val allowancesTotal: Double = 0.0,
    @SerializedName("commission_rate") val commissionRate: Double = 0.0,
    @SerializedName("overtime_rate_per_hour") val overtimeRate: Double = 0.0,
    val status: String = "active"
)

data class PayrollRunsResponse(
    val success: Boolean = false,
    val runs: List<PayrollRunDto> = emptyList(),
    val data: List<PayrollRunDto> = emptyList()
)

data class PayrollRunDto(
    val id: Int = 0,
    @SerializedName("period_month") val periodMonth: String = "",
    val status: String = "draft",
    @SerializedName("employees_count") val employeesCount: Int = 0,
    @SerializedName("total_net") val totalNet: Double = 0.0,
    val currency: String = "YER",
    @SerializedName("created_at") val createdAt: String? = null
)

data class PayrollAdjustmentsResponse(
    val success: Boolean = false,
    val adjustments: List<PayrollAdjustmentDto> = emptyList(),
    val data: List<PayrollAdjustmentDto> = emptyList()
)

data class PayrollAdjustmentDto(
    val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("user_name") val userName: String = "",
    @SerializedName("period_month") val periodMonth: String = "",
    val type: String = "bonus",
    val amount: Double = 0.0,
    val reason: String? = null
)

// ─── Accounting, COA, Journal & Vouchers ─────────────────────────────────────
data class ChartOfAccountsFullResponse(
    val success: Boolean = false,
    val data: ChartOfAccountsDataDto? = null,
    val accounts: List<ChartAccountDto> = emptyList(),
    val summary: ChartSummaryDto? = null
)

data class ChartOfAccountsDataDto(
    val accounts: List<ChartAccountDto> = emptyList(),
    val summary: ChartSummaryDto? = null
)

data class ChartAccountDto(
    val id: Int = 0,
    @SerializedName("account_code") val accountCode: String = "",
    @SerializedName("account_name") val accountName: String = "",
    @SerializedName("account_name_ar") val accountNameAr: String = "",
    @SerializedName("account_type") val accountType: String = "asset",
    val nature: String = "debit",
    @SerializedName("is_gold_account") val isGoldAccount: Boolean = false,
    @SerializedName("is_cash_account") val isCashAccount: Boolean = false,
    val currency: String = "YER",
    val status: String = "active",
    @SerializedName("cash_balance") val cashBalance: Double = 0.0,
    @SerializedName("gold_balance_24k") val goldBalance24k: Double = 0.0
)

data class ChartSummaryDto(
    @SerializedName("total_accounts") val totalAccounts: Int = 0,
    @SerializedName("assets_cash") val assetsCash: Double = 0.0,
    @SerializedName("assets_gold_24k") val assetsGold24k: Double = 0.0,
    @SerializedName("liabilities_cash") val liabilitiesCash: Double = 0.0,
    @SerializedName("revenue_cash") val revenueCash: Double = 0.0,
    @SerializedName("expense_cash") val expenseCash: Double = 0.0
)

data class JournalEntriesResponse(
    val success: Boolean = false,
    val data: List<JournalEntryDto> = emptyList(),
    val total: Int = 0
)

data class JournalEntryDto(
    val id: Int = 0,
    @SerializedName("entry_number") val entryNumber: String = "",
    @SerializedName("entry_date") val entryDate: String = "",
    @SerializedName("source_type") val sourceType: String = "",
    val description: String? = null,
    @SerializedName("total_debit") val totalDebit: Double = 0.0,
    @SerializedName("total_credit") val totalCredit: Double = 0.0,
    @SerializedName("total_gold_debit_grams") val totalGoldDebitGrams: Double = 0.0,
    val status: String = "draft",
    @SerializedName("display_amount") val displayAmount: Double? = null
)

data class JournalEntryDetailResponse(
    val success: Boolean = false,
    val entry: JournalEntryDto? = null,
    val lines: List<JournalLineDto> = emptyList()
)

data class JournalLineDto(
    val id: Int = 0,
    @SerializedName("account_id") val accountId: Int = 0,
    @SerializedName("account_code") val accountCode: String? = null,
    @SerializedName("account_name_ar") val accountNameAr: String? = null,
    val description: String? = null,
    val debit: Double = 0.0,
    val credit: Double = 0.0,
    @SerializedName("gold_debit_grams") val goldDebitGrams: Double = 0.0,
    @SerializedName("gold_credit_grams") val goldCreditGrams: Double = 0.0
)

data class VouchersListResponse(
    val success: Boolean = false,
    val vouchers: List<VoucherDto> = emptyList(),
    val data: List<VoucherDto> = emptyList()
)

data class VoucherDto(
    val id: Int = 0,
    @SerializedName("voucher_number") val voucherNumber: String = "",
    @SerializedName("voucher_type") val voucherType: String = "receipt",
    @SerializedName("voucher_date") val voucherDate: String = "",
    val amount: Double = 0.0,
    val currency: String = "YER",
    @SerializedName("party_name") val partyName: String? = null,
    val description: String? = null,
    val status: String = "posted"
)

// ─── Sales, Refunds, Inventory, Purchases & Scrap ────────────────────────────
data class SalesListResponse(
    val success: Boolean = false,
    val data: List<SaleSummaryDto> = emptyList(),
    val sales: List<SaleSummaryDto> = emptyList()
) {
    fun resolvedSales(): List<SaleSummaryDto> = data.ifEmpty { sales }
}

data class SaleSummaryDto(
    val id: Int = 0,
    @SerializedName("sale_number") val saleNumber: String = "",
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("customer_phone") val customerPhone: String? = null,
    @SerializedName("cashier_name") val cashierName: String? = null,
    @SerializedName("total_amount_usd") val totalAmountUsd: Double = 0.0,
    @SerializedName("final_amount_local") val finalAmountLocal: Double = 0.0,
    @SerializedName("total_weight_grams") val totalWeightGrams: Double = 0.0,
    val status: String = "completed",
    @SerializedName("created_at") val createdAt: String? = null
)

data class FindSaleForRefundResponse(
    val success: Boolean = false,
    val sale: RefundSaleDto? = null
)

data class RefundSaleDto(
    val id: Int = 0,
    @SerializedName("sale_number") val saleNumber: String = "",
    @SerializedName("customer_name") val customerName: String = "",
    @SerializedName("customer_phone") val customerPhone: String = "",
    @SerializedName("final_amount_local") val finalAmountLocal: Double = 0.0,
    @SerializedName("total_amount_usd") val totalAmountUsd: Double = 0.0,
    @SerializedName("default_refund_method") val defaultRefundMethod: String? = "cash",
    val items: List<RefundSaleItemDto> = emptyList()
)

data class RefundSaleItemDto(
    val id: Int = 0,
    @SerializedName("item_id") val itemId: Int = 0,
    @SerializedName("item_title") val itemTitle: String = "",
    @SerializedName("gold_karat") val goldKarat: String = "",
    @SerializedName("net_weight_grams") val netWeightGrams: Double = 0.0,
    @SerializedName("line_total_local") val lineTotalLocal: Double = 0.0,
    @SerializedName("is_refunded") val isRefunded: Boolean = false
)

data class InventoryCatalogResponse(
    val success: Boolean = false,
    val count: Int = 0,
    val items: List<CatalogItemDto> = emptyList()
) {
    fun resolvedItems(): List<CatalogItemDto> = items
}

data class CatalogItemDto(
    val id: Int = 0,
    @SerializedName("rfid_epc") val rfidEpc: String = "",
    @SerializedName("item_title") val itemTitle: String = "",
    @SerializedName("gold_karat") val goldKarat: String = "",
    @SerializedName("net_weight_grams") val netWeightGrams: Double = 0.0,
    val status: String = "",
    @SerializedName("branch_id") val branchId: Int? = null
)

data class InventorySessionsResponse(
    val success: Boolean = false,
    val sessions: List<InventorySessionDto> = emptyList(),
    val data: List<InventorySessionDto> = emptyList()
)

data class InventorySessionDto(
    val id: Int = 0,
    @SerializedName("session_code") val sessionCode: String? = null,
    @SerializedName("branch_name") val branchName: String? = null,
    val status: String = "open",
    @SerializedName("expected_count") val expectedCount: Int = 0,
    @SerializedName("scanned_count") val scannedCount: Int = 0,
    @SerializedName("missing_count") val missingCount: Int = 0,
    @SerializedName("started_at") val startedAt: String? = null
)

data class PurchasesListResponse(
    val success: Boolean = false,
    val data: List<PurchaseRecordDto> = emptyList(),
    val purchases: List<PurchaseRecordDto> = emptyList()
)

data class PurchaseRecordDto(
    val id: Int = 0,
    @SerializedName("supplier_name") val supplierName: String? = null,
    @SerializedName("invoice_number") val invoiceNumber: String? = null,
    @SerializedName("total_weight_grams") val totalWeightGrams: Double = 0.0,
    @SerializedName("total_amount") val totalAmount: Double = 0.0,
    val currency: String = "YER",
    @SerializedName("created_at") val createdAt: String? = null
)

data class ScrapCalculationResponse(
    val success: Boolean = false,
    val data: ScrapCalculationDto? = null,
    @SerializedName("pure_24k_grams") val pure24kGrams: Double = 0.0,
    @SerializedName("price_per_gram") val pricePerGram: Double = 0.0,
    @SerializedName("total_value") val totalValue: Double = 0.0,
    val currency: String = "YER"
)

data class ScrapCalculationDto(
    @SerializedName("weight_grams") val weightGrams: Double = 0.0,
    val karat: String = "21K",
    @SerializedName("pure_24k_grams") val pure24kGrams: Double = 0.0,
    @SerializedName("price_per_gram") val pricePerGram: Double = 0.0,
    @SerializedName("total_value") val totalValue: Double = 0.0,
    val currency: String = "YER"
)

// ─── Gates, RFID & Audit ─────────────────────────────────────────────────────
data class GatesListResponse(
    val success: Boolean = false,
    val data: List<GateDto> = emptyList(),
    val gates: List<GateDto> = emptyList()
)

data class GateDto(
    val id: Int = 0,
    @SerializedName("gate_id") val gateId: String = "",
    @SerializedName("gate_name") val gateName: String? = null,
    val name: String? = null,
    @SerializedName("gate_location") val gateLocation: String? = null,
    val status: String = "offline",
    @SerializedName("scans_today") val scansToday: Int = 0,
    @SerializedName("allowed_today") val allowedToday: Int = 0,
    @SerializedName("denied_today") val deniedToday: Int = 0,
    @SerializedName("api_key_prefix") val apiKeyPrefix: String? = null
)

data class GateMonitorResponse(
    val success: Boolean = false,
    val readers: List<GateReaderDto> = emptyList(),
    val alerts: List<GateAlertDto> = emptyList()
)

data class GateReaderDto(
    @SerializedName("device_id") val deviceId: String = "",
    @SerializedName("reader_name") val readerName: String = "",
    val status: String = "offline",
    @SerializedName("last_seen") val lastSeen: String? = null
)

data class GateAlertDto(
    val id: Int = 0,
    val epc: String = "",
    @SerializedName("item_title") val itemTitle: String? = null,
    val action: String = "",
    @SerializedName("created_at") val createdAt: String? = null
)

data class AuditLogsResponse(
    val success: Boolean = false,
    val data: List<AuditLogDto> = emptyList(),
    val logs: List<AuditLogDto> = emptyList()
)

data class AuditLogDto(
    val id: Int = 0,
    @SerializedName("user_name") val userName: String? = null,
    val action: String = "",
    @SerializedName("entity_type") val entityType: String? = null,
    val description: String? = null,
    @SerializedName("ip_address") val ipAddress: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

// ─── Gold Providers & ERP Integration ────────────────────────────────────────
data class GoldProvidersResponse(
    val success: Boolean = false,
    val data: List<GoldProviderDto> = emptyList()
)

data class GoldProviderDto(
    val id: Int = 0,
    val name: String = "",
    val type: String = "",
    @SerializedName("api_key_masked") val apiKeyMasked: String = "",
    @SerializedName("is_active") val isActive: Boolean = false,
    val priority: Int = 1,
    @SerializedName("last_test_status") val lastTestStatus: String? = null,
    @SerializedName("last_test_message") val lastTestMessage: String? = null
)

data class ErpIntegrationStatusResponse(
    val success: Boolean = false,
    val data: Map<String, Any>? = null
)

data class ErpLogsResponse(
    val success: Boolean = false,
    val data: List<ErpSyncLogDto> = emptyList(),
    val logs: List<ErpSyncLogDto> = emptyList()
)

data class ErpSyncLogDto(
    val id: Int = 0,
    @SerializedName("event_type") val eventType: String = "",
    @SerializedName("entity_id") val entityId: String? = null,
    val status: String = "pending",
    @SerializedName("error_message") val errorMessage: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class MePermissionsResponse(
    val success: Boolean = false,
    val data: MePermissionsDataDto? = null
)

data class MePermissionsDataDto(
    val permissions: List<String> = emptyList(),
    @SerializedName("role_codes") val roleCodes: List<String> = emptyList(),
    val branches: List<BranchLiteDto> = emptyList()
)

data class BranchLiteDto(
    val id: Int = 0,
    val code: String = "",
    val name: String = "",
    @SerializedName("name_ar") val nameAr: String = ""
)

data class WorkforceUserRuleDto(
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("geofence_exempt") val geofenceExempt: Boolean = false,
    @SerializedName("shift_exempt") val shiftExempt: Boolean = false
)

data class AttendanceSummaryDto(
    val totalShifts: Int = 0,
    val totalWorkedMinutes: Int = 0,
    val totalLateMinutes: Int = 0,
    val uniqueEmployees: Int = 0
)

data class PosSaleItemDto(
    val id: Int = 0,
    val saleNumber: String = "",
    val cashierName: String? = null,
    val finalAmountUsd: Double = 0.0,
    val status: String = "",
    val createdAt: String? = null
)


// ─── Custody Rotation & Oversight DTOs (v2.0.0) ─────────────────────────────
data class CustodyRotationStatsDto(
    @SerializedName("total_zones") val totalZones: Int = 0,
    @SerializedName("repeated_count") val repeatedCount: Int = 0,
    @SerializedName("completed_count") val completedCount: Int = 0,
    @SerializedName("pending_accept_count") val pendingAcceptCount: Int = 0,
    @SerializedName("pending_count") val pendingCount: Int = 0,
    @SerializedName("override_count") val overrideCount: Int = 0,
    @SerializedName("compliance_rate") val complianceRate: Double = 100.0
)

data class CustodyRotationSummary7dDto(
    @SerializedName("total_scheduled") val totalScheduled: Int = 0,
    val completed: Int = 0,
    val repeated: Int = 0,
    @SerializedName("compliance_rate") val complianceRate: Double = 100.0
)

data class CustodyRotationWorkloadDto(
    @SerializedName("user_id") val userId: Int = 0,
    val name: String = "",
    @SerializedName("assigned_count") val assignedCount: Int = 0,
    @SerializedName("completed_count") val completedCount: Int = 0,
    @SerializedName("repeat_count") val repeatCount: Int = 0
)

data class CustodyRotationRowDto(
    val id: Int = 0,
    @SerializedName("zone_label") val zoneLabel: String = "",
    @SerializedName("shift_date") val shiftDate: String = "",
    @SerializedName("shift_name") val shiftName: String = "morning",
    @SerializedName("assigned_user_id") val assignedUserId: Int = 0,
    @SerializedName("assigned_user_name") val assignedUserName: String = "",
    @SerializedName("previous_user_id") val previousUserId: Int? = null,
    @SerializedName("previous_user_name") val previousUserName: String? = null,
    @SerializedName("is_repeat_violation") val isRepeatViolation: Boolean = false,
    val status: String = "scheduled",
    @SerializedName("override_reason") val overrideReason: String? = null
)

data class CustodyRotationStaffDto(
    val id: Int = 0,
    val name: String = ""
)

data class CustodyRotationResponse(
    val success: Boolean = false,
    val date: String = "",
    val shift: String = "morning",
    @SerializedName("active_shift") val activeShift: String = "morning",
    val stats: CustodyRotationStatsDto? = null,
    @SerializedName("summary_7d") val summary7d: CustodyRotationSummary7dDto? = null,
    val workload: List<CustodyRotationWorkloadDto>? = null,
    val schedules: List<CustodyRotationRowDto>? = null,
    val staff: List<CustodyRotationStaffDto>? = null
)

data class CustodyMonitorStatsDto(
    @SerializedName("total_docs") val totalDocs: Int = 0,
    @SerializedName("total_items_moved") val totalItemsMoved: Int = 0,
    @SerializedName("total_weight_moved") val totalWeightMoved: Double = 0.0,
    @SerializedName("unique_epcs_tracked") val uniqueEpcsTracked: Int = 0,
    @SerializedName("active_holders") val activeHolders: Int = 0,
    @SerializedName("pending_incoming_count") val pendingIncomingCount: Int = 0,
    @SerializedName("completed_count") val completedCount: Int = 0,
    @SerializedName("pending_count") val pendingCount: Int = 0,
    @SerializedName("rejected_count") val rejectedCount: Int = 0,
    @SerializedName("completion_rate") val completionRate: Double = 0.0,
    @SerializedName("rejection_rate") val rejectionRate: Double = 0.0,
    @SerializedName("pin_verified_count") val pinVerifiedCount: Int = 0,
    @SerializedName("pin_verification_rate") val pinVerificationRate: Double = 0.0,
    @SerializedName("is_manager_view") val isManagerView: Boolean = false
)

data class CustodyZoneBreakdownDto(
    val zone: String = "",
    @SerializedName("transfers_count") val transfersCount: Int = 0,
    @SerializedName("items_count") val itemsCount: Int = 0,
    @SerializedName("total_weight") val totalWeight: Double = 0.0
)

data class CustodyStaffActivityDto(
    val name: String = "",
    @SerializedName("sent_count") val sentCount: Int = 0,
    @SerializedName("received_count") val receivedCount: Int = 0,
    @SerializedName("pending_count") val pendingCount: Int = 0,
    @SerializedName("rejected_count") val rejectedCount: Int = 0,
    @SerializedName("total_items") val totalItems: Int = 0
)

data class CustodyDailyTrendDto(
    val date: String = "",
    val total: Int = 0,
    val completed: Int = 0,
    val pending: Int = 0,
    val rejected: Int = 0,
    val items: Int = 0
)

data class CustodyMonitorMetaDto(
    @SerializedName("from_zone") val fromZone: String? = null,
    @SerializedName("to_zone") val toZone: String? = null,
    @SerializedName("from_staff") val fromStaff: String? = null,
    @SerializedName("to_staff") val toStaff: String? = null,
    val power: String? = null,
    val note: String? = null,
    @SerializedName("pin_verified") val pinVerified: Boolean = false,
    @SerializedName("override_reason") val overrideReason: String? = null,
    @SerializedName("reject_reason") val rejectReason: String? = null
)

data class CustodyMonitorItemDto(
    val id: Int = 0,
    @SerializedName("transfer_number") val transferNumber: String = "",
    val status: String = "",
    @SerializedName("status_group") val statusGroup: String? = null,
    @SerializedName("item_count") val itemCount: Int = 0,
    @SerializedName("total_weight") val totalWeight: Double = 0.0,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("received_at") val receivedAt: String? = null,
    val shift: String? = null,
    @SerializedName("can_accept") val canAccept: Boolean = false,
    @SerializedName("pin_verified") val pinVerified: Boolean = false,
    @SerializedName("override_reason") val overrideReason: String? = null,
    @SerializedName("reject_reason") val rejectReason: String? = null,
    val meta: CustodyMonitorMetaDto? = null
)

data class CustodyMonitorResponse(
    val success: Boolean = false,
    val stats: CustodyMonitorStatsDto? = null,
    @SerializedName("zone_breakdown") val zoneBreakdown: List<CustodyZoneBreakdownDto>? = null,
    @SerializedName("staff_activity") val staffActivity: List<CustodyStaffActivityDto>? = null,
    @SerializedName("daily_trend") val dailyTrend: List<CustodyDailyTrendDto>? = null,
    val transfers: List<CustodyMonitorItemDto>? = null
)


// ─── Custody Zones CRUD Models ───────────────────────────────────────────────
data class CustodyZoneDto(
    val id: Int = 0,
    @SerializedName("branch_id") val branchId: Int? = null,
    @SerializedName("parent_id") val parentId: Int? = null,
    @SerializedName("name_ar") val nameAr: String = "",
    @SerializedName("name_en") val nameEn: String? = null,
    @SerializedName("sort_order") val sortOrder: Int = 0,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("item_count") val itemCount: Int = 0
)

data class CustodyZonesListResponse(
    val success: Boolean = false,
    val data: List<CustodyZoneDto> = emptyList(),
    val total: Int = 0
)

data class CustodyZoneWriteResponse(
    val success: Boolean = false,
    val data: CustodyZoneDto? = null,
    val message: String? = null
)

data class CustodyZoneUpsertRequest(
    @SerializedName("name_ar") val nameAr: String,
    @SerializedName("name_en") val nameEn: String? = null,
    @SerializedName("sort_order") val sortOrder: Int = 0,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("branch_id") val branchId: Int? = null
)


data class CustodyZoneSummaryItemDto(
    val id: Int = 0,
    @SerializedName("name_ar") val nameAr: String = "",
    @SerializedName("name_en") val nameEn: String? = null,
    val label: String = "",
    @SerializedName("items_count") val itemsCount: Int = 0,
    @SerializedName("net_weight_g") val netWeightG: Double = 0.0,
    @SerializedName("gross_weight_g") val grossWeightG: Double = 0.0,
    @SerializedName("current_holder_name") val currentHolderName: String? = null,
    @SerializedName("scheduled_user_name") val scheduledUserName: String? = null,
    @SerializedName("rotation_status") val rotationStatus: String? = null
)

data class CustodyZoneSummaryResponse(
    val success: Boolean = false,
    val date: String = "",
    val shift: String = "",
    val zones: List<CustodyZoneSummaryItemDto> = emptyList(),
    @SerializedName("unassigned_items_count") val unassignedItemsCount: Int = 0,
    @SerializedName("unassigned_net_weight_g") val unassignedNetWeightG: Double = 0.0
)

data class CustodyZoneJewelryItemDto(
    val id: Int = 0,
    @SerializedName("item_title") val itemTitle: String = "",
    @SerializedName("item_type") val itemType: String? = null,
    @SerializedName("gold_karat") val goldKarat: String = "",
    @SerializedName("net_weight_grams") val netWeightGrams: Double = 0.0,
    @SerializedName("gross_weight_grams") val grossWeightGrams: Double = 0.0,
    @SerializedName("serial_number") val serialNumber: String? = null,
    @SerializedName("rfid_epc") val rfidEpc: String? = null,
    @SerializedName("vault_status") val vaultStatus: String = "",
    @SerializedName("current_location") val currentLocation: String = "",
    @SerializedName("holder_name") val holderName: String? = null
)

data class CustodyZoneItemsResponse(
    val success: Boolean = false,
    @SerializedName("items_count") val itemsCount: Int = 0,
    @SerializedName("net_weight_g") val netWeightG: Double = 0.0,
    @SerializedName("gross_weight_g") val grossWeightG: Double = 0.0,
    val items: List<CustodyZoneJewelryItemDto> = emptyList()
)
