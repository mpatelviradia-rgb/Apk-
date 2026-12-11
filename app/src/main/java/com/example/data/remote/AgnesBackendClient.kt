package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

interface AgnesBackendApi {
    @POST
    suspend fun generateReply(
        @Url fullUrl: String,
        @Body request: GenerateReplyRequest,
    ): Response<GenerateReplyResponse>

    @GET
    suspend fun checkHealth(
        @Url fullUrl: String,
        @Query("model_id") modelId: String,
    ): Response<HealthCheckResponse>
}

sealed class ApiOutcome<out T> {
    data class Success<T>(val data: T) : ApiOutcome<T>()
    data class Error(
        val message: String,
        val statusCode: Int? = null,
        val errorCode: String = "unknown",
    ) : ApiOutcome<Nothing>()
}

class AgnesBackendClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
            },
        )
        .build()

    private val api: AgnesBackendApi = Retrofit.Builder()
        .baseUrl("https://localhost/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AgnesBackendApi::class.java)

    private val errorAdapter = moshi.adapter(BackendErrorResponse::class.java)

    suspend fun generateReply(
        baseUrl: String,
        request: GenerateReplyRequest,
    ): ApiOutcome<GenerateReplyResponse> = withContext(Dispatchers.IO) {
        val endpoint = normalizeUrl(baseUrl, "api/v1/generate-reply/")
            ?: return@withContext ApiOutcome.Error(
                message = "Invalid Django backend URL. Use http://10.0.2.2:8000 or an https:// server.",
                errorCode = "invalid_url",
            )
        try {
            val response = api.generateReply(endpoint, request)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.reply.isNotBlank()) {
                    ApiOutcome.Success(body)
                } else {
                    ApiOutcome.Error("Agnes AI returned an empty reply.", response.code(), "empty_reply")
                }
            } else {
                parseHttpError(response.code(), response.errorBody()?.string())
            }
        } catch (_: SocketTimeoutException) {
            ApiOutcome.Error(
                message = "Network timeout contacting backend. Please try again.",
                errorCode = "timeout",
            )
        } catch (_: IOException) {
            ApiOutcome.Error(
                message = "Cannot reach Django backend at $baseUrl. Check server & internet connection.",
                errorCode = "connection_error",
            )
        } catch (e: Exception) {
            ApiOutcome.Error(
                message = "Unexpected response error: ${e.localizedMessage ?: "Malformed JSON"}",
                errorCode = "json_error",
            )
        }
    }

    suspend fun verifyHealth(
        baseUrl: String,
        modelId: String,
    ): ApiOutcome<HealthCheckResponse> = withContext(Dispatchers.IO) {
        val endpoint = normalizeUrl(baseUrl, "api/v1/health/")
            ?: return@withContext ApiOutcome.Error(
                message = "Invalid Django backend URL.",
                errorCode = "invalid_url",
            )
        try {
            val response = api.checkHealth(endpoint, modelId)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiOutcome.Success(body)
                } else {
                    ApiOutcome.Error("Empty health response from backend.", response.code(), "empty_body")
                }
            } else {
                parseHttpError(response.code(), response.errorBody()?.string())
            }
        } catch (_: SocketTimeoutException) {
            ApiOutcome.Error("Backend health check timed out.", errorCode = "timeout")
        } catch (_: IOException) {
            ApiOutcome.Error(
                "Could not connect to Django backend at $baseUrl. Start django_backend or update URL in Settings.",
                errorCode = "connection_error",
            )
        } catch (e: Exception) {
            ApiOutcome.Error("Failed to parse health response: ${e.localizedMessage}", errorCode = "json_error")
        }
    }

    private fun parseHttpError(statusCode: Int, rawError: String?): ApiOutcome.Error {
        val parsed = try {
            if (!rawError.isNullOrBlank()) errorAdapter.fromJson(rawError) else null
        } catch (_: Exception) {
            null
        }
        val detail = parsed?.detail?.takeIf { it.isNotBlank() }
        val fallback = when (statusCode) {
            400 -> "Invalid input. Check conversation text or 18+ confirmation."
            401 -> "Invalid Agnes AI API key configured on Django backend (401)."
            403 -> "Agnes AI access forbidden for this API key or model (403)."
            429 -> "Agnes AI rate limit exceeded (429). Wait a few seconds and retry."
            in 500..599 -> "Agnes AI or backend server error ($statusCode). Try again shortly."
            else -> "Request failed with HTTP $statusCode."
        }
        return ApiOutcome.Error(
            message = detail ?: fallback,
            statusCode = statusCode,
            errorCode = parsed?.code ?: "http_$statusCode",
        )
    }

    private fun normalizeUrl(rawBase: String, path: String): String? {
        val trimmed = rawBase.trim().trimEnd('/')
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return null
        }
        return "$trimmed/$path"
    }
}
