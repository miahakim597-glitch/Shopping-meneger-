package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiInsightsViewModel"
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
    "deadline exceeded",
)

data class ShopAiReport(
    val headline: String,
    val summary: String,
    val restockActions: List<String>,
    val dueRecoveryTips: List<String>,
    val profitOpportunities: List<String>,
)

sealed interface AiInsightUiState {
    data object Idle : AiInsightUiState
    data object Loading : AiInsightUiState
    data class Streaming(val partialText: String) : AiInsightUiState
    data class Success(val report: ShopAiReport) : AiInsightUiState
    data class Error(val message: String) : AiInsightUiState
}

class AiInsightsViewModel : ViewModel() {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short punchy title for the shop insight report"),
            "summary" to Schema.string(description = "2-3 sentence executive summary of shop health"),
            "restockActions" to Schema.array(
                items = Schema.string(),
                description = "3-4 concrete stock restock or fast-moving product recommendations",
            ),
            "dueRecoveryTips" to Schema.array(
                items = Schema.string(),
                description = "2-3 actionable due collection tips for customers",
            ),
            "profitOpportunities" to Schema.array(
                items = Schema.string(),
                description = "3 concrete ideas to grow revenue and net profit for this business type",
            ),
        ),
    )

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL),
        )
    }

    private val _reportState = MutableStateFlow<AiInsightUiState>(AiInsightUiState.Idle)
    val reportState: StateFlow<AiInsightUiState> = _reportState.asStateFlow()

    private val _answerState = MutableStateFlow<UiState<String>?>(null)
    val answerState: StateFlow<UiState<String>?> = _answerState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun generateShopInsights(contextSnapshot: String, langCode: String) {
        viewModelScope.launch {
            _reportState.value = AiInsightUiState.Loading
            val targetLang = if (langCode == "bn") "Bengali (বাংলা)" else "English"
            val prompt = """
                You are an expert retail business advisor for HAKIM SHOP MANAGER in Bangladesh (currency: ৳ BDT).
                Analyze the following live shop snapshot and return practical, specific recommendations in $targetLang.
                Keep each bullet concise, realistic, and tailored to the shop's business category.

                SHOP DATA:
                $contextSnapshot
            """.trimIndent()

            try {
                val jsonString = runWithFallback(
                    primary = primaryReportModel,
                    fallback = fallbackReportModel,
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _reportState.value = AiInsightUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _reportState.value = AiInsightUiState.Error("Empty AI response received.")
                    return@launch
                }

                val json = JSONObject(jsonString)
                val report = ShopAiReport(
                    headline = json.optString("headline", "Business Insights"),
                    summary = json.optString("summary", ""),
                    restockActions = json.optJSONArray("restockActions").toStringList(),
                    dueRecoveryTips = json.optJSONArray("dueRecoveryTips").toStringList(),
                    profitOpportunities = json.optJSONArray("profitOpportunities").toStringList(),
                )
                _reportState.value = AiInsightUiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI insights timed out after fallback", e)
                _reportState.value = AiInsightUiState.Error("Request timed out. Please check internet and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI insights generation failed", e)
                _reportState.value = AiInsightUiState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }

    fun askBusinessQuestion(question: String, contextSnapshot: String, langCode: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _answerState.value = UiState.Loading
            val targetLang = if (langCode == "bn") "Bengali (বাংলা)" else "English"
            val prompt = """
                Answer the shop owner's question concisely in $targetLang using the HAKIM SHOP MANAGER data below.
                Currency is Bangladeshi Taka (৳).

                SHOP DATA:
                $contextSnapshot

                QUESTION: $question
            """.trimIndent()
            try {
                val fullText = runWithFallback(
                    primary = primaryChatModel,
                    fallback = fallbackChatModel,
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _answerState.value = UiState.Success(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isBlank()) {
                    _answerState.value = UiState.Error("Empty response received.")
                } else {
                    _answerState.value = UiState.Success(fullText)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Q&A timed out", e)
                _answerState.value = UiState.Error("Timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Q&A failed", e)
                _answerState.value = UiState.Error(e.localizedMessage ?: "Failed to answer question.")
            }
        }
    }

    private fun org.json.JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotBlank() } }
    }
}
