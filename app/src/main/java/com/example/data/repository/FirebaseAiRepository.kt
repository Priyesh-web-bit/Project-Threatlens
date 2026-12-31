package com.example.data.repository

import android.util.Log
import com.example.data.local.CheckupAiRecommendation
import com.example.data.local.CheckupAiReport
import com.example.data.local.CheckupCategory
import com.example.data.local.CveEntity
import com.example.data.local.NewsArticleEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private val THREATLENS_SYSTEM_PROMPT = """
    You are ThreatLens AI, an elite cybersecurity intelligence analyst and incident responder.
    Your job is to explain vulnerabilities, decode complex security reports, map threats to MITRE ATT&CK,
    and provide actionable defensive remediation and detection guidance.
    Format answers cleanly for mobile readability:
    - Use concise section headers starting with "## " (for example: ## Summary, ## Attack Vector, ## Defensive Actions).
    - Use bullet points with "• " for checklists and takeaways.
    - Keep tone sharp, calm, accurate, and defensive-only. Never provide weaponized exploit code or offensive payloads.
    - If a user pastes a complicated security report, break it down into plain English first, then highlight concrete actions.
""".trimIndent()

class FirebaseAiRepository : AiRepository {
    override val isLiveGeminiEnabled: Boolean = true

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(THREATLENS_SYSTEM_PROMPT) }
        )
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL; LOW keeps reasoning smart and fast.
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun streamWithFallback(
        prompt: String,
        onChunk: suspend (String) -> Unit
    ): String {
        suspend fun runAttempt(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { runAttempt(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to flash-lite", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) { runAttempt(fallbackModel) }
    }

    override fun streamAnalysis(
        userPrompt: String,
        contextCve: CveEntity?,
        contextArticle: NewsArticleEntity?
    ): Flow<String> = flow {
        val fullPrompt = buildContextualPrompt(userPrompt, contextCve, contextArticle)
        try {
            val result = streamWithFallback(fullPrompt) { accumulated ->
                emit(accumulated)
            }
            if (result.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response. Please try rephrasing your question.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out after fallback", e)
            throw IllegalStateException("Analysis timed out. Check your connection and try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic inference failed", e)
            throw e
        }
    }

    private fun buildContextualPrompt(
        userPrompt: String,
        cve: CveEntity?,
        article: NewsArticleEntity?
    ): String {
        val contextBlock = buildString {
            if (cve != null) {
                appendLine("[ATTACHED CVE INTELLIGENCE]")
                appendLine("CVE ID: ${cve.id}")
                appendLine("Title: ${cve.title}")
                appendLine("Vendor / Product: ${cve.vendor} / ${cve.product}")
                appendLine("Severity: ${cve.severity} | CVSS: ${cve.cvssScore ?: "N/A"}")
                appendLine("Known Exploited (CISA KEV): ${cve.isKev} | Ransomware Linked: ${cve.ransomwareUse}")
                if (cve.dueDate.isNotBlank()) appendLine("CISA Patch Due: ${cve.dueDate}")
                if (cve.requiredAction.isNotBlank()) appendLine("Required Action: ${cve.requiredAction}")
                if (cve.cwes.isNotBlank()) appendLine("CWEs: ${cve.cwes}")
                appendLine("Description: ${cve.description}")
                appendLine()
            } else if (article != null) {
                appendLine("[ATTACHED SECURITY NEWS BRIEF]")
                appendLine("Source: ${article.sourceName} (${article.category})")
                appendLine("Headline: ${article.title}")
                appendLine("Published: ${article.publishedDisplay}")
                appendLine("Summary: ${article.summary}")
                appendLine("URL: ${article.articleUrl}")
                appendLine()
            }
        }
        return "${contextBlock}User Request:\n$userPrompt"
    }

    private val checkupSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(
                description = "Concise 2-sentence personalized security posture summary"
            ),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short actionable checklist title under 8 words"),
                        "category" to Schema.string(description = "One of: Passwords & Auth, Device & Updates, Network & Wi-Fi, Phishing & Fraud, Privacy & Backups"),
                        "action" to Schema.string(description = "Clear plain-English step to complete this improvement"),
                        "priority" to Schema.enumeration(values = listOf("HIGH", "MEDIUM", "LOW"))
                    )
                ),
                description = "4 to 6 prioritized personalized security improvement actions"
            )
        )
    )

    private fun checkupConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = checkupSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCheckupModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = checkupConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCheckupModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = checkupConfig(ThinkingLevel.MINIMAL)
        )
    }

    override suspend fun generateCheckupRecommendations(
        overallScore: Int,
        categoryScores: Map<CheckupCategory, Int>
    ): CheckupAiReport {
        val breakdownText = CheckupCategory.entries.joinToString("\n") { cat ->
            "- ${cat.label}: ${categoryScores[cat] ?: 0}/100"
        }
        val prompt = """
            Analyze this user's Personal Security Checkup results and generate personalized, practical, defensive recommendations.
            Focus especially on the lowest-scoring categories and real-world fraud/phishing safety (including OTP/UPI/social engineering hygiene).
            Overall Score: $overallScore/100
            Category Breakdown:
            $breakdownText
        """.trimIndent()

        suspend fun runStructured(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            return buffer.toString()
        }

        val rawJson = try {
            try {
                withTimeout(PRIMARY_TIMEOUT_MS) { runStructured(primaryCheckupModel) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Primary checkup model timed out; falling back", e)
                withTimeout(FALLBACK_TIMEOUT_MS) { runStructured(fallbackCheckupModel) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) throw e
                Log.w(TAG, "Primary checkup model hit transient error; falling back", e)
                withTimeout(FALLBACK_TIMEOUT_MS) { runStructured(fallbackCheckupModel) }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Checkup recommendations timed out after fallback", e)
            throw IllegalStateException("Recommendation request timed out. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty security report.")
        }

        val json = JSONObject(rawJson)
        val summary = json.optString("summary").ifBlank {
            "Your Personal Security Checkup score is $overallScore/100. Focus on your lowest-scoring areas first."
        }
        val arr = json.optJSONArray("recommendations")
        val recommendations = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val action = obj.optString("action").trim()
                    if (title.isNotEmpty() && action.isNotEmpty()) {
                        add(
                            CheckupAiRecommendation(
                                title = title,
                                category = obj.optString("category", "General"),
                                action = action,
                                priority = obj.optString("priority", "MEDIUM")
                            )
                        )
                    }
                }
            }
        }
        return CheckupAiReport(summary = summary, recommendations = recommendations)
    }
}
