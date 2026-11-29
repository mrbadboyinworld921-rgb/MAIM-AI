package com.example.ai

import android.net.Uri

enum class CoreState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    CONFIRMATION_PENDING,
    ERROR
}

enum class MindMode(val label: String, val badge: String) {
    AUTONOMOUS_MIND("MAIM Built-in Mind (100% Standalone)", "BUILT-IN MIND"),
    CLAUDE("Claude (Anthropic via Secure Backend)", "CLAUDE")
}

enum class MindEvolutionStage(val title: String, val minXp: Long) {
    STAGE_1_AWAKENING("Stage 1: Awakening", 0L),
    STAGE_2_ADAPTIVE("Stage 2: Adaptive", 120L),
    STAGE_3_COGNITIVE("Stage 3: Cognitive", 350L),
    STAGE_4_SYNTHETIC("Stage 4: Synthetic", 800L),
    STAGE_5_JARVIS_PRIME("Stage 5: JARVIS Prime", 1800L);

    companion object {
        fun fromXp(xp: Long): MindEvolutionStage {
            return entries.lastOrNull { xp >= it.minXp } ?: STAGE_1_AWAKENING
        }
    }
}

data class MindStats(
    val neuralXp: Long = 0L,
    val stage: MindEvolutionStage = MindEvolutionStage.STAGE_1_AWAKENING,
    val nextStageXp: Long = 120L,
    val totalConcepts: Int = 0,
    val totalSynapses: Int = 0,
    val totalInteractions: Long = 0L,
    val cloudSyncedCount: Int = 0
)

enum class LanguageMode(val label: String, val tag: String) {
    AUTO("Auto (EN / HI / Hinglish)", "auto"),
    ENGLISH("English", "en-IN"),
    HINDI("Hindi only (ज़्यादातर हिन्दी)", "hi-IN"),
    HINGLISH("Hinglish", "en-IN")
}

enum class IntentActionType {
    NONE,
    OPEN_APP,
    OPEN_WEBSITE,
    SEARCH_WEB,
    SUMMARIZE_URL,
    GET_WEATHER,
    GET_NEWS,
    SET_ALARM,
    SET_TIMER,
    CREATE_CALENDAR_EVENT,
    CREATE_TASK,
    COMPLETE_TASK,
    DELETE_TASK,
    CREATE_NOTE,
    DELETE_NOTE,
    CREATE_REMINDER,
    ADJUST_VOLUME,
    ADJUST_BRIGHTNESS,
    SAVE_MEMORY,
    DAILY_BRIEFING,
    INSTALL_VOICE_PACK,
    RUN_CONNECTED_WEB,
    RUN_SELF_HEAL
}

enum class MaimSkill(
    val title: String,
    val badge: String,
    val starterPrompt: String,
    val systemAddon: String
) {
    LIVE_NEWS(
        title = "Trending News",
        badge = "LIVE",
        starterPrompt = "Give me today's top trending news headlines briefly",
        systemAddon = "Focus on delivering crisp, factual trending news summaries from the provided live headlines."
    ),
    WEATHER_RADAR(
        title = "Live Weather",
        badge = "REAL-TIME",
        starterPrompt = "What is the current weather in New Delhi?",
        systemAddon = "Report real weather conditions concisely with practical clothing or travel advice."
    ),
    TRANSLATOR(
        title = "Voice Translator",
        badge = "TRENDING",
        starterPrompt = "Act as my live voice translator between Hindi, Hinglish, and English",
        systemAddon = "SKILL ACTIVE - LIVE VOICE TRANSLATOR: Translate whatever the user says smoothly into the target language (default Hindi <-> English) and pronounce it naturally."
    ),
    INTERVIEW_COACH(
        title = "Interview Coach",
        badge = "CAREER",
        starterPrompt = "Let's practice a quick job interview—ask me your first question",
        systemAddon = "SKILL ACTIVE - INTERVIEW & COMMUNICATION COACH: Conduct a realistic, encouraging mock interview one question at a time, give brief actionable feedback on answers, and ask the next question."
    ),
    CODE_COPILOT(
        title = "Code Copilot",
        badge = "DEV",
        starterPrompt = "Code Copilot mode ready—ask me any coding or debugging question",
        systemAddon = "SKILL ACTIVE - CODE COPILOT: Act as an expert software engineering assistant. Analyze provided code and errors, explain root causes, and give complete, idiomatic fixes with focused tests or commands where useful. Use fenced code blocks for code. State assumptions and never claim to edit or run files this app cannot access. Keep voice answers concise, but provide the complete code requested."
    ),
    MESSAGE_DRAFTER(
        title = "Message Drafter",
        badge = "PRODUCTIVITY",
        starterPrompt = "Help me draft a crisp professional message or email",
        systemAddon = "SKILL ACTIVE - SMART MESSAGE & EMAIL DRAFTER: Draft polished, ready-to-send WhatsApp messages, emails, or captions matching the user's requested tone."
    )
}

data class PlannedCommand(
    val action: IntentActionType = IntentActionType.NONE,
    val detectedLanguage: String = "en",
    val targetName: String = "",
    val secondaryValue: String = "",
    val numberPrimary: Int = -1,
    val numberSecondary: Int = -1,
    val requiresConfirmation: Boolean = false
)

sealed interface PendingAction {
    val title: String
    val description: String
    val riskLabel: String

    data class SaveMemory(
        val key: String,
        val value: String,
        override val title: String = "Permission to Remember Preference",
        override val description: String = "MAIM requests permission to store \"$key: $value\" in your local encrypted vault.",
        override val riskLabel: String = "MEMORY WRITE"
    ) : PendingAction

    data class DeleteTask(
        val taskId: Long,
        val taskTitle: String,
        override val title: String = "Confirm Task Deletion",
        override val description: String = "Permanently remove task \"$taskTitle\" from your local vault?",
        override val riskLabel: String = "DESTRUCTIVE"
    ) : PendingAction

    data class DeleteNote(
        val noteId: Long,
        val noteTitle: String,
        override val title: String = "Confirm Note Deletion",
        override val description: String = "Permanently delete note \"$noteTitle\" from your local vault?",
        override val riskLabel: String = "DESTRUCTIVE"
    ) : PendingAction

    data class DeleteDocument(
        val uri: Uri,
        val displayName: String,
        override val title: String = "Confirm File Deletion",
        override val description: String = "Permanently delete \"$displayName\" via Android Storage Access Framework? This cannot be undone.",
        override val riskLabel: String = "FILE SYSTEM"
    ) : PendingAction

    data class GrantSystemBrightness(
        val requestedPercent: Int,
        override val title: String = "System Brightness Permission",
        override val description: String = "Grant MAIM system settings permission to change device-wide screen brightness to $requestedPercent%?",
        override val riskLabel: String = "SYSTEM CONTROL"
    ) : PendingAction

    data class ClearChatHistory(
        override val title: String = "Purge Conversation Log",
        override val description: String = "Clear all stored conversation history from your local vault?",
        override val riskLabel: String = "DESTRUCTIVE"
    ) : PendingAction
}

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isOnline: Boolean = true,
    val networkLabel: String = "ONLINE",
    val mediaVolumePercent: Int = 50,
    val appBrightnessPercent: Int = 75
)
