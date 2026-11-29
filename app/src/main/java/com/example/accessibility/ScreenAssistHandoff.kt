package com.example.accessibility

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreenAssistSnapshot(
    val packageName: String,
    val appName: String,
    val visibleText: String,
    val researchTopic: String?
)

object ScreenAssistHandoff {
    private val _snapshot = MutableStateFlow<ScreenAssistSnapshot?>(null)
    val snapshot = _snapshot.asStateFlow()

    @Volatile
    private var pendingResearchTopic: String? = null

    fun beginGoogleResearch(topic: String) {
        pendingResearchTopic = topic.trim().take(120)
        _snapshot.value = null
    }

    fun capture(snapshot: ScreenAssistSnapshot) {
        _snapshot.value = snapshot.copy(researchTopic = pendingResearchTopic)
    }

    fun clear() {
        _snapshot.value = null
        pendingResearchTopic = null
    }
}
