package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val TAG = "KittAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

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

class KittAiRepository {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private var cachedPromptKey: String = ""
    private var primaryModel: GenerativeModel? = null
    private var fallbackModel: GenerativeModel? = null

    private fun getOrCreateModels(systemPrompt: String): Pair<GenerativeModel, GenerativeModel> {
        val cleanPrompt = systemPrompt.ifBlank { DEFAULT_KITT_PROMPT }
        if (cachedPromptKey != cleanPrompt || primaryModel == null || fallbackModel == null) {
            primaryModel = createGeminiModel(
                modelName = PRIMARY_MODEL,
                level = ThinkingLevel.LOW,
                systemPrompt = cleanPrompt
            )
            fallbackModel = createGeminiModel(
                modelName = FALLBACK_MODEL,
                level = ThinkingLevel.MINIMAL,
                systemPrompt = cleanPrompt
            )
            cachedPromptKey = cleanPrompt
        }
        return requireNotNull(primaryModel) to requireNotNull(fallbackModel)
    }

    private fun createGeminiModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            temperature = 0.75f
            maxOutputTokens = 512
        }
    )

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
        systemPrompt: String,
        block: suspend (GenerativeModel) -> T
    ): T {
        val (primary, fallback) = getOrCreateModels(systemPrompt)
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

    suspend fun generateReply(
        provider: AiProvider,
        userText: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        onPartialText: (String) -> Unit
    ): String = when (provider) {
        AiProvider.GEMINI_AI_LOGIC -> generateWithGemini(
            userText = userText,
            history = history,
            systemPrompt = systemPrompt,
            onPartialText = onPartialText
        )
        AiProvider.POLLINATIONS -> generateWithPollinations(
            userText = userText,
            history = history,
            systemPrompt = systemPrompt,
            onPartialText = onPartialText
        )
        AiProvider.OFFLINE_DEMO -> generateDemoReply(
            userText = userText,
            onPartialText = onPartialText
        )
    }

    suspend fun verifyGeminiLink(systemPrompt: String): Result<Unit> = try {
        runWithFallback(systemPrompt) { model ->
            val response = model.generateContent("Respond with OK.")
            if (response.text.isNullOrBlank()) {
                throw IllegalStateException("Empty Gemini health response.")
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun generateWithGemini(
        userText: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        onPartialText: (String) -> Unit
    ): String {
        val chatHistory: List<Content> = history
            .filter { it.role == MessageRole.USER || it.role == MessageRole.KITT }
            .takeLast(12)
            .map { msg ->
                val role = if (msg.role == MessageRole.USER) "user" else "model"
                content(role) { text(msg.text) }
            }

        val reply = runWithFallback(systemPrompt) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(sanitizeForSpeech(buffer.toString()))
                }
            }
            buffer.toString()
        }

        val cleaned = sanitizeForSpeech(reply)
        if (cleaned.isBlank()) {
            throw IllegalStateException("Gemini returned an empty transmission.")
        }
        return cleaned
    }

    private suspend fun generateWithPollinations(
        userText: String,
        history: List<ChatMessage>,
        systemPrompt: String,
        onPartialText: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val messages = JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put("content", systemPrompt.ifBlank { DEFAULT_KITT_PROMPT })
            )
            history
                .filter { it.role == MessageRole.USER || it.role == MessageRole.KITT }
                .takeLast(8)
                .forEach { msg ->
                    put(
                        JSONObject()
                            .put("role", if (msg.role == MessageRole.USER) "user" else "assistant")
                            .put("content", msg.text)
                    )
                }
            put(JSONObject().put("role", "user").put("content", userText))
        }

        val payload = JSONObject()
            .put("model", "openai")
            .put("messages", messages)
            .put("temperature", 0.7)
            .toString()

        val request = Request.Builder()
            .url("https://text.pollinations.ai/openai")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                if (response.code == 429) {
                    throw IOException("Pollinations rate limit reached (HTTP 429). Try Gemini AI or Demo mode.")
                }
                throw IOException("Pollinations endpoint returned HTTP ${response.code}.")
            }
            val raw = response.body?.string().orEmpty().trim()
            if (raw.isBlank()) {
                throw IOException("Pollinations returned an empty response.")
            }
            val extracted = runCatching {
                val root = JSONObject(raw)
                val choices = root.optJSONArray("choices")
                if (choices != null && choices.length() > 0) {
                    choices.getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                } else {
                    raw
                }
            }.getOrDefault(raw)

            val cleaned = sanitizeForSpeech(extracted)
            onPartialText(cleaned)
            cleaned
        }
    }

    private suspend fun generateDemoReply(
        userText: String,
        onPartialText: (String) -> Unit
    ): String {
        delay(320)
        val lower = userText.lowercase()
        val response = when {
            "turbo" in lower || "boost" in lower ->
                "Turbo Boost is primed and molecular bonded shell integrity is at one hundred percent. I do hope you have checked for bridges this time."
            "status" in lower || "diagnostic" in lower || "system" in lower ->
                "All primary systems are nominal. Turbine propulsion, alpha circuit, and voice modulator are operating at peak efficiency."
            "hello" in lower || "hi" in lower || "hey" in lower ->
                "Hello. Knight Industries Two Thousand is at your service. What is our mission today?"
            "name" in lower || "who are you" in lower ->
                "I am KITT, the Knight Industries Two Thousand microprocessor voice module. Please try not to confuse me with an ordinary dashboard radio."
            "scan" in lower || "radar" in lower || "area" in lower ->
                "Perimeter scan complete. No hostile vehicles detected within two miles, though I did pick up a rather suspicious squirrel."
            "joke" in lower || "funny" in lower ->
                "I am a sophisticated cybernetic vehicle, not a stand-up comedian. However, watching humans parallel park never fails to amuse my sensors."
            "music" in lower || "sing" in lower ->
                "My audio circuitry was calibrated for tactical communications, though I admit the Knight Rider theme does have a rather commanding bassline."
            "pursuit" in lower || "fast" in lower || "speed" in lower ->
                "Engaging Pursuit Mode telemetry. Remember, safety first—unless we are leaping over a ravine in slow motion."
            "time" in lower || "date" in lower ->
                "My internal chronometer indicates it is precisely the right time to stay sharp and keep both hands on the wheel."
            else -> {
                val fallbacks = listOf(
                    "Understood. My sensors are logging that request now, and I remain ready for your next command.",
                    "A fascinating observation. In offline demo mode I cannot query the Foundation mainframe, yet my wit remains fully operational.",
                    "Right away. Shall I also activate the anamorphic scanner while you consider switching to Gemini AI for live intelligence?"
                )
                fallbacks[(userText.hashCode().ushr(1)) % fallbacks.size]
            }
        }
        onPartialText(response)
        return response
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("[*_`#]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
