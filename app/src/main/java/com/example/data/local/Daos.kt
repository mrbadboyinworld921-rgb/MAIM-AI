package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, createdAt DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 ORDER BY createdAt DESC")
    suspend fun getPendingTasks(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    suspend fun getAllMemories(): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE LOWER(memoryKey) = LOWER(:key) LIMIT 1")
    suspend fun findByKey(key: String): MemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(memory: MemoryEntity): Long

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)
}

@Dao
interface MindConceptDao {
    @Query("SELECT * FROM mind_concepts ORDER BY synapticWeight DESC, updatedAt DESC")
    fun observeConcepts(): Flow<List<MindConceptEntity>>

    @Query("SELECT * FROM mind_concepts ORDER BY synapticWeight DESC, updatedAt DESC")
    suspend fun getAllConcepts(): List<MindConceptEntity>

    @Query("SELECT * FROM mind_concepts WHERE conceptId = :id LIMIT 1")
    suspend fun findById(id: String): MindConceptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConcept(concept: MindConceptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(concepts: List<MindConceptEntity>)

    @Query("DELETE FROM mind_concepts WHERE conceptId = :id")
    suspend fun deleteConceptById(id: String)

    @Query("SELECT COUNT(*) FROM mind_concepts")
    suspend fun countConcepts(): Int
}

@Dao
interface MindEvolutionDao {
    @Query("SELECT * FROM mind_evolution_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeLogs(): Flow<List<MindEvolutionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: MindEvolutionLogEntity): Long
}

@Dao
interface ConnectedAppDao {
    @Query("SELECT * FROM connected_apps ORDER BY addedAt DESC")
    fun observeApps(): Flow<List<ConnectedAppEntity>>

    @Query("SELECT * FROM connected_apps ORDER BY addedAt DESC")
    suspend fun getAllApps(): List<ConnectedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApp(app: ConnectedAppEntity): Long

    @Query("DELETE FROM connected_apps WHERE id = :id")
    suspend fun deleteAppById(id: Long)
}

@Dao
interface ConnectedWebDao {
    @Query("SELECT * FROM connected_webs ORDER BY addedAt DESC")
    fun observeWebs(): Flow<List<ConnectedWebEntity>>

    @Query("SELECT * FROM connected_webs ORDER BY addedAt DESC")
    suspend fun getAllWebs(): List<ConnectedWebEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeb(web: ConnectedWebEntity): Long

    @Query("DELETE FROM connected_webs WHERE id = :id")
    suspend fun deleteWebById(id: Long)
}

@Dao
interface SecurityEventDao {
    @Query("SELECT * FROM security_events ORDER BY timestamp DESC LIMIT 40")
    fun observeEvents(): Flow<List<SecurityEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: SecurityEventEntity): Long

    @Query("DELETE FROM security_events")
    suspend fun clearAll()
}

@Dao
interface SelfHealDao {
    @Query("SELECT * FROM self_heal_logs ORDER BY timestamp DESC LIMIT 40")
    fun observeHealLogs(): Flow<List<SelfHealLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealLog(log: SelfHealLogEntity): Long
}
