package com.miratechye.miramanager.core.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class ManagerApiClient(initialBaseUrl: String = "https://jewelry.ibreg.org") {
    @Volatile
    private var baseUrl: String = normalizeRootUrl(initialBaseUrl)

    @Volatile
    private var token: String = ""

    @Volatile
    private var branchId: Int? = null

    @Volatile
    var onUnauthorized: (() -> Unit)? = null

    private val unauthorizedDispatched = AtomicBoolean(false)

    @Volatile
    var api: ManagerApiService = buildService(baseUrl)
        private set

    fun updateCredentials(newBaseUrl: String, newToken: String, selectedBranchId: Int? = null) {
        val norm = normalizeRootUrl(newBaseUrl)
        token = newToken.trim()
        branchId = selectedBranchId
        if (token.isNotBlank()) {
            unauthorizedDispatched.set(false)
        }
        if (norm != baseUrl) {
            baseUrl = norm
            api = buildService(baseUrl)
        }
    }

    private fun normalizeRootUrl(raw: String): String {
        var trimmed = raw.trim().trimEnd('/')
        if (trimmed.endsWith("/api/v1")) trimmed = trimmed.removeSuffix("/api/v1")
        if (trimmed.endsWith("/api/mira/v2")) trimmed = trimmed.removeSuffix("/api/mira/v2")
        return "$trimmed/"
    }

    private fun buildService(url: String): ManagerApiService {
        val authAndIdempotencyInterceptor = Interceptor { chain ->
            val orig = chain.request()
            val builder = orig.newBuilder()
                .header("Accept", "application/json")
                .header("X-Client-App", "mira-id-manager")

            if (token.isNotBlank()) {
                builder.header("Authorization", "Bearer $token")
            }
            branchId?.let { b ->
                builder.header("X-Branch-Id", b.toString())
            }
            if (orig.method in listOf("POST", "PUT", "PATCH", "DELETE") && orig.header("X-Idempotency-Key") == null) {
                builder.header("X-Idempotency-Key", UUID.randomUUID().toString())
            }

            val response = chain.proceed(builder.build())
            val path = orig.url.encodedPath
            if (response.code == 401 && token.isNotBlank() && !path.contains("login")) {
                if (unauthorizedDispatched.compareAndSet(false, true)) {
                    onUnauthorized?.invoke()
                }
            }
            response
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authAndIdempotencyInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        return Retrofit.Builder()
            .baseUrl(url)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ManagerApiService::class.java)
    }
}
