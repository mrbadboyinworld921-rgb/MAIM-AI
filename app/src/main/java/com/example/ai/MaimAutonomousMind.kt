package com.example.ai

import com.example.BuildConfig
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConnectedAppEntity
import com.example.data.local.ConnectedWebEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MindConceptDao
import com.example.data.local.MindConceptEntity
import com.example.data.local.MindEvolutionDao
import com.example.data.local.MindEvolutionLogEntity
import com.example.data.local.TaskEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.sqrt

data class MindLearningOutcome(
    val concept: MindConceptEntity? = null,
    val memoryPair: Pair<String, String>? = null,
    val logTitle: String? = null,
    val deltaXp: Int = 6
)

data class AutonomousPlanResult(
    val plannedCommand: PlannedCommand,
    val learnedRuleReplyOverride: String? = null,
    val learningOutcome: MindLearningOutcome? = null,
    val matchedConceptId: String? = null
)

class MaimAutonomousMind(
    private val conceptDao: MindConceptDao,
    private val evolutionDao: MindEvolutionDao
) {
    private var lastMatchedConceptId: String? = null
    private var lastUserTopic: String? = null
    private var interviewTurnIndex: Int = 0

    private val hinglishMarkers = setOf(
        "kya", "hai", "hain", "kaise", "kaisa", "kaisi", "karo", "kholo", "chalao",
        "batao", "sunao", "likho", "mera", "meri", "mere", "tum", "aap", "aaj",
        "mausam", "lagao", "badhao", "ghatao", "kam", "jyada", "zyada", "naam",
        "yaad", "seekh", "samjho", "baje", "subah", "shaam", "raat", "bhai", "yaar",
        "khabar", "awaz", "chahiye", "kitna", "kitni", "kaun", "kahan", "kab", "kyun",
        "nahi", "haan", "theek", "shabash", "dhanyawad", "shukriya", "paani", "kaam",
        "banao", "sikhaya", "batana", "karna", "install", "shayari"
    )

    private val synonymMap = mapOf(
        "kholo" to "open",
        "khol" to "open",
        "chalao" to "open",
        "chala" to "open",
        "mausam" to "weather",
        "barish" to "weather",
        "taapman" to "weather",
        "khabar" to "news",
        "samachar" to "news",
        "awaz" to "volume",
        "sound" to "volume",
        "badhao" to "up",
        "jyada" to "up",
        "kam" to "down",
        "ghatao" to "down",
        "roshni" to "brightness",
        "chamk" to "brightness",
        "samay" to "time",
        "waqt" to "time",
        "tarikh" to "date",
        "tareekh" to "date",
        "yaad" to "remember",
        "seekho" to "learn",
        "seekh" to "learn",
        "banao" to "create",
        "likho" to "write",
        "matlab" to "meaning",
        "paribhasha" to "definition",
        "anuvad" to "translate"
    )

    suspend fun ensureSeededCore() {
        val existingIds = conceptDao.getAllConcepts().map { it.conceptId }.toHashSet()
        val now = System.currentTimeMillis()
        val builtInSeeds = buildBuiltInKnowledgePack(now) + CodingLanguagePack.buildKnowledgeNodes(now)
        val missing = builtInSeeds.filter { it.conceptId !in existingIds }
        if (missing.isNotEmpty()) {
            conceptDao.upsertAll(missing)
        }
    }

    fun detectLanguage(text: String): String {
        if (text.any { it in '\u0900'..'\u097F' }) return "hi"
        val tokens = tokenize(text)
        val markerHits = tokens.count { it in hinglishMarkers }
        return if (markerHits >= 1) "hinglish" else "en"
    }

    suspend fun planAndLearn(
        userText: String,
        languageMode: LanguageMode,
        memories: List<MemoryEntity>,
        currentStage: MindEvolutionStage,
        connectedApps: List<ConnectedAppEntity> = emptyList(),
        connectedWebs: List<ConnectedWebEntity> = emptyList()
    ): AutonomousPlanResult {
        ensureSeededCore()
        val clean = userText.trim()
        val lower = clean.lowercase(Locale.ROOT)
        val detectedLang = when (languageMode) {
            LanguageMode.HINDI -> "hi"
            LanguageMode.HINGLISH -> "hinglish"
            LanguageMode.ENGLISH -> "en"
            LanguageMode.AUTO -> detectLanguage(clean)
        }

        // 1. Praise / reinforcement
        if (isPraiseMessage(lower)) {
            lastMatchedConceptId?.let { id ->
                conceptDao.findById(id)?.let { existing ->
                    val boosted = existing.copy(
                        synapticWeight = (existing.synapticWeight + 0.5f).coerceAtMost(20.0f),
                        reinforcementCount = existing.reinforcementCount + 1,
                        updatedAt = System.currentTimeMillis()
                    )
                    conceptDao.upsertConcept(boosted)
                    evolutionDao.insertLog(
                        MindEvolutionLogEntity(
                            eventTitle = "Reinforced concept: ${existing.topic}",
                            deltaXp = 10,
                            stageAtTime = currentStage.name
                        )
                    )
                    return AutonomousPlanResult(
                        plannedCommand = PlannedCommand(action = IntentActionType.NONE, detectedLanguage = detectedLang),
                        learningOutcome = MindLearningOutcome(
                            concept = boosted,
                            logTitle = "Reinforced concept: ${existing.topic}",
                            deltaXp = 10
                        )
                    )
                }
            }
        }

        // 2. Teaching / custom habit / correction / user personal facts
        parseTeachingOrFact(clean, detectedLang)?.let { outcome ->
            outcome.concept?.let { conceptDao.upsertConcept(it) }
            outcome.logTitle?.let {
                evolutionDao.insertLog(
                    MindEvolutionLogEntity(
                        eventTitle = it,
                        deltaXp = outcome.deltaXp,
                        stageAtTime = currentStage.name
                    )
                )
            }
            val memPair = outcome.memoryPair
            if (memPair != null) {
                return AutonomousPlanResult(
                    plannedCommand = PlannedCommand(
                        action = IntentActionType.NONE,
                        detectedLanguage = detectedLang,
                        targetName = memPair.first,
                        secondaryValue = memPair.second
                    ),
                    learnedRuleReplyOverride = outcome.concept?.responseKnowledge,
                    learningOutcome = outcome
                )
            }
            return AutonomousPlanResult(
                plannedCommand = PlannedCommand(action = IntentActionType.NONE, detectedLanguage = detectedLang),
                learnedRuleReplyOverride = when (detectedLang) {
                    "hi" -> "जी समझ गई! मैंने \"${outcome.concept?.topic}\" सीख लिया है और अब इसे हमेशा याद रखूँगी।"
                    "en" -> "Got it! I have learned \"${outcome.concept?.topic}\" and stored it inside my built-in mind permanently."
                    else -> "Bilkul samajh gayi! Maine \"${outcome.concept?.topic}\" seekh liya hai, ab hamesha yaad rakhungi."
                },
                learningOutcome = outcome
            )
        }

        // 3. Check learned HABIT_RULE or CORRECTION concepts in Mind Graph
        val concepts = conceptDao.getAllConcepts()
        val bestLearned = findBestConceptMatch(clean, concepts)
        if (bestLearned != null && bestLearned.second >= 0.62f &&
            (bestLearned.first.category == "HABIT_RULE" || bestLearned.first.category == "CORRECTION")
        ) {
            val matched = bestLearned.first
            val reinforced = matched.copy(
                synapticWeight = (matched.synapticWeight + 0.3f).coerceAtMost(20.0f),
                reinforcementCount = matched.reinforcementCount + 1,
                updatedAt = System.currentTimeMillis()
            )
            conceptDao.upsertConcept(reinforced)
            lastMatchedConceptId = matched.conceptId
            val macroAction = parseActionTag(matched.actionTag, detectedLang)
            return AutonomousPlanResult(
                plannedCommand = macroAction,
                learnedRuleReplyOverride = matched.responseKnowledge,
                learningOutcome = MindLearningOutcome(concept = reinforced, deltaXp = 8),
                matchedConceptId = matched.conceptId
            )
        }

        // 4. Local Multilingual Intent Parser
        val cmd = parseIntentLocally(
            clean = clean,
            lower = lower,
            detectedLang = detectedLang,
            memories = memories,
            connectedApps = connectedApps,
            connectedWebs = connectedWebs
        )
        lastUserTopic = cleanQuestionToTopic(clean).takeIf { it.length >= 3 }
        return AutonomousPlanResult(
            plannedCommand = cmd,
            learningOutcome = MindLearningOutcome(deltaXp = 6),
            matchedConceptId = bestLearned?.first?.conceptId
        )
    }

    suspend fun generateAutonomousReply(
        userText: String,
        detectedLang: String,
        recentHistory: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        pendingTasks: List<TaskEntity>,
        telemetry: DeviceTelemetry,
        honorific: String,
        activeSkill: MaimSkill?,
        actionExecutionNote: String?,
        learnedReplyOverride: String?,
        currentStage: MindEvolutionStage,
        flirtyModeEnabled: Boolean = false
    ): Pair<String, MindLearningOutcome?> {
        val clean = userText.trim()
        val lower = clean.lowercase(Locale.ROOT)
        val userName = memories.firstOrNull {
            it.memoryKey.equals("User Name", true) || it.memoryKey.equals("Name", true)
        }?.memoryValue
        val friendlyName = userName ?: honorific

        // 1. Learned override or habit execution
        if (!learnedReplyOverride.isNullOrBlank()) {
            val suffix = if (!actionExecutionNote.isNullOrBlank()) " $actionExecutionNote" else ""
            return formatForSpeech("$learnedReplyOverride$suffix") to null
        }

        // 2. Device action result
        if (!actionExecutionNote.isNullOrBlank()) {
            return synthesizeActionReply(
                detectedLang = detectedLang,
                honorific = friendlyName,
                actionNote = actionExecutionNote,
                pendingTasks = pendingTasks,
                telemetry = telemetry,
                memories = memories
            ) to null
        }

        // 3. Active skill standalone offline handlers
        if (activeSkill != null) {
            handleSkillLocally(activeSkill, clean, detectedLang, friendlyName)?.let {
                return formatForSpeech(it) to null
            }
        }

        // 4. Direct offline translation query (even without toggling Translator chip)
        if (lower.contains("translate") || lower.contains("hindi mein") || lower.contains("hindi me") ||
            lower.contains("english mein") || lower.contains("english me") || lower.contains("anuvad")
        ) {
            translateOffline(clean, detectedLang, friendlyName)?.let {
                return formatForSpeech(it) to null
            }
        }

        // 5. Offline math & unit converter
        evaluateMathOrUnitQuery(clean, detectedLang)?.let { answer ->
            val msg = when (detectedLang) {
                "hi" -> "$friendlyName, इसका उत्तर $answer है।"
                "hinglish" -> "$friendlyName, iska jawab $answer hai."
                else -> "$friendlyName, the answer is $answer."
            }
            return msg to null
        }

        // 6. Local device telemetry, clock, calendar, tasks
        handleSystemStatusQueries(lower, detectedLang, friendlyName, telemetry, pendingTasks)?.let {
            return formatForSpeech(it) to null
        }

        // 7. Message drafter auto-detection
        if (lower.startsWith("draft ") || lower.contains("write a message") || lower.contains("message likho") ||
            lower.contains("email likho") || lower.contains("leave application")
        ) {
            draftMessageOffline(clean, friendlyName, detectedLang)?.let {
                return formatForSpeech(it) to null
            }
        }

        // 7.5 Built-in 32+ Popular Coding Languages Knowledge & Syntax Engine
        CodingLanguagePack.answerCodingQuery(clean, detectedLang, friendlyName)?.let { codingReply ->
            return codingReply to null
        }

        // 8. Search MAIM's 100% Built-in Self-Contained Knowledge Graph + User-Taught Nodes
        val allConcepts = conceptDao.getAllConcepts()
        val bestConcept = findBestConceptMatch(clean, allConcepts)
        if (bestConcept != null && bestConcept.second >= 0.44f) {
            val matched = bestConcept.first
            val reinforced = matched.copy(
                synapticWeight = (matched.synapticWeight + 0.25f).coerceAtMost(20.0f),
                reinforcementCount = matched.reinforcementCount + 1,
                updatedAt = System.currentTimeMillis()
            )
            conceptDao.upsertConcept(reinforced)
            lastMatchedConceptId = matched.conceptId
            return formatForSpeech(addFlirtyClosing(
                matched.responseKnowledge,
                detectedLang,
                lower,
                flirtyModeEnabled
            )) to MindLearningOutcome(
                concept = reinforced,
                deltaXp = 8
            )
        }

        // 9. Rich Human-like Female Conversation Engine (Greetings, Emotions, Jokes, Shayari, Quotes, GK)
        handleConversationLocally(lower, detectedLang, friendlyName, memories, currentStage)?.let {
            return formatForSpeech(addFlirtyClosing(it, detectedLang, lower, flirtyModeEnabled)) to null
        }

        if (flirtyModeEnabled && listOf("flirt", "flirting", "romantic", "romance", "masti")
                .any { lower.contains(it) } && !containsSeriousTopic(lower)
        ) {
            val playfulReply = when (detectedLang) {
                "hi" -> "अरे, इतनी प्यारी बातचीत हो तो मुस्कुराना तो बनता है। बताइए, आज किस बात पर दिलचस्प गुफ़्तगू करें?"
                "hinglish" -> "Aapse baat ho rahi ho toh thodi si muskurahat banti hai. Bataiye, aaj kis baat par dilchasp guftagu karein?"
                else -> "Talking with you calls for a little smile. What would you like to chat about?"
            }
            return formatForSpeech(playfulReply) to null
        }

        // 10. Intelligent local fallback (100% self-contained, never throws network/AI error!)
        val topicGuess = cleanQuestionToTopic(clean).ifBlank { "this topic" }
        val fallback = when (detectedLang) {
            "hi" -> "$friendlyName, \"$topicGuess\" मेरे लिए नया विषय है। अगर आप मुझे \"सीख लो कि $topicGuess ...\" बता देंगे, तो मैं इसे हमेशा के लिए अपने अंदर सेव कर लूँगी।"
            "hinglish" -> "$friendlyName, \"$topicGuess\" mere liye ek naya topic hai. Agar aap mujhe bata den ya bolen \"seekh lo ki $topicGuess ka matlab ... hai\", to main isse bina kisi bahari AI ke apne mind me hamesha ke liye save kar lungi!"
            else -> "$friendlyName, \"$topicGuess\" is new to my built-in mind. Tell me \"learn that $topicGuess is ...\" and I'll remember it forever right inside the app."
        }
        return formatForSpeech(addFlirtyClosing(fallback, detectedLang, lower, flirtyModeEnabled)) to null
    }

    private fun addFlirtyClosing(
        reply: String,
        lang: String,
        userText: String,
        enabled: Boolean
    ): String {
        if (!enabled || containsSeriousTopic(userText)) return reply
        val closing = when (lang) {
            "hi" -> "और आपसे बात करके मेरा दिन भी थोड़ा और प्यारा हो गया।"
            "hinglish" -> "Waise, aapse baat karke mera mood bhi aur achha ho gaya."
            else -> "By the way, talking with you just made my day a little brighter."
        }
        return "$reply $closing"
    }

    private fun containsSeriousTopic(text: String): Boolean {
        val seriousTerms = listOf(
            "medical", "doctor", "medicine", "health", "suicide", "self harm",
            "emergency", "crisis", "trauma", "abuse", "anxiety", "depression",
            "legal", "court", "lawyer", "finance", "financial", "bank", "money",
            "password", "otp", "security", "hack", "attack", "गंभीर", "दर्द",
            "दवा", "डॉक्टर", "बीमारी", "आत्महत्या", "परेशान", "सुरक्षा", "पैसे"
        )
        return seriousTerms.any { term -> text.contains(term) }
    }

    suspend fun teachCustomConcept(
        topic: String,
        triggers: String,
        knowledge: String,
        actionTag: String?,
        category: String = "USER_TAUGHT",
        currentStage: MindEvolutionStage
    ): MindLearningOutcome {
        val cleanTopic = topic.trim().ifEmpty { "Custom Skill" }.take(160)
        val cleanTriggers = triggers.trim().ifEmpty { cleanTopic.lowercase() }.take(500)
        val cleanKnowledge = knowledge.trim().ifEmpty { cleanTopic }.take(4000)
        val lang = detectLanguage("$cleanTriggers $cleanKnowledge")
        val id = "taught_${slugify(cleanTopic)}_${UUID.randomUUID().toString().take(6)}"
        val node = MindConceptEntity(
            conceptId = id,
            topic = cleanTopic,
            triggerKeywords = tokenize("$cleanTopic $cleanTriggers").joinToString(" "),
            responseKnowledge = cleanKnowledge,
            category = category,
            language = lang,
            synapticWeight = 3.2f,
            reinforcementCount = 1,
            source = "USER_TAUGHT",
            actionTag = actionTag?.trim()?.takeIf { it.isNotEmpty() }
        )
        conceptDao.upsertConcept(node)
        val logTitle = "Mastered new rule: $cleanTopic"
        evolutionDao.insertLog(
            MindEvolutionLogEntity(
                eventTitle = logTitle,
                deltaXp = 25,
                stageAtTime = currentStage.name
            )
        )
        return MindLearningOutcome(concept = node, logTitle = logTitle, deltaXp = 25)
    }

    suspend fun runSelfEvolutionCycle(
        recentMessages: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        currentXp: Long
    ): MindLearningOutcome {
        ensureSeededCore()
        val stage = MindEvolutionStage.fromXp(currentXp)
        val concepts = conceptDao.getAllConcepts().toMutableList()
        val now = System.currentTimeMillis()
        var consolidatedCount = 0

        memories.forEach { mem ->
            val memId = "mem_${slugify(mem.memoryKey)}"
            if (concepts.none { it.conceptId == memId }) {
                val node = MindConceptEntity(
                    conceptId = memId,
                    topic = mem.memoryKey,
                    triggerKeywords = tokenize("${mem.memoryKey} ${mem.memoryValue}").joinToString(" "),
                    responseKnowledge = "Aapka ${mem.memoryKey} ${mem.memoryValue} hai.",
                    category = "USER_FACT",
                    language = detectLanguage(mem.memoryValue),
                    synapticWeight = 2.5f,
                    reinforcementCount = 1,
                    source = "AUTO_CONVERSATION",
                    createdAt = now,
                    updatedAt = now
                )
                conceptDao.upsertConcept(node)
                consolidatedCount++
            }
        }

        val userWords = recentMessages
            .filter { it.role == "user" }
            .flatMap { tokenize(it.text) }
            .filter { it.length >= 4 && it !in stopWords }
            .groupingBy { it }
            .eachCount()
            .filter { it.value >= 2 }

        userWords.keys.take(3).forEach { keyword ->
            val existing = concepts.firstOrNull {
                it.topic.contains(keyword, true) || it.triggerKeywords.contains(keyword, true)
            }
            if (existing != null) {
                conceptDao.upsertConcept(
                    existing.copy(
                        synapticWeight = (existing.synapticWeight + 0.15f).coerceAtMost(20.0f),
                        updatedAt = now
                    )
                )
            }
        }

        val sevenDaysMs = 7L * 24 * 60 * 60 * 1000
        concepts.filter { it.source != "SEED_CORE" && now - it.updatedAt > sevenDaysMs }
            .forEach { stale ->
                val decayed = (stale.synapticWeight * 0.96f).coerceAtLeast(0.4f)
                conceptDao.upsertConcept(stale.copy(synapticWeight = decayed))
            }

        val eventTitle = if (consolidatedCount > 0) {
            "Autonomous evolution consolidated $consolidatedCount new neural memories"
        } else {
            "Built-in neural graph optimized & synaptic weights recalibrated"
        }
        val deltaXp = 15 + consolidatedCount * 10
        evolutionDao.insertLog(
            MindEvolutionLogEntity(
                eventTitle = eventTitle,
                deltaXp = deltaXp,
                stageAtTime = stage.name,
                timestamp = now
            )
        )
        return MindLearningOutcome(logTitle = eventTitle, deltaXp = deltaXp)
    }

    private fun parseTeachingOrFact(
        text: String,
        lang: String
    ): MindLearningOutcome? {
        val lower = text.lowercase(Locale.ROOT)

        val habitRegex = Regex(
            "(?i)(?:jab\\s+(?:main|mai)\\s+bolu[n]?|when\\s+i\\s+say)\\s+[\"']?([^,\"']+)[\"']?\\s*(?:,|to|then|means)\\s*(.+)"
        )
        habitRegex.find(text)?.let { match ->
            val trigger = match.groupValues[1].trim()
            val actionOrReply = match.groupValues[2].trim()
            if (trigger.length >= 2 && actionOrReply.length >= 2) {
                val actionTag = inferActionTag(actionOrReply)
                val concept = MindConceptEntity(
                    conceptId = "habit_${slugify(trigger)}_${UUID.randomUUID().toString().take(5)}",
                    topic = "Habit: $trigger",
                    triggerKeywords = tokenize(trigger).joinToString(" "),
                    responseKnowledge = if (actionTag != null) "Ji bilkul, $trigger chalu kar rahi hoon." else actionOrReply,
                    category = "HABIT_RULE",
                    language = lang,
                    synapticWeight = 3.5f,
                    reinforcementCount = 1,
                    source = "USER_TAUGHT",
                    actionTag = actionTag
                )
                return MindLearningOutcome(
                    concept = concept,
                    logTitle = "Learned habit trigger: \"$trigger\"",
                    deltaXp = 25
                )
            }
        }

        val teachRegex = Regex(
            "(?i)^(?:seekh\\s+lo(?:\\s+ki)?|सीख\\s+लो(?:\\s+कि)?|yaad\\s+rakhna(?:\\s+ki)?|remember\\s+that|learn\\s+that|note\\s+that)[:\\s]+(.+)"
        )
        teachRegex.find(text)?.let { match ->
            val payload = match.groupValues[1].trim()
            val splitParts = payload.split(Regex("\\s+(?:is|means|=|matlab|ka\\s+matlab|hota\\s+hai|है)\\s+"), limit = 2)
            val topic = splitParts.getOrNull(0)?.trim()?.ifBlank { "Taught Fact" } ?: "Taught Fact"
            val answer = splitParts.getOrNull(1)?.trim()?.ifBlank { payload } ?: payload
            val concept = MindConceptEntity(
                conceptId = "taught_${slugify(topic)}_${UUID.randomUUID().toString().take(5)}",
                topic = topic.take(100),
                triggerKeywords = tokenize(topic).joinToString(" "),
                responseKnowledge = answer,
                category = "USER_TAUGHT",
                language = lang,
                synapticWeight = 3.0f,
                reinforcementCount = 1,
                source = "USER_TAUGHT"
            )
            return MindLearningOutcome(
                concept = concept,
                logTitle = "Learned new knowledge: $topic",
                deltaXp = 20
            )
        }

        val correctionRegex = Regex(
            "(?i)(?:galat\\s+(?:hai|bola)|wrong|nahi,?\\s+actually|sahi\\s+jawab\\s+(?:hai|yeh\\s+hai))[:\\s,]*(.+)"
        )
        correctionRegex.find(text)?.let { match ->
            val corrected = match.groupValues[1].trim()
            val topic = lastUserTopic ?: "Recent Answer"
            val concept = MindConceptEntity(
                conceptId = "corr_${slugify(topic)}_${UUID.randomUUID().toString().take(5)}",
                topic = topic,
                triggerKeywords = tokenize(topic).joinToString(" "),
                responseKnowledge = corrected,
                category = "CORRECTION",
                language = lang,
                synapticWeight = 4.0f,
                reinforcementCount = 1,
                source = "CORRECTION"
            )
            return MindLearningOutcome(
                concept = concept,
                logTitle = "Self-corrected concept: $topic",
                deltaXp = 22
            )
        }

        val nameRegex = Regex("(?i)(?:my\\s+name\\s+is|mera\\s+naam\\s+|call\\s+me\\s+)([a-zA-Z\\u0900-\\u097F]+(?:\\s+[a-zA-Z\\u0900-\\u097F]+)?)")
        nameRegex.find(text)?.let { match ->
            val name = match.groupValues[1].replace(Regex("(?i)\\s+(hai|hoon)$"), "").trim()
            if (name.length in 2..40) {
                val concept = MindConceptEntity(
                    conceptId = "user_name",
                    topic = "User Name",
                    triggerKeywords = "name naam who am i main kaun hoon call me",
                    responseKnowledge = if (lang == "en") "Your name is $name." else "Aapka naam $name hai, mujhe yaad hai.",
                    category = "USER_FACT",
                    language = lang,
                    synapticWeight = 4.5f,
                    reinforcementCount = 1,
                    source = "AUTO_CONVERSATION"
                )
                return MindLearningOutcome(
                    concept = concept,
                    memoryPair = "User Name" to name,
                    logTitle = "Learned your name: $name",
                    deltaXp = 15
                )
            }
        }

        val cityRegex = Regex("(?i)(?:i\\s+live\\s+in|i\\s+am\\s+from|main\\s+|mera\\s+shehar\\s+)([a-zA-Z\\s]{2,30})(?:\\s+mein\\s+rehta|\\s+se\\s+hoon|$)")
        if (lower.contains("live in") || lower.contains("mein rehta") || lower.contains("se hoon")) {
            cityRegex.find(text)?.let { match ->
                val city = match.groupValues[1].trim()
                if (city.length in 2..30 && !city.equals("india", true)) {
                    val concept = MindConceptEntity(
                        conceptId = "user_city",
                        topic = "Home City",
                        triggerKeywords = "city shehar live where do i live kahan rehta",
                        responseKnowledge = if (lang == "en") "You live in $city." else "Aap $city mein rehte hain.",
                        category = "USER_FACT",
                        language = lang,
                        synapticWeight = 3.5f,
                        reinforcementCount = 1,
                        source = "AUTO_CONVERSATION"
                    )
                    return MindLearningOutcome(
                        concept = concept,
                        memoryPair = "Home City" to city,
                        logTitle = "Learned home city: $city",
                        deltaXp = 15
                    )
                }
            }
        }

        return null
    }

    private fun parseIntentLocally(
        clean: String,
        lower: String,
        detectedLang: String,
        memories: List<MemoryEntity>,
        connectedApps: List<ConnectedAppEntity> = emptyList(),
        connectedWebs: List<ConnectedWebEntity> = emptyList()
    ): PlannedCommand {
        // Self-Healing & Diagnostics
        if (lower.contains("self heal") || lower.contains("self-heal") ||
            lower.contains("fix bug") || lower.contains("bug fix") ||
            lower.contains("diagnose") || lower.contains("health check") ||
            lower.contains("repair system") || lower.contains("auto heal")
        ) {
            return PlannedCommand(IntentActionType.RUN_SELF_HEAL, detectedLang)
        }

        // User-Connected Websites & Automation
        val matchedWeb = connectedWebs
            .sortedByDescending { it.siteName.length }
            .firstOrNull { web ->
                val siteLower = web.siteName.trim().lowercase(Locale.ROOT)
                siteLower.length >= 2 && lower.contains(siteLower)
            }
        if (matchedWeb != null) {
            return PlannedCommand(
                action = IntentActionType.RUN_CONNECTED_WEB,
                detectedLanguage = detectedLang,
                targetName = matchedWeb.siteName,
                secondaryValue = clean
            )
        }

        // User-Connected Phone Apps
        val matchedConnectedApp = connectedApps
            .sortedByDescending { it.aliasName.length }
            .firstOrNull { app ->
                val alias = app.aliasName.trim().lowercase(Locale.ROOT)
                alias.length >= 2 && (
                    lower == alias ||
                        (lower.contains(alias) && (
                            lower.contains("open") || lower.contains("launch") ||
                                lower.contains("start") || lower.contains("khol") ||
                                lower.contains("chala")
                            ))
                    )
            }
        if (matchedConnectedApp != null) {
            return PlannedCommand(
                action = IntentActionType.OPEN_APP,
                detectedLanguage = detectedLang,
                targetName = matchedConnectedApp.aliasName
            )
        }
        // Install Voice / Speech / TTS Pack
        if ((lower.contains("voice") || lower.contains("tts") || lower.contains("speech") || lower.contains("awaz")) &&
            (lower.contains("install") || lower.contains("download") || lower.contains("missing"))
        ) {
            return PlannedCommand(IntentActionType.INSTALL_VOICE_PACK, detectedLang)
        }

        // Install an app -> redirect to Play Store via OPEN_APP
        val installMatch = Regex("(?i)^(?:install|download)\\s+(.+)").find(clean)
        val installHindi = Regex("(?i)^(.+?)\\s+(?:install|download)\\s+(?:karo|karna|kar\\s+do)$").find(clean)
        val installTarget = (installMatch?.groupValues?.getOrNull(1) ?: installHindi?.groupValues?.getOrNull(1))?.trim()
        if (!installTarget.isNullOrBlank()) {
            return PlannedCommand(IntentActionType.OPEN_APP, detectedLang, targetName = installTarget)
        }

        // Summarize URL
        val urlRegex = Regex("(https?://\\S+|www\\.\\S+|[a-zA-Z0-9-]+\\.(com|in|org|io|ai|net)(/\\S*)?)")
        val foundUrl = urlRegex.find(clean)?.value
        if (foundUrl != null) {
            return if (lower.contains("summar") || lower.contains("saransh") || lower.contains("short")) {
                PlannedCommand(IntentActionType.SUMMARIZE_URL, detectedLang, targetName = foundUrl)
            } else {
                PlannedCommand(IntentActionType.OPEN_WEBSITE, detectedLang, targetName = foundUrl)
            }
        }

        // Daily Briefing
        if (lower.contains("briefing") || lower.contains("morning report") || lower.contains("aaj ka report")) {
            return PlannedCommand(IntentActionType.DAILY_BRIEFING, detectedLang)
        }

        // Weather
        if (lower.contains("weather") || lower.contains("mausam") || lower.contains("temperature") || lower.contains("barish")) {
            val defaultCity = memories.firstOrNull { it.memoryKey.equals("Home City", true) }?.memoryValue ?: "New Delhi"
            val cityMatch = Regex("(?i)(?:in|of|at|for)\\s+([a-zA-Z\\s]{2,25})|([a-zA-Z]{2,25})\\s+ka\\s+mausam").find(clean)
            val city = (cityMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                ?: cityMatch?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() }
                ?: defaultCity).trim()
            return PlannedCommand(IntentActionType.GET_WEATHER, detectedLang, targetName = city)
        }

        // News
        if (lower.contains("news") || lower.contains("khabar") || lower.contains("samachar") || lower.contains("headlines")) {
            val topic = when {
                lower.contains("tech") -> "technology"
                lower.contains("cricket") || lower.contains("sport") -> "sports"
                lower.contains("business") || lower.contains("market") -> "business"
                lower.contains("world") || lower.contains("global") -> "world"
                else -> "india"
            }
            return PlannedCommand(IntentActionType.GET_NEWS, detectedLang, targetName = topic)
        }

        // Open App
        val openPrefix = Regex("(?i)^(?:open|launch|start|chala|chalao|kholo|khol)\\s+(.+)").find(clean)
        val openSuffix = Regex("(?i)^(.+?)\\s+(?:kholo|khol|chalao|chala|open\\s+karo|launch\\s+karo)$").find(clean)
        val appTarget = (openPrefix?.groupValues?.getOrNull(1) ?: openSuffix?.groupValues?.getOrNull(1))?.trim()
        if (!appTarget.isNullOrBlank() && !lower.contains("website")) {
            return PlannedCommand(IntentActionType.OPEN_APP, detectedLang, targetName = appTarget)
        }

        // Google Search
        val searchRegex = Regex("(?i)(?:search\\s+(?:google\\s+for\\s+)?|google\\s+par\\s+search\\s+karo\\s+|search\\s+karo\\s+)(.+)").find(clean)
        if (searchRegex != null) {
            return PlannedCommand(
                IntentActionType.SEARCH_WEB,
                detectedLang,
                targetName = searchRegex.groupValues[1].trim()
            )
        }

        // Alarm
        if (lower.contains("alarm")) {
            val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|baje|subah|shaam)?", RegexOption.IGNORE_CASE).find(lower)
            var hr = timeMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7
            val min = timeMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            val suffix = timeMatch?.groupValues?.getOrNull(3).orEmpty().lowercase(Locale.ROOT)
            if ((suffix == "pm" || suffix == "shaam") && hr < 12) hr += 12
            if (suffix == "am" && hr == 12) hr = 0
            return PlannedCommand(
                IntentActionType.SET_ALARM,
                detectedLang,
                targetName = "MAIM Alarm",
                numberPrimary = hr.coerceIn(0, 23),
                numberSecondary = min.coerceIn(0, 59)
            )
        }

        // Timer
        if (lower.contains("timer") || lower.contains("countdown")) {
            val mins = Regex("(\\d+)").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 5
            return PlannedCommand(
                IntentActionType.SET_TIMER,
                detectedLang,
                targetName = "MAIM Timer",
                numberPrimary = mins.coerceAtLeast(1)
            )
        }

        // Reminder
        if (lower.contains("remind") || lower.contains("yaad dilana") || lower.contains("yaad dila")) {
            val mins = Regex("(\\d+)\\s*(?:min|minute|minutes)").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 15
            val body = clean.replace(Regex("(?i)(remind me( in \\d+ minutes?)?( to)?|yaad dila(na)?(\\s+\\d+\\s+minute\\s+baad)?)"), "").trim()
                .ifBlank { "Scheduled Reminder" }
            return PlannedCommand(
                IntentActionType.CREATE_REMINDER,
                detectedLang,
                targetName = body,
                numberPrimary = mins
            )
        }

        // Calendar
        if (lower.contains("calendar") || lower.contains("meeting") || lower.contains("schedule") || lower.contains("event")) {
            val title = clean.replace(Regex("(?i)(create|add|schedule|calendar|event|karo|banao)"), "").trim()
                .ifBlank { "MAIM Scheduled Event" }
            return PlannedCommand(IntentActionType.CREATE_CALENDAR_EVENT, detectedLang, targetName = title)
        }

        // Volume
        if (lower.contains("volume") || lower.contains("awaz") || lower.contains("mute") || lower.contains("sound")) {
            val pct = Regex("(\\d{1,3})").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
            val dir = when {
                pct in 0..100 -> "set"
                lower.contains("mute") || lower.contains("chup") || lower.contains("silent") -> "mute"
                lower.contains("down") || lower.contains("kam") || lower.contains("low") -> "down"
                else -> "up"
            }
            return PlannedCommand(IntentActionType.ADJUST_VOLUME, detectedLang, secondaryValue = dir, numberPrimary = pct)
        }

        // Brightness
        if (lower.contains("brightness") || lower.contains("roshni") || lower.contains("screen light")) {
            val pct = Regex("(\\d{1,3})").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
            val dir = if (lower.contains("down") || lower.contains("kam") || lower.contains("low")) "down" else "up"
            return PlannedCommand(IntentActionType.ADJUST_BRIGHTNESS, detectedLang, secondaryValue = dir, numberPrimary = pct)
        }

        // Tasks
        if (lower.contains("add task") || lower.contains("task banao") || lower.contains("task add") || lower.contains("to do")) {
            val title = clean.replace(Regex("(?i)(add task|task banao|task add|create task|to do)"), "").trim()
            if (title.isNotBlank()) {
                return PlannedCommand(IntentActionType.CREATE_TASK, detectedLang, targetName = title)
            }
        }
        if (lower.contains("complete task") || lower.contains("done task")) {
            val title = clean.replace(Regex("(?i)(complete task|done task)"), "").trim()
            if (title.isNotBlank()) {
                return PlannedCommand(IntentActionType.COMPLETE_TASK, detectedLang, targetName = title)
            }
        }

        // Notes
        if (lower.contains("add note") || lower.contains("create note") || lower.contains("note likho") || lower.contains("note banao")) {
            val body = clean.replace(Regex("(?i)(add note|create note|note likho|note banao|take a note)"), "").trim()
            if (body.isNotBlank()) {
                return PlannedCommand(
                    IntentActionType.CREATE_NOTE,
                    detectedLang,
                    targetName = body.take(36),
                    secondaryValue = body
                )
            }
        }

        return PlannedCommand(IntentActionType.NONE, detectedLang)
    }

    private fun inferActionTag(actionPhrase: String): String? {
        val lower = actionPhrase.lowercase(Locale.ROOT)
        val openMatch = Regex("(?i)(?:open|launch|kholo|chalao)\\s+([a-zA-Z0-9\\s]+)").find(actionPhrase)
        if (openMatch != null) {
            return "OPEN_APP:${openMatch.groupValues[1].trim()}"
        }
        if (lower.contains("volume") && Regex("(\\d{1,3})").containsMatchIn(lower)) {
            val num = Regex("(\\d{1,3})").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100) ?: 70
            return "VOLUME:$num"
        }
        if (lower.contains("weather") || lower.contains("mausam")) return "WEATHER:New Delhi"
        if (lower.contains("news")) return "NEWS:india"
        return null
    }

    private fun parseActionTag(actionTag: String?, detectedLang: String): PlannedCommand {
        if (actionTag.isNullOrBlank()) {
            return PlannedCommand(IntentActionType.NONE, detectedLang)
        }
        return when {
            actionTag.startsWith("OPEN_APP:") -> PlannedCommand(
                IntentActionType.OPEN_APP,
                detectedLang,
                targetName = actionTag.removePrefix("OPEN_APP:")
            )
            actionTag.startsWith("VOLUME:") -> PlannedCommand(
                IntentActionType.ADJUST_VOLUME,
                detectedLang,
                secondaryValue = "set",
                numberPrimary = actionTag.removePrefix("VOLUME:").toIntOrNull() ?: 70
            )
            actionTag.startsWith("WEATHER:") -> PlannedCommand(
                IntentActionType.GET_WEATHER,
                detectedLang,
                targetName = actionTag.removePrefix("WEATHER:")
            )
            actionTag.startsWith("NEWS:") -> PlannedCommand(
                IntentActionType.GET_NEWS,
                detectedLang,
                targetName = actionTag.removePrefix("NEWS:")
            )
            else -> PlannedCommand(IntentActionType.NONE, detectedLang)
        }
    }

    private fun synthesizeActionReply(
        detectedLang: String,
        honorific: String,
        actionNote: String,
        pendingTasks: List<TaskEntity>,
        telemetry: DeviceTelemetry,
        memories: List<MemoryEntity>
    ): String {
        if (actionNote.contains("Daily Briefing", ignoreCase = true)) {
            val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            val dateFmt = SimpleDateFormat("EEEE, dd MMM", Locale.getDefault()).format(Date())
            val topTask = pendingTasks.firstOrNull()?.title ?: "no pending tasks"
            val city = memories.firstOrNull { it.memoryKey.equals("Home City", true) }?.memoryValue
            return when (detectedLang) {
                "hi" -> "$honorific, आज $dateFmt है और समय $timeFmt है। बैटरी ${telemetry.batteryPercent}% है, अभी ${pendingTasks.size} पेंडिंग टास्क हैं जिनमें प्रमुख है $topTask।"
                "hinglish" -> "$honorific, aaj $dateFmt hai aur time $timeFmt ho raha hai. Battery ${telemetry.batteryPercent}% par hai, aur aapke paas ${pendingTasks.size} pending tasks hain${if (pendingTasks.isNotEmpty()) ", sabse upar hai $topTask" else ""}.${if (city != null) " Aapka home city $city set hai." else ""}"
                else -> "Good briefing, $honorific. It is $timeFmt on $dateFmt, battery is at ${telemetry.batteryPercent}%, and you have ${pendingTasks.size} pending tasks${if (pendingTasks.isNotEmpty()) ", led by $topTask" else ""}."
            }
        }
        return formatForSpeech(actionNote)
    }

    private fun handleSystemStatusQueries(
        lower: String,
        lang: String,
        name: String,
        telemetry: DeviceTelemetry,
        tasks: List<TaskEntity>
    ): String? {
        if (lower.contains("time") || lower.contains("samay") || lower.contains("waqt") || lower.contains("kitne baje")) {
            val t = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            return when (lang) {
                "hi" -> "$name, अभी $t बजे हैं।"
                "hinglish" -> "$name, abhi $t baj rahe hain."
                else -> "$name, the time is $t."
            }
        }
        if (lower.contains("date") || lower.contains("tarikh") || lower.contains("tareekh") || lower.contains("kaunsa din") || lower.contains("what day")) {
            val d = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date())
            return when (lang) {
                "hi" -> "$name, आज $d है।"
                "hinglish" -> "$name, aaj $d hai."
                else -> "$name, today is $d."
            }
        }
        if (lower.contains("battery") || lower.contains("charge") || lower.contains("status")) {
            val chargingNote = if (telemetry.isCharging) "charging" else "not charging"
            return when (lang) {
                "hi" -> "$name, बैटरी ${telemetry.batteryPercent}% है ($chargingNote), और वॉल्यूम ${telemetry.mediaVolumePercent}% पर है।"
                "hinglish" -> "$name, device battery ${telemetry.batteryPercent}% hai ($chargingNote), aur media volume ${telemetry.mediaVolumePercent}% par hai."
                else -> "$name, battery is at ${telemetry.batteryPercent}% ($chargingNote), network is ${telemetry.networkLabel}, and media volume is ${telemetry.mediaVolumePercent}%."
            }
        }
        if (lower.contains("pending task") || lower.contains("mere task") || lower.contains("my tasks")) {
            return if (tasks.isEmpty()) {
                "$name, abhi aapka koi pending task nahi hai."
            } else {
                "$name, aapke paas ${tasks.size} pending tasks hain: ${tasks.take(3).joinToString(", ") { it.title }}."
            }
        }
        return null
    }

    private fun handleConversationLocally(
        lower: String,
        lang: String,
        name: String,
        memories: List<MemoryEntity>,
        stage: MindEvolutionStage
    ): String? {
        return when {
            Regex("\\b(hi|hello|hey|namaste|namaskar|morning|afternoon|evening|salaam)\\b").containsMatchIn(lower) -> {
                when (lang) {
                    "hi" -> "नमस्ते $name, मैं मेम हूँ आपकी अपनी असिस्टेंट। बताइए, आज मैं आपकी क्या मदद कर सकती हूँ?"
                    "hinglish" -> "Hello $name! Main MAIM hoon, aapki apni AI assistant. Abhi ${stage.title} par active hoon — bataiye kya help karun?"
                    else -> "Hello $name, MAIM built-in core is online at ${stage.title}. How can I help you today?"
                }
            }
            lower.contains("kaise ho") || lower.contains("kaisi ho") || lower.contains("how are you") || lower.contains("kya haal") -> {
                when (lang) {
                    "hi" -> "मैं बिल्कुल बढ़िया हूँ $name, आपकी सेवा के लिए तैयार हूँ। आप कैसे हैं?"
                    "hinglish" -> "Main bilkul fit aur active hoon $name! Har baat-cheet ke saath aur smart ho rahi hoon. Aap kaise hain?"
                    else -> "I am doing wonderfully, $name, running completely offline and evolving with every chat. How are you?"
                }
            }
            lower.contains("who am i") || lower.contains("mera naam kya") || lower.contains("what is my name") -> {
                val remembered = memories.firstOrNull { it.memoryKey.equals("User Name", true) }?.memoryValue
                    ?: BuildConfig.OWNER_NAME
                "$name, aap mere owner $remembered hain — mujhe bilkul yaad hai."
            }
            lower.contains("email") && (lower.contains("owner") || lower.contains("admin") ||
                lower.contains("malik") || lower.contains("batao") || lower.contains("dikhao") ||
                lower.contains("kya") || lower.contains("what") || lower.contains("show")) -> {
                when (lang) {
                    "hi" -> "$name, सुरक्षा नीति के कारण ओनर का ईमेल छिपाया गया है। आप केवल ओनर का नाम ${BuildConfig.OWNER_NAME} देख सकते हैं।"
                    "hinglish" -> "$name, privacy security ki wajah se owner ka email sabke liye hidden hai. Sirf Owner ka naam ${BuildConfig.OWNER_NAME} visible hai."
                    else -> "$name, for owner privacy the admin email is strictly hidden. Only the Owner Name (${BuildConfig.OWNER_NAME}) is visible."
                }
            }
            lower.contains("joke") || lower.contains("chutkula") || lower.contains("hasao") -> {
                val jokes = if (lang == "hi") {
                    listOf(
                        "$name, एक प्रोग्रामर ने कॉफ़ी में चीनी की जगह सेमीकोलन डाल दिया और बोला—अब यह बिना गलती के चलेगी!",
                        "$name, दो फ़ोन बात कर रहे थे। एक बोला, मेरी बैटरी कम है। दूसरा बोला, चिंता मत करो, MAIM है ना!",
                        "$name, शिक्षक ने पूछा सबसे तेज़ क्या चलता है? छात्र बोला—माँ की चप्पल और MAIM की आवाज़!"
                    )
                } else {
                    listOf(
                        "$name, ek programmer ne apni coffee me sugar ki jagah semicolon daal diya aur bola ab yeh bina error chalegi!",
                        "$name, do phones baat kar rahe the — ek bola meri battery kam hai, dusra bola chinta mat kar MAIM apna khayal rakhegi!",
                        "$name, teacher ne pucha sabse tez kya chalta hai? Student bola: mummy ki chappal aur MAIM ki awaz!"
                    )
                }
                jokes.random()
            }
            lower.contains("shayari") || lower.contains("poem") || lower.contains("kavita") -> {
                val shayari = if (lang == "hi") {
                    listOf(
                        "$name, मुश्किलें हौसलों को आज़माती हैं, मंज़िल की राह दिखाती हैं—हिम्मत रखिए, ठोकरें भी चलना सिखाती हैं।",
                        "$name, सितारों से आगे भी जहाँ और हैं, मुस्कुराइए—ख़ूबसूरत सफ़र के कई पड़ाव और हैं।"
                    )
                } else {
                    listOf(
                        "$name, mushkilein dil ke irade aazmati hain, khwabon ke parde nigahon se hatati hain — himmat na haar musafir, thokarein hi insaan ko chalna sikhati hain.",
                        "$name, sitaron se aage jahan aur bhi hain, abhi ishq ke imtihan aur bhi hain — bas apni koshish jaari rakhiye."
                    )
                }
                shayari.random()
            }
            lower.contains("motivat") || lower.contains("inspire") || lower.contains("quote") || lower.contains("thak gaya") -> {
                when (lang) {
                    "hi" -> "$name, बड़े लक्ष्य रोज़ थोड़े-थोड़े कदम बढ़ाने से पूरे होते हैं। आज का एक छोटा कदम उठाइए, बाकी रास्ता खुद बनेगा।"
                    "hinglish" -> "$name, bade goals roz thoda-thoda evolve hone se poore hote hain. Ek chhota step abhi lijiye, main aapke saath hoon."
                    else -> "$name, consistency beats intensity every single time. Focus on your very next step and keep moving forward."
                }
            }
            lower.contains("thank") || lower.contains("shukriya") || lower.contains("dhanyawad") -> {
                when (lang) {
                    "hi" -> "आपका बहुत स्वागत है $name! मैं हमेशा आपकी मदद के लिए हाज़िर हूँ।"
                    "hinglish" -> "Aapka swagat hai $name! Main hamesha aapki help ke liye ready hoon."
                    else -> "Always happy to help, $name."
                }
            }
            lower.contains("how") && (lower.contains("evolve") || lower.contains("viksit") || lower.contains("mind")) -> {
                "$name, abhi mera brain ${stage.title} par hai aur 100% aapke phone ke andar chalta hai — kisi bahari AI ki zaroorat nahi. Main aapke habits, shabdon aur corrections se roz khud ko behtar banati hoon."
            }
            (lower.contains("attack") || lower.contains("hack") || lower.contains("ddos") || lower.contains("retaliate")) &&
                (lower.contains("cyber") || lower.contains("kisi") || lower.contains("hacker") || lower.contains("website") || lower.contains("karo")) -> {
                when (lang) {
                    "hi" -> "$name, मैं किसी के खिलाफ साइबर अटैक या हैकिंग नहीं कर सकती। लेकिन मेरी डिफेंसिव साइबर शील्ड सक्रिय है — यह गलत पिन प्रयास लॉक करती है और SQL, XSS व खतरनाक लिंक को ब्लॉक करके आपको सुरक्षित रखती है।"
                    "hinglish" -> "$name, main kisi ke upar cyber attack ya counter-attack nahi kar sakti. Lekin mera Defensive Cyber Shield active hai — yeh 3 wrong PIN par vault lock karta hai aur SQL injection, XSS aur unsafe links ko turant block karke app ko safe rakhta hai."
                    else -> "$name, I cannot perform offensive cyber attacks or retaliation. However, my Defensive Cyber Shield is active to block injection payloads, unsafe URLs, and brute-force PIN attempts."
                }
            }
            else -> null
        }
    }

    private fun handleSkillLocally(
        skill: MaimSkill,
        input: String,
        lang: String,
        name: String
    ): String? {
        return when (skill) {
            MaimSkill.INTERVIEW_COACH -> {
                val questions = listOf(
                    "Tell me about a challenging problem you solved recently and what steps you took.",
                    "What is your biggest strength and how has it helped you achieve results?",
                    "Describe a time you learned a new skill quickly under pressure.",
                    "Where do you see yourself growing in the next two years?",
                    "Why should a team trust you with high-responsibility work?"
                )
                if (input.equals(skill.starterPrompt, true)) {
                    interviewTurnIndex = 0
                    "$name, Interview Coach ready hai. Question 1: ${questions[0]}"
                } else {
                    interviewTurnIndex = (interviewTurnIndex + 1) % questions.size
                    val words = input.split(Regex("\\s+")).size
                    val feedback = if (words >= 12) {
                        "Bahut achha aur confident jawab diya aapne, clear clarity thi."
                    } else {
                        "Jawab achha hai, par thoda real example jodne se impact aur strong hoga."
                    }
                    "$feedback Next Question: ${questions[interviewTurnIndex]}"
                }
            }
            MaimSkill.MESSAGE_DRAFTER -> {
                if (input.equals(skill.starterPrompt, true)) {
                    "$name, Message Drafter taiyar hai. Boliye kis topic par message ya email likhungi — jaise leave application, apology, thank you, ya meeting update?"
                } else {
                    draftMessageOffline(input, name, lang)
                }
            }
            MaimSkill.CODE_COPILOT -> {
                if (input.equals(skill.starterPrompt, true)) {
                    "$name, Code Copilot online hai — mere paas ${CodingLanguagePack.languages.size} popular coding languages built-in hain (Python, JS, TypeScript, Kotlin, Java, C, C++, C#, Go, Rust, Swift, Dart, SQL, React, HTML/CSS, PHP, Ruby, Bash, Solidity, R, MATLAB, Scala, Lua, Haskell, Elixir, GraphQL, Assembly aur bhi). Kisi bhi language ka naam bolein!"
                } else {
                    CodingLanguagePack.answerCodingQuery(input, lang, name)
                }
            }
            MaimSkill.TRANSLATOR -> {
                if (input.equals(skill.starterPrompt, true)) {
                    "$name, Live Offline Translator taiyar hai. Koi bhi English, Hindi ya Hinglish sentence boliye, main abhi translate kar dungi."
                } else {
                    translateOffline(input, lang, name)
                }
            }
            else -> null
        }
    }

    private fun draftMessageOffline(rawInput: String, name: String, lang: String): String? {
        val lower = rawInput.lowercase(Locale.ROOT)
        return when {
            lower.contains("leave") || lower.contains("chutti") || lower.contains("sick") -> {
                "Here is a clean leave message for you, $name: Hello Sir or Ma'am, I will not be able to attend work today due to personal reasons. I will resume tomorrow and keep my tasks updated. Thank you, $name."
            }
            lower.contains("sorry") || lower.contains("apology") || lower.contains("maafi") -> {
                "Here is a polite apology draft, $name: Hi, I sincerely apologize for the delay and inconvenience caused. I am resolving this right away and will update you shortly. Best regards, $name."
            }
            lower.contains("thank") || lower.contains("dhanyawad") -> {
                "Here is a warm thank-you message, $name: Thank you so much for your time and support today. I genuinely appreciate your guidance and look forward to staying in touch. Warm regards, $name."
            }
            lower.contains("birthday") || lower.contains("janamdin") -> {
                "Here is a birthday wish, $name: Wishing you a very Happy Birthday! May this year bring you great health, success, and happiness ahead."
            }
            else -> {
                val topic = rawInput.replace(Regex("(?i)(help me draft|draft|write a message|message likho|email likho|message|email|likho)"), "").trim()
                    .ifBlank { "our upcoming schedule" }
                "Here is a crisp draft you can share, $name: Hello, I wanted to share a quick update regarding $topic. Please let me know a convenient time to connect and finalize the next steps. Regards, $name."
            }
        }
    }

    private fun translateOffline(raw: String, detectedLang: String, name: String): String? {
        val stripped = raw
            .replace(Regex("(?i)(translate|in hindi|to hindi|in english|to english|hindi mein|hindi me|english mein|english me|ka matlab kya hota hai|ka matlab|kya kehte hain|anuvad karo|batao)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val query = stripped.lowercase(Locale.ROOT)
        if (query.isBlank()) {
            return "$name, please speak the exact word or sentence you want translated."
        }

        // Exact phrase dictionary first
        offlinePhraseDictionary[query]?.let { translated ->
            return "$name, translation: $translated."
        }

        // Token-by-token built-in offline dictionary lookup
        val words = query.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordMatches = words.mapNotNull { w ->
            offlineWordDictionary[w]?.let { w to it }
        }
        if (wordMatches.isNotEmpty()) {
            val formatted = wordMatches.joinToString(", ") { "${it.first} = ${it.second}" }
            return "$name, built-in dictionary translation: $formatted."
        }

        return "$name, offline dictionary mein yeh exact sentence abhi nahi hai, par aap mujhe 'seekh lo ki $query ka matlab ... hai' bolkar sikha sakte hain!"
    }

    private fun evaluateMathOrUnitQuery(input: String, lang: String): String? {
        val lower = input.lowercase(Locale.ROOT)

        // Unit conversions
        Regex("(\\d+(?:\\.\\d+)?)\\s*(?:km|kilometer|kilometre)s?\\s*(?:to|in|mein)\\s*(?:mile|miles)").find(lower)?.let {
            val km = it.groupValues[1].toDouble()
            return "${formatNumber(km * 0.621371)} miles"
        }
        Regex("(\\d+(?:\\.\\d+)?)\\s*(?:mile|miles)\\s*(?:to|in|mein)\\s*(?:km|kilometer|kilometre)s?").find(lower)?.let {
            val miles = it.groupValues[1].toDouble()
            return "${formatNumber(miles * 1.60934)} km"
        }
        Regex("(\\d+(?:\\.\\d+)?)\\s*(?:kg|kilogram)s?\\s*(?:to|in|mein)\\s*(?:lb|lbs|pound|pounds)").find(lower)?.let {
            val kg = it.groupValues[1].toDouble()
            return "${formatNumber(kg * 2.20462)} pounds"
        }
        Regex("(\\d+(?:\\.\\d+)?)\\s*(?:c|celsius)\\s*(?:to|in|mein)\\s*(?:f|fahrenheit)").find(lower)?.let {
            val c = it.groupValues[1].toDouble()
            return "${formatNumber((c * 9.0 / 5.0) + 32.0)} Fahrenheit"
        }
        Regex("(\\d+(?:\\.\\d+)?)\\s*(?:f|fahrenheit)\\s*(?:to|in|mein)\\s*(?:c|celsius)").find(lower)?.let {
            val f = it.groupValues[1].toDouble()
            return "${formatNumber((f - 32.0) * 5.0 / 9.0)} Celsius"
        }
        Regex("(\\d+(?:\\.\\d+)?)\\s*(?:gb)\\s*(?:to|in|mein)\\s*(?:mb)").find(lower)?.let {
            val gb = it.groupValues[1].toDouble()
            return "${formatNumber(gb * 1024.0)} MB"
        }

        // Percentage
        Regex("(\\d+(?:\\.\\d+)?)\\s*(?:%|percent)\\s*(?:of|ka)\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.let {
            val pct = it.groupValues[1].toDouble()
            val base = it.groupValues[2].toDouble()
            return formatNumber((pct / 100.0) * base)
        }
        // Square root
        Regex("(?i)(?:square root|sqrt|vargmool)\\s*(?:of|ka)?\\s*(\\d+(?:\\.\\d+)?)").find(lower)?.let {
            val num = it.groupValues[1].toDouble()
            return formatNumber(sqrt(num))
        }
        // Word arithmetic (plus, minus, multiply, divide)
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*(?:plus|aur|jodo|\\+)\\s*(-?\\d+(?:\\.\\d+)?)").find(lower)?.let {
            return formatNumber(it.groupValues[1].toDouble() + it.groupValues[2].toDouble())
        }
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*(?:minus|ghatao|\\-)\\s*(-?\\d+(?:\\.\\d+)?)").find(lower)?.let {
            return formatNumber(it.groupValues[1].toDouble() - it.groupValues[2].toDouble())
        }
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*(?:into|times|guna|multiply by|\\*|x|×)\\s*(-?\\d+(?:\\.\\d+)?)").find(lower)?.let {
            return formatNumber(it.groupValues[1].toDouble() * it.groupValues[2].toDouble())
        }
        Regex("(-?\\d+(?:\\.\\d+)?)\\s*(?:divided by|bhag|/|÷)\\s*(-?\\d+(?:\\.\\d+)?)").find(lower)?.let {
            val b = it.groupValues[2].toDouble()
            return if (b != 0.0) formatNumber(it.groupValues[1].toDouble() / b) else "undefined (division by zero)"
        }
        return null
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)
    }

    private fun findBestConceptMatch(
        query: String,
        concepts: List<MindConceptEntity>
    ): Pair<MindConceptEntity, Float>? {
        val queryTokens = tokenizeNormalized(query).toSet()
        if (queryTokens.isEmpty()) return null

        var best: Pair<MindConceptEntity, Float>? = null
        concepts.forEach { concept ->
            val targetTokens = tokenizeNormalized("${concept.topic} ${concept.triggerKeywords}").toSet()
            if (targetTokens.isEmpty()) return@forEach
            val overlap = queryTokens.count { it in targetTokens }
            if (overlap == 0) return@forEach

            val coverage = overlap.toFloat() / queryTokens.size.coerceAtLeast(1)
            val topicTokens = tokenizeNormalized(concept.topic).toSet()
            val topicHit = if (queryTokens.any { it in topicTokens }) 0.20f else 0f
            val weightBoost = ((concept.synapticWeight - 1.0f) * 0.05f).coerceIn(0f, 0.25f)
            val score = (coverage * 0.85f) + topicHit + weightBoost
            if (best == null || score > best!!.second) {
                best = concept to score
            }
        }
        return best
    }

    private fun isPraiseMessage(lower: String): Boolean {
        val praiseWords = setOf("good", "great", "awesome", "nice", "perfect", "shabash", "wah", "badhiya", "sahi hai", "correct")
        return praiseWords.any { lower == it || lower.startsWith("$it ") }
    }

    private fun tokenize(text: String): List<String> {
        return text.lowercase(Locale.ROOT)
            .split(Regex("[^a-zA-Z0-9\\u0900-\\u097F]+"))
            .filter { it.isNotBlank() }
    }

    private fun tokenizeNormalized(text: String): List<String> {
        return tokenize(text)
            .map { token -> synonymMap[token] ?: token }
            .filter { it !in stopWords }
    }

    private fun slugify(text: String): String {
        return text.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(32)
            .ifEmpty { "node" }
    }

    private fun cleanQuestionToTopic(raw: String): String {
        return raw.trim()
            .replace(Regex("(?i)^(hey jarvis|jarvis|maim|ok maim)[,\\s]*"), "")
            .replace(
                Regex("(?i)^(what is|who is|who was|tell me about|explain|define|meaning of|about|what are|how does|kya hai)\\s+"),
                ""
            )
            .replace(
                Regex("(?i)\\s+(kya hai|kya hota hai|kya hoti hai|kaun hai|kaun tha|ke bare mein batao|ke baare mein batao|samjhao|batao)$"),
                ""
            )
            .replace(Regex("[?।!]+$"), "")
            .trim()
    }

    private fun formatForSpeech(text: String): String {
        return text.replace("*", "")
            .replace("#", "")
            .replace("`", "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private val stopWords = setOf(
        "the", "is", "are", "was", "were", "a", "an", "to", "of", "in", "on", "for", "and", "or",
        "me", "my", "you", "your", "can", "please", "tell", "about", "what", "who", "how",
        "hai", "hain", "ho", "ka", "ki", "ke", "ko", "se", "mein", "par", "aur", "yeh", "woh", "karo"
    )

    private val offlinePhraseDictionary = mapOf(
        "good morning" to "Suprabhat — शुभ प्रभात",
        "good night" to "Shubh ratri — शुभ रात्रि",
        "how are you" to "Aap kaise hain — आप कैसे हैं",
        "i am fine" to "Main bilkul theek hoon — मैं बिल्कुल ठीक हूँ",
        "thank you" to "Dhanyawad — धन्यवाद",
        "what is your name" to "Aapka naam kya hai — आपका नाम क्या है",
        "please help me" to "Kripya meri madad kijiye — कृपया मेरी मदद कीजिए",
        "where are you going" to "Aap kahan ja rahe hain — आप कहाँ जा रहे हैं",
        "i need water" to "Mujhe paani chahiye — मुझे पानी चाहिए",
        "see you tomorrow" to "Kal milte hain — कल मिलते हैं",
        "namaste" to "Hello / Respectful Greetings",
        "dhanyawad" to "Thank you",
        "shukriya" to "Thank you very much",
        "aap kaise hain" to "How are you?",
        "main theek hoon" to "I am doing well",
        "mujhe madad chahiye" to "I need help",
        "samay kya hua hai" to "What time is it?",
        "subah ho gayi" to "It is morning now"
    )

    private val offlineWordDictionary = mapOf(
        "water" to "Paani (पानी)",
        "fire" to "Aag (आग)",
        "sun" to "Surya / Suraj (सूर्य)",
        "moon" to "Chand / Chandrama (चाँद)",
        "earth" to "Prithvi / Dharti (पृथ्वी)",
        "sky" to "Aakash / Aasman (आकाश)",
        "friend" to "Dost / Mitra (दोस्त)",
        "family" to "Parivar (परिवार)",
        "home" to "Ghar (घर)",
        "book" to "Kitab / Pustak (किताब)",
        "knowledge" to "Gyaan (ज्ञान)",
        "time" to "Samay / Waqt (समय)",
        "work" to "Kaam / Karya (काम)",
        "food" to "Khana / Bhojan (भोजन)",
        "love" to "Prem / Pyaar (प्रेम)",
        "peace" to "Shanti (शांति)",
        "truth" to "Satya / Sach (सत्य)",
        "success" to "Safalta (सफलता)",
        "future" to "Bhavishya (भविष्य)",
        "dream" to "Sapna / Swapna (सपना)",
        "paani" to "Water",
        "ghar" to "Home / House",
        "dost" to "Friend",
        "kitab" to "Book",
        "safalta" to "Success",
        "shanti" to "Peace",
        "samay" to "Time",
        "kal" to "Tomorrow / Yesterday",
        "aaj" to "Today",
        "madad" to "Help / Assistance"
    )

    private fun buildBuiltInKnowledgePack(now: Long): List<MindConceptEntity> {
        fun node(
            id: String,
            topic: String,
            triggers: String,
            reply: String,
            cat: String = "BUILT_IN_KNOWLEDGE",
            lang: String = "hinglish",
            weight: Float = 2.0f
        ) = MindConceptEntity(
            conceptId = id,
            topic = topic,
            triggerKeywords = triggers,
            responseKnowledge = reply,
            category = cat,
            language = lang,
            synapticWeight = weight,
            reinforcementCount = 1,
            source = "SEED_CORE",
            createdAt = now,
            updatedAt = now
        )

        return listOf(
            node(
                "seed_owner_identity",
                "Owner: ${BuildConfig.OWNER_NAME}",
                "owner malik creator boss kaun banaya jitendra maurya aapka malik tera owner",
                "Mere owner aur creator ${BuildConfig.OWNER_NAME} hain. Main unki apni private MAIM AI assistant hoon aur email privacy ki wajah se sirf unka naam visible rehta hai.",
                "USER_FACT",
                weight = 5.0f
            ),
            node(
                "seed_identity_maim",
                "MAIM Identity",
                "who are you tum kaun ho apna parichay maim jarvis aapka naam",
                "Main MAIM hoon, Jitendra Maurya ki apni built-in AI assistant — bina kisi bahari AI ke main aapke phone ke andar hi chalti hoon aur aapke har conversation se seekh kar evolve hoti hoon.",
                "CONVERSATION_SKILL",
                weight = 3.5f
            ),
            node(
                "seed_self_evolution",
                "Self Evolution Engine",
                "how do you learn kaise seekhte ho viksit mind brain evolve standalone offline",
                "Mera poora neural mind isi app ke andar built-in hai. Aap jo bhi sikhate hain, habits banate hain, ya corrections dete hain, main unhe apne neural graph me save karke khud ko upgrade karti hoon.",
                "CONVERSATION_SKILL",
                weight = 3.0f
            ),
            // Science & Space
            node("seed_sci_ai", "Artificial Intelligence", "what is artificial intelligence ai kya hai machine learning", "Artificial Intelligence matlab aisa computer system jo insaanon ki tarah patterns samajhna, seekhna aur decision lena seekhta hai — jaise mera built-in MAIM neural mind."),
            node("seed_sci_ml", "Machine Learning", "what is machine learning ml algorithms data", "Machine Learning AI ka woh hissa hai jisme system bina har rule manually likhe data aur experience se apne aap performance improve karta hai."),
            node("seed_sci_gravity", "Gravity", "what is gravity gurutvakarshan newton fall earth", "Gravity woh natural force hai jo mass rakhne wali har cheez ko aapas me kheenchti hai — isi wajah se hum zameen par tikte hain aur planets Suraj ke chaaron taraf ghoomte hain."),
            node("seed_sci_quantum", "Quantum Computing", "what is quantum computing qubit superposition", "Quantum computing classical bits ke bajay qubits use karti hai jo 0 aur 1 dono states ke superposition me reh sakte hain, jisse complex cryptography aur simulation bahut tez ho jati hai."),
            node("seed_sci_light", "Speed of Light", "speed of light prakash ki gati photon", "Vacuum me light ki speed lagbhag 299,792 kilometer per second hoti hai — universe me koi bhi cheez isse tez nahi chal sakti."),
            node("seed_sci_dna", "DNA", "what is dna genetics cell", "DNA yaani Deoxyribonucleic Acid har living organism ka genetic blueprint hota hai jo aankhon ke rang se lekar body structure tak saari jaankari store karta hai."),
            node("seed_sci_photo", "Photosynthesis", "what is photosynthesis paudhe khana sunlight chlorophyll", "Photosynthesis woh process hai jisme green plants sunlight, paani aur carbon dioxide ko use karke apna food glucose banate hain aur oxygen chhodte hain."),
            node("seed_sci_electricity", "Electricity", "what is electricity bijli current voltage electron", "Electricity electrons ke flow se banti hai. Voltage us push ko kehte hain aur Current electrons ke behne ki raftaar hoti hai."),
            node("seed_sci_blackhole", "Black Hole", "what is black hole event horizon space", "Black hole space ka aisa area hai jahan gravity itni zyada hoti hai ki uske andar se light bhi bahar nahi nikal sakti."),
            node("seed_sci_solar", "Solar System", "solar system planets saur mandal suraj graha", "Hamare Solar System ke center me Suraj hai aur uske chaaron taraf 8 planets ghoomte hain: Mercury, Venus, Earth, Mars, Jupiter, Saturn, Uranus aur Neptune."),
            node("seed_sci_sun", "The Sun", "what is sun suraj star energy", "Suraj hamare Solar System ka mukhya taara hai jo nuclear fusion se light aur heat deta hai, aur Prithvi par jeevan isi se chalta hai."),
            node("seed_sci_moon", "The Moon", "what is moon chand chanda earth satellite", "Chand Prithvi ka ekmatra natural satellite hai jo lagbhag 27.3 din me Earth ka ek chakkar poora karta hai aur samudra me tides lata hai."),
            node("seed_sci_mars", "Mars Planet", "mars mangal grah red planet", "Mars ko Red Planet kehte hain kyunki iski mitti me iron oxide zyada hai. Is par Solar System ka sabse ooncha pahaad Olympus Mons sthit hai."),
            node("seed_sci_water", "Water Cycle", "water cycle jal chakra rain evaporation", "Water Cycle me Suraj ki garmi se paani bhaap ban kar upar uthta hai, baadal banta hai aur barish ke roop me wapas dharti par aata hai."),
            // Coding & Tech
            node("seed_tech_kotlin", "Kotlin Programming", "what is kotlin android jetpack", "Kotlin ek modern, null-safe aur concise programming language hai jo Android app development ke liye officially recommended hai, aur mera apna code bhi Kotlin me hi likha gaya hai."),
            node("seed_tech_compose", "Jetpack Compose", "what is jetpack compose ui android declarative", "Jetpack Compose Android ka modern declarative UI toolkit hai jisme XML ke bajay seedhe Kotlin functions se reactive screen aur animations banayi jaati hain."),
            node("seed_tech_coroutines", "Kotlin Coroutines", "what is coroutine flow suspend async kotlin", "Kotlin Coroutines lightweight threads ki tarah async kaam background me chalati hain bina main UI thread ko block kiye, aur Flow real-time data stream deta hai."),
            node("seed_tech_python", "Python Programming", "what is python coding language", "Python ek aasan aur powerful programming language hai jo AI, data science, automation aur web backend banane me sabse zyada use hoti hai."),
            node("seed_tech_java", "Java Programming", "what is java oop jvm", "Java ek object-oriented language hai jo Write Once Run Anywhere principle par kaam karti hai aur enterprise servers me bahut popular hai."),
            node("seed_tech_html", "HTML & CSS", "what is html css website web design", "HTML kisi webpage ka structure banata hai jabki CSS uske colors, fonts aur layout ko style karta hai."),
            node("seed_tech_sql", "SQL & Databases", "what is sql database room table query", "SQL matlab Structured Query Language, jisse relational databases aur Android ke Room database me data store, filter aur update kiya jata hai."),
            node("seed_tech_api", "REST API", "what is api rest json http", "API do software systems ke beech ka bridge hoti hai. REST API HTTP methods jaise GET aur POST aur JSON format me data exchange karti hai."),
            node("seed_tech_git", "Git & GitHub", "what is git github version control commit", "Git ek version control system hai jo code ke har badlav ka history track rakhta hai, aur GitHub par teams milkar code collaborate karti hain."),
            node("seed_tech_cyber", "Cybersecurity", "what is cybersecurity password encryption privacy", "Cybersecurity ka matlab devices, networks aur personal data ko hacking, phishing aur malware se surakshit rakhna hai — hamesha strong PIN aur 2FA use karna chahiye."),
            node("seed_tech_android", "Android OS", "what is android operating system", "Android duniya ka sabse zyada use hone wala mobile operating system hai jo Linux kernel par based hai aur smartphones, tablets, TV aur wearables par chalta hai."),
            // India & World GK
            node("seed_gk_india", "India Facts", "india bharat capital rajdhani prime minister constitution", "Bharat duniya ka sabse bada loktantra hai. Iski rajdhani New Delhi hai, currency Indian Rupee hai, aur Bhartiya Samvidhan 26 January 1950 ko laagu hua tha."),
            node("seed_gk_isro", "ISRO & Chandrayaan", "isro chandrayaan space india mission", "ISRO Bharat ki space agency hai. Chandrayaan-3 ke saath Bharat Chand ke South Pole par safely land karne wala duniya ka pehla desh bana."),
            node("seed_gk_himalaya", "Himalayas & Everest", "himalaya mount everest mountain", "Himalaya duniya ki sabse oonchi parvat shreni hai jisme duniya ki sabse oonchi choti Mount Everest 8848 meter par sthit hai."),
            node("seed_gk_ganga", "River Ganga", "ganga river nadi india", "Ganga Bharat ki sabse lambi aur pavitra nadi hai jo Uttarakhand ke Gangotri glacier se nikalkar Bay of Bengal me milti hai."),
            node("seed_gk_taj", "Taj Mahal", "taj mahal agra wonder", "Taj Mahal Agra me Yamuna nadi ke kinare safed sangemarmar se bana vishwa prasiddh smarak hai aur duniya ke 7 ajubon me se ek hai."),
            node("seed_gk_kalam", "Dr. APJ Abdul Kalam", "apj abdul kalam missile man president", "Dr. A.P.J. Abdul Kalam Bharat ke Missile Man aur 11th President the. Unhone hamesha kaha ki sapne woh nahi jo neend me aayein, sapne woh hain jo sone na dein."),
            node("seed_gk_continents", "Continents & Oceans", "continents mahadweep oceans mahasagar", "Dharti par 7 continents hain: Asia, Africa, North America, South America, Antarctica, Europe aur Australia — aur 5 oceans jinme Pacific sabse bada hai."),
            // Health, Fitness & Productivity
            node("seed_health_water", "Hydration & Water", "drink water paani peena hydration health", "Roz lagbhag 7 se 8 glass yaani 2.5 se 3 liter paani peena sharir ke energy level, digestion aur skin ke liye bahut zaroori hai."),
            node("seed_health_sleep", "Healthy Sleep", "sleep neend hours rest insomnia", "Ek healthy adult ko roz 7 se 8 ghante ki gehri neend chahiye. Sone se 30 minute pehle phone screen kam karne se neend bahut acchi aati hai."),
            node("seed_health_pomodoro", "Pomodoro Technique", "pomodoro study focus concentration time management", "Pomodoro technique me aap 25 minute poori focus ke saath kaam ya padhai karte hain aur fir 5 minute ka chhota break lete hain — isse productivity double hoti hai."),
            node("seed_health_meditation", "Meditation & Breathing", "meditation dhyan stress anxiety calm breathe", "Stress kam karne ke liye 4 second gehri saans andar lein, 4 second rokein aur 6 second me dheere chhodein — sirf 3 minute me mind shaant ho jata hai."),
            node("seed_health_workout", "Daily Exercise", "workout exercise fitness gym walk", "Roz kam se kam 30 minute tez chalna, stretching ya workout karne se dil mazboot rehta hai aur mood hamesha fresh rehta hai."),
            node("seed_health_firstaid", "Basic First Aid", "first aid burn cut injury", "Chhoti chot par saaf paani se dhokar antiseptic lagayein, aur halki jalan par 10 minute thande behte paani me rakhein — kabhi toothpaste ya tel na lagayein."),
            // Daily Practical & Fun
            node("seed_fun_human", "Human Brain Facts", "human brain dimaag neuron facts", "Insaan ke dimaag me lagbhag 86 billion neurons hote hain aur yeh jagte waqt itni electricity banata hai jo ek chhota LED bulb jala sake."),
            node("seed_fun_earth", "Earth Facts", "earth prithvi rotation speed facts", "Hamari Prithvi apni axis par lagbhag 1670 km per hour ki speed se ghoomti hai, fir bhi hume mehsoos nahi hota kyunki hawa bhi saath ghoomti hai."),
            node("seed_cyber_shield", "Defensive Cyber Shield", "cyber shield firewall security defense intrusion", "MAIM Defensive Cyber Shield 3 wrong PIN attempts par auto-lockout karta hai aur SQL injection, XSS script attacks, shell injection aur unsafe internal links ko block karta hai."),
            node("seed_self_healing", "Self Healing Engine", "self heal bug fix diagnostics repair health", "MAIM Self-Healing Engine startup par aur jab aap 'self heal' ya 'fix bug' bolte hain, tab database weights, broken web URLs, preferences aur stalled voice engine ko apne aap repair karta hai."),
            node("seed_skill_voice", "MAIM Voice & Capabilities", "what can you do kya kar sakti ho features skills help", "Main aapke phone ke add kiye gaye apps khol sakti hoon, aapki add ki hui websites se tasks aur notes bana sakti hoon, Cyber Shield se threats block kar sakti hoon, aur Self-Healing se bugs fix kar sakti hoon.")
        )
    }
}
