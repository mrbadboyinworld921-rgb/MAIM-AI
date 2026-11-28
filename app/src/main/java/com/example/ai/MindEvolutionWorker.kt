package com.example.ai

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.MaimDatabase
import com.example.data.local.SecurityPreferencesRepository
import kotlinx.coroutines.flow.first

private const val TAG = "MindEvolutionWorker"

class MindEvolutionWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val prefsRepo = SecurityPreferencesRepository(applicationContext)
            val prefs = prefsRepo.preferencesFlow.first()
            if (!prefs.autoEvolveEnabled) {
                return Result.success()
            }

            val db = MaimDatabase.getInstance(applicationContext)
            val mind = MaimAutonomousMind(
                conceptDao = db.mindConceptDao(),
                evolutionDao = db.mindEvolutionDao()
            )
            val recentChats = db.chatDao().getRecentMessages(25).reversed()
            val memories = db.memoryDao().getAllMemories()
            val outcome = mind.runSelfEvolutionCycle(
                recentMessages = recentChats,
                memories = memories,
                currentXp = prefs.neuralXp
            )
            prefsRepo.awardEvolutionProgress(
                deltaXp = outcome.deltaXp.toLong(),
                incrementInteraction = false
            )
            Log.i(TAG, "Autonomous Mind evolution cycle completed (+${outcome.deltaXp} XP)")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Background mind evolution failed", e)
            Result.retry()
        }
    }
}
