package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.model.AiModelInfo
import com.example.model.AvailableFreeModelCatalog
import com.example.model.ChatMessage
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

private const val TAG = "FreeModelApiRepo"
private const val FREEMODEL_PLACEHOLDER = "YOUR_FREEMODEL_API_KEY_HERE"
private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

/**
 * Unified OpenAI-compatible client for FreeModel (https://freemodel.in/v1):
 * - Chat Completions Streaming (/v1/chat/completions)
 * - Live Model Catalog Sync (/v1/models)
 * - Text Embeddings (/v1/embeddings)
 *
 * Supports all 7 FreeModel Free Plan models:
 * DeepSeek V4.1 Flash, GPT-6.2 Astra, GPT-6 Luna, Grok 4.7,
 * Claude Haiku 5.5, GLM-5.3 Flash, and Qwen 3.8 Omni Flash (plus any live synced models).
 */
class FreeModelApiRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(18, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    fun isFreeModelId(context: Context?, modelId: String): Boolean {
        if (AvailableFreeModelCatalog.isBuiltInFreeModelId(modelId)) return true
        val dynamic = getCachedDynamicModels(context)
        return dynamic.any { it.id == modelId }
    }

    fun streamChatCompletion(
        context: Context?,
        modelId: String,
        systemInstruction: String?,
        history: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap? = null
    ): Flow<String> = flow {
        val apiKey = getApiKey(context)
        if (apiKey.isBlank()) {
            throw IllegalStateException("FreeModel API key (fm_...) is not configured yet.")
        }

        val imageDataUrl = attachedImage?.let { bitmapToJpegDataUrl(it) }
        val bodyJson = buildChatCompletionPayload(
            modelId = modelId,
            systemInstruction = systemInstruction,
            history = history,
            userPrompt = userPrompt,
            imageDataUrl = imageDataUrl,
            stream = true
        )

        val endpoints = listOf(
            "${AvailableFreeModelCatalog.BASE_URL}/chat/completions",
            "${AvailableFreeModelCatalog.FALLBACK_BASE_URL}/chat/completions"
        )

        var lastError: Exception = IllegalStateException("FreeModel gateway did not respond.")
        var succeeded = false

        for (endpoint in endpoints) {
            currentCoroutineContext().ensureActive()
            val request = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .post(bodyJson.toRequestBody(JSON_MEDIA))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val contentType = response.header("Content-Type").orEmpty()
                    if (!response.isSuccessful) {
                        val errSnippet = response.body?.string()?.take(240).orEmpty()
                        lastError = IllegalStateException("FreeModel HTTP ${response.code}: $errSnippet")
                        // Do not retry secondary endpoint on auth/model errors
                        if (response.code in listOf(401, 402, 403, 404)) {
                            throw lastError
                        }
                        return@use
                    }

                    val responseBody = response.body ?: throw IllegalStateException("Empty FreeModel response body")
                    if (contentType.contains("application/json", ignoreCase = true)) {
                        val rawJson = responseBody.string()
                        val fullText = extractMessageContentFromJson(rawJson)
                        if (fullText.isNotBlank()) {
                            emit(fullText)
                            succeeded = true
                            return@flow
                        }
                    } else {
                        val accumulated = StringBuilder()
                        responseBody.charStream().buffered().use { reader ->
                            var line: String? = reader.readLine()
                            while (line != null) {
                                currentCoroutineContext().ensureActive()
                                val trimmed = line.trim()
                                if (trimmed == "data: [DONE]") break
                                val delta = parseSseDeltaLine(trimmed)
                                if (!delta.isNullOrEmpty()) {
                                    accumulated.append(delta)
                                    emit(accumulated.toString())
                                }
                                line = reader.readLine()
                            }
                        }
                        if (accumulated.isNotEmpty()) {
                            succeeded = true
                            return@flow
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "FreeModel call failed on $endpoint: ${e.message}")
                lastError = e
                if (e.message?.contains("HTTP 401") == true || e.message?.contains("HTTP 403") == true) {
                    throw e
                }
            }
        }

        if (!succeeded) {
            throw lastError
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchAvailableModels(context: Context): Result<List<AiModelInfo>> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey(context)
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Add your FreeModel API key (fm_...) first to sync live models.")
            )
        }

        val endpoints = listOf(
            "${AvailableFreeModelCatalog.BASE_URL}/models",
            "${AvailableFreeModelCatalog.FALLBACK_BASE_URL}/models"
        )
        var lastError: Throwable = IllegalStateException("Unable to reach freemodel.in/v1/models.")

        for (endpoint in endpoints) {
            try {
                val request = Request.Builder()
                    .url(endpoint)
                    .header("Authorization", "Bearer $apiKey")
                    .header("Accept", "application/json")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        lastError = IllegalStateException("FreeModel HTTP ${response.code}: ${raw.take(180)}")
                        if (response.code in listOf(401, 403)) {
                            return@withContext Result.failure(lastError)
                        }
                        return@use
                    }

                    val parsed = parseModelsListJson(raw)
                    if (parsed.isNotEmpty()) {
                        saveCachedDynamicModels(context, parsed)
                        return@withContext Result.success(parsed)
                    } else {
                        lastError = IllegalStateException("FreeModel returned an empty models catalog.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        Result.failure(lastError)
    }

    suspend fun createEmbedding(
        context: Context?,
        input: String,
        modelId: String = "text-embedding-3-small"
    ): Result<List<Float>> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey(context)
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("FreeModel API key is required for embeddings."))
        }
        try {
            val payload = mapAdapter.toJson(
                mapOf(
                    "model" to modelId,
                    "input" to input
                )
            )
            val request = Request.Builder()
                .url("${AvailableFreeModelCatalog.BASE_URL}/embeddings")
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Embeddings HTTP ${response.code}: ${raw.take(180)}"))
                }
                val root = mapAdapter.fromJson(raw)
                val dataList = root?.get("data") as? List<*>
                val firstItem = dataList?.firstOrNull() as? Map<*, *>
                val embList = firstItem?.get("embedding") as? List<*>
                    ?: return@withContext Result.failure(IllegalStateException("Missing embedding vector in response."))
                val vector = embList.map { (it as? Number)?.toFloat() ?: 0f }
                Result.success(vector)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun bitmapToJpegDataUrl(bitmap: Bitmap): String {
        val scaled = if (bitmap.width > 1280 || bitmap.height > 1280) {
            val scale = 1280f / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    companion object {
        private const val PREFS_NAME = "aerovant_freemodel_prefs"
        private const val KEY_CUSTOM_API_KEY = "custom_freemodel_key"
        private const val KEY_CACHED_MODELS_JSON = "cached_freemodel_catalog"

        fun sanitizeKey(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return raw.trim()
                .removePrefix("FREEMODEL_API_KEY=")
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .removePrefix("Bearer ")
                .removePrefix("bearer ")
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .trim()
        }

        fun isValidFreeModelKey(raw: String?): Boolean {
            val k = sanitizeKey(raw)
            if (k.length < 12) return false
            if (k == FREEMODEL_PLACEHOLDER || k.startsWith("YOUR_", ignoreCase = true)) return false
            return k.startsWith("fm_")
        }

        fun getApiKey(context: Context?): String {
            if (context != null) {
                try {
                    val saved = context.applicationContext
                        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .getString(KEY_CUSTOM_API_KEY, null)
                    if (isValidFreeModelKey(saved)) {
                        return sanitizeKey(saved)
                    }
                } catch (_: Throwable) {
                }
            }
            val buildKey = runCatching { BuildConfig.FREEMODEL_API_KEY }.getOrNull()
            return if (isValidFreeModelKey(buildKey)) sanitizeKey(buildKey) else ""
        }

        fun hasConfiguredKey(context: Context?): Boolean = getApiKey(context).isNotBlank()

        fun saveCustomKey(context: Context, rawKey: String): Result<String> {
            val cleaned = sanitizeKey(rawKey)
            if (!isValidFreeModelKey(cleaned)) {
                return Result.failure(
                    IllegalArgumentException("FreeModel keys start with 'fm_' (copy yours from freemodel.in/dashboard/api-keys).")
                )
            }
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_API_KEY, cleaned)
                .apply()
            return Result.success(cleaned)
        }

        fun clearCustomKey(context: Context) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_CUSTOM_API_KEY)
                .apply()
        }

        fun getCachedDynamicModels(context: Context?): List<AiModelInfo> {
            if (context == null) return emptyList()
            return try {
                val raw = context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_CACHED_MODELS_JSON, null)
                    ?: return emptyList()
                parseModelsListJson(raw)
            } catch (_: Throwable) {
                emptyList()
            }
        }

        private val moshi: Moshi by lazy {
            Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
        }

        private val mapAdapter: JsonAdapter<Map<String, Any?>> by lazy {
            val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            moshi.adapter(type)
        }

        private fun saveCachedDynamicModels(context: Context, models: List<AiModelInfo>) {
            try {
                val list = models.map { m ->
                    mapOf(
                        "id" to m.id,
                        "owned_by" to m.provider,
                        "description" to m.description,
                        "vision" to m.supportsVision
                    )
                }
                val wrapped = mapAdapter.toJson(mapOf("data" to list))
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_CACHED_MODELS_JSON, wrapped)
                    .apply()
            } catch (_: Throwable) {
            }
        }

        internal fun buildChatCompletionPayload(
            modelId: String,
            systemInstruction: String?,
            history: List<ChatMessage>,
            userPrompt: String,
            imageDataUrl: String? = null,
            stream: Boolean = true
        ): String {
            val messages = mutableListOf<Map<String, Any?>>()
            if (!systemInstruction.isNullOrBlank()) {
                messages.add(
                    mapOf(
                        "role" to "system",
                        "content" to systemInstruction
                    )
                )
            }

            history.filter { it.text.isNotBlank() && !it.isStreaming && !it.text.startsWith("Error:", ignoreCase = true) }
                .forEach { msg ->
                    messages.add(
                        mapOf(
                            "role" to if (msg.role == "user") "user" else "assistant",
                            "content" to msg.text
                        )
                    )
                }

            val userContent: Any = if (!imageDataUrl.isNullOrBlank()) {
                listOf(
                    mapOf(
                        "type" to "text",
                        "text" to userPrompt.ifBlank { "Analyze this image step by step." }
                    ),
                    mapOf(
                        "type" to "image_url",
                        "image_url" to mapOf("url" to imageDataUrl)
                    )
                )
            } else {
                userPrompt
            }
            messages.add(
                mapOf(
                    "role" to "user",
                    "content" to userContent
                )
            )

            return mapAdapter.toJson(
                mapOf(
                    "model" to modelId,
                    "stream" to stream,
                    "messages" to messages
                )
            )
        }

        internal fun parseSseDeltaLine(line: String): String? {
            val trimmed = line.trim()
            if (!trimmed.startsWith("data:")) return null
            val payload = trimmed.removePrefix("data:").trim()
            if (payload.isEmpty() || payload == "[DONE]") return null
            return try {
                val root = mapAdapter.fromJson(payload) ?: return null
                val choices = root["choices"] as? List<*> ?: return null
                val firstChoice = choices.firstOrNull() as? Map<*, *> ?: return null
                val delta = firstChoice["delta"] as? Map<*, *>
                val deltaContent = delta?.get("content") as? String
                if (!deltaContent.isNullOrEmpty() && deltaContent != "null") {
                    deltaContent
                } else {
                    val message = firstChoice["message"] as? Map<*, *>
                    (message?.get("content") as? String)?.takeIf { it.isNotEmpty() && it != "null" }
                }
            } catch (_: Throwable) {
                null
            }
        }

        internal fun extractMessageContentFromJson(rawJson: String): String {
            return try {
                val root = mapAdapter.fromJson(rawJson) ?: return ""
                val choices = root["choices"] as? List<*> ?: return ""
                val firstChoice = choices.firstOrNull() as? Map<*, *> ?: return ""
                val message = firstChoice["message"] as? Map<*, *> ?: return ""
                (message["content"] as? String).orEmpty()
            } catch (_: Throwable) {
                ""
            }
        }

        internal fun parseModelsListJson(rawJson: String): List<AiModelInfo> {
            return try {
                val root = mapAdapter.fromJson(rawJson) ?: return emptyList()
                val data = root["data"] as? List<*> ?: return emptyList()
                val knownById = AvailableFreeModelCatalog.freeModels.associateBy { it.id }
                val result = mutableListOf<AiModelInfo>()

                for (entry in data) {
                    val obj = entry as? Map<*, *> ?: continue
                    val id = (obj["id"] as? String)?.trim().orEmpty()
                    if (id.isBlank()) continue

                    val known = knownById[id]
                    if (known != null) {
                        result.add(known)
                    } else {
                        val owner = ((obj["owned_by"] as? String) ?: "FreeModel").ifBlank { "FreeModel" }
                        val supportsVision = (obj["vision"] as? Boolean == true) ||
                            id.contains("omni", ignoreCase = true) ||
                            id.contains("vision", ignoreCase = true) ||
                            id.contains("gpt-6", ignoreCase = true) ||
                            id.contains("claude", ignoreCase = true)
                        val niceName = id.split("-", "_", "/")
                            .filter { it.isNotBlank() }
                            .joinToString(" ") { part ->
                                part.replaceFirstChar { ch -> ch.uppercase() }
                            }
                        val rawDesc = (obj["description"] as? String).orEmpty()
                        result.add(
                            AiModelInfo(
                                id = id,
                                displayName = niceName.ifBlank { id },
                                provider = if (owner.startsWith("FreeModel")) owner else "FreeModel • $owner",
                                description = rawDesc.ifBlank { "Synced live from freemodel.in/v1/models" },
                                supportsVision = supportsVision,
                                isFreeModelGateway = true
                            )
                        )
                    }
                }
                result
            } catch (_: Throwable) {
                emptyList()
            }
        }
    }
}
