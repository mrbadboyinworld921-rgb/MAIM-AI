package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ClaudeProxyClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(540, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun generate(
        proxyUrl: String,
        idToken: String,
        systemPrompt: String,
        messages: List<Pair<String, String>>
    ): String = withContext(Dispatchers.IO) {
        val endpoint = proxyUrl.trim().trimEnd('/')
        if (endpoint.isEmpty()) throw IllegalStateException("Claude backend URL is not configured")

        val apiMessages = JSONArray()
        messages.forEach { (role, text) ->
            val normalizedRole = if (role == "maim") "assistant" else "user"
            apiMessages.put(
                JSONObject()
                    .put("role", normalizedRole)
                    .put("content", text)
            )
        }

        val payload = JSONObject()
            .put("model", "claude-sonnet-5-5")
            .put("max_tokens", 128_000)
            .put("system", systemPrompt)
            .put("messages", apiMessages)

        val request = Request.Builder()
            .url("$endpoint/claude/messages")
            .header("Authorization", "Bearer $idToken")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val error = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                        ?: JSONObject(body).optString("error")
                }.getOrNull().orEmpty()
                throw IllegalStateException(
                    if (error.isNotBlank()) "Claude backend error: $error"
                    else "Claude backend returned HTTP ${response.code}"
                )
            }

            val content = JSONObject(body).optJSONArray("content") ?: JSONArray()
            buildString {
                for (index in 0 until content.length()) {
                    val item = content.optJSONObject(index) ?: continue
                    if (item.optString("type") == "text") append(item.optString("text"))
                }
            }.trim().ifBlank { "Claude returned an empty response." }
        }
    }
}
