package com.miratechye.miramanager.core.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.UUID
import java.util.concurrent.TimeUnit

class ManagerApiClient(initialBaseUrl: String = "https://jewelry.ibreg.org/api/v1") {
    @Volatile
    private var baseUrl: String = normalizeBaseUrl(initialBaseUrl)

    @Volatile
    private var token: String = ""

    @Volatile
    private var branchId: Int? = null

    @Volatile
    var api: ManagerApiService = buildService(baseUrl)
        private set

    fun updateCredentials(newBaseUrl: String, newToken: String, selectedBranchId: Int? = null) {
        val norm = normalizeBaseUrl(newBaseUrl)
        token = newToken.trim()
        branchId = selectedBranchId
        if (norm != baseUrl) {
            baseUrl = norm
            api = buildService(baseUrl)
        }
    }

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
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
            chain.proceed(builder.build())
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authAndIdempotencyInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(url)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ManagerApiService::class.java)
    }
}
