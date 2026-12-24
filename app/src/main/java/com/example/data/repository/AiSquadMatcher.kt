package com.example.data.repository

import android.util.Log
import com.example.data.model.PlayerCardDoc
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiSquadMatcher"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val SQUAD_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val SQUAD_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val SQUAD_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiSquadPick(
    val player: PlayerCardDoc,
    val matchScore: Int,
    val reason: String,
)

class AiSquadMatcher {
    private val matchSchema = Schema.obj(
        properties = mapOf(
            "selectedUserId" to Schema.string(
                description = "Exact userId of the single best matching player from the provided candidates list.",
            ),
            "matchScore" to Schema.integer(
                description = "Compatibility score from 0 to 100 based on platform, game interest, and play style.",
            ),
            "reason" to Schema.string(
                description = "One concise sentence (under 22 words) explaining why this player is a good teammate match.",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = matchSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL returns HTTP 400)
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || SQUAD_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return SQUAD_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || SQUAD_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun pickBestMatch(
        myPlatform: String,
        myStatusNote: String,
        targetGameTitle: String?,
        candidates: List<PlayerCardDoc>,
    ): Result<AiSquadPick> {
        if (candidates.isEmpty()) {
            return Result.failure(IllegalArgumentException("No available players to match."))
        }

        val prompt = buildString {
            appendLine("You are a smart squad matchmaker for the omegame gaming app.")
            appendLine("Choose the single best teammate from the real waiting players listed below.")
            appendLine("Player seeking a teammate:")
            appendLine("- Preferred platform: ${myPlatform.ifBlank { "PC" }}")
            if (!targetGameTitle.isNullOrBlank()) {
                appendLine("- Looking to play: $targetGameTitle")
            }
            if (myStatusNote.isNotBlank()) {
                appendLine("- Play style / note: $myStatusNote")
            }
            appendLine()
            appendLine("Available candidates (pick strictly one exact userId from this list):")
            candidates.forEachIndexed { index, p ->
                val tag = p.accountNumber?.let { "#$it" } ?: p.accountId.ifBlank { "player" }
                append("${index + 1}. userId=\"${p.userId}\" | name=\"${p.displayName}\" ($tag) | platform=\"${p.preferredPlatform}\"")
                if (p.lookingForGameTitle.isNotBlank()) {
                    append(" | game=\"${p.lookingForGameTitle}\"")
                }
                if (p.statusNote.isNotBlank()) {
                    append(" | note=\"${p.statusNote}\"")
                }
                appendLine()
            }
            appendLine()
            appendLine("Prioritize same game, compatible platform (or Cross-Play), and compatible play style.")
            appendLine("Return ONLY the selectedUserId from the list above, an integer matchScore (0-100), and a concise 1-sentence reason.")
        }

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty match response."))
            }

            val obj = JSONObject(jsonString)
            val chosenId = obj.optString("selectedUserId", "").trim()
            val chosenPlayer = candidates.firstOrNull { it.userId == chosenId }
                ?: return Result.failure(IllegalStateException("AI returned an unrecognized player selection. Please try again."))
            val score = obj.optInt("matchScore", 80).coerceIn(0, 100)
            val reason = obj.optString("reason", "").trim()
                .ifBlank { "Compatible platform and available to squad up right now." }

            Result.success(
                AiSquadPick(
                    player = chosenPlayer,
                    matchScore = score,
                    reason = reason,
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI squad matching timed out after fallback", e)
            Result.failure(Exception("AI matchmaking timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI squad matching failed", e)
            Result.failure(e)
        }
    }
}
