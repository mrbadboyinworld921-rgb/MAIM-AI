package com.example.ai

import android.graphics.Bitmap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale

class MaimBrainRepository {

    fun analyzeImageLocally(
        bitmap: Bitmap,
        honorific: String,
        languageMode: LanguageMode = LanguageMode.AUTO
    ): String {
        val w = bitmap.width
        val h = bitmap.height
        val orientation = when {
            w > h -> "landscape"
            h > w -> "portrait"
            else -> "square"
        }
        val sample = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var totalLum = 0.0
        var totalR = 0L
        var totalG = 0L
        var totalB = 0L
        var minLum = 255.0
        var maxLum = 0.0

        for (x in 0 until 24) {
            for (y in 0 until 24) {
                val px = sample.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                totalR += r
                totalG += g
                totalB += b
                val lum = 0.299 * r + 0.587 * g + 0.114 * b
                totalLum += lum
                if (lum < minLum) minLum = lum
                if (lum > maxLum) maxLum = lum
            }
        }
        val pixels = 24.0 * 24.0
        val avgLum = (totalLum / pixels).toInt()
        val contrast = (maxLum - minLum).toInt()
        val avgR = totalR / pixels
        val avgG = totalG / pixels
        val avgB = totalB / pixels

        val dominantColor = when {
            avgR > avgG + 28 && avgR > avgB + 28 -> "warm red-orange"
            avgG > avgR + 20 && avgG > avgB + 20 -> "natural green"
            avgB > avgR + 24 && avgB > avgG + 20 -> "cool blue"
            avgR > 180 && avgG > 180 && avgB > 180 -> "bright white-silver"
            avgR < 65 && avgG < 65 && avgB < 65 -> "deep dark charcoal"
            else -> "balanced multi-tone"
        }

        val lighting = when {
            avgLum > 175 -> "bright daylight"
            avgLum < 70 -> "low-light night"
            else -> "balanced lighting"
        }

        val contrastNote = if (contrast > 140) "high dynamic contrast" else "soft tonal range"

        return when (languageMode) {
            LanguageMode.HINDI ->
                "$honorific, मैंने इस इमेज को अपने लोकल न्यूरल सिस्टम से स्कैन किया है। यह ${w}x${h} पिक्सल की $orientation तस्वीर है, जिसमें $dominantColor रंग, $lighting और $contrastNote है।"
            LanguageMode.HINGLISH ->
                "$honorific, maine is image ko bina kisi external AI ke apne built-in vision engine se scan kiya hai. Yeh ${w}x${h} pixel ki $orientation photo hai jisme $dominantColor tones, $lighting aur $contrastNote dikh raha hai."
            else ->
                "$honorific, MAIM's built-in vision core analyzed this $orientation image locally (${w}x${h} pixels) with $dominantColor tones, $lighting, and $contrastNote."
        }
    }

    fun streamImageAnalysis(
        bitmap: Bitmap,
        userPrompt: String,
        languageMode: LanguageMode,
        honorific: String
    ): Flow<String> = flow {
        emit(analyzeImageLocally(bitmap, honorific, languageMode))
    }

    fun summarizeDocumentOrWebLocally(
        sourceLabel: String,
        extractedText: String,
        honorific: String,
        userQuestion: String = "",
        languageMode: LanguageMode = LanguageMode.AUTO
    ): String {
        val cleaned = extractedText.replace(Regex("\\s+"), " ").trim()
        val sentences = cleaned
            .split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }
            .filter { it.length in 22..280 }

        val questionKeywords = userQuestion.lowercase(Locale.ROOT)
            .split(Regex("[^a-zA-Z0-9\\u0900-\\u097F]+"))
            .filter { it.length >= 3 }
            .toSet()

        val scored = sentences.mapIndexed { idx, s ->
            val lower = s.lowercase(Locale.ROOT)
            val queryHits = questionKeywords.count { lower.contains(it) } * 5
            val posBoost = if (idx < 3) 2 else 0
            val lengthScore = if (s.length in 45..180) 2 else 0
            s to (queryHits + posBoost + lengthScore)
        }

        val highlights = scored
            .sortedByDescending { it.second }
            .take(4)
            .map { it.first }
            .ifEmpty { listOf(cleaned.take(320).trim()) }

        return when (languageMode) {
            LanguageMode.HINDI ->
                "$honorific, $sourceLabel का मुख्य सारांश: ${highlights.joinToString(" ")}"
            LanguageMode.HINGLISH ->
                "$honorific, $sourceLabel ka offline summary yeh hai: ${highlights.joinToString(" ")}"
            else ->
                "$honorific, built-in summary of $sourceLabel: ${highlights.joinToString(" ")}"
        }
    }

    fun streamDocumentOrWebSummary(
        sourceLabel: String,
        extractedText: String,
        userQuestion: String,
        languageMode: LanguageMode,
        honorific: String
    ): Flow<String> = flow {
        emit(
            summarizeDocumentOrWebLocally(
                sourceLabel = sourceLabel,
                extractedText = extractedText,
                honorific = honorific,
                userQuestion = userQuestion,
                languageMode = languageMode
            )
        )
    }
}
