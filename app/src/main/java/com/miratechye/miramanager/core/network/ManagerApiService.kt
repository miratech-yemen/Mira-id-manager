package com.miratechye.miramanager.core.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ManagerApiService {
    @POST("auth/login")
    suspend fun login(@Body body: ManagerLoginRequest): Response<ManagerLoginResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<GenericActionResponse>

    @GET("me/permissions")
    suspend fun getMyPermissions(): Response<MePermissionsResponse>

    @GET("org-profile")
    suspend fun getOrgProfile(): Response<OrgProfileResponse>

    @GET("dashboard/app")
    suspend fun getDashboard(): Response<DashboardResponse>

    @GET("workforce/policy")
    suspend fun getWorkforcePolicy(): Response<WorkforcePolicyResponse>

    @POST("workforce/policy")
    suspend fun saveWorkforcePolicy(@Body policy: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @GET("workforce/leaves")
    suspend fun getWorkforceLeaves(): Response<WorkforceLeavesResponse>

    @POST("workforce/leaves/{id}/review")
    suspend fun reviewLeave(
        @Path("id") id: Int,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<GenericActionResponse>

    @POST("workforce/grant-extension")
    suspend fun grantExtension(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @POST("workforce/cancel-extension")
    suspend fun cancelExtension(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @POST("workforce/unbind-device")
    suspend fun unbindDevice(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @POST("workforce/user-rule")
    suspend fun saveUserRule(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GenericActionResponse>

    @GET("workforce/logs")
    suspend fun getWorkforceLogs(): Response<WorkforceLogsResponse>
}
