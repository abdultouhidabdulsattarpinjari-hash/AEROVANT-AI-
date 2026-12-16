package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.model.ChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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

private const val TAG = "AiRepository"
private const val PRIMARY_TIMEOUT_MS = 22_000L
private const val FALLBACK_TIMEOUT_MS = 30_000L
private const val IMAGE_TIMEOUT_MS = 22_000L

private val SUPPORTED_TEXT_MODELS = setOf(
    "gemini-4-hydrogen",
    "gemini-3.5-flash-lite",
    "gemini-3.8-flash"
)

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

class AiRepository(
    private val freeModelRepo: FreeModelApiRepository = FreeModelApiRepository()
) {

    constructor() : this(freeModelRepo = FreeModelApiRepository())

    private fun resolveTextModelName(requested: String?): String {
        val candidate = requested?.trim().orEmpty()
        return if (candidate in SUPPORTED_TEXT_MODELS) candidate else "gemini-4-hydrogen"
    }

    private suspend fun tryStreamViaFreeModel(
        context: Context?,
        requestedModel: String?,
        systemInstruction: String?,
        history: List<ChatMessage>,
        userPrompt: String,
        image: Bitmap? = null,
        emitSnapshot: suspend (String) -> Unit
    ): Boolean {
        val modelId = requestedModel?.trim().orEmpty()
        if (modelId.isBlank() || !freeModelRepo.isFreeModelId(context, modelId)) return false
        if (!FreeModelApiRepository.hasConfiguredKey(context)) return false

        return try {
            var emittedAny = false
            freeModelRepo.streamChatCompletion(
                context = context,
                modelId = modelId,
                systemInstruction = systemInstruction,
                history = history,
                userPrompt = userPrompt,
                attachedImage = image
            ).collect { snapshot ->
                if (snapshot.isNotEmpty()) {
                    emittedAny = true
                    emitSnapshot(snapshot)
                }
            }
            emittedAny
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FreeModel gateway ($modelId) fell back to Firebase AI: ${e.message}")
            false
        }
    }

    private fun thinkingLevelFor(modelName: String): ThinkingLevel =
        if (modelName == "gemini-3.5-flash-lite") ThinkingLevel.MINIMAL else ThinkingLevel.LOW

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

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction?.let { content { text(it) } },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun createImageModel(modelName: String): GenerativeModel {
        val safeModel = when (modelName) {
            "gemini-3-pro-image", "gemini-3.1-flash-lite-image", "gemini-nano-banana-2.1" -> modelName
            else -> "gemini-nano-banana-2.1"
        }
        return Firebase.ai.generativeModel(
            modelName = safeModel,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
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
            Log.w(TAG, "Primary model hit transient error; falling back to lite model", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Builds strictly valid alternating user -> model history for Gemini startChat().
     * Drops welcome greetings, empty/streaming bubbles, error bubbles, and guarantees
     * history begins with "user" and ends with "model" before sendMessageStream().
     */
    private fun sanitizeChatHistory(history: List<ChatMessage>): List<Content> {
        val validMessages = history.filter { msg ->
            msg.text.isNotBlank() &&
                !msg.isStreaming &&
                !msg.text.startsWith("Error:", ignoreCase = true)
        }

        val alternating = mutableListOf<ChatMessage>()
        for (msg in validMessages) {
            val normalizedRole = if (msg.role == "user") "user" else "model"
            if (alternating.isEmpty()) {
                if (normalizedRole == "user") {
                    alternating.add(msg)
                }
            } else {
                val lastRole = if (alternating.last().role == "user") "user" else "model"
                if (normalizedRole != lastRole) {
                    alternating.add(msg)
                }
            }
        }

        if (alternating.lastOrNull()?.role == "user") {
            alternating.removeAt(alternating.lastIndex)
        }

        return alternating.map { msg ->
            content(if (msg.role == "user") "user" else "model") {
                text(msg.text)
            }
        }
    }

    /**
     * 1. Tool Execution Stream: emits the clean accumulated text snapshot so far.
     * Automatically resets buffer cleanly if failover from primary to fallback occurs.
     */
    fun executeToolStream(
        systemPrompt: String,
        userPrompt: String,
        modelOverride: String? = null,
        context: Context? = null
    ): Flow<String> = flow {
        if (tryStreamViaFreeModel(context, modelOverride, systemPrompt, emptyList(), userPrompt) { emit(it) }) {
            return@flow
        }

        val primaryName = resolveTextModelName(modelOverride)
        val primary = createModel(primaryName, thinkingLevelFor(primaryName), systemPrompt)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
    }

    /**
     * 1b. Multimodal Tool Execution Stream (Text + Optional Bitmap Photo for Notes/Math/Diagrams).
     * Emits accumulated text snapshot cleanly with automatic failover to lite model.
     */
    fun executeMultimodalToolStream(
        systemPrompt: String,
        userPrompt: String,
        image: Bitmap? = null,
        modelOverride: String? = null,
        context: Context? = null
    ): Flow<String> = flow {
        if (image == null) {
            executeToolStream(systemPrompt, userPrompt, modelOverride, context).collect { emit(it) }
            return@flow
        }

        if (tryStreamViaFreeModel(context, modelOverride, systemPrompt, emptyList(), userPrompt, image) { emit(it) }) {
            return@flow
        }

        val primaryName = resolveTextModelName(modelOverride)
        val primary = createModel(primaryName, thinkingLevelFor(primaryName), systemPrompt)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        val requestContent = content {
            image(image)
            text(userPrompt)
        }

        runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
    }

    /**
     * 2. Chat Multi-turn Stream: emits clean accumulated text snapshot so far.
     */
    fun chatStream(
        history: List<ChatMessage>,
        newMessage: String,
        selectedModel: String = "gemini-4-hydrogen",
        context: Context? = null
    ): Flow<String> = flow {
        val systemDirective = "You are AEROVANT AI, an intelligent, helpful AI assistant built for productivity, creativity, video direction, and development. Be clear, direct, and actionable."
        if (tryStreamViaFreeModel(context, selectedModel, systemDirective, history, newMessage) { emit(it) }) {
            return@flow
        }

        val primaryName = resolveTextModelName(selectedModel)
        val primary = createModel(primaryName, thinkingLevelFor(primaryName), systemDirective)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemDirective)
        val formattedHistory = sanitizeChatHistory(history)

        runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            val chat = model.startChat(history = formattedHistory)
            chat.sendMessageStream(newMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
    }

    /**
     * 3. High-Resolution Watermark-Free Image Generation via Firebase AI Logic:
     * Supports "gemini-nano-banana-2.1" (default), "gemini-3-pro-image" (Studio Pro),
     * and "gemini-3.1-flash-lite-image" (Ultra-fast Lite).
     */
    suspend fun generateImage(
        prompt: String,
        aspectRatio: String = "16:9 (Landscape)",
        preferredModel: String = "gemini-nano-banana-2.1"
    ): Result<Bitmap> {
        val ratioDirective = when {
            aspectRatio.contains("9:16") -> "vertical 9:16 cinema aspect ratio"
            aspectRatio.contains("1:1") -> "square 1:1 studio aspect ratio"
            else -> "widescreen 16:9 cinema aspect ratio"
        }
        val enhancedPrompt = "$prompt. Framing: $ratioDirective. Masterpiece ultra-sharp 4K photorealistic film still, ARRI Alexa 65 lens clarity, rich natural lighting and textures, strictly zero text, zero captions, zero watermarks, zero logos."

        val candidates = listOf(
            preferredModel,
            "gemini-3.1-flash-lite-image"
        ).distinct()

        var lastError: Throwable = IllegalStateException("No image was returned by the generative model.")

        for (modelId in candidates) {
            try {
                val model = createImageModel(modelId)
                val response = withTimeout(IMAGE_TIMEOUT_MS) {
                    model.generateContent(enhancedPrompt)
                }
                val imagePart = response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()

                val bitmap = imagePart?.image
                if (bitmap != null) {
                    return Result.success(bitmap)
                }
            } catch (e: TimeoutCancellationException) {
                lastError = IllegalStateException("Image generation timed out after 60 seconds.")
            } catch (e: QuotaExceededException) {
                lastError = IllegalStateException("AI image generation quota exceeded. Please try again later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                if (msg.contains("App Check", ignoreCase = true)) {
                    return Result.failure(e)
                }
                Log.w(TAG, "Gemini image model $modelId failed, trying next model", e)
                lastError = e
            }
        }
        return Result.failure(lastError)
    }

    /**
     * 4. Splits a video storyline into 3 cohesive sequential visual shots (Opening -> Action Beat -> Finale)
     * with character & lighting continuity for multi-scene 1080p cinema MP4 rendering.
     */
    suspend fun generateThreeScenePrompts(
        storyline: String,
        visualStyle: String,
        aspectRatio: String
    ): List<String> {
        val cleanStory = storyline.trim().take(700)
        val fallbackShots = listOf(
            "Opening wide establishing cinematic shot: $cleanStory. Style: $visualStyle, $aspectRatio, dramatic atmosphere, razor-sharp 8K cinema still, no text, no watermark.",
            "Dynamic medium close-up action beat continuing the exact same scene and character: $cleanStory. Style: $visualStyle, $aspectRatio, volumetric cinematic lighting, ultra-detailed 8K still, no text, no watermark.",
            "Climactic dramatic finale shot revealing the tension peak of the same scene: $cleanStory. Style: $visualStyle, $aspectRatio, epic composition, ARRI Alexa 65 cinema realism, no text, no watermark."
        )

        return try {
            val planner = createModel(
                modelName = "gemini-3.5-flash-lite",
                level = ThinkingLevel.MINIMAL,
                systemInstruction = "You are a Hollywood cinematographer. Split the user's video concept into exactly 3 sequential visual image prompts separated by the delimiter |||. Maintain identical character appearance, costume, environment, and lighting across all 3 shots. Each prompt must be 1-2 vivid sentences with no text, no watermarks, and no numbering."
            )
            val response = withTimeout(8_000L) {
                planner.generateContent("Storyline: $cleanStory\nVisual style: $visualStyle\nAspect ratio: $aspectRatio\nReturn 3 sequential shot prompts separated ONLY by |||")
            }
            val parsed = response.text.orEmpty()
                .split("|||")
                .map { it.trim().removePrefix("Shot 1:").removePrefix("Shot 2:").removePrefix("Shot 3:").trim() }
                .filter { it.length > 20 }
                .take(3)

            if (parsed.size == 3) parsed else fallbackShots
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "3-scene planner fell back to deterministic shot breakdown", e)
            fallbackShots
        }
    }
}
