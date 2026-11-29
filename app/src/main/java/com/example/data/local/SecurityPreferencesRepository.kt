package com.example.data.local

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.LanguageMode
import com.example.ai.MindMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.maimDataStore by preferencesDataStore(name = "maim_security_prefs")

data class AssistantPreferences(
    val hasPinConfigured: Boolean = false,
    val biometricEnabled: Boolean = true,
    val wakeWordEnabled: Boolean = true,
    val continuousConversation: Boolean = true,
    val autoSpeakResponses: Boolean = true,
    val languageMode: LanguageMode = LanguageMode.HINDI,
    val flirtyModeEnabled: Boolean = false,
    val elevenLabsVoiceEnabled: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.12f,
    val userHonorific: String = "Jitendra Maurya",
    val mindMode: MindMode = MindMode.AUTONOMOUS_MIND,
    val autoEvolveEnabled: Boolean = true,
    val strictFirewallEnabled: Boolean = true,
    val autoSelfHealEnabled: Boolean = true,
    val adminAuthorityActive: Boolean = false,
    val ownerPhoneUid: String? = null,
    val neuralXp: Long = 0L,
    val totalInteractions: Long = 0L
)

class SecurityPreferencesRepository(private val context: Context) {

    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_responses")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val FLIRTY_MODE_ENABLED = booleanPreferencesKey("flirty_mode_enabled")
        val ELEVENLABS_VOICE_ENABLED = booleanPreferencesKey("elevenlabs_voice_enabled")
        val TTS_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val USER_HONORIFIC = stringPreferencesKey("user_honorific")
        val MIND_MODE = stringPreferencesKey("mind_mode")
        val AUTO_EVOLVE = booleanPreferencesKey("auto_evolve_enabled")
        val STRICT_FIREWALL = booleanPreferencesKey("strict_firewall_enabled")
        val AUTO_SELF_HEAL = booleanPreferencesKey("auto_self_heal_enabled")
        val ADMIN_AUTHORITY_ACTIVE = booleanPreferencesKey("admin_authority_active")
        val OWNER_PHONE_UID = stringPreferencesKey("owner_phone_uid")
        val NEURAL_XP = longPreferencesKey("neural_xp")
        val TOTAL_INTERACTIONS = longPreferencesKey("total_interactions")
    }

    val preferencesFlow: Flow<AssistantPreferences> = context.maimDataStore.data.map { prefs ->
        val languageName = prefs[Keys.LANGUAGE_MODE] ?: LanguageMode.HINDI.name
        val language = enumValues<LanguageMode>().firstOrNull { it.name == languageName }
            ?: LanguageMode.HINDI

        val mindModeName = prefs[Keys.MIND_MODE] ?: MindMode.AUTONOMOUS_MIND.name
        val mindMode = enumValues<MindMode>().firstOrNull { it.name == mindModeName }
            ?: MindMode.AUTONOMOUS_MIND

        AssistantPreferences(
            hasPinConfigured = !prefs[Keys.PIN_HASH].isNullOrEmpty(),
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: true,
            continuousConversation = prefs[Keys.CONTINUOUS_CONVERSATION] ?: true,
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: true,
            languageMode = language,
            flirtyModeEnabled = prefs[Keys.FLIRTY_MODE_ENABLED] ?: false,
            elevenLabsVoiceEnabled = prefs[Keys.ELEVENLABS_VOICE_ENABLED] ?: true,
            ttsSpeechRate = prefs[Keys.TTS_RATE] ?: 1.0f,
            ttsPitch = prefs[Keys.TTS_PITCH] ?: 1.12f,
            userHonorific = prefs[Keys.USER_HONORIFIC] ?: "Jitendra Maurya",
            mindMode = mindMode,
            autoEvolveEnabled = prefs[Keys.AUTO_EVOLVE] ?: true,
            strictFirewallEnabled = prefs[Keys.STRICT_FIREWALL] ?: true,
            autoSelfHealEnabled = prefs[Keys.AUTO_SELF_HEAL] ?: true,
            adminAuthorityActive = prefs[Keys.ADMIN_AUTHORITY_ACTIVE] ?: false,
            ownerPhoneUid = prefs[Keys.OWNER_PHONE_UID],
            neuralXp = prefs[Keys.NEURAL_XP] ?: 0L,
            totalInteractions = prefs[Keys.TOTAL_INTERACTIONS] ?: 0L
        )
    }

    suspend fun savePin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPin(pin, salt)
        context.maimDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = context.maimDataStore.data.first()
        val storedHash = prefs[Keys.PIN_HASH] ?: return false
        val storedSalt = prefs[Keys.PIN_SALT] ?: return false
        return hashPin(pin, storedSalt) == storedHash
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setContinuousConversation(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.CONTINUOUS_CONVERSATION] = enabled }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.maimDataStore.edit { it[Keys.LANGUAGE_MODE] = mode.name }
    }

    suspend fun setFlirtyModeEnabled(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.FLIRTY_MODE_ENABLED] = enabled }
    }

    suspend fun setElevenLabsVoiceEnabled(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.ELEVENLABS_VOICE_ENABLED] = enabled }
    }

    suspend fun setTtsSpeechRate(rate: Float) {
        context.maimDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setTtsPitch(pitch: Float) {
        context.maimDataStore.edit { it[Keys.TTS_PITCH] = pitch.coerceIn(0.95f, 1.35f) }
    }

    suspend fun setUserHonorific(honorific: String) {
        val cleaned = honorific.trim().ifEmpty { "Jitendra Maurya" }.take(40)
        context.maimDataStore.edit { it[Keys.USER_HONORIFIC] = cleaned }
    }

    suspend fun setMindMode(mode: MindMode) {
        context.maimDataStore.edit { it[Keys.MIND_MODE] = mode.name }
    }

    suspend fun setAutoEvolveEnabled(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.AUTO_EVOLVE] = enabled }
    }

    suspend fun setStrictFirewallEnabled(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.STRICT_FIREWALL] = enabled }
    }

    suspend fun setAutoSelfHealEnabled(enabled: Boolean) {
        context.maimDataStore.edit { it[Keys.AUTO_SELF_HEAL] = enabled }
    }

    suspend fun setAdminAuthorityActive(active: Boolean) {
        context.maimDataStore.edit { it[Keys.ADMIN_AUTHORITY_ACTIVE] = active }
    }

    suspend fun setOwnerPhoneUid(uid: String) {
        require(uid.isNotBlank())
        context.maimDataStore.edit { it[Keys.OWNER_PHONE_UID] = uid }
    }

    suspend fun awardEvolutionProgress(deltaXp: Long, incrementInteraction: Boolean): Long {
        var newXp = 0L
        context.maimDataStore.edit { prefs ->
            val currentXp = prefs[Keys.NEURAL_XP] ?: 0L
            newXp = (currentXp + deltaXp).coerceAtLeast(0L)
            prefs[Keys.NEURAL_XP] = newXp
            if (incrementInteraction) {
                prefs[Keys.TOTAL_INTERACTIONS] = (prefs[Keys.TOTAL_INTERACTIONS] ?: 0L) + 1L
            }
        }
        return newXp
    }

    suspend fun mergeCloudProgress(cloudXp: Long, cloudInteractions: Long) {
        context.maimDataStore.edit { prefs ->
            val localXp = prefs[Keys.NEURAL_XP] ?: 0L
            val localInt = prefs[Keys.TOTAL_INTERACTIONS] ?: 0L
            if (cloudXp > localXp) prefs[Keys.NEURAL_XP] = cloudXp
            if (cloudInteractions > localInt) prefs[Keys.TOTAL_INTERACTIONS] = cloudInteractions
        }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
