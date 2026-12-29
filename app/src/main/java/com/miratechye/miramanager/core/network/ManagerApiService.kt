package com.miratechye.miramanager.core.network

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

interface ManagerApiService {
    // ─── Auth & Profile ──────────────────────────────────────────────────────
    @POST("api/v1/auth/login")
    suspend fun login(@Body req: LoginRequest): Response<LoginResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(): Response<GenericResponse>

    @GET("api/v1/me/permissions")
    suspend fun getMyPermissions(): Response<MePermissionsResponse>

    @GET("api/v1/profile/get")
    suspend fun getOrgProfile(): Response<OrgProfileResponse>

    @POST("api/v1/profile/update")
    suspend fun updateOrgProfile(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    // ─── Dashboard & Rates ───────────────────────────────────────────────────
    @GET("api/v1/dashboard/app")
    suspend fun getDashboardApp(): Response<DashboardAppResponse>

    @GET("api/v1/gold-rates/current")
    suspend fun getGoldRates(): Response<GoldRatesResponse>

    @GET("api/v1/exchange-rates/current")
    suspend fun getExchangeRates(): Response<ExchangeRatesResponse>

    @GET("api/v1/reports/kpis")
    suspend fun getKpis(@QueryMap params: Map<String, String> = emptyMap()): Response<JsonElement>

    // ─── Users, Roles, Branches & Licenses ───────────────────────────────────
    @GET("api/v1/admin/users")
    suspend fun getUsers(@QueryMap params: Map<String, String> = emptyMap()): Response<UsersListResponse>

    @GET("api/v1/admin/roles")
    suspend fun getRoles(): Response<RolesListResponse>

    @GET("api/v1/admin/user-branches")
    suspend fun getUserBranches(): Response<BranchesListResponse>

    @POST("api/v1/admin/users")
    suspend fun createUser(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @POST("api/v1/admin/users/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @POST("api/v1/admin/users/{id}/status")
    suspend fun updateUserStatus(@Path("id") id: Int, @Body payload: Map<String, String>): Response<GenericResponse>

    @DELETE("api/v1/admin/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/admin/users/{id}/reset-password")
    suspend fun resetUserPassword(@Path("id") id: Int, @Body payload: Map<String, String>): Response<GenericResponse>

    @POST("api/v1/admin/users/{id}/force-logout")
    suspend fun forceLogoutUser(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/admin/users/{id}/unbind-device")
    suspend fun unbindUserDevice(@Path("id") id: Int): Response<GenericResponse>

    @GET("api/v1/admin/licenses")
    suspend fun getLicenses(): Response<LicensesListResponse>

    @POST("api/v1/admin/licenses")
    suspend fun createLicense(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @POST("api/v1/admin/licenses/{id}")
    suspend fun updateLicense(@Path("id") id: Int, @Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @POST("api/v1/admin/licenses/{id}/regenerate-key")
    suspend fun regenerateLicenseKey(@Path("id") id: Int): Response<GenericResponse>

    @GET("api/v1/branches")
    suspend fun getBranches(@QueryMap params: Map<String, String> = emptyMap()): Response<BranchesListResponse>

    @POST("api/v1/branches")
    suspend fun createBranch(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @PATCH("api/v1/branches/{id}")
    suspend fun updateBranch(@Path("id") id: Int, @Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    // ─── Workforce & Payroll ─────────────────────────────────────────────────
    @GET("api/v1/workforce/policy")
    suspend fun getWorkforcePolicy(): Response<WorkforcePolicyResponse>

    @POST("api/v1/workforce/policy")
    suspend fun updateWorkforcePolicy(@Body policy: WorkforcePolicyDto): Response<GenericResponse>

    @POST("api/v1/workforce/user-rule")
    suspend fun updateUserWorkforceRule(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/workforce/logs")
    suspend fun getWorkforceLogs(
        @Query("from_date") fromDate: String? = null,
        @Query("to_date") toDate: String? = null
    ): Response<WorkforceLogsResponse>

    @GET("api/v1/workforce/leaves")
    suspend fun getWorkforceLeaves(): Response<WorkforceLeavesResponse>

    @POST("api/v1/workforce/leaves/{id}/review")
    suspend fun reviewWorkforceLeave(
        @Path("id") id: Int,
        @Body payload: Map<String, String>
    ): Response<GenericResponse>

    @POST("api/v1/workforce/grant-extension")
    suspend fun grantWorkforceExtension(@Body payload: Map<String, @JvmSuppressWildcards Any>): Response<GenericResponse>

    @POST("api/v1/workforce/cancel-extension")
    suspend fun cancelWorkforceExtension(@Body payload: Map<String, @JvmSuppressWildcards Any>): Response<GenericResponse>

    @POST("api/v1/workforce/unbind-device")
    suspend fun unbindWorkforceDevice(@Body payload: Map<String, @JvmSuppressWildcards Any>): Response<GenericResponse>

    @GET("api/v1/workforce/payroll/contracts")
    suspend fun getPayrollContracts(): Response<PayrollContractsResponse>

    @POST("api/v1/workforce/payroll/contracts")
    suspend fun savePayrollContract(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/workforce/payroll/adjustments")
    suspend fun getPayrollAdjustments(@Query("period_month") periodMonth: String): Response<PayrollAdjustmentsResponse>

    @POST("api/v1/workforce/payroll/adjustments")
    suspend fun createPayrollAdjustment(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @DELETE("api/v1/workforce/payroll/adjustments/{id}")
    suspend fun deletePayrollAdjustment(@Path("id") id: Int): Response<GenericResponse>

    @GET("api/v1/workforce/payroll/runs")
    suspend fun getPayrollRuns(): Response<PayrollRunsResponse>

    @POST("api/v1/workforce/payroll/runs/generate")
    suspend fun generatePayrollRun(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @POST("api/v1/workforce/payroll/runs/{id}/approve")
    suspend fun approvePayrollRun(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/workforce/payroll/runs/{id}/mark-paid")
    suspend fun markPaidPayrollRun(@Path("id") id: Int): Response<GenericResponse>

    // ─── Accounting, COA, Journal, Vouchers & Currency Swap ──────────────────
    @GET("api/v1/accounting/chart-of-accounts/full")
    suspend fun getChartOfAccountsFull(): Response<ChartOfAccountsFullResponse>

    @POST("api/v1/accounting/chart-of-accounts")
    suspend fun createChartAccount(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @PUT("api/v1/accounting/chart-of-accounts/{id}")
    suspend fun updateChartAccount(@Path("id") id: Int, @Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @DELETE("api/v1/accounting/chart-of-accounts/{id}")
    suspend fun deleteChartAccount(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/accounting/chart-of-accounts/seed-jewelry-standard")
    suspend fun seedJewelryStandardAccounts(): Response<GenericResponse>

    @GET("api/v1/accounting/chart-of-accounts/{id}/ledger")
    suspend fun getAccountLedger(@Path("id") id: Int): Response<JsonElement>

    @GET("api/v1/accounting/journal")
    suspend fun getJournalEntries(@QueryMap params: Map<String, String> = emptyMap()): Response<JournalEntriesResponse>

    @GET("api/v1/accounting/journal/{id}")
    suspend fun getJournalEntry(@Path("id") id: Int): Response<JournalEntryDetailResponse>

    @POST("api/v1/accounting/journal")
    suspend fun createJournalEntry(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @POST("api/v1/accounting/journal/{id}/post")
    suspend fun postJournalEntry(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/accounting/journal/{id}/reverse")
    suspend fun reverseJournalEntry(@Path("id") id: Int, @Body payload: Map<String, String>): Response<GenericResponse>

    @POST("api/v1/accounting/journal/{id}/cancel")
    suspend fun cancelJournalEntry(@Path("id") id: Int, @Body payload: Map<String, String>): Response<GenericResponse>

    @GET("api/v1/vouchers")
    suspend fun getVouchers(): Response<VouchersListResponse>

    @POST("api/v1/vouchers")
    suspend fun createVoucher(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/vouchers/accounts")
    suspend fun getVoucherAccounts(): Response<JsonElement>

    @GET("api/v1/vouchers/parties")
    suspend fun getVoucherParties(): Response<JsonElement>

    @GET("api/v1/accounting/currency-swaps/context")
    suspend fun getCurrencySwapContext(): Response<JsonElement>

    @POST("api/v1/accounting/currency-swaps")
    suspend fun executeCurrencySwap(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    // ─── POS, Sales, Refunds, Inventory, Purchases & Scrap ───────────────────
    @GET("api/v1/pos/sales")
    suspend fun getPosSales(@QueryMap params: Map<String, String> = emptyMap()): Response<SalesListResponse>

    @GET("api/v1/pos/sales/{id}")
    suspend fun getPosSaleDetail(@Path("id") id: Int): Response<JsonElement>

    @GET("api/v1/refunds/find-sale")
    suspend fun findSaleForRefund(@Query("q") query: String): Response<FindSaleForRefundResponse>

    @POST("api/v1/refunds")
    suspend fun processRefund(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/inventory/expected-catalog")
    suspend fun getInventoryCatalog(@QueryMap params: Map<String, String> = emptyMap()): Response<InventoryCatalogResponse>

    @DELETE("api/v1/items/{id}")
    suspend fun deleteItem(@Path("id") id: Int): Response<GenericResponse>

    @GET("api/v1/items/archived")
    suspend fun getArchivedItems(@Query("search") search: String? = null): Response<InventoryCatalogResponse>

    @POST("api/v1/items/{id}/restore")
    suspend fun restoreItem(@Path("id") id: Int): Response<GenericResponse>

    @GET("api/v1/inventory/sessions")
    suspend fun getInventorySessions(): Response<InventorySessionsResponse>

    @POST("api/v1/inventory/sessions/{id}/close")
    suspend fun closeInventorySession(@Path("id") id: Int): Response<GenericResponse>

    @GET("api/v1/purchases/list")
    suspend fun getPurchases(@QueryMap params: Map<String, String> = emptyMap()): Response<PurchasesListResponse>

    @POST("api/v1/scrap/calculate")
    suspend fun calculateScrap(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<ScrapCalculationResponse>

    @POST("api/v1/scrap/purchase")
    suspend fun saveScrapPurchase(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/scrap/summary")
    suspend fun getScrapSummary(@Query("branch_id") branchId: Int? = null): Response<JsonElement>

    // ─── Gates, RFID & Audit Logs ────────────────────────────────────────────
    @GET("api/v1/gates")
    suspend fun getGates(): Response<GatesListResponse>

    @GET("api/v1/gates/stats")
    suspend fun getGatesStats(): Response<JsonElement>

    @POST("api/v1/gates")
    suspend fun createGate(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @PATCH("api/v1/gates/{id}")
    suspend fun updateGate(@Path("id") id: Int, @Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @DELETE("api/v1/gates/{id}")
    suspend fun deleteGate(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/gates/{id}/regenerate-key")
    suspend fun regenerateGateKey(@Path("id") id: Int): Response<GenericResponse>

    @GET("api/v1/rfid/inventory/stats")
    suspend fun getRfidStats(): Response<JsonElement>

    @GET("api/v1/rfid/gate/monitor")
    suspend fun getGateMonitor(): Response<GateMonitorResponse>

    @POST("api/v1/rfid/gate/readers/{deviceId}/command")
    suspend fun sendGateReaderCommand(
        @Path("deviceId") deviceId: String,
        @Body payload: Map<String, @JvmSuppressWildcards Any?>
    ): Response<GenericResponse>

    @GET("api/v1/audit-logs")
    suspend fun getAuditLogs(@QueryMap params: Map<String, String> = emptyMap()): Response<AuditLogsResponse>

    @GET("api/v1/audit-logs/stats")
    suspend fun getAuditStats(): Response<JsonElement>

    // ─── Reports Center (Dynamic Endpoint Runner) ────────────────────────────
    @GET("api/v1/reports/{path}")
    suspend fun getReport(
        @Path(value = "path", encoded = true) reportPath: String,
        @QueryMap params: Map<String, String> = emptyMap()
    ): Response<JsonElement>

    // ─── Settings, Gold Rates, Providers & ERP Integration ───────────────────
    @GET("api/v1/gold-currency/settings")
    suspend fun getGoldCurrencySettings(): Response<JsonElement>

    @GET("api/v1/admin/gold-rates")
    suspend fun getAdminGoldRates(): Response<JsonElement>

    @POST("api/v1/admin/gold-rates")
    suspend fun saveAdminGoldRates(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/admin/exchange-rates")
    suspend fun getAdminExchangeRates(): Response<JsonElement>

    @POST("api/v1/admin/exchange-rates")
    suspend fun saveAdminExchangeRates(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/admin/making-charges")
    suspend fun getMakingCharges(): Response<JsonElement>

    @POST("api/v1/admin/making-charges")
    suspend fun saveMakingCharges(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/admin/profit-margins")
    suspend fun getProfitMargins(): Response<JsonElement>

    @POST("api/v1/admin/profit-margins")
    suspend fun saveProfitMargins(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @GET("api/v1/gold/providers/active")
    suspend fun getGoldProviders(): Response<GoldProvidersResponse>

    @POST("api/v1/gold/providers")
    suspend fun createGoldProvider(@Body payload: Map<String, @JvmSuppressWildcards Any?>): Response<GenericResponse>

    @POST("api/v1/gold/providers/{id}/test")
    suspend fun testGoldProvider(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/gold/providers/activate")
    suspend fun activateGoldProvider(@Body payload: Map<String, Int>): Response<GenericResponse>

    @POST("api/v1/gold/price/fetch")
    suspend fun fetchGoldPriceNow(@Body payload: Map<String, @JvmSuppressWildcards Any?> = emptyMap()): Response<GenericResponse>

    @GET("api/v1/settings/erp-integration")
    suspend fun getErpIntegration(): Response<ErpIntegrationStatusResponse>

    @GET("api/v1/settings/erp-integration/stats")
    suspend fun getErpStats(): Response<JsonElement>

    @GET("api/v1/settings/erp-integration/logs")
    suspend fun getErpLogs(): Response<ErpLogsResponse>

    @POST("api/v1/settings/erp-integration/test")
    suspend fun testErpConnection(): Response<GenericResponse>

    @POST("api/v1/settings/erp-integration/logs/{id}/retry")
    suspend fun retryErpLog(@Path("id") id: Int): Response<GenericResponse>

    @POST("api/v1/settings/erp-integration/logs/bulk-retry")
    suspend fun bulkRetryErpLogs(): Response<GenericResponse>

    @POST("api/v1/settings/erp-integration/reconcile")
    suspend fun reconcileErp(): Response<GenericResponse>

    // ─── Compatibility Aliases ───────────────────────────────────────────────
    @POST("api/v1/workforce/policy")
    suspend fun saveWorkforcePolicy(@Body policy: WorkforcePolicyDto): Response<GenericResponse>

    @POST("api/v1/workforce/leaves/{id}/review")
    suspend fun reviewLeave(@Path("id") id: Int, @Body payload: Map<String, String>): Response<GenericResponse>

    @POST("api/v1/workforce/grant-extension")
    suspend fun grantExtension(@Body payload: Map<String, @JvmSuppressWildcards Any>): Response<GenericResponse>

    @POST("api/v1/workforce/cancel-extension")
    suspend fun cancelExtension(@Body payload: Map<String, @JvmSuppressWildcards Any>): Response<GenericResponse>

    @POST("api/v1/workforce/unbind-device")
    suspend fun unbindDevice(@Body payload: Map<String, @JvmSuppressWildcards Any>): Response<GenericResponse>

    @GET("api/v1/inventory/expected-catalog")
    suspend fun getExpectedCatalog(@Query("search") search: String? = null): Response<InventoryCatalogResponse>

    @GET("api/v1/items/pending-encoding")
    suspend fun getPendingEncoding(): Response<InventoryCatalogResponse>

    @GET("api/v1/purchases/list")
    suspend fun getPurchasesList(): Response<PurchasesListResponse>

    // ─── Custody Rotation & Oversight (v1.1.0) ───────────────────────────────
    @GET("api/v1/custody-rotation")
    suspend fun getCustodyRotation(
        @Query("date") date: String,
        @Query("shift") shift: String
    ): Response<CustodyRotationResponse>

    @POST("api/v1/custody-rotation/auto-generate")
    suspend fun autoGenerateRotation(
        @Body payload: Map<String, @JvmSuppressWildcards Any>
    ): Response<GenericResponse>

    @POST("api/v1/custody-rotation/assign")
    suspend fun assignRotation(
        @Body payload: Map<String, @JvmSuppressWildcards Any>
    ): Response<GenericResponse>

    @GET("api/v1/custody-monitor")
    suspend fun getCustodyMonitor(
        @Query("q") query: String? = null,
        @Query("status") status: String? = null,
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("shift") shift: String? = null
    ): Response<CustodyMonitorResponse>

    @POST("api/v1/transfers/{id}/custody-accept")
    suspend fun custodyAccept(
        @Path("id") id: Int
    ): Response<GenericResponse>

    @POST("api/v1/transfers/{id}/custody-reject")
    suspend fun custodyReject(
        @Path("id") id: Int,
        @Body payload: Map<String, String>
    ): Response<GenericResponse>

    @GET("api/v1/custody-zones")
    suspend fun getCustodyZones(
        @Query("include_inactive") includeInactive: Int = 1
    ): Response<CustodyZonesListResponse>

    @GET("api/v1/custody-zones/summary")
    suspend fun getCustodyZonesSummary(
        @Query("date") date: String? = null,
        @Query("shift") shift: String? = null
    ): Response<CustodyZoneSummaryResponse>

    @GET("api/v1/custody-zones/{id}/items")
    suspend fun getCustodyZoneItems(
        @Path("id") id: Int
    ): Response<CustodyZoneItemsResponse>

    @POST("api/v1/custody-zones")
    suspend fun createCustodyZone(
        @Body payload: CustodyZoneUpsertRequest
    ): Response<CustodyZoneWriteResponse>

    @PUT("api/v1/custody-zones/{id}")
    suspend fun updateCustodyZone(
        @Path("id") id: Int,
        @Body payload: CustodyZoneUpsertRequest
    ): Response<CustodyZoneWriteResponse>

    @DELETE("api/v1/custody-zones/{id}")
    suspend fun deleteCustodyZone(
        @Path("id") id: Int
    ): Response<GenericResponse>
}
