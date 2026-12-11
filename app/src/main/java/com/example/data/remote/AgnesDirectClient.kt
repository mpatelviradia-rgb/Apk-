package com.example.data.remote

import com.example.data.model.ConversationMode
import com.example.data.model.LanguageOption
import com.example.data.model.SituationTag
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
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
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AgnesChatMessage(
    @Json(name = "role") val role: String,
    @Json(name = "content") val content: String,
)

@JsonClass(generateAdapter = true)
data class AgnesChatRequest(
    @Json(name = "model") val model: String,
    @Json(name = "n") val n: Int = 1,
    @Json(name = "temperature") val temperature: Double = 0.75,
    @Json(name = "max_tokens") val maxTokens: Int = 180,
    @Json(name = "messages") val messages: List<AgnesChatMessage>,
)

@JsonClass(generateAdapter = true)
data class AgnesChoice(
    @Json(name = "index") val index: Int? = null,
    @Json(name = "message") val message: AgnesChatMessage? = null,
)

@JsonClass(generateAdapter = true)
data class AgnesChatResponse(
    @Json(name = "model") val model: String? = null,
    @Json(name = "choices") val choices: List<AgnesChoice>? = null,
)

@JsonClass(generateAdapter = true)
data class AgnesModelInfo(
    @Json(name = "id") val id: String,
)

@JsonClass(generateAdapter = true)
data class AgnesModelsResponse(
    @Json(name = "data") val data: List<AgnesModelInfo>? = null,
)

@JsonClass(generateAdapter = true)
data class AgnesApiErrorEnvelope(
    @Json(name = "error") val error: AgnesApiErrorDetail? = null,
    @Json(name = "detail") val detail: String? = null,
)

@JsonClass(generateAdapter = true)
data class AgnesApiErrorDetail(
    @Json(name = "message") val message: String? = null,
)

interface AgnesDirectService {
    @POST("chat/completions")
    suspend fun chatCompletions(
        @Header("Authorization") bearerAuth: String,
        @Body request: AgnesChatRequest,
    ): Response<AgnesChatResponse>

    @GET("models")
    suspend fun listModels(
        @Header("Authorization") bearerAuth: String,
    ): Response<AgnesModelsResponse>
}

class AgnesDirectClient {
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

    private val api: AgnesDirectService = Retrofit.Builder()
        .baseUrl(AGNES_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AgnesDirectService::class.java)

    private val errorAdapter = moshi.adapter(AgnesApiErrorEnvelope::class.java)

    suspend fun generateReply(
        apiKey: String,
        modelId: String,
        conversationText: String,
        contextText: String,
        language: LanguageOption,
        mode: ConversationMode,
        situation: SituationTag,
    ): ApiOutcome<GenerateReplyResponse> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext ApiOutcome.Error(
                message = "Agnes AI API key is missing. Open Settings to add your Agnes AI key.",
                errorCode = "missing_api_key",
            )
        }
        val selectedModel = modelId.trim().ifBlank { "agnes-3.0-flash" }
        val userPrompt = AgnesPromptBuilder.buildUserPrompt(
            conversationText = conversationText,
            contextText = contextText,
            language = language,
            mode = mode,
            situation = situation,
        )
        val request = AgnesChatRequest(
            model = selectedModel,
            n = 1,
            temperature = 0.75,
            maxTokens = 180,
            messages = listOf(
                AgnesChatMessage(role = "system", content = AgnesPromptBuilder.MASTER_SYSTEM_PROMPT),
                AgnesChatMessage(role = "user", content = userPrompt),
            ),
        )
        try {
            val response = api.chatCompletions("Bearer $cleanKey", request)
            if (response.isSuccessful) {
                val body = response.body()
                val rawReply = body?.choices?.firstOrNull()?.message?.content.orEmpty().trim()
                if (rawReply.isBlank()) {
                    ApiOutcome.Error("Agnes AI returned an empty reply.", response.code(), "empty_reply")
                } else {
                    ApiOutcome.Success(
                        GenerateReplyResponse(
                            reply = normalizeSingleReply(rawReply),
                            model = body?.model ?: selectedModel,
                            language = language.apiCode,
                            mode = mode.apiCode,
                        ),
                    )
                }
            } else {
                parseAgnesHttpError(response.code(), response.errorBody()?.string())
            }
        } catch (_: SocketTimeoutException) {
            ApiOutcome.Error("Agnes AI request timed out. Please try again.", errorCode = "timeout")
        } catch (_: IOException) {
            ApiOutcome.Error("Could not connect to Agnes AI. Check your internet connection.", errorCode = "connection_error")
        } catch (e: Exception) {
            ApiOutcome.Error("Unexpected Agnes AI response: ${e.localizedMessage ?: "Malformed JSON"}", errorCode = "json_error")
        }
    }

    suspend fun verifyModelAvailability(
        apiKey: String,
        modelId: String,
    ): ApiOutcome<HealthCheckResponse> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext ApiOutcome.Error(
                message = "Enter your Agnes AI API key first to verify the model.",
                errorCode = "missing_api_key",
            )
        }
        val targetModel = modelId.trim().ifBlank { "agnes-3.0-flash" }
        try {
            val response = api.listModels("Bearer $cleanKey")
            if (response.isSuccessful) {
                val models = response.body()?.data?.map { it.id }.orEmpty()
                val available = if (models.isNotEmpty()) models.contains(targetModel) else true
                ApiOutcome.Success(
                    HealthCheckResponse(
                        status = "ok",
                        provider = "agnes-ai",
                        modelId = targetModel,
                        modelAvailable = available,
                        availableModels = models,
                    ),
                )
            } else {
                parseAgnesHttpError(response.code(), response.errorBody()?.string())
            }
        } catch (_: SocketTimeoutException) {
            ApiOutcome.Error("Timed out connecting to Agnes AI.", errorCode = "timeout")
        } catch (_: IOException) {
            ApiOutcome.Error("Network error contacting Agnes AI.", errorCode = "connection_error")
        } catch (e: Exception) {
            ApiOutcome.Error("Failed to parse Agnes AI response: ${e.localizedMessage}", errorCode = "json_error")
        }
    }

    private fun parseAgnesHttpError(statusCode: Int, rawError: String?): ApiOutcome.Error {
        val parsed = try {
            if (!rawError.isNullOrBlank()) errorAdapter.fromJson(rawError) else null
        } catch (_: Exception) {
            null
        }
        val detail = parsed?.error?.message?.takeIf { it.isNotBlank() }
            ?: parsed?.detail?.takeIf { it.isNotBlank() }
        val fallback = when (statusCode) {
            401 -> "Invalid Agnes AI API key (401 Unauthorized). Check your key in Settings."
            403 -> "Agnes AI access forbidden for this key or model (403)."
            429 -> "Agnes AI rate limit reached (429). Wait a moment and retry."
            in 500..599 -> "Agnes AI server error ($statusCode). Try again shortly."
            else -> "Agnes AI request failed with HTTP $statusCode."
        }
        return ApiOutcome.Error(
            message = detail ?: fallback,
            statusCode = statusCode,
            errorCode = "http_$statusCode",
        )
    }

    private fun normalizeSingleReply(raw: String): String {
        var text = raw.trim().trim('"', '\'')
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size > 1) {
            val cleaned = lines.first().replace(Regex("^(Option\\s*\\d+|Reply\\s*\\d+|[-*\\d.)]+)\\s*", RegexOption.IGNORE_CASE), "").trim()
            text = cleaned.ifEmpty { lines.first() }
        }
        val hasEmoji = text.any { ch ->
            val type = Character.getType(ch)
            type == Character.SURROGATE.toInt() || type == Character.OTHER_SYMBOL.toInt()
        }
        return if (hasEmoji) text else "$text 😊"
    }

    companion object {
        const val AGNES_BASE_URL = "https://apihub.agnes-ai.com/v1/"
    }
}
