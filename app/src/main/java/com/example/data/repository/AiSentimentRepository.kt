package com.example.data.repository

import android.util.Log
import com.example.data.model.AiSentimentResult
import com.example.data.model.DealItem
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

private const val TAG = "AiSentimentRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

class AiSentimentRepository {
    private val sentimentSchema = Schema.obj(
        properties = mapOf(
            "pros" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 concise positive highlights praised by players and critics.",
            ),
            "cons" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 concise drawbacks or caveats noted by players.",
            ),
            "recentSentiment" to Schema.string(
                description = "2 sentence summary of recent player mood and value at the current sale price.",
            ),
            "verdict" to Schema.string(
                description = "Punchy 1-sentence buy/wait/claim verdict.",
            ),
            "sentimentScore" to Schema.integer(
                description = "Overall sentiment score from 0 to 100.",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sentimentSchema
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
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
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

    suspend fun analyzeGameSentiment(deal: DealItem): Result<AiSentimentResult> {
        val prompt = buildString {
            appendLine("You are a video game review analyst for a deal-tracking app.")
            appendLine("Provide a concise, objective player & critic sentiment summary for this game:")
            appendLine("Title: ${deal.title}")
            appendLine("Current Best Price: $${"%.2f".format(deal.salePrice)} on ${deal.storeName} (Retail: $${"%.2f".format(deal.normalPrice)}, ${deal.savingsPct.toInt()}% off)")
            appendLine("Historical Low: $${"%.2f".format(deal.cheapestEver)}")
            if (deal.metacriticScore > 0) appendLine("Metacritic Score: ${deal.metacriticScore}/100")
            if (deal.steamRatingPct > 0) appendLine("Steam Rating: ${deal.steamRatingPct}% (${deal.steamRatingText}, ${deal.steamRatingCount} reviews)")
            appendLine("Keep each Pro/Con bullet under 12 words. Mention whether the current price makes it a strong buy or wait.")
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
                return Result.failure(IllegalStateException("AI returned an empty sentiment response."))
            }

            val obj = JSONObject(jsonString)
            val prosArr = obj.getJSONArray("pros")
            val consArr = obj.getJSONArray("cons")
            val pros = (0 until prosArr.length()).map { prosArr.getString(it) }.take(6)
            val cons = (0 until consArr.length()).map { consArr.getString(it) }.take(6)
            val sentiment = obj.getString("recentSentiment")
            val verdict = obj.getString("verdict")
            val score = obj.optInt("sentimentScore", 80).coerceIn(0, 100)

            Result.success(
                AiSentimentResult(
                    pros = pros,
                    cons = cons,
                    recentSentiment = sentiment,
                    verdict = verdict,
                    sentimentScore = score,
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI sentiment timed out after fallback", e)
            Result.failure(Exception("AI analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI sentiment generation failed", e)
            Result.failure(e)
        }
    }
}
