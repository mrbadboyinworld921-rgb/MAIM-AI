package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserMindProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val honorific: String = "Sir",
    val neuralXp: Long = 0L,
    val evolutionStage: String = "STAGE_1_AWAKENING",
    val totalInteractions: Long = 0L,
    val conceptsLearned: Long = 0L,
    val mindMode: String = "AUTONOMOUS_MIND",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMindConcept(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val triggerKeywords: String = "",
    val responseKnowledge: String = "",
    val category: String = "WORLD_KNOWLEDGE",
    val language: String = "en",
    val synapticWeight: Double = 1.0,
    val reinforcementCount: Long = 1L,
    val source: String = "AUTO_CONVERSATION",
    val actionTag: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val completed: Boolean = false,
    val priority: String = "NORMAL",
    val reminderTimeMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memoryKey: String = "",
    val memoryValue: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudEvolutionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventTitle: String = "",
    val deltaXp: Long = 0L,
    val stageAtTime: String = "STAGE_1_AWAKENING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
