package com.example.security

import android.net.Uri
import com.example.BuildConfig
import java.security.MessageDigest
import java.util.Locale

data class ThreatCheckResult(
    val blocked: Boolean,
    val threatType: String = "",
    val reason: String = ""
)

class CyberShieldEngine {

    private val emailRegex = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")

    private val injectionPatterns = listOf(
        Regex("(?i)(?:\\bunion\\b\\s+\\bselect\\b|\\bdrop\\b\\s+\\btable\\b|\\bdelete\\b\\s+\\bfrom\\b|';\\s*--)") to
            "SQL Injection Signature",
        Regex("(?i)(?:<\\s*script\\b|javascript:|onerror\\s*=|onload\\s*=)") to
            "XSS / Script Injection",
        Regex("(?i)(?:;\\s*rm\\s+-rf|&&\\s*rm\\s+-rf|\\|\\s*bash|\\|\\s*sh\\b|/etc/passwd)") to
            "Shell Command Injection"
    )

    fun isVerifiedOwnerEmail(candidateEmail: String?): Boolean {
        val normalized = candidateEmail?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isBlank()) return false
        val expectedHash = BuildConfig.OWNER_EMAIL_SHA256.trim().lowercase(Locale.ROOT)
        if (expectedHash.isBlank()) return false
        val actualHash = sha256Hex(normalized)
        return MessageDigest.isEqual(
            actualHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun checkAndRedactOwnerEmailCredential(rawMessage: String): Pair<Boolean, String> {
        var matchedOwner = false
        val redacted = emailRegex.replace(rawMessage) { match ->
            if (isVerifiedOwnerEmail(match.value)) {
                matchedOwner = true
                "[OWNER CREDENTIAL VERIFIED]"
            } else {
                match.value
            }
        }
        return matchedOwner to redacted
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun inspectInput(rawText: String, strictFirewall: Boolean): ThreatCheckResult {
        if (!strictFirewall) return ThreatCheckResult(blocked = false)
        for ((pattern, label) in injectionPatterns) {
            if (pattern.containsMatchIn(rawText)) {
                return ThreatCheckResult(
                    blocked = true,
                    threatType = "INJECTION_BLOCKED",
                    reason = "Defensive Cyber Shield blocked suspicious $label payload."
                )
            }
        }
        return ThreatCheckResult(blocked = false)
    }

    fun validateExternalUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty URL."))
        }
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("javascript:") ||
            lower.startsWith("file:") ||
            lower.startsWith("content:") ||
            lower.startsWith("data:")
        ) {
            return Result.failure(SecurityException("Blocked unsafe URL scheme: $lower"))
        }

        val normalized = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val host = Uri.parse(normalized).host?.lowercase(Locale.ROOT).orEmpty()
        if (host.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid website domain."))
        }
        val isInternalHost = host == "localhost" ||
            host.startsWith("127.") ||
            host.startsWith("10.") ||
            host.startsWith("192.168.") ||
            host.startsWith("169.254.") ||
            host == "0.0.0.0"

        if (isInternalHost) {
            return Result.failure(SecurityException("Cyber Shield blocked restricted local/internal network target ($host)."))
        }

        return Result.success(normalized)
    }
}
