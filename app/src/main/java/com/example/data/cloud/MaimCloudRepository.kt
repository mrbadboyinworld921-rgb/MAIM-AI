package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.MemoryEntity
import com.example.data.local.MindConceptEntity
import com.example.data.local.NoteEntity
import com.example.data.local.TaskEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MaimCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing MAIM Cloud Backend.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .trim('_')
            .take(120)
        return cleaned.ifEmpty { "id_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
    }

    fun observeMindProfile(userId: String): Flow<UserMindProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { it.toObject(UserMindProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeMindConcepts(userId: String): Flow<List<CloudMindConcept>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("users").document(uid).collection("mind_concepts")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(CloudMindConcept::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeEvolutionLogs(userId: String): Flow<List<CloudEvolutionLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val colRef = db.collection("users").document(uid).collection("evolution_logs")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(CloudEvolutionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun upsertMindProfile(
        displayName: String?,
        honorific: String,
        neuralXp: Long,
        evolutionStage: String,
        totalInteractions: Long,
        conceptsLearned: Long,
        mindMode: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeUid = sanitizeDocId(uid)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val safeHonorific = honorific.trim().ifEmpty { "Sir" }.take(40)
            val safeDisplay = displayName?.trim()?.take(120)
            val validStage = evolutionStage.takeIf {
                it in setOf(
                    "STAGE_1_AWAKENING",
                    "STAGE_2_ADAPTIVE",
                    "STAGE_3_COGNITIVE",
                    "STAGE_4_SYNTHETIC",
                    "STAGE_5_JARVIS_PRIME"
                )
            } ?: "STAGE_1_AWAKENING"
            val validMode = mindMode.takeIf {
                it in setOf("AUTONOMOUS_MIND", "HYBRID_CLOUD_BOOST")
            } ?: "AUTONOMOUS_MIND"

            if (existing.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "honorific" to safeHonorific,
                    "neuralXp" to neuralXp.coerceAtLeast(0L),
                    "evolutionStage" to validStage,
                    "totalInteractions" to totalInteractions.coerceAtLeast(0L),
                    "conceptsLearned" to conceptsLearned.coerceAtLeast(0L),
                    "mindMode" to validMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!safeDisplay.isNullOrBlank()) {
                    updatePayload["displayName"] = safeDisplay
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to safeUid,
                    "honorific" to safeHonorific,
                    "neuralXp" to neuralXp.coerceAtLeast(0L),
                    "evolutionStage" to validStage,
                    "totalInteractions" to totalInteractions.coerceAtLeast(0L),
                    "conceptsLearned" to conceptsLearned.coerceAtLeast(0L),
                    "mindMode" to validMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!safeDisplay.isNullOrBlank()) {
                    createPayload["displayName"] = safeDisplay
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMindConcept(concept: MindConceptEntity): Result<Unit> {
        val docId = sanitizeDocId(concept.conceptId)
        var docPath = "users/unauthenticated/mind_concepts/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("mind_concepts").document(docId)
            docPath = docRef.path
            val existing = docRef.get().await()

            val validCategory = concept.category.takeIf {
                it in setOf("USER_FACT", "HABIT_RULE", "WORLD_KNOWLEDGE", "CONVERSATION_SKILL", "CORRECTION")
            } ?: "WORLD_KNOWLEDGE"
            val validLang = concept.language.takeIf { it in setOf("en", "hi", "hinglish") } ?: "en"
            val topic = concept.topic.trim().ifEmpty { "General" }.take(160)
            val triggers = concept.triggerKeywords.trim().ifEmpty { topic.lowercase() }.take(500)
            val knowledge = concept.responseKnowledge.trim().ifEmpty { topic }.take(4000)
            val weight = concept.synapticWeight.toDouble().coerceIn(0.0, 20.0)
            val reinforcements = concept.reinforcementCount.toLong().coerceAtLeast(0L)
            val source = concept.source.trim().ifEmpty { "AUTO_CONVERSATION" }.take(60)
            val actionTag = concept.actionTag?.trim()?.takeIf { it.isNotEmpty() }?.take(300)

            if (existing.exists()) {
                val updateMap = buildMap<String, Any> {
                    put("topic", topic)
                    put("triggerKeywords", triggers)
                    put("responseKnowledge", knowledge)
                    put("category", validCategory)
                    put("language", validLang)
                    put("synapticWeight", weight)
                    put("reinforcementCount", reinforcements)
                    put("source", source)
                    if (actionTag != null) put("actionTag", actionTag)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("topic", topic)
                    put("triggerKeywords", triggers)
                    put("responseKnowledge", knowledge)
                    put("category", validCategory)
                    put("language", validLang)
                    put("synapticWeight", weight)
                    put("reinforcementCount", reinforcements)
                    put("source", source)
                    if (actionTag != null) put("actionTag", actionTag)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMindConcept(conceptId: String): Result<Unit> {
        val docId = sanitizeDocId(conceptId)
        var docPath = "users/unauthenticated/mind_concepts/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("mind_concepts").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logEvolutionEvent(eventTitle: String, deltaXp: Int, stageAtTime: String): Result<Unit> {
        var docPath = "users/unauthenticated/evolution_logs"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("evolution_logs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "eventTitle" to eventTitle.trim().ifEmpty { "Mind Evolution" }.take(300),
                "deltaXp" to deltaXp.coerceIn(0, 1000).toLong(),
                "stageAtTime" to stageAtTime.trim().ifEmpty { "STAGE_1_AWAKENING" }.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncTask(task: TaskEntity): Result<Unit> {
        val docId = "task_${task.id}"
        var docPath = "users/unauthenticated/tasks/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("tasks").document(docId)
            docPath = docRef.path
            val existing = docRef.get().await()
            val safeTitle = task.title.trim().ifEmpty { "Task" }.take(300)
            val safePriority = task.priority.takeIf { it in setOf("HIGH", "NORMAL", "LOW") } ?: "NORMAL"
            val reminder = task.reminderTimeMillis?.takeIf { it >= 0L }

            if (existing.exists()) {
                val updateMap = buildMap<String, Any> {
                    put("title", safeTitle)
                    put("completed", task.isCompleted)
                    put("priority", safePriority)
                    if (reminder != null) put("reminderTimeMillis", reminder)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("title", safeTitle)
                    put("completed", task.isCompleted)
                    put("priority", safePriority)
                    if (reminder != null) put("reminderTimeMillis", reminder)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: Long): Result<Unit> {
        val docId = "task_$taskId"
        var docPath = "users/unauthenticated/tasks/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("tasks").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncNote(note: NoteEntity): Result<Unit> {
        val docId = "note_${note.id}"
        var docPath = "users/unauthenticated/notes/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notes").document(docId)
            docPath = docRef.path
            val existing = docRef.get().await()
            val safeTitle = note.title.trim().ifEmpty { "Note" }.take(200)
            val safeBody = note.body.trim().ifEmpty { safeTitle }.take(8000)

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "body" to safeBody,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "body" to safeBody,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: Long): Result<Unit> {
        val docId = "note_$noteId"
        var docPath = "users/unauthenticated/notes/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notes").document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMemory(memory: MemoryEntity): Result<Unit> {
        val docId = sanitizeDocId("mem_${memory.memoryKey.lowercase()}")
        var docPath = "users/unauthenticated/memories/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("memories").document(docId)
            docPath = docRef.path
            val existing = docRef.get().await()
            val safeKey = memory.memoryKey.trim().ifEmpty { "Preference" }.take(120)
            val safeValue = memory.memoryValue.trim().ifEmpty { "Saved" }.take(1000)

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "memoryKey" to safeKey,
                        "memoryValue" to safeValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "memoryKey" to safeKey,
                        "memoryValue" to safeValue,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
