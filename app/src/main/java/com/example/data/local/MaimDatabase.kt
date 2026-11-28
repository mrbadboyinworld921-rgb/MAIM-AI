package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        TaskEntity::class,
        NoteEntity::class,
        MemoryEntity::class,
        MindConceptEntity::class,
        MindEvolutionLogEntity::class,
        ConnectedAppEntity::class,
        ConnectedWebEntity::class,
        SecurityEventEntity::class,
        SelfHealLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MaimDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun taskDao(): TaskDao
    abstract fun noteDao(): NoteDao
    abstract fun memoryDao(): MemoryDao
    abstract fun mindConceptDao(): MindConceptDao
    abstract fun mindEvolutionDao(): MindEvolutionDao
    abstract fun connectedAppDao(): ConnectedAppDao
    abstract fun connectedWebDao(): ConnectedWebDao
    abstract fun securityEventDao(): SecurityEventDao
    abstract fun selfHealDao(): SelfHealDao

    companion object {
        @Volatile
        private var INSTANCE: MaimDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS mind_concepts (
                        conceptId TEXT NOT NULL PRIMARY KEY,
                        topic TEXT NOT NULL,
                        triggerKeywords TEXT NOT NULL,
                        responseKnowledge TEXT NOT NULL,
                        category TEXT NOT NULL,
                        language TEXT NOT NULL,
                        synapticWeight REAL NOT NULL,
                        reinforcementCount INTEGER NOT NULL,
                        source TEXT NOT NULL,
                        actionTag TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS mind_evolution_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        eventTitle TEXT NOT NULL,
                        deltaXp INTEGER NOT NULL,
                        stageAtTime TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS connected_apps (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        aliasName TEXT NOT NULL,
                        packageName TEXT NOT NULL,
                        customActionNote TEXT NOT NULL,
                        addedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS connected_webs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        siteName TEXT NOT NULL,
                        baseUrl TEXT NOT NULL,
                        taskMode TEXT NOT NULL,
                        instructions TEXT NOT NULL,
                        addedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS security_events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        threatType TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        actionTaken TEXT NOT NULL,
                        severity TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS self_heal_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        component TEXT NOT NULL,
                        issueDetected TEXT NOT NULL,
                        repairApplied TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): MaimDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MaimDatabase::class.java,
                    "maim_local_vault.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
