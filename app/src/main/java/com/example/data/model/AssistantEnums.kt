package com.example.data.model

enum class LanguageOption(
    val apiCode: String,
    val label: String,
    val nativeSubtitle: String,
    val shortChip: String,
) {
    AUTO("AUTO", "Auto Detect", "Match message language", "AUTO"),
    HINDI("HINDI", "Pure Hindi", "शुद्ध हिंदी", "हिंदी"),
    GUJARATI("GUJARATI", "Pure Gujarati", "શુદ્ધ ગુજરાતી", "ગુજરાતી"),
    HINGLISH("HINGLISH", "Hinglish", "Hindi + English", "Hinglish"),
    GUJGLISH("GUJGLISH", "Gujglish", "Gujarati + English", "Gujglish"),
    ENGLISH("ENGLISH", "English", "Conversational English", "English");

    companion object {
        fun fromCode(code: String): LanguageOption =
            entries.firstOrNull { it.apiCode.equals(code, ignoreCase = true) } ?: AUTO
    }
}

enum class ConversationMode(
    val apiCode: String,
    val label: String,
    val subtitle: String,
) {
    NORMAL("NORMAL", "Relationship", "Genuine charm & connection"),
    ADULT_18_PLUS("ADULT_18_PLUS", "18+ Mode", "Consenting adults only");

    companion object {
        fun fromCode(code: String): ConversationMode =
            entries.firstOrNull { it.apiCode.equals(code, ignoreCase = true) } ?: NORMAL
    }
}

enum class SituationTag(
    val code: String,
    val label: String,
    val promptValue: String,
) {
    SMART_AUTO("SMART_AUTO", "Smart Analysis", ""),
    FIRST_MESSAGE("FIRST_MESSAGE", "First Message", "First message / icebreaker"),
    FLIRTING("FLIRTING", "Playful Flirt", "Playful flirting and romantic warmth"),
    COMPLIMENT("COMPLIMENT", "Compliment", "Thoughtful, genuine compliment"),
    FUNNY("FUNNY", "Funny Reply", "Witty and light-hearted humour"),
    DATE_INVITE("DATE_INVITE", "Ask on Date", "Inviting to meet or go on a date naturally"),
    EXPRESS_FEELINGS("EXPRESS_FEELINGS", "Feelings", "Expressing genuine interest and trust"),
    BOUNDARY("BOUNDARY", "Boundary / Respect", "Respectful check-in or graceful response to decline");

    companion object {
        fun fromCode(code: String): SituationTag =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SMART_AUTO
    }
}
