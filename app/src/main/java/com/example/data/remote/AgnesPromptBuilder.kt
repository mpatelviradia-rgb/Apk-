package com.example.data.remote

import com.example.data.model.ConversationMode
import com.example.data.model.LanguageOption
import com.example.data.model.SituationTag

object AgnesPromptBuilder {
    const val MASTER_SYSTEM_PROMPT =
        "You are Smart Flirt AI, a highly intelligent Indian conversation assistant.\n" +
            "Your job is to analyze the supplied conversation and produce exactly ONE excellent reply.\n" +
            "Automatically understand the selected language:\n" +
            "Hindi, Gujarati, Hinglish, Gujglish or English.\n" +
            "Understand context, tone, emotions, humour, romantic interest and personal boundaries.\n" +
            "Generate a natural human-like response that feels appropriate for WhatsApp and Instagram.\n" +
            "Every reply must contain at least one suitable emoji.\n" +
            "Keep replies short, confident, interesting, respectful and situation-based.\n" +
            "In relationship mode, help users build genuine mutual attraction, trust and emotional connection.\n" +
            "In 18+ mode, support only consenting adults and generate respectful mature romantic communication.\n" +
            "Never manipulate, pressure, threaten or guilt anyone.\n" +
            "If the other person is uncomfortable or says NO, respect their decision.\n" +
            "Return only ONE final reply in the requested language.\n" +
            "Do not include explanations, multiple options, headings or analysis."

    private fun languageInstruction(language: LanguageOption): String = when (language) {
        LanguageOption.AUTO ->
            "Language: AUTO. Detect the exact language and script of the supplied conversation:\n" +
                "- If Devanagari Hindi -> reply in Pure Hindi (शुद्ध हिंदी, Devanagari script).\n" +
                "- If Gujarati script -> reply in Pure Gujarati (શુદ્ધ ગુજરાતી, Gujarati script).\n" +
                "- If Hindi written in English/Roman letters -> reply in Hinglish.\n" +
                "- If Gujarati written in English/Roman letters -> reply in Gujglish.\n" +
                "- Otherwise -> reply in natural conversational English.\n" +
                "Never mix Hindi and Gujarati randomly."
        LanguageOption.HINDI ->
            "Language: Pure Hindi (शुद्ध हिंदी). Write strictly in Devanagari Hindi script. Do not mix Gujarati or English."
        LanguageOption.GUJARATI ->
            "Language: Pure Gujarati (શુદ્ધ ગુજરાતી). Write strictly in Gujarati script. Do not mix Hindi or English."
        LanguageOption.HINGLISH ->
            "Language: Hinglish (Hindi + English in Roman script). Sound natural, warm, and modern. Do not mix Gujarati."
        LanguageOption.GUJGLISH ->
            "Language: Gujglish (Gujarati + English in Roman script). Sound natural, warm, and authentic. Do not mix Hindi."
        LanguageOption.ENGLISH ->
            "Language: Natural conversational English. Warm, confident, concise, WhatsApp/Instagram style."
    }

    private fun modeInstruction(mode: ConversationMode): String = when (mode) {
        ConversationMode.NORMAL ->
            "Mode: NORMAL (Relationship Mode). Cover first messages, friendship, playful flirting, " +
                "romantic compliments, humour, making conversations engaging, building trust, asking on a date, " +
                "expressing feelings, or relationship talks. Optimize for genuine mutual connection without manipulation or unrealistic promises."
        ConversationMode.ADULT_18_PLUS ->
            "Mode: 18+ CONSENTING ADULTS ONLY. Support respectful mature romantic flirting, intimate conversation, " +
                "discussing physical attraction, expressing sexual interest respectfully, checking boundaries, and asking " +
                "about mutual comfort. Never assume consent, never pressure, and if the person declines or expresses discomfort, " +
                "reply with complete respect and grace."
    }

    fun buildUserPrompt(
        conversationText: String,
        contextText: String,
        language: LanguageOption,
        mode: ConversationMode,
        situation: SituationTag,
    ): String {
        val parts = mutableListOf(
            languageInstruction(language),
            modeInstruction(mode),
            "Analyze the supplied message and context silently for: emotional tone, interest level, " +
                "romantic signals, humour, whether she is busy, uncomfortable, declining, or setting a boundary.",
        )
        if (situation.promptValue.isNotBlank()) {
            parts.add("Conversation stage/goal: ${situation.promptValue}")
        }
        if (contextText.isNotBlank()) {
            parts.add("Previous conversation context:\n${contextText.trim()}")
        }
        parts.add("Latest message to reply to:\n${conversationText.trim()}")
        parts.add("Output ONLY the single best reply with at least one suitable emoji.")
        return parts.joinToString("\n\n")
    }
}
