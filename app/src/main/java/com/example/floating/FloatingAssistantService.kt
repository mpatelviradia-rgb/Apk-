package com.example.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.SmartFlirtApplication
import com.example.data.model.ConversationMode
import com.example.data.model.LanguageOption
import com.example.data.model.SituationTag
import com.example.data.remote.ApiOutcome
import com.example.data.repository.SmartFlirtRepository
import com.example.ui.theme.SmartFlirtTheme
import com.example.util.ClipboardHelper
import com.example.util.ClipboardReadResult
import com.example.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class FloatingAssistantService :
    Service(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    companion object {
        private const val CHANNEL_ID = "smart_flirt_overlay_channel"
        private const val NOTIFICATION_ID = 4102
        const val ACTION_START = "com.example.floating.ACTION_START"
        const val ACTION_STOP = "com.example.floating.ACTION_STOP"
        const val ACTION_EXPAND = "com.example.floating.ACTION_EXPAND"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context, expandImmediately: Boolean = false) {
            val intent = Intent(context, FloatingAssistantService::class.java).apply {
                action = if (expandImmediately) ACTION_EXPAND else ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingAssistantService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private lateinit var windowManager: WindowManager
    private lateinit var repository: SmartFlirtRepository
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var isExpanded by mutableStateOf(false)
    private var savedBubbleX = 36
    private var savedBubbleY = 340
    private var uiState by mutableStateOf(OverlayUiState())
    private var currentSituation = SituationTag.SMART_AUTO

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = (application as SmartFlirtApplication).repository

        createNotificationChannel()
        startForegroundSafely()

        if (!PermissionHelper.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        _isRunning.value = true
        attachOverlayView()
        observeSettings()

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_EXPAND -> toggleExpandedState(true)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        _isRunning.value = false
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Floating Assistant",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Keeps Smart Flirt AI floating bubble available over messaging apps"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingAssistantService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Smart Flirt AI Bubble Active")
            .setContentText("Tap the floating bubble over WhatsApp or Instagram to reply.")
            .setContentIntent(openIntent)
            .addAction(0, "Close Bubble", stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun observeSettings() {
        serviceScope.launch {
            repository.settingsFlow.collectLatest { settings ->
                currentSituation = SituationTag.fromCode(settings.selectedSituation)
                uiState = uiState.copy(
                    selectedLanguage = LanguageOption.fromCode(settings.selectedLanguage),
                    selectedMode = ConversationMode.fromCode(settings.selectedMode),
                    adultAgeConfirmed = settings.adultAgeConfirmed,
                    bubbleAlpha = settings.bubbleAlpha,
                )
                layoutParams?.let { params ->
                    savedBubbleX = settings.bubbleX
                    savedBubbleY = settings.bubbleY
                    if (!isExpanded && (params.x != settings.bubbleX || params.y != settings.bubbleY)) {
                        params.x = settings.bubbleX
                        params.y = settings.bubbleY
                        overlayView?.let { view ->
                            if (view.isAttachedToWindow) {
                                runCatching { windowManager.updateViewLayout(view, params) }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun attachOverlayView() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 36
            y = 340
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingAssistantService)
            setViewTreeViewModelStoreOwner(this@FloatingAssistantService)
            setViewTreeSavedStateRegistryOwner(this@FloatingAssistantService)
            setContent {
                SmartFlirtTheme {
                    if (isExpanded) {
                        FloatingExpandedPanel(
                            state = uiState,
                            onInputChange = { uiState = uiState.copy(inputText = it, statusBanner = null) },
                            onClear = {
                                uiState = uiState.copy(
                                    inputText = "",
                                    generatedReply = "",
                                    statusBanner = null,
                                    isError = false,
                                )
                            },
                            onPasteAndGenerate = { handlePasteAndGenerate() },
                            onCopyReply = { handleCopyReply() },
                            onRegenerate = { triggerGenerate(uiState.inputText) },
                            onSelectLanguage = { lang ->
                                uiState = uiState.copy(selectedLanguage = lang)
                                serviceScope.launch {
                                    repository.updateSettings { it.copy(selectedLanguage = lang.apiCode) }
                                }
                            },
                            onSelectMode = { mode ->
                                uiState = uiState.copy(selectedMode = mode)
                                serviceScope.launch {
                                    repository.updateSettings { it.copy(selectedMode = mode.apiCode) }
                                }
                            },
                            onConfirmAdultAge = {
                                uiState = uiState.copy(adultAgeConfirmed = true)
                                serviceScope.launch {
                                    repository.updateSettings { it.copy(adultAgeConfirmed = true) }
                                }
                            },
                            onAlphaChange = { alpha ->
                                uiState = uiState.copy(bubbleAlpha = alpha)
                                serviceScope.launch { repository.saveBubbleAlpha(alpha) }
                            },
                            onMinimize = { toggleExpandedState(false) },
                            onCloseService = { stopSelf() },
                            onHeaderDrag = { dx, dy -> updateWindowPosition(dx, dy) },
                            onHeaderDragEnd = { persistWindowPosition() },
                        )
                    } else {
                        FloatingBubbleView(
                            alpha = uiState.bubbleAlpha,
                            isAdultMode = uiState.selectedMode == ConversationMode.ADULT_18_PLUS,
                            onTap = { toggleExpandedState(true) },
                            onDrag = { dx, dy -> updateWindowPosition(dx, dy) },
                            onDragEnd = { persistWindowPosition() },
                        )
                    }
                }
            }
        }
        overlayView = composeView
        windowManager.addView(composeView, params)
    }

    private fun toggleExpandedState(expanded: Boolean) {
        isExpanded = expanded
        val params = layoutParams ?: return
        val view = overlayView ?: return
        val metrics = resources.displayMetrics
        if (expanded) {
            savedBubbleX = params.x
            savedBubbleY = params.y
            val cardMaxWidthPx = (356 * metrics.density).roundToInt()
            val maxExpandedX = (metrics.widthPixels - cardMaxWidthPx - 16).coerceAtLeast(0)
            val maxExpandedY = (metrics.heightPixels - (460 * metrics.density).roundToInt()).coerceAtLeast(60)
            params.x = params.x.coerceIn(0, maxExpandedX)
            params.y = params.y.coerceIn(60, maxExpandedY)
            params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            params.x = savedBubbleX
            params.y = savedBubbleY
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        }
        if (view.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(view, params) }
            if (expanded) {
                view.requestFocus()
            }
        }
    }

    private fun updateWindowPosition(dx: Float, dy: Float) {
        val params = layoutParams ?: return
        val view = overlayView ?: return
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - 120).coerceAtLeast(100)
        val maxY = (metrics.heightPixels - 180).coerceAtLeast(100)
        params.x = (params.x + dx.roundToInt()).coerceIn(0, maxX)
        params.y = (params.y + dy.roundToInt()).coerceIn(60, maxY)
        if (view.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun persistWindowPosition() {
        val params = layoutParams ?: return
        serviceScope.launch {
            repository.saveBubblePosition(params.x, params.y)
        }
    }

    private fun handlePasteAndGenerate() {
        if (uiState.isLoading) return
        when (val clip = ClipboardHelper.readPrimaryText(this)) {
            is ClipboardReadResult.Success -> {
                uiState = uiState.copy(
                    inputText = clip.text,
                    statusBanner = null,
                    isError = false,
                )
                triggerGenerate(clip.text)
            }
            ClipboardReadResult.Empty -> {
                uiState = uiState.copy(
                    statusBanner = "Clipboard is empty. Copy a message from WhatsApp or Instagram first.",
                    isError = true,
                )
            }
            ClipboardReadResult.Unavailable -> {
                uiState = uiState.copy(
                    statusBanner = "Tap inside the input field or copy text again to allow paste.",
                    isError = true,
                )
            }
        }
    }

    private fun triggerGenerate(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            uiState = uiState.copy(
                statusBanner = "Enter or paste a message first.",
                isError = true,
            )
            return
        }
        if (uiState.isLoading) return

        serviceScope.launch {
            uiState = uiState.copy(isLoading = true, statusBanner = null, isError = false)
            when (
                val outcome = repository.generateReply(
                    conversationText = trimmed,
                    contextText = "",
                    language = uiState.selectedLanguage,
                    mode = uiState.selectedMode,
                    situation = currentSituation,
                    adultConfirmed = uiState.adultAgeConfirmed,
                )
            ) {
                is ApiOutcome.Success -> {
                    uiState = uiState.copy(
                        isLoading = false,
                        generatedReply = outcome.data.reply,
                        statusBanner = null,
                        isError = false,
                    )
                }
                is ApiOutcome.Error -> {
                    uiState = uiState.copy(
                        isLoading = false,
                        statusBanner = outcome.message,
                        isError = true,
                    )
                }
            }
        }
    }

    private fun handleCopyReply() {
        val reply = uiState.generatedReply
        if (reply.isBlank()) return
        val copied = ClipboardHelper.copyText(this, reply)
        uiState = uiState.copy(
            statusBanner = if (copied) "Copied! Paste and send manually in your chat." else "Could not copy to clipboard.",
            isError = !copied,
        )
    }
}
