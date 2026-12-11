package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GenerateReplyRequest(
    @Json(name = "conversation_text") val conversationText: String,
    @Json(name = "context_text") val contextText: String,
    @Json(name = "language") val language: String,
    @Json(name = "mode") val mode: String,
    @Json(name = "adult_confirmed") val adultConfirmed: Boolean,
    @Json(name = "situation") val situation: String,
    @Json(name = "model_id") val modelId: String,
)

@JsonClass(generateAdapter = true)
data class GenerateReplyResponse(
    @Json(name = "reply") val reply: String,
    @Json(name = "model") val model: String,
    @Json(name = "language") val language: String,
    @Json(name = "mode") val mode: String,
)

@JsonClass(generateAdapter = true)
data class HealthCheckResponse(
    @Json(name = "status") val status: String,
    @Json(name = "provider") val provider: String? = null,
    @Json(name = "model_id") val modelId: String? = null,
    @Json(name = "model_available") val modelAvailable: Boolean? = null,
    @Json(name = "available_models") val availableModels: List<String>? = null,
    @Json(name = "detail") val detail: String? = null,
)

@JsonClass(generateAdapter = true)
data class BackendErrorResponse(
    @Json(name = "code") val code: String? = null,
    @Json(name = "detail") val detail: String? = null,
)
