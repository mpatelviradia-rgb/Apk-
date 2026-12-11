package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.AppDao
import com.example.data.local.ReplyHistoryEntity
import com.example.data.local.SecureKeyStore
import com.example.data.local.SettingsEntity
import com.example.data.model.ConversationMode
import com.example.data.model.LanguageOption
import com.example.data.model.SituationTag
import com.example.data.remote.AgnesBackendClient
import com.example.data.remote.AgnesDirectClient
import com.example.data.remote.ApiOutcome
import com.example.data.remote.GenerateReplyRequest
import com.example.data.remote.GenerateReplyResponse
import com.example.data.remote.HealthCheckResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex

class SmartFlirtRepository(
    private val context: Context,
    private val appDao: AppDao,
    private val secureKeyStore: SecureKeyStore,
    private val backendClient: AgnesBackendClient,
    private val directClient: AgnesDirectClient,
) {
    private val requestMutex = Mutex()

    val settingsFlow: Flow<SettingsEntity> = appDao.observeSettings().map { it ?: SettingsEntity() }
    val historyFlow: Flow<List<ReplyHistoryEntity>> = appDao.observeHistory()

    fun hasAgnesApiKey(): Boolean = secureKeyStore.hasApiKey()

    fun getMaskedAgnesKey(): String = secureKeyStore.getMaskedPreview()

    fun saveAgnesApiKey(key: String) {
        secureKeyStore.saveApiKey(key)
    }

    fun clearAgnesApiKey() {
        secureKeyStore.clearApiKey()
    }

    suspend fun getSettings(): SettingsEntity {
        return appDao.getSettingsOnce() ?: SettingsEntity().also { appDao.upsertSettings(it) }
    }

    suspend fun updateSettings(transform: (SettingsEntity) -> SettingsEntity): SettingsEntity {
        val current = getSettings()
        val updated = transform(current)
        appDao.upsertSettings(updated)
        return updated
    }

    suspend fun saveBubblePosition(x: Int, y: Int) {
        updateSettings { it.copy(bubbleX = x, bubbleY = y) }
    }

    suspend fun saveBubbleAlpha(alpha: Float) {
        updateSettings { it.copy(bubbleAlpha = alpha.coerceIn(0.35f, 1.0f)) }
    }

    suspend fun deleteHistoryItem(id: Long) {
        appDao.deleteHistoryById(id)
    }

    suspend fun clearHistory() {
        appDao.clearHistory()
    }

    suspend fun verifyModelAvailability(
        useDirectApi: Boolean,
        backendUrl: String,
        modelId: String,
        overrideApiKey: String? = null,
    ): ApiOutcome<HealthCheckResponse> {
        if (!isNetworkAvailable()) {
            return ApiOutcome.Error("No internet connection available.", errorCode = "no_network")
        }
        return if (useDirectApi) {
            val keyToUse = overrideApiKey?.trim()?.takeIf { it.isNotEmpty() } ?: secureKeyStore.getApiKey()
            directClient.verifyModelAvailability(keyToUse, modelId)
        } else {
            backendClient.verifyHealth(backendUrl, modelId)
        }
    }

    suspend fun generateReply(
        conversationText: String,
        contextText: String,
        language: LanguageOption,
        mode: ConversationMode,
        situation: SituationTag,
        adultConfirmed: Boolean,
    ): ApiOutcome<GenerateReplyResponse> {
        val trimmedInput = conversationText.trim()
        if (trimmedInput.isEmpty()) {
            return ApiOutcome.Error(
                message = "Please enter or paste a conversation message first.",
                errorCode = "empty_input",
            )
        }
        if (mode == ConversationMode.ADULT_18_PLUS && !adultConfirmed) {
            return ApiOutcome.Error(
                message = "Please confirm you are 18+ before using Adult Mode.",
                errorCode = "age_confirmation_required",
            )
        }
        if (!isNetworkAvailable()) {
            return ApiOutcome.Error(
                message = "No active internet connection. Connect to Wi-Fi or mobile data and retry.",
                errorCode = "no_network",
            )
        }
        if (!requestMutex.tryLock()) {
            return ApiOutcome.Error(
                message = "Reply generation is already in progress.",
                errorCode = "duplicate_request",
            )
        }
        try {
            val settings = getSettings()
            val selectedModel = settings.modelId.ifBlank { SettingsEntity.DEFAULT_MODEL_ID }
            val result = if (settings.useDirectAgnesApi) {
                directClient.generateReply(
                    apiKey = secureKeyStore.getApiKey(),
                    modelId = selectedModel,
                    conversationText = trimmedInput,
                    contextText = contextText.trim(),
                    language = language,
                    mode = mode,
                    situation = situation,
                )
            } else {
                backendClient.generateReply(
                    baseUrl = settings.backendBaseUrl,
                    request = GenerateReplyRequest(
                        conversationText = trimmedInput,
                        contextText = contextText.trim(),
                        language = language.apiCode,
                        mode = mode.apiCode,
                        adultConfirmed = adultConfirmed,
                        situation = situation.promptValue,
                        modelId = selectedModel,
                    ),
                )
            }

            if (result is ApiOutcome.Success) {
                appDao.insertHistory(
                    ReplyHistoryEntity(
                        inputMessage = trimmedInput,
                        contextMessage = contextText.trim(),
                        generatedReply = result.data.reply,
                        language = language.apiCode,
                        mode = mode.apiCode,
                        situation = situation.code,
                        modelUsed = result.data.model,
                    ),
                )
            }
            return result
        } finally {
            requestMutex.unlock()
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
