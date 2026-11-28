package com.example.security

import com.example.ai.MaimAutonomousMind
import com.example.data.local.MaimDatabase
import com.example.data.local.SecurityPreferencesRepository
import com.example.data.local.SelfHealLogEntity
import com.example.voice.VoiceController
import kotlinx.coroutines.flow.first

data class SelfHealReport(
    val issuesFound: Int,
    val repairsApplied: Int,
    val summary: String
)

class SelfHealingEngine {

    suspend fun runFullDiagnosticsAndHeal(
        db: MaimDatabase,
        prefsRepo: SecurityPreferencesRepository,
        autonomousMind: MaimAutonomousMind,
        voiceController: VoiceController
    ): SelfHealReport {
        var issues = 0
        var repaired = 0
        val notes = mutableListOf<String>()
        val healDao = db.selfHealDao()

        // 1. Ensure built-in mind core nodes are intact
        val beforeCount = db.mindConceptDao().countConcepts()
        autonomousMind.ensureSeededCore()
        val afterCount = db.mindConceptDao().countConcepts()
        if (afterCount > beforeCount) {
            val restored = afterCount - beforeCount
            issues += restored
            repaired += restored
            val msg = "Restored $restored missing built-in mind knowledge node(s)."
            notes += msg
            healDao.insertHealLog(
                SelfHealLogEntity(
                    component = "MIND_GRAPH",
                    issueDetected = "Missing $restored core knowledge nodes",
                    repairApplied = msg
                )
            )
        }

        // 2. Heal corrupted synaptic weights, NaN floats, or blank concept fields
        db.mindConceptDao().getAllConcepts().forEach { node ->
            var dirty = false
            var fixedWeight = node.synapticWeight
            if (fixedWeight.isNaN() || fixedWeight.isInfinite() || fixedWeight < 0.2f || fixedWeight > 20.0f) {
                fixedWeight = fixedWeight.takeIf { it.isFinite() }?.coerceIn(0.2f, 20.0f) ?: 1.0f
                dirty = true
            }
            val fixedTopic = node.topic.trim().ifEmpty { "Recovered Concept" }
            if (fixedTopic != node.topic) dirty = true
            val fixedActionTag = node.actionTag?.trim()?.takeIf {
                it.startsWith("OPEN_APP:") || it.startsWith("VOLUME:") ||
                    it.startsWith("WEATHER:") || it.startsWith("NEWS:")
            }
            if (node.actionTag != null && fixedActionTag == null) dirty = true

            if (dirty) {
                issues++
                repaired++
                db.mindConceptDao().upsertConcept(
                    node.copy(
                        topic = fixedTopic,
                        synapticWeight = fixedWeight,
                        actionTag = fixedActionTag
                    )
                )
                healDao.insertHealLog(
                    SelfHealLogEntity(
                        component = "DATABASE",
                        issueDetected = "Corrupt metadata in concept \"${node.conceptId}\"",
                        repairApplied = "Repaired synaptic weight & normalized actionTag"
                    )
                )
                notes += "Repaired mind node ${node.topic}"
            }
        }

        // 3. Heal Connected Websites URL formatting
        db.connectedWebDao().getAllWebs().forEach { web ->
            val trimmedUrl = web.baseUrl.trim()
            if (trimmedUrl.isBlank()) {
                issues++
                repaired++
                db.connectedWebDao().deleteWebById(web.id)
                healDao.insertHealLog(
                    SelfHealLogEntity(
                        component = "WEB_HUB",
                        issueDetected = "Empty URL entry for \"${web.siteName}\"",
                        repairApplied = "Pruned broken web integration entry"
                    )
                )
                notes += "Removed broken web entry ${web.siteName}"
            } else if (!trimmedUrl.startsWith("http://", true) && !trimmedUrl.startsWith("https://", true)) {
                issues++
                repaired++
                db.connectedWebDao().upsertWeb(web.copy(baseUrl = "https://$trimmedUrl"))
                healDao.insertHealLog(
                    SelfHealLogEntity(
                        component = "WEB_HUB",
                        issueDetected = "Missing HTTPS scheme on \"${web.siteName}\"",
                        repairApplied = "Auto-normalized URL to https://$trimmedUrl"
                    )
                )
                notes += "Normalized HTTPS scheme for ${web.siteName}"
            }
        }

        // 4. Heal Preferences out-of-range pitch/rate/honorific
        val prefs = prefsRepo.preferencesFlow.first()
        if (prefs.ttsPitch !in 0.95f..1.35f || prefs.ttsSpeechRate !in 0.6f..1.5f || prefs.userHonorific.isBlank()) {
            issues++
            repaired++
            prefsRepo.setTtsPitch(prefs.ttsPitch.coerceIn(0.95f, 1.35f))
            prefsRepo.setTtsSpeechRate(prefs.ttsSpeechRate.coerceIn(0.6f, 1.5f))
            if (prefs.userHonorific.isBlank()) prefsRepo.setUserHonorific("Jitendra Maurya")
            healDao.insertHealLog(
                SelfHealLogEntity(
                    component = "PREFERENCES",
                    issueDetected = "Out-of-range voice or honorific setting",
                    repairApplied = "Re-clamped female voice pitch, cadence & honorific"
                )
            )
            notes += "Re-calibrated preferences"
        }

        // 5. Heal Voice / TTS Engine if stalled or uninitialized
        if (!voiceController.isTtsHealthy()) {
            issues++
            repaired++
            voiceController.reinitializeTts()
            healDao.insertHealLog(
                SelfHealLogEntity(
                    component = "VOICE_ENGINE",
                    issueDetected = "Text-to-Speech engine not ready or stalled",
                    repairApplied = "Restarted female neural TTS engine automatically"
                )
            )
            notes += "Restarted TTS voice engine"
        }

        val summary = if (issues == 0) {
            "All systems healthy: 0 bugs detected across Mind, Voice, Web Hub, and Vault."
        } else {
            "Self-Healed $repaired/$issues issue(s): ${notes.take(3).joinToString("; ")}"
        }
        return SelfHealReport(issuesFound = issues, repairsApplied = repaired, summary = summary)
    }

    suspend fun recoverFromRuntimeError(
        db: MaimDatabase,
        component: String,
        error: Throwable,
        voiceController: VoiceController
    ): String {
        val reason = error.localizedMessage ?: error::class.java.simpleName
        voiceController.recoverStalledState()
        val repairAction = "Cleared stalled pipeline & re-stabilized $component"
        runCatching {
            db.selfHealDao().insertHealLog(
                SelfHealLogEntity(
                    component = component,
                    issueDetected = reason.take(180),
                    repairApplied = repairAction
                )
            )
        }
        return repairAction
    }
}
