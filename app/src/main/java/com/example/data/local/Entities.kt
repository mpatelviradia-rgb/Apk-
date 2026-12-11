package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val backendBaseUrl: String = DEFAULT_BACKEND_URL,
    val modelId: String = DEFAULT_MODEL_ID,
    val selectedLanguage: String = "AUTO",
    val selectedMode: String = "NORMAL",
    val selectedSituation: String = "SMART_AUTO",
    val adultAgeConfirmed: Boolean = false,
    val bubbleAlpha: Float = 0.92f,
    val bubbleX: Int = 36,
    val bubbleY: Int = 340,
    val useDirectAgnesApi: Boolean = true,
) {
    companion object {
        const val DEFAULT_BACKEND_URL = "http://10.0.2.2:8000"
        const val DEFAULT_MODEL_ID = "agnes-3.0-flash"
    }
}

@Entity(tableName = "reply_history")
data class ReplyHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inputMessage: String,
    val contextMessage: String,
    val generatedReply: String,
    val language: String,
    val mode: String,
    val situation: String,
    val modelUsed: String,
    val createdAt: Long = System.currentTimeMillis(),
)
