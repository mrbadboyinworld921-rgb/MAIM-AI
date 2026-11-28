package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user", "maim", "system"
    val text: String,
    val detectedLanguage: String = "en",
    val attachmentLabel: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isCompleted: Boolean = false,
    val priority: String = "NORMAL", // "HIGH", "NORMAL", "LOW"
    val reminderTimeMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memoryKey: String,
    val memoryValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mind_concepts")
data class MindConceptEntity(
    @PrimaryKey val conceptId: String,
    val topic: String,
    val triggerKeywords: String,
    val responseKnowledge: String,
    val category: String, // USER_FACT, HABIT_RULE, WORLD_KNOWLEDGE, CONVERSATION_SKILL, CORRECTION
    val language: String = "en", // en, hi, hinglish
    val synapticWeight: Float = 1.0f,
    val reinforcementCount: Int = 1,
    val source: String = "AUTO_CONVERSATION", // SEED_CORE, AUTO_CONVERSATION, USER_TAUGHT, CORRECTION
    val actionTag: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mind_evolution_logs")
data class MindEvolutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventTitle: String,
    val deltaXp: Int,
    val stageAtTime: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "connected_apps")
data class ConnectedAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val aliasName: String,
    val packageName: String,
    val customActionNote: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "connected_webs")
data class ConnectedWebEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val siteName: String,
    val baseUrl: String,
    val taskMode: String = "AUTO_READ_AND_SAVE", // AUTO_READ_AND_SAVE, CREATE_NOTE, CREATE_TASK, OPEN_BROWSER
    val instructions: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_events")
data class SecurityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val threatType: String, // PIN_BRUTE_FORCE, INJECTION_BLOCKED, UNSAFE_URL_BLOCKED, LOCKDOWN_TRIGGERED
    val summary: String,
    val actionTaken: String,
    val severity: String = "HIGH",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "self_heal_logs")
data class SelfHealLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val component: String, // DATABASE, VOICE_ENGINE, WEB_SANITIZER, PREFERENCES, RUNTIME
    val issueDetected: String,
    val repairApplied: String,
    val timestamp: Long = System.currentTimeMillis()
)
