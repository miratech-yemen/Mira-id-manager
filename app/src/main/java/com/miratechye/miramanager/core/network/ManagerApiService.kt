package com.miratechye.miramanager.core.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ManagerApiService {
    @POST("api/v1/auth/login")
    suspend fun login(@Body body: ManagerLoginRequest): Response<ManagerLoginResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(): Response<GenericActionResponse>

    @GET("api/v1/me/permissions")
    suspend fun getMyPermissions(): Response<MePermissionsResponse>

    @GET("api/mira/v2/profile/get")
    suspend fun getOrgProfile(): Response<OrgProfileResponse>

    @GET("api/v1/dashboard/app")
    suspend fun getDashboard(): Response<DashboardResponse>

    @GET("api/v1/gold-rates/current")
    suspend fun getGoldRates(): Response<GoldRatesResponse>

    // ─── Workforce & Approvals ──────────────────────────────────────────────
    @GET("api/v1/workforce/policy")
    suspend fun getWorkforcePolicy(): Response<WorkforcePolicyResponse>

    @POST("api/v1/workforce/policy")
    suspend fun saveWorkforcePolicy(@Body policy: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @GET("api/v1/workforce/leaves")
    suspend fun getWorkforceLeaves(): Response<WorkforceLeavesResponse>

    @POST("api/v1/workforce/leaves/{id}/review")
    suspend fun reviewLeave(
        @Path("id") id: Int,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<GenericActionResponse>

    @POST("api/v1/workforce/grant-extension")
    suspend fun grantExtension(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @POST("api/v1/workforce/cancel-extension")
    suspend fun cancelExtension(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @POST("api/v1/workforce/unbind-device")
    suspend fun unbindDevice(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @POST("api/v1/workforce/user-rule")
    suspend fun saveUserRule(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @GET("api/v1/workforce/logs")
    suspend fun getWorkforceLogs(): Response<WorkforceLogsResponse>

    // ─── Inventory, RFID, Sales, Refunds, Purchases ─────────────────────────
    @GET("api/v1/inventory/expected-catalog")
    suspend fun getExpectedCatalog(@Query("search") search: String? = null): Response<ExpectedCatalogResponse>

    @GET("api/v1/inventory/sessions")
    suspend fun getInventorySessions(): Response<InventorySessionsResponse>

    @POST("api/v1/inventory/sessions/{id}/close")
    suspend fun closeInventorySession(@Path("id") id: Int): Response<GenericActionResponse>

    @GET("api/v1/rfid/tags/stats")
    suspend fun getRfidStats(): Response<RfidTagStatsResponse>

    @GET("api/v1/rfid/gate/monitor")
    suspend fun getGateMonitor(): Response<GateMonitorResponse>

    @GET("api/v1/pos/sales")
    suspend fun getPosSales(): Response<PosSalesResponse>

    @POST("api/v1/pos/refund")
    suspend fun processRefund(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @GET("api/v1/items/pending-encoding")
    suspend fun getPendingEncoding(): Response<PendingEncodingResponse>

    @GET("api/mira/v2/purchases/list")
    suspend fun getPurchasesList(): Response<PurchasesListResponse>
}
