package com.example.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "KnowledgeHarvester"

data class HarvestedKnowledge(
    val topic: String,
    val summary: String,
    val source: String
)

class KnowledgeHarvester {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .build()

    suspend fun harvestTopic(rawQuery: String, preferHindi: Boolean): HarvestedKnowledge? =
        withContext(Dispatchers.IO) {
            val cleanedTopic = cleanQuestionToTopic(rawQuery)
            if (cleanedTopic.length < 2) return@withContext null

            if (preferHindi) {
                fetchWikipediaSummary(cleanedTopic, "hi")?.let { return@withContext it }
            }
            fetchWikipediaSummary(cleanedTopic, "en")?.let { return@withContext it }
            fetchDuckDuckGoInstant(cleanedTopic)?.let { return@withContext it }
            null
        }

    private fun fetchWikipediaSummary(topic: String, lang: String): HarvestedKnowledge? {
        return try {
            val searchEncoded = URLEncoder.encode(topic, "UTF-8")
            val searchUrl = "https://$lang.wikipedia.org/w/api.php?action=opensearch&search=$searchEncoded&limit=1&namespace=0&format=json"
            val searchReq = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "MAIM-AI-Android/2.0")
                .build()
            val matchedTitle = client.newCall(searchReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val arr = org.json.JSONArray(body)
                val titles = arr.optJSONArray(1)
                titles?.optString(0)?.takeIf { it.isNotBlank() }
            } ?: topic

            val titleSlug = URLEncoder.encode(matchedTitle.replace(' ', '_'), "UTF-8")
            val summaryUrl = "https://$lang.wikipedia.org/api/rest_v1/page/summary/$titleSlug"
            val summaryReq = Request.Builder()
                .url(summaryUrl)
                .header("User-Agent", "MAIM-AI-Android/2.0")
                .build()
            client.newCall(summaryReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val extract = json.optString("extract", "").trim()
                val title = json.optString("title", matchedTitle).trim()
                if (extract.length < 20) return null
                val concise = extract.split(Regex("(?<=[.!?।])\\s+"))
                    .take(2)
                    .joinToString(" ")
                    .take(420)
                HarvestedKnowledge(
                    topic = title.ifEmpty { topic },
                    summary = concise,
                    source = "Wikipedia ($lang)"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia harvest failed for $topic ($lang)", e)
            null
        }
    }

    private fun fetchDuckDuckGoInstant(topic: String): HarvestedKnowledge? {
        return try {
            val encoded = URLEncoder.encode(topic, "UTF-8")
            val url = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "MAIM-AI-Android/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                val abstractText = json.optString("AbstractText", "").trim()
                val answer = json.optString("Answer", "").trim()
                val text = abstractText.ifBlank { answer }
                if (text.length < 15) return null
                val heading = json.optString("Heading", topic).ifBlank { topic }
                HarvestedKnowledge(
                    topic = heading,
                    summary = text.take(420),
                    source = "DuckDuckGo Knowledge"
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "DuckDuckGo harvest failed for $topic", e)
            null
        }
    }

    fun cleanQuestionToTopic(raw: String): String {
        return raw.trim()
            .replace(Regex("(?i)^(hey jarvis|jarvis|maim|ok maim)[,\\s]*"), "")
            .replace(
                Regex("(?i)^(what is|who is|who was|tell me about|explain|define|meaning of|about|what are|how does)\\s+"),
                ""
            )
            .replace(
                Regex("(?i)\\s+(kya hai|kya hota hai|kya hoti hai|kaun hai|kaun tha|ke bare mein batao|ke baare mein batao|samjhao|batao)$"),
                ""
            )
            .replace(Regex("[?।!]+$"), "")
            .trim()
    }
}
