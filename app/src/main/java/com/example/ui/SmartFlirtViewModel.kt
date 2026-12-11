package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartFlirtApplication
import com.example.data.local.ReplyHistoryEntity
import com.example.data.local.SettingsEntity
import com.example.data.model.ConversationMode
import com.example.data.model.LanguageOption
import com.example.data.model.SituationTag
import com.example.data.remote.ApiOutcome
import com.example.data.repository.SmartFlirtRepository
import com.example.floating.FloatingAssistantService
import com.example.util.ClipboardHelper
import com.example.util.ClipboardReadResult
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class ModelHealthState {
    data object Idle : ModelHealthState()
    data object Checking : ModelHealthState()
    data class Healthy(
        val modelId: String,
        val modelAvailable: Boolean,
        val availableModels: List<String>,
    ) : ModelHealthState()
    data class Unhealthy(val message: String) : ModelHealthState()
}

data class MainUiState(
    val conversationText: String = "",
    val contextText: String = "",
    val generatedReply: String = "",
    val selectedLanguage: LanguageOption = LanguageOption.AUTO,
    val selectedMode: ConversationMode = ConversationMode.NORMAL,
    val selectedSituation: SituationTag = SituationTag.SMART_AUTO,
    val adultAgeConfirmed: Boolean = false,
    val showAgeDialog: Boolean = false,
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false,
    val backendBaseUrl: String = SettingsEntity.DEFAULT_BACKEND_URL,
    val modelId: String = SettingsEntity.DEFAULT_MODEL_ID,
    val useDirectAgnesApi: Boolean = true,
    val hasAgnesApiKey: Boolean = false,
    val maskedAgnesKey: String = "",
    val keyFeedbackMessage: String? = null,
    val keyFeedbackIsError: Boolean = false,
    val bubbleAlpha: Float = 0.92f,
    val overlayGranted: Boolean = false,
    val notificationsGranted: Boolean = true,
    val healthState: ModelHealthState = ModelHealthState.Idle,
)

class SmartFlirtViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SmartFlirtRepository =
        (application as SmartFlirtApplication).repository

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val isFloatingRunning: StateFlow<Boolean> = FloatingAssistantService.isRunning

    val historyList: StateFlow<List<ReplyHistoryEntity>> = repository.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    init {
        viewModelScope.launch {
            repository.settingsFlow.collectLatest { settings ->
                _uiState.update { state ->
                    state.copy(
                        selectedLanguage = LanguageOption.fromCode(settings.selectedLanguage),
                        selectedMode = ConversationMode.fromCode(settings.selectedMode),
                        selectedSituation = SituationTag.fromCode(settings.selectedSituation),
                        adultAgeConfirmed = settings.adultAgeConfirmed,
                        backendBaseUrl = settings.backendBaseUrl,
                        modelId = settings.modelId,
                        useDirectAgnesApi = settings.useDirectAgnesApi,
                        hasAgnesApiKey = repository.hasAgnesApiKey(),
                        maskedAgnesKey = repository.getMaskedAgnesKey(),
                        bubbleAlpha = settings.bubbleAlpha,
                    )
                }
            }
        }
        refreshPermissionStatus()
        refreshKeyStatus()
    }

    fun refreshKeyStatus() {
        _uiState.update {
            it.copy(
                hasAgnesApiKey = repository.hasAgnesApiKey(),
                maskedAgnesKey = repository.getMaskedAgnesKey(),
            )
        }
    }

    fun refreshPermissionStatus() {
        val context = getApplication<Application>()
        _uiState.update {
            it.copy(
                overlayGranted = PermissionHelper.canDrawOverlays(context),
                notificationsGranted = PermissionHelper.hasNotificationPermission(context),
            )
        }
    }

    fun onConversationTextChange(text: String) {
        _uiState.update { it.copy(conversationText = text, bannerMessage = null) }
    }

    fun onContextTextChange(text: String) {
        _uiState.update { it.copy(contextText = text, bannerMessage = null) }
    }

    fun onClear() {
        _uiState.update {
            it.copy(
                conversationText = "",
                contextText = "",
                generatedReply = "",
                bannerMessage = null,
                isBannerError = false,
            )
        }
    }

    fun onPasteAndGenerate(context: Context) {
        if (_uiState.value.isLoading) return
        when (val clip = ClipboardHelper.readPrimaryText(context)) {
            is ClipboardReadResult.Success -> {
                _uiState.update {
                    it.copy(
                        conversationText = clip.text,
                        bannerMessage = null,
                        isBannerError = false,
                    )
                }
                generateReplyInternal(clip.text)
            }
            ClipboardReadResult.Empty -> {
                _uiState.update {
                    it.copy(
                        bannerMessage = "Clipboard is empty. Copy a message from WhatsApp or Instagram first.",
                        isBannerError = true,
                    )
                }
            }
            ClipboardReadResult.Unavailable -> {
                _uiState.update {
                    it.copy(
                        bannerMessage = "Clipboard access unavailable. Paste manually or tap inside the field first.",
                        isBannerError = true,
                    )
                }
            }
        }
    }

    fun onRegenerate() {
        val currentText = _uiState.value.conversationText
        if (currentText.isBlank()) {
            _uiState.update {
                it.copy(
                    bannerMessage = "Enter or paste a conversation message first.",
                    isBannerError = true,
                )
            }
            return
        }
        generateReplyInternal(currentText)
    }

    private fun generateReplyInternal(text: String) {
        val snapshot = _uiState.value
        if (snapshot.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    bannerMessage = null,
                    isBannerError = false,
                )
            }
            when (
                val result = repository.generateReply(
                    conversationText = text,
                    contextText = snapshot.contextText,
                    language = snapshot.selectedLanguage,
                    mode = snapshot.selectedMode,
                    situation = snapshot.selectedSituation,
                    adultConfirmed = snapshot.adultAgeConfirmed,
                )
            ) {
                is ApiOutcome.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generatedReply = result.data.reply,
                            bannerMessage = "Generated via ${result.data.model}",
                            isBannerError = false,
                        )
                    }
                }
                is ApiOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = result.message,
                            isBannerError = true,
                        )
                    }
                }
            }
        }
    }

    fun onCopyReply(context: Context, text: String = _uiState.value.generatedReply) {
        if (text.isBlank()) return
        val ok = ClipboardHelper.copyText(context, text)
        _uiState.update {
            it.copy(
                bannerMessage = if (ok) "Copied reply! Paste and send manually in your chat." else "Failed to copy reply.",
                isBannerError = !ok,
            )
        }
    }

    fun onSelectLanguage(language: LanguageOption) {
        _uiState.update { it.copy(selectedLanguage = language) }
        viewModelScope.launch {
            repository.updateSettings { it.copy(selectedLanguage = language.apiCode) }
        }
    }

    fun onSelectSituation(situation: SituationTag) {
        _uiState.update { it.copy(selectedSituation = situation) }
        viewModelScope.launch {
            repository.updateSettings { it.copy(selectedSituation = situation.code) }
        }
    }

    fun onSelectMode(mode: ConversationMode) {
        if (mode == ConversationMode.ADULT_18_PLUS && !_uiState.value.adultAgeConfirmed) {
            _uiState.update { it.copy(showAgeDialog = true) }
            return
        }
        _uiState.update { it.copy(selectedMode = mode, showAgeDialog = false) }
        viewModelScope.launch {
            repository.updateSettings { it.copy(selectedMode = mode.apiCode) }
        }
    }

    fun onDismissAgeDialog() {
        _uiState.update { it.copy(showAgeDialog = false) }
    }

    fun onConfirmAdultAge() {
        _uiState.update {
            it.copy(
                adultAgeConfirmed = true,
                selectedMode = ConversationMode.ADULT_18_PLUS,
                showAgeDialog = false,
            )
        }
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    adultAgeConfirmed = true,
                    selectedMode = ConversationMode.ADULT_18_PLUS.apiCode,
                )
            }
        }
    }

    fun onResetAdultConfirmation() {
        _uiState.update {
            it.copy(
                adultAgeConfirmed = false,
                selectedMode = ConversationMode.NORMAL,
            )
        }
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    adultAgeConfirmed = false,
                    selectedMode = ConversationMode.NORMAL.apiCode,
                )
            }
        }
    }

    fun onBubbleAlphaChange(alpha: Float) {
        _uiState.update { it.copy(bubbleAlpha = alpha) }
        viewModelScope.launch { repository.saveBubbleAlpha(alpha) }
    }

    fun onResetBubblePosition() {
        viewModelScope.launch {
            repository.saveBubblePosition(36, 340)
            _uiState.update {
                it.copy(
                    bannerMessage = "Floating bubble position reset to top-left.",
                    isBannerError = false,
                )
            }
        }
    }

    fun onSetConnectionMode(useDirect: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(useDirectAgnesApi = useDirect) }
            _uiState.update {
                it.copy(
                    useDirectAgnesApi = useDirect,
                    healthState = ModelHealthState.Idle,
                    keyFeedbackMessage = null,
                )
            }
        }
    }

    fun onSaveAgnesApiKey(rawKey: String, modelId: String) {
        val cleanKey = rawKey.trim()
        if (cleanKey.isEmpty()) {
            _uiState.update {
                it.copy(
                    keyFeedbackMessage = "Please enter a valid Agnes.ai API key.",
                    keyFeedbackIsError = true,
                )
            }
            return
        }
        val cleanModel = modelId.trim().ifBlank { SettingsEntity.DEFAULT_MODEL_ID }
        repository.saveAgnesApiKey(cleanKey)
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(useDirectAgnesApi = true, modelId = cleanModel)
            }
            _uiState.update {
                it.copy(
                    useDirectAgnesApi = true,
                    modelId = cleanModel,
                    hasAgnesApiKey = repository.hasAgnesApiKey(),
                    maskedAgnesKey = repository.getMaskedAgnesKey(),
                    keyFeedbackMessage = "Agnes.ai key saved securely on device.",
                    keyFeedbackIsError = false,
                    healthState = ModelHealthState.Idle,
                )
            }
        }
    }

    fun onClearAgnesApiKey() {
        repository.clearAgnesApiKey()
        _uiState.update {
            it.copy(
                hasAgnesApiKey = false,
                maskedAgnesKey = "",
                keyFeedbackMessage = "Saved Agnes.ai key removed from device.",
                keyFeedbackIsError = false,
                healthState = ModelHealthState.Idle,
            )
        }
    }

    fun onSaveBackendConfig(url: String, modelId: String) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanModel = modelId.trim().ifBlank { SettingsEntity.DEFAULT_MODEL_ID }
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            _uiState.update {
                it.copy(
                    keyFeedbackMessage = "Backend URL must start with http:// or https://",
                    keyFeedbackIsError = true,
                )
            }
            return
        }
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(backendBaseUrl = cleanUrl, modelId = cleanModel)
            }
            _uiState.update {
                it.copy(
                    backendBaseUrl = cleanUrl,
                    modelId = cleanModel,
                    keyFeedbackMessage = "Backend configuration saved.",
                    keyFeedbackIsError = false,
                )
            }
        }
    }

    fun onVerifyModelAvailability(url: String, modelId: String, overrideKey: String? = null) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanModel = modelId.trim().ifBlank { SettingsEntity.DEFAULT_MODEL_ID }
        val useDirect = _uiState.value.useDirectAgnesApi
        viewModelScope.launch {
            _uiState.update { it.copy(healthState = ModelHealthState.Checking) }
            when (val res = repository.verifyModelAvailability(useDirect, cleanUrl, cleanModel, overrideKey)) {
                is ApiOutcome.Success -> {
                    val data = res.data
                    _uiState.update {
                        it.copy(
                            healthState = ModelHealthState.Healthy(
                                modelId = data.modelId ?: cleanModel,
                                modelAvailable = data.modelAvailable ?: true,
                                availableModels = data.availableModels.orEmpty(),
                            ),
                        )
                    }
                }
                is ApiOutcome.Error -> {
                    _uiState.update {
                        it.copy(healthState = ModelHealthState.Unhealthy(res.message))
                    }
                }
            }
        }
    }

    fun onDeleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun onClearAllHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun onToggleFloatingService(context: Context): Boolean {
        refreshPermissionStatus()
        if (!PermissionHelper.canDrawOverlays(context)) {
            _uiState.update {
                it.copy(
                    bannerMessage = "Grant 'Display over other apps' permission to start the floating bubble.",
                    isBannerError = true,
                )
            }
            return false
        }
        if (isFloatingRunning.value) {
            FloatingAssistantService.stop(context)
        } else {
            FloatingAssistantService.start(context)
        }
        return true
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}
