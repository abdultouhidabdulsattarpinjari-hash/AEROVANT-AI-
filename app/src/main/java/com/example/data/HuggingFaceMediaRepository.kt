package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

private const val TAG = "HuggingFaceMediaRepo"
private const val PLACEHOLDER_TOKEN = "YOUR_HUGGINGFACE_TOKEN_HERE"
private const val HF_PREFS_NAME = "aerovant_hf_media_prefs"
private const val KEY_CUSTOM_HF_TOKEN = "custom_hf_api_token"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

data class HfVideoGenerationResult(
    val videoFile: File,
    val modelUsed: String,
    val providerUsed: String,
    val sourceUrl: String? = null
)

data class HfImageGenerationResult(
    val bitmap: Bitmap,
    val modelUsed: String,
    val providerUsed: String
)

private data class ProviderMapping(
    val provider: String,
    val providerId: String
)

/**
 * Real Hugging Face Inference Providers client supporting:
 * - FLUX.1 (black-forest-labs/FLUX.1-schnell, FLUX.1-dev) photorealistic 4K image generation
 * - Wan 2.1 / 2.2 (Wan-AI/Wan2.1-T2V-14B, Wan-AI/Wan2.2-TI2V-5B, Wan-AI/Wan2.1-T2V-1.3B) cinematic video generation
 *
 * Uses dynamic `inferenceProviderMapping` lookup on Hugging Face Hub and routes requests
 * via `https://router.huggingface.co` authenticated with either the user's saved in-app
 * Hugging Face token or `BuildConfig.HUGGINGFACE_API_TOKEN`.
 */
class HuggingFaceMediaRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .readTimeout(150, TimeUnit.SECONDS)
        .build()
) {

    companion object {
        fun sanitizeToken(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            var cleaned = raw.trim()
                .removePrefix("HUGGINGFACE_API_TOKEN=")
                .removePrefix("HF_TOKEN=")
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .removePrefix("Bearer ")
                .removePrefix("bearer ")
                .trim()
            // Extract hf_... token if user pasted a snippet containing one
            val hfMatch = Regex("""hf_[A-Za-z0-9]{10,}""").find(cleaned)
            if (hfMatch != null) {
                cleaned = hfMatch.value
            }
            return cleaned
        }

        fun isValidTokenFormat(token: String): Boolean {
            return token.startsWith("hf_") &&
                token.length >= 12 &&
                token != PLACEHOLDER_TOKEN &&
                !token.startsWith("YOUR_", ignoreCase = true)
        }

        fun saveCustomToken(context: Context, rawToken: String): Result<String> {
            val cleaned = sanitizeToken(rawToken)
            if (!isValidTokenFormat(cleaned)) {
                return Result.failure(
                    IllegalArgumentException("Token must start with 'hf_' (get a free token at huggingface.co/settings/tokens).")
                )
            }
            context.applicationContext
                .getSharedPreferences(HF_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_HF_TOKEN, cleaned)
                .apply()
            return Result.success(cleaned)
        }

        fun clearCustomToken(context: Context) {
            context.applicationContext
                .getSharedPreferences(HF_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_CUSTOM_HF_TOKEN)
                .apply()
        }

        fun getSavedCustomToken(context: Context?): String {
            if (context == null) return ""
            return try {
                val saved = context.applicationContext
                    .getSharedPreferences(HF_PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_CUSTOM_HF_TOKEN, "")
                sanitizeToken(saved)
            } catch (_: Throwable) {
                ""
            }
        }

        fun getBuildConfigToken(): String = try {
            sanitizeToken(BuildConfig.HUGGINGFACE_API_TOKEN)
        } catch (_: Throwable) {
            ""
        }

        fun getEffectiveToken(context: Context? = null): String {
            val custom = getSavedCustomToken(context)
            if (isValidTokenFormat(custom)) return custom
            val buildToken = getBuildConfigToken()
            if (isValidTokenFormat(buildToken)) return buildToken
            return custom.ifBlank { buildToken }
        }

        fun hasValidToken(context: Context? = null): Boolean {
            return isValidTokenFormat(getEffectiveToken(context))
        }
    }

    fun isTokenConfigured(context: Context? = null): Boolean {
        return hasValidToken(context)
    }

    private fun validateTokenOrError(context: Context? = null): IllegalStateException? {
        val token = getEffectiveToken(context)
        if (token.isBlank() || token == PLACEHOLDER_TOKEN || token.startsWith("YOUR_", ignoreCase = true)) {
            return missingTokenError()
        }
        if (!isValidTokenFormat(token)) {
            return IllegalStateException(
                "Invalid Hugging Face token format — tokens always start with 'hf_'.\n\n" +
                    "Paste a free 'hf_...' token below (from huggingface.co/settings/tokens with 'Make calls to Inference Providers' enabled) or tap 'Use Built-in AI' to generate immediately without a token."
            )
        }
        return null
    }

    private fun missingTokenError(): IllegalStateException = IllegalStateException(
        "Hugging Face token not set yet for Wan MP4 Video / FLUX.1.\n\n" +
            "Paste a free 'hf_...' token below (huggingface.co/settings/tokens → Fine-grained → 'Make calls to Inference Providers') or tap 'Use Built-in AI' to generate immediately right now."
    )

    /**
     * Generates a photorealistic high-resolution image via Hugging Face FLUX.1 models.
     */
    suspend fun generateFluxImage(
        prompt: String,
        modelId: String = "black-forest-labs/FLUX.1-schnell",
        context: Context? = null,
        onStatus: (String) -> Unit = {}
    ): Result<HfImageGenerationResult> = withContext(Dispatchers.IO) {
        validateTokenOrError(context)?.let { return@withContext Result.failure(it) }
        val token = getEffectiveToken(context)

        try {
            onStatus("Connecting to Hugging Face FLUX ($modelId)...")
            val payload = JSONObject().apply {
                put("inputs", prompt)
            }.toString()

            val directUrl = "https://router.huggingface.co/hf-inference/models/$modelId"
            val request = Request.Builder()
                .url(directUrl)
                .header("Authorization", "Bearer $token")
                .header("Accept", "image/png")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val bodyBytes = response.body?.bytes() ?: ByteArray(0)

                if (response.isSuccessful && contentType.startsWith("image/")) {
                    val bitmap = BitmapFactory.decodeByteArray(bodyBytes, 0, bodyBytes.size)
                        ?: return@withContext Result.failure(IllegalStateException("Failed to decode FLUX image bytes."))
                    return@withContext Result.success(
                        HfImageGenerationResult(
                            bitmap = bitmap,
                            modelUsed = modelId,
                            providerUsed = "hf-inference"
                        )
                    )
                }

                if (response.code == 401 || response.code == 403) {
                    return@withContext Result.failure(
                        IllegalStateException(parseHfErrorMessage(response.code, bodyBytes.decodeToString()))
                    )
                }

                val errorBody = bodyBytes.decodeToString()
                Log.w(TAG, "Direct FLUX call returned HTTP ${response.code}: $errorBody")

                // Try dynamic provider mapping fallback (e.g. fal-ai)
                val mapping = fetchLiveProviderMapping(modelId, preferredOrder = listOf("fal-ai"))
                if (mapping != null && mapping.provider == "fal-ai") {
                    onStatus("Routing FLUX via Hugging Face (${mapping.provider})...")
                    val falBitmap = invokeFalImage(mapping.providerId, prompt, token)
                    if (falBitmap != null) {
                        return@withContext Result.success(
                            HfImageGenerationResult(
                                bitmap = falBitmap,
                                modelUsed = modelId,
                                providerUsed = mapping.provider
                            )
                        )
                    }
                }

                val friendlyMsg = parseHfErrorMessage(response.code, errorBody)
                Result.failure(IllegalStateException(friendlyMsg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "FLUX image generation failed", e)
            Result.failure(IllegalStateException("FLUX generation failed: ${e.localizedMessage ?: "Network error"}"))
        }
    }

    /**
     * Generates a realistic cinematic MP4 video via Hugging Face Inference Providers
     * using Wan 2.1 / Wan 2.2 models and saves the downloaded MP4 into app cache.
     */
    suspend fun generateWanVideo(
        context: Context,
        prompt: String,
        modelId: String = "Wan-AI/Wan2.1-T2V-14B",
        onStatus: (String) -> Unit = {}
    ): Result<HfVideoGenerationResult> = withContext(Dispatchers.IO) {
        validateTokenOrError(context)?.let { return@withContext Result.failure(it) }
        val token = getEffectiveToken(context)

        val candidateModels = listOf(
            modelId,
            "Wan-AI/Wan2.2-TI2V-5B",
            "Wan-AI/Wan2.1-T2V-1.3B"
        ).distinct()

        var lastError = "No active Hugging Face video inference provider was available."

        for (candidate in candidateModels) {
            try {
                onStatus("Discovering live provider for $candidate...")
                val mapping = fetchLiveProviderMapping(
                    modelId = candidate,
                    preferredOrder = listOf("fal-ai", "replicate", "hf-inference")
                )

                if (mapping == null) {
                    lastError = "Model $candidate has no supported live video provider right now."
                    continue
                }

                onStatus("Generating realistic cinematic video via ${mapping.provider} ($candidate)...\nThis typically takes 30–90 seconds.")

                val result = when (mapping.provider) {
                    "fal-ai" -> invokeFalVideo(context, candidate, mapping.providerId, prompt, token, onStatus)
                    "replicate" -> invokeReplicateVideo(context, candidate, mapping.providerId, prompt, token, onStatus)
                    "hf-inference" -> invokeDirectHfVideo(context, candidate, mapping.providerId, prompt, token)
                    else -> Result.failure(IllegalStateException("Unsupported provider ${mapping.provider} for $candidate"))
                }

                if (result.isSuccess) {
                    return@withContext result
                } else {
                    lastError = result.exceptionOrNull()?.message ?: lastError
                    if (lastError.contains("HTTP 401") || lastError.contains("HTTP 402") || lastError.contains("HTTP 403")) {
                        return@withContext Result.failure(IllegalStateException(lastError))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Video generation attempt failed for $candidate", e)
                lastError = e.localizedMessage ?: lastError
            }
        }

        Result.failure(IllegalStateException(lastError))
    }

    private fun safeJsonObject(raw: String): JSONObject? = try {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) JSONObject(trimmed) else null
    } catch (_: Exception) {
        null
    }

    private fun fetchLiveProviderMapping(
        modelId: String,
        preferredOrder: List<String>
    ): ProviderMapping? {
        val url = "https://huggingface.co/api/models/$modelId?expand[]=inferenceProviderMapping"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "Provider mapping lookup failed (${response.code}) for $modelId")
                return null
            }
            val body = response.body?.string().orEmpty()
            val root = safeJsonObject(body) ?: return null
            val mappingObj = root.optJSONObject("inferenceProviderMapping") ?: return null

            for (providerName in preferredOrder) {
                val entry = mappingObj.optJSONObject(providerName) ?: continue
                val status = entry.optString("status")
                val providerId = entry.optString("providerId")
                if (status.equals("live", ignoreCase = true) && providerId.isNotBlank()) {
                    return ProviderMapping(provider = providerName, providerId = providerId)
                }
            }
            return null
        }
    }

    private fun invokeFalImage(providerId: String, prompt: String, token: String): Bitmap? {
        val url = "https://router.huggingface.co/fal-ai/$providerId"
        val payload = JSONObject().apply {
            put("prompt", prompt)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val json = safeJsonObject(response.body?.string().orEmpty()) ?: return null
            val images = json.optJSONArray("images")
            val firstUrl = images?.optJSONObject(0)?.optString("url")
                ?: json.optJSONObject("image")?.optString("url")
                ?: return null

            return downloadBitmap(firstUrl)
        }
    }

    private suspend fun invokeFalVideo(
        context: Context,
        modelId: String,
        providerId: String,
        prompt: String,
        token: String,
        onStatus: (String) -> Unit
    ): Result<HfVideoGenerationResult> {
        val url = "https://router.huggingface.co/fal-ai/$providerId"
        val payload = JSONObject().apply {
            put("prompt", prompt)
        }.toString()

        val submitRequest = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(submitRequest).execute().use { response ->
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            val rawBytes = response.body?.bytes() ?: ByteArray(0)

            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException(parseHfErrorMessage(response.code, rawBytes.decodeToString())))
            }

            if (contentType.startsWith("video/")) {
                val file = saveVideoBytesToCache(context, rawBytes)
                return Result.success(HfVideoGenerationResult(file, modelId, "fal-ai"))
            }

            val json = safeJsonObject(rawBytes.decodeToString())
                ?: return Result.failure(IllegalStateException("Unexpected non-JSON response from video provider."))

            val directVideoUrl = extractVideoUrlFromJson(json)
            if (!directVideoUrl.isNullOrBlank()) {
                onStatus("Downloading high-quality MP4 video...")
                val videoFile = downloadVideoToCache(context, directVideoUrl)
                    ?: return Result.failure(IllegalStateException("Video generated, but failed to download MP4 file."))
                return Result.success(HfVideoGenerationResult(videoFile, modelId, "fal-ai", directVideoUrl))
            }

            val statusUrl = json.optString("status_url")
            val responseUrl = json.optString("response_url")
            if (statusUrl.isNotBlank() && responseUrl.isNotBlank()) {
                val routedStatusUrl = rewriteFalUrlThroughHfRouter(statusUrl)
                val routedResponseUrl = rewriteFalUrlThroughHfRouter(responseUrl)

                repeat(45) { attempt ->
                    delay(3000L)
                    onStatus("Rendering realistic video frames (${(attempt + 1) * 3}s)...")
                    val statusReq = Request.Builder()
                        .url(routedStatusUrl)
                        .header("Authorization", "Bearer $token")
                        .get()
                        .build()

                    client.newCall(statusReq).execute().use { statusRes ->
                        val statusJson = safeJsonObject(statusRes.body?.string().orEmpty()) ?: JSONObject()
                        val state = statusJson.optString("status").uppercase()
                        if (state == "COMPLETED" || state == "SUCCEEDED") {
                            val finalReq = Request.Builder()
                                .url(routedResponseUrl)
                                .header("Authorization", "Bearer $token")
                                .get()
                                .build()
                            client.newCall(finalReq).execute().use { finalRes ->
                                val finalJson = safeJsonObject(finalRes.body?.string().orEmpty()) ?: JSONObject()
                                val videoUrl = extractVideoUrlFromJson(finalJson)
                                    ?: return Result.failure(IllegalStateException("Video completed without a downloadable URL."))
                                onStatus("Downloading final MP4 video...")
                                val file = downloadVideoToCache(context, videoUrl)
                                    ?: return Result.failure(IllegalStateException("Failed to download final MP4 file."))
                                return Result.success(HfVideoGenerationResult(file, modelId, "fal-ai", videoUrl))
                            }
                        } else if (state == "FAILED" || state == "CANCELLED") {
                            return Result.failure(IllegalStateException("Video generation failed on provider ($state)."))
                        }
                    }
                }
                return Result.failure(IllegalStateException("Video rendering timed out in queue. Please try again."))
            }

            return Result.failure(IllegalStateException("Unexpected response from Hugging Face video provider."))
        }
    }

    private suspend fun invokeReplicateVideo(
        context: Context,
        modelId: String,
        providerId: String,
        prompt: String,
        token: String,
        onStatus: (String) -> Unit
    ): Result<HfVideoGenerationResult> {
        val url = "https://router.huggingface.co/replicate/v1/models/$providerId/predictions"
        val payload = JSONObject().apply {
            put("input", JSONObject().apply { put("prompt", prompt) })
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Prefer", "wait=60")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException(parseHfErrorMessage(response.code, body)))
            }
            var json = safeJsonObject(body)
                ?: return Result.failure(IllegalStateException("Unexpected response from Replicate provider."))
            var status = json.optString("status").lowercase()
            val pollUrl = json.optJSONObject("urls")?.optString("get").orEmpty()

            var attempts = 0
            while ((status == "starting" || status == "processing") && pollUrl.isNotBlank() && attempts < 40) {
                delay(3000L)
                attempts++
                onStatus("Rendering realistic video on Replicate (${attempts * 3}s)...")
                val routedPoll = pollUrl.replace("https://api.replicate.com", "https://router.huggingface.co/replicate")
                val pollReq = Request.Builder()
                    .url(routedPoll)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
                client.newCall(pollReq).execute().use { pollRes ->
                    if (pollRes.isSuccessful) {
                        json = safeJsonObject(pollRes.body?.string().orEmpty()) ?: json
                        status = json.optString("status").lowercase()
                    }
                }
            }

            if (status == "succeeded") {
                val videoUrl = extractVideoUrlFromJson(json)
                    ?: return Result.failure(IllegalStateException("Replicate finished without a video URL."))
                onStatus("Downloading generated MP4 video...")
                val file = downloadVideoToCache(context, videoUrl)
                    ?: return Result.failure(IllegalStateException("Failed to download MP4 video."))
                return Result.success(HfVideoGenerationResult(file, modelId, "replicate", videoUrl))
            }

            val err = json.optString("error").ifBlank { "Video generation ended with status: $status" }
            return Result.failure(IllegalStateException(err))
        }
    }

    private fun invokeDirectHfVideo(
        context: Context,
        modelId: String,
        providerId: String,
        prompt: String,
        token: String
    ): Result<HfVideoGenerationResult> {
        val url = "https://router.huggingface.co/hf-inference/models/$providerId"
        val payload = JSONObject().apply {
            put("inputs", prompt)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                return Result.failure(IllegalStateException(parseHfErrorMessage(response.code, bytes.decodeToString())))
            }
            if (contentType.startsWith("video/") || (contentType.isBlank() && bytes.size > 4096)) {
                val file = saveVideoBytesToCache(context, bytes)
                return Result.success(HfVideoGenerationResult(file, modelId, "hf-inference"))
            }
            val json = safeJsonObject(bytes.decodeToString())
                ?: return Result.failure(IllegalStateException("Unexpected non-video response from Hugging Face."))
            val b64 = json.optString("video")
            if (b64.isNotBlank() && !b64.startsWith("http")) {
                val decoded = Base64.decode(b64, Base64.DEFAULT)
                val file = saveVideoBytesToCache(context, decoded)
                return Result.success(HfVideoGenerationResult(file, modelId, "hf-inference"))
            }
            val videoUrl = extractVideoUrlFromJson(json)
                ?: return Result.failure(IllegalStateException("Unexpected video payload format."))
            val file = downloadVideoToCache(context, videoUrl)
                ?: return Result.failure(IllegalStateException("Failed to download MP4 video."))
            return Result.success(HfVideoGenerationResult(file, modelId, "hf-inference", videoUrl))
        }
    }

    private fun rewriteFalUrlThroughHfRouter(falUrl: String): String {
        return when {
            falUrl.startsWith("https://queue.fal.run/") ->
                "https://router.huggingface.co/fal-ai/" + falUrl.removePrefix("https://queue.fal.run/")
            falUrl.startsWith("https://fal.run/") ->
                "https://router.huggingface.co/fal-ai/" + falUrl.removePrefix("https://fal.run/")
            else -> falUrl
        }
    }

    private fun extractVideoUrlFromJson(json: JSONObject): String? {
        json.optJSONObject("video")?.optString("url")?.takeIf { it.startsWith("http") }?.let { return it }
        json.optString("video").takeIf { it.startsWith("http") }?.let { return it }
        json.optString("output").takeIf { it.startsWith("http") }?.let { return it }
        val outputArray = json.optJSONArray("output")
        if (outputArray != null && outputArray.length() > 0) {
            outputArray.optString(0).takeIf { it.startsWith("http") }?.let { return it }
        }
        return null
    }

    private fun downloadBitmap(url: String): Bitmap? {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return null
            val bytes = res.body?.bytes() ?: return null
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }

    private fun downloadVideoToCache(context: Context, url: String): File? {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return null
            val bytes = res.body?.bytes() ?: return null
            return saveVideoBytesToCache(context, bytes)
        }
    }

    private fun saveVideoBytesToCache(context: Context, bytes: ByteArray): File {
        val dir = File(context.cacheDir, "aerovant_videos").apply { mkdirs() }
        val file = File(dir, "aerovant_wan_${System.currentTimeMillis()}.mp4")
        file.writeBytes(bytes)
        return file
    }

    private fun parseHfErrorMessage(code: Int, rawBody: String): String {
        val serverMsg = try {
            val json = JSONObject(rawBody)
            json.optString("error").ifBlank { json.optString("message") }
        } catch (_: Exception) {
            rawBody.take(180).trim()
        }
        val detailSuffix = if (serverMsg.isNotBlank()) "\n\nServer detail: $serverMsg" else ""

        return when (code) {
            401, 403 -> "Hugging Face auth error (HTTP $code): Your token is missing, expired, or lacks 'Make calls to Inference Providers' permission.\n\nPaste a valid Fine-grained 'hf_...' token below or tap 'Use Built-in AI' to generate right away.$detailSuffix"
            402 -> "Hugging Face free monthly inference credits exhausted (HTTP 402). Upgrade to Hugging Face PRO, paste another token below, or tap 'Use Built-in AI'.$detailSuffix"
            429 -> "Hugging Face rate limit reached (HTTP 429). Please wait a few seconds and retry."
            503 -> "Model is warming up on Hugging Face servers (HTTP 503). Please retry in 15 seconds."
            else -> "Hugging Face API error (HTTP $code): ${serverMsg.ifBlank { "Request failed" }}"
        }
    }
}
