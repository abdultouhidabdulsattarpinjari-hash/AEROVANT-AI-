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
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.random.Random

private const val TAG = "FreeMediaApiRepo"
private const val POLLINATIONS_PLACEHOLDER = "YOUR_POLLINATIONS_API_KEY_HERE"
private const val AI_HORDE_ANONYMOUS_KEY = "0000000000"
private const val AI_HORDE_BASE_URL = "https://aihorde.net/api/v2"
private const val AI_HORDE_FALLBACK_BASE_URL = "https://stablehorde.net/api/v2"
private const val CLIENT_AGENT = "AerovantAI:1.0:android"
private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

data class FreeMediaImageResult(
    val bitmap: Bitmap,
    val providerName: String,
    val modelUsed: String
)

data class FreeMediaVideoResult(
    val videoFile: File,
    val providerName: String,
    val modelUsed: String
)

/**
 * Real HTTP client for free, no-credit-card photorealistic AI image APIs:
 * 1. Pollinations.ai (FLUX.1-schnell / FLUX realistic generation)
 * 2. AI Horde (100% free community GPU network — works anonymously with key "0000000000"
 *    or with a free registered API key via AI Studio Secrets)
 */
class FreeMediaApiRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .readTimeout(24, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    companion object {
        private const val POLLINATIONS_PREFS_NAME = "aerovant_pollinations_prefs"
        private const val KEY_CUSTOM_POLLINATIONS = "custom_pollinations_key"

        fun sanitizeKey(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return raw.trim()
                .removePrefix("POLLINATIONS_API_KEY=")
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

        fun isValidPollinationsKey(raw: String?): Boolean {
            val k = sanitizeKey(raw)
            if (k.length < 12) return false
            if (k == POLLINATIONS_PLACEHOLDER || k.startsWith("YOUR_", ignoreCase = true)) return false
            return k.startsWith("sk_") || k.startsWith("pk_")
        }

        fun isValidAiHordeKey(raw: String?): Boolean {
            val k = sanitizeKey(raw)
            if (k.length < 10) return false
            if (k.startsWith("YOUR_", ignoreCase = true)) return false
            // Official anonymous key is "0000000000" (10 digits); registered keys are >= 16 alphanumeric/symbol chars
            return k == AI_HORDE_ANONYMOUS_KEY || (k.length >= 16 && !k.contains(" "))
        }

        fun saveCustomPollinationsKey(context: Context, rawKey: String): Result<String> {
            val cleaned = sanitizeKey(rawKey)
            if (!isValidPollinationsKey(cleaned)) {
                return Result.failure(
                    IllegalArgumentException("Pollinations keys start with 'sk_' or 'pk_' (get one at enter.pollinations.ai).")
                )
            }
            context.applicationContext
                .getSharedPreferences(POLLINATIONS_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_POLLINATIONS, cleaned)
                .apply()
            return Result.success(cleaned)
        }

        fun clearCustomPollinationsKey(context: Context) {
            context.applicationContext
                .getSharedPreferences(POLLINATIONS_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_CUSTOM_POLLINATIONS)
                .apply()
        }

        fun getSavedPollinationsKey(context: Context?): String {
            if (context == null) return ""
            return try {
                val saved = context.applicationContext
                    .getSharedPreferences(POLLINATIONS_PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_CUSTOM_POLLINATIONS, "")
                sanitizeKey(saved)
            } catch (_: Throwable) {
                ""
            }
        }

        fun getPollinationsApiKey(context: Context? = null): String {
            val custom = getSavedPollinationsKey(context)
            if (isValidPollinationsKey(custom)) return custom
            val raw = try {
                sanitizeKey(BuildConfig.POLLINATIONS_API_KEY)
            } catch (_: Throwable) {
                ""
            }
            return if (isValidPollinationsKey(raw)) raw else ""
        }

        fun getAiHordeApiKey(): String {
            val raw = try {
                sanitizeKey(BuildConfig.AI_HORDE_API_KEY)
            } catch (_: Throwable) {
                ""
            }
            return if (isValidAiHordeKey(raw)) raw else AI_HORDE_ANONYMOUS_KEY
        }

        fun buildPollinationsUrl(
            prompt: String,
            width: Int = 1024,
            height: Int = 1024,
            model: String = "flux",
            seed: Int = abs(Random.nextInt(1, 999_999)),
            useGenHost: Boolean = false
        ): String {
            val trimmedPrompt = prompt.trim().take(700)
            val encodedPrompt = URLEncoder.encode(trimmedPrompt, "UTF-8").replace("+", "%20")
            val safeWidth = width.coerceIn(512, 1280)
            val safeHeight = height.coerceIn(512, 1280)
            return if (useGenHost) {
                val trimmedModel = model.trim()
                val modelParam = when {
                    trimmedModel.isBlank() || trimmedModel.equals("flux", ignoreCase = true) ->
                        "black-forest-labs/flux.1-schnell"
                    else -> trimmedModel
                }
                "https://gen.pollinations.ai/image/$encodedPrompt?model=$modelParam&width=$safeWidth&height=$safeHeight&nologo=true&seed=$seed"
            } else {
                "https://image.pollinations.ai/prompt/$encodedPrompt?model=$model&width=$safeWidth&height=$safeHeight&nologo=true&enhance=false&seed=$seed"
            }
        }

        /**
         * Cleanly crops the bottom 9% band where anonymous Pollinations responses stamp
         * the "pollinations.ai" corner watermark, preserving clean full-width framing.
         */
        fun removePollinationsWatermark(source: Bitmap): Bitmap {
            if (source.height < 200 || source.width < 200) return source
            val croppedHeight = (source.height * 0.91f).toInt().coerceAtLeast(128)
            return try {
                Bitmap.createBitmap(source, 0, 0, source.width, croppedHeight)
            } catch (_: Throwable) {
                source
            }
        }

        fun buildPollinationsVideoUrl(
            prompt: String,
            model: String = "wan",
            durationSec: Int = 5,
            aspectRatio: String = "16:9",
            seed: Int = abs(Random.nextInt(1, 999_999))
        ): String {
            val trimmedPrompt = prompt.trim().take(650)
            val encodedPrompt = URLEncoder.encode(trimmedPrompt, "UTF-8").replace("+", "%20")
            val safeDuration = durationSec.coerceIn(3, 10)
            val normalizedAspect = when {
                aspectRatio.contains("9:16") -> "9:16"
                aspectRatio.contains("1:1") -> "1:1"
                else -> "16:9"
            }
            return "https://gen.pollinations.ai/video/$encodedPrompt?model=$model&duration=$safeDuration&aspectRatio=$normalizedAspect&seed=$seed"
        }

        fun isValidMp4Bytes(bytes: ByteArray): Boolean {
            if (bytes.size < 16) return false
            // Standard ISO BMFF / MP4 signature contains "ftyp" at byte offset 4..7
            return bytes[4] == 'f'.code.toByte() &&
                bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() &&
                bytes[7] == 'p'.code.toByte()
        }

        fun pickBestOnlinePhotorealisticModel(modelsJsonArray: JSONArray?): String? {
            if (modelsJsonArray == null || modelsJsonArray.length() == 0) return null

            val preferredKeywords = listOf(
                "juggernaut",
                "epicrealism",
                "realistic vision",
                "cyberrealistic",
                "deliberate",
                "icbinp",
                "albedobase",
                "dreamshaper",
                "photon",
                "absolute",
                "flux"
            )

            data class LiveModel(val name: String, val count: Int, val queued: Double)

            val online = mutableListOf<LiveModel>()
            for (i in 0 until modelsJsonArray.length()) {
                val obj = modelsJsonArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                val count = obj.optInt("count", 0)
                val queued = obj.optDouble("queued", 0.0)
                if (name.isNotBlank() && count > 0) {
                    online.add(LiveModel(name, count, queued))
                }
            }
            if (online.isEmpty()) return null

            for (keyword in preferredKeywords) {
                val match = online
                    .filter { it.name.contains(keyword, ignoreCase = true) }
                    .maxByOrNull { it.count }
                if (match != null) return match.name
            }

            return online.maxByOrNull { it.count }?.name
        }
    }

    /**
     * Generates a photorealistic image via Pollinations.ai (FLUX).
     * Uses BuildConfig.POLLINATIONS_API_KEY (sk_...) if configured, and supports free shared endpoints.
     */
    suspend fun generatePollinationsImage(
        prompt: String,
        width: Int = 1280,
        height: Int = 720,
        model: String = "flux-realism",
        context: Context? = null,
        onStatus: (String) -> Unit = {}
    ): Result<FreeMediaImageResult> = withContext(Dispatchers.IO) {
        val apiKey = getPollinationsApiKey(context)
        val seed = abs(Random.nextInt(1, 999_999))
        val safeModel = when (model.lowercase().trim()) {
            "seedream", "seedream-pro", "seedream5", "flux", "flux-realism", "flux-3d", "flux-anime", "turbo" -> model.lowercase().trim()
            else -> "flux-realism"
        }
        val isSeedream = safeModel.startsWith("seedream")

        val endpoints = buildList {
            if (isSeedream) {
                if (apiKey.isNotBlank()) {
                    add(Triple(buildPollinationsUrl(prompt, width, height, safeModel, seed, useGenHost = true), true, false))
                    if (safeModel != "seedream") {
                        add(Triple(buildPollinationsUrl(prompt, width, height, "seedream", seed, useGenHost = true), true, false))
                    }
                }
                add(Triple(buildPollinationsUrl(prompt, width, height, "flux-realism", seed, useGenHost = false), false, true))
                add(Triple(buildPollinationsUrl(prompt, width, height, "turbo", seed, useGenHost = false), false, true))
            } else {
                if (apiKey.isNotBlank()) {
                    add(Triple(buildPollinationsUrl(prompt, width, height, "black-forest-labs/flux.1-schnell", seed, useGenHost = true), true, false))
                }
                // Anonymous image.pollinations.ai stamps a bottom-right logo strip; mark trimWatermark = true
                add(Triple(buildPollinationsUrl(prompt, width, height, safeModel, seed, useGenHost = false), false, true))
                if (safeModel != "turbo" && safeModel != "flux") {
                    add(Triple(buildPollinationsUrl(prompt, width, height, "turbo", seed, useGenHost = false), false, true))
                }
            }
        }

        var lastError = "Pollinations.ai image request did not return an image."

        for ((url, attachKey, trimWatermark) in endpoints) {
            try {
                onStatus("Generating high-res visual via Pollinations ($safeModel)...")
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Accept", "image/*")
                    .header("User-Agent", CLIENT_AGENT)
                    .get()

                if (attachKey && apiKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer $apiKey")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    val bytes = response.body?.bytes() ?: ByteArray(0)

                    if (response.isSuccessful && bytes.size > 1024 && (contentType.startsWith("image/") || contentType.isBlank())) {
                        val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (rawBitmap != null) {
                            val cleanBitmap = if (trimWatermark) removePollinationsWatermark(rawBitmap) else rawBitmap
                            return@withContext Result.success(
                                FreeMediaImageResult(
                                    bitmap = cleanBitmap,
                                    providerName = "Pollinations.ai (Free)",
                                    modelUsed = safeModel.uppercase()
                                )
                            )
                        }
                    }

                    lastError = when (response.code) {
                        401, 403 -> "Pollinations.ai requires a free API key (enter.pollinations.ai) — add POLLINATIONS_API_KEY in AI Studio Secrets."
                        429 -> "Pollinations.ai free rate limit reached (HTTP 429). Retrying with next endpoint..."
                        else -> "Pollinations.ai returned HTTP ${response.code}"
                    }
                    Log.w(TAG, "Pollinations attempt failed: $lastError")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Pollinations request exception", e)
                lastError = "Pollinations.ai error: ${e.localizedMessage ?: "Network error"}"
            }
        }

        Result.failure(IllegalStateException(lastError))
    }

    /**
     * Generates a photorealistic image via AI Horde (100% free crowdsourced GPU cluster).
     * Works out-of-the-box with anonymous key "0000000000", or faster with AI_HORDE_API_KEY in Secrets.
     */
    suspend fun generateAiHordeImage(
        prompt: String,
        width: Int = 512,
        height: Int = 512,
        onStatus: (String) -> Unit = {}
    ): Result<FreeMediaImageResult> = withContext(Dispatchers.IO) {
        val configuredKey = getAiHordeApiKey()
        val keysToTry = if (configuredKey == AI_HORDE_ANONYMOUS_KEY) {
            listOf(AI_HORDE_ANONYMOUS_KEY)
        } else {
            listOf(configuredKey, AI_HORDE_ANONYMOUS_KEY)
        }

        val baseUrl = resolveReachableHordeBaseUrl()
        val selectedModel = fetchBestOnlineHordeModel(baseUrl)

        var lastFailure: Throwable = IllegalStateException("AI Horde generation failed.")

        for (apiKey in keysToTry) {
            val isAnonymous = (apiKey == AI_HORDE_ANONYMOUS_KEY)
            // Keep anonymous requests strictly within AI Horde's zero-kudos free threshold (512x512, <= 25 steps)
            val safeWidth = if (isAnonymous) 512 else ((width / 64) * 64).coerceIn(512, 1024)
            val safeHeight = if (isAnonymous) 512 else ((height / 64) * 64).coerceIn(512, 1024)
            val steps = if (isAnonymous) 25 else 30

            try {
                onStatus(
                    if (selectedModel != null) {
                        "Submitting to AI Horde free GPU cluster ($selectedModel)..."
                    } else {
                        "Submitting to AI Horde free GPU cluster..."
                    }
                )

                val paramsObj = JSONObject().apply {
                    put("sampler_name", "k_euler_a")
                    put("cfg_scale", 7.0)
                    put("width", safeWidth)
                    put("height", safeHeight)
                    put("steps", steps)
                    put("n", 1)
                }

                val payload = JSONObject().apply {
                    put("prompt", "$prompt ### blurry, low quality, deformed, ugly, watermark, text")
                    put("params", paramsObj)
                    put("nsfw", false)
                    put("censor_nsfw", true)
                    put("trusted_workers", false)
                    put("slow_workers", true)
                    put("r2", true)
                    if (!selectedModel.isNullOrBlank()) {
                        put("models", JSONArray().put(selectedModel))
                    }
                }.toString()

                val submitReq = Request.Builder()
                    .url("$baseUrl/generate/async")
                    .header("apikey", apiKey)
                    .header("Client-Agent", CLIENT_AGENT)
                    .post(payload.toRequestBody(JSON_MEDIA))
                    .build()

                var authRejectedWithCustomKey = false
                val jobId: String? = client.newCall(submitReq).execute().use { res ->
                    val rawBody = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        if ((res.code == 401 || res.code == 403) && !isAnonymous) {
                            Log.w(TAG, "AI Horde custom key rejected (HTTP ${res.code}); retrying with anonymous key 0000000000")
                            authRejectedWithCustomKey = true
                            return@use null
                        }
                        val serverMsg = safeJson(rawBody)?.optString("message").orEmpty()
                        lastFailure = IllegalStateException(
                            "AI Horde rejected request (HTTP ${res.code}): ${serverMsg.ifBlank { "Please retry in a moment." }}"
                        )
                        return@use null
                    }
                    val id = safeJson(rawBody)?.optString("id").orEmpty()
                    if (id.isBlank()) {
                        lastFailure = IllegalStateException("AI Horde did not return a generation job ID.")
                        return@use null
                    }
                    id
                }

                if (authRejectedWithCustomKey) {
                    onStatus("Custom AI Horde key invalid — switching to free anonymous GPU mode...")
                    continue
                }
                if (jobId.isNullOrBlank()) {
                    return@withContext Result.failure(lastFailure)
                }

                // Poll lightweight /check endpoint with fast cap (~20s max) so users never wait in 25-min queues
                var isDone = false
                for (attempt in 1..8) {
                    delay(2500L)
                    val checkReq = Request.Builder()
                        .url("$baseUrl/generate/check/$jobId")
                        .header("Client-Agent", CLIENT_AGENT)
                        .get()
                        .build()

                    client.newCall(checkReq).execute().use { checkRes ->
                        if (!checkRes.isSuccessful) return@use
                        val json = safeJson(checkRes.body?.string().orEmpty()) ?: return@use
                        val done = json.optBoolean("done", false)
                        val faulted = json.optBoolean("faulted", false)
                        val isPossible = json.optBoolean("is_possible", true)
                        val waitTime = json.optInt("wait_time", 0)
                        val queuePos = json.optInt("queue_position", 0)

                        if (faulted || !isPossible) {
                            return@withContext Result.failure(
                                IllegalStateException("AI Horde worker faulted or no matching GPU is online right now. Please tap Retry.")
                            )
                        }

                        if (!done && (waitTime > 45 || queuePos > 20)) {
                            return@withContext Result.failure(
                                IllegalStateException("AI Horde queue is very busy (#$queuePos, ~${waitTime}s). Switching to faster AI engine.")
                            )
                        }

                        if (done) {
                            isDone = true
                        } else {
                            val queueText = if (queuePos > 0) "Queue #$queuePos • " else ""
                            val etaText = if (waitTime > 0) "~${waitTime}s" else "${attempt * 2}s"
                            onStatus("AI Horde Free GPU rendering (${queueText}$etaText)...")
                        }
                    }
                    if (isDone) break
                }

                if (!isDone) {
                    return@withContext Result.failure(
                        IllegalStateException("AI Horde queue busy — timed out after 20s so we don't keep you waiting.")
                    )
                }

                onStatus("Downloading generated photorealistic image from AI Horde...")
                val statusReq = Request.Builder()
                    .url("$baseUrl/generate/status/$jobId")
                    .header("Client-Agent", CLIENT_AGENT)
                    .get()
                    .build()

                client.newCall(statusReq).execute().use { statusRes ->
                    val rawBody = statusRes.body?.string().orEmpty()
                    val json = safeJson(rawBody)
                        ?: return@withContext Result.failure(IllegalStateException("Unexpected AI Horde status payload."))
                    val generations = json.optJSONArray("generations")
                    val first = generations?.optJSONObject(0)
                        ?: return@withContext Result.failure(IllegalStateException("AI Horde completed without returning an image."))

                    val imgData = first.optString("img").trim()
                    val usedModel = first.optString("model").ifBlank { selectedModel ?: "Community SDXL" }

                    val bitmap = when {
                        imgData.startsWith("http://") || imgData.startsWith("https://") -> downloadBitmap(imgData)
                        imgData.isNotBlank() -> {
                            val decoded = Base64.decode(imgData, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                        }
                        else -> null
                    } ?: return@withContext Result.failure(IllegalStateException("Failed to decode AI Horde image."))

                    return@withContext Result.success(
                        FreeMediaImageResult(
                            bitmap = bitmap,
                            providerName = "AI Horde (100% Free GPU)",
                            modelUsed = usedModel
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Horde image generation failed", e)
                lastFailure = IllegalStateException("AI Horde failed: ${e.localizedMessage ?: "Network error"}")
            }
        }

        Result.failure(lastFailure)
    }

    /**
     * Attempts real cloud MP4 video generation via Pollinations.ai Video API (`gen.pollinations.ai/video`),
     * supporting ByteDance Seedance (`seedance`, `seedance-pro`) and `wan`.
     * Uses `POLLINATIONS_API_KEY` if saved/configured, or attempts public endpoint before falling back cleanly.
     */
    suspend fun generatePollinationsVideo(
        context: Context,
        prompt: String,
        aspectRatio: String = "16:9",
        preferredModel: String = "wan",
        onStatus: (String) -> Unit = {}
    ): Result<FreeMediaVideoResult> = withContext(Dispatchers.IO) {
        val apiKey = getPollinationsApiKey(context)
        val normalizedPref = preferredModel.lowercase().trim()
        val modelsToTry = if (apiKey.isBlank()) {
            // Fast 1-shot attempt when anonymous so fallback kicks in within seconds
            listOf(if (normalizedPref.contains("seedance")) "seedance" else "wan")
        } else {
            when {
                normalizedPref.contains("seedance-pro") -> listOf("seedance-pro", "seedance")
                normalizedPref.contains("seedance") -> listOf("seedance", "seedance-pro")
                else -> listOf("wan", "seedance")
            }.distinct()
        }

        var lastError = "Pollinations cloud video endpoint did not return an MP4."

        val videoClient = client.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(if (apiKey.isBlank()) 14L else 45L, TimeUnit.SECONDS)
            .build()

        for (modelName in modelsToTry) {
            try {
                onStatus("Checking fast cloud video ($modelName)...")
                val url = buildPollinationsVideoUrl(
                    prompt = prompt,
                    model = modelName,
                    durationSec = 4,
                    aspectRatio = aspectRatio
                )
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Accept", "video/mp4, application/octet-stream")
                    .header("User-Agent", CLIENT_AGENT)
                    .get()
                if (apiKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer $apiKey")
                }

                videoClient.newCall(reqBuilder.build()).execute().use { response ->
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    val bytes = response.body?.bytes() ?: ByteArray(0)
                    if (response.isSuccessful && bytes.size > 16_384 && (contentType.startsWith("video/") || isValidMp4Bytes(bytes))) {
                        val videoDir = File(context.cacheDir, "aerovant_videos").apply { mkdirs() }
                        val outFile = File(videoDir, "aerovant_${modelName}_${System.currentTimeMillis()}.mp4")
                        outFile.writeBytes(bytes)
                        return@withContext Result.success(
                            FreeMediaVideoResult(
                                videoFile = outFile,
                                providerName = "Pollinations.ai ($modelName)",
                                modelUsed = modelName.uppercase()
                            )
                        )
                    }
                    lastError = "Pollinations video ($modelName) returned HTTP ${response.code}"
                    Log.w(TAG, lastError)
                    if (response.code in listOf(401, 402, 403)) {
                        return@withContext Result.failure(IllegalStateException(lastError))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Pollinations video ($modelName) failed", e)
                lastError = e.localizedMessage ?: "Pollinations video network error"
            }
        }

        Result.failure(IllegalStateException(lastError))
    }

    /**
     * Tries Pollinations.ai FLUX first (fast), then seamlessly falls back to AI Horde
     * (100% free community GPU network) so users reliably receive a real photorealistic image.
     */
    suspend fun generateBestFreeImage(
        prompt: String,
        width: Int = 1280,
        height: Int = 720,
        model: String = "flux-realism",
        context: Context? = null,
        onStatus: (String) -> Unit = {}
    ): Result<FreeMediaImageResult> {
        val pollResult = generatePollinationsImage(prompt, width, height, model, context = context, onStatus = onStatus)
        if (pollResult.isSuccess) return pollResult

        onStatus("Switching to AI Horde (100% Free Community GPU)...")
        return generateAiHordeImage(prompt, 512, 512, onStatus)
    }

    private fun resolveReachableHordeBaseUrl(): String {
        val req = Request.Builder()
            .url("$AI_HORDE_BASE_URL/status/heartbeat")
            .header("Client-Agent", CLIENT_AGENT)
            .get()
            .build()
        return try {
            client.newCall(req).execute().use { res ->
                if (res.isSuccessful) AI_HORDE_BASE_URL else AI_HORDE_FALLBACK_BASE_URL
            }
        } catch (_: Exception) {
            AI_HORDE_FALLBACK_BASE_URL
        }
    }

    private fun fetchBestOnlineHordeModel(baseUrl: String): String? {
        val req = Request.Builder()
            .url("$baseUrl/status/models?type=image")
            .header("Client-Agent", CLIENT_AGENT)
            .get()
            .build()
        return try {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                val body = res.body?.string().orEmpty().trim()
                if (!body.startsWith("[")) return null
                pickBestOnlinePhotorealisticModel(JSONArray(body))
            }
        } catch (e: Exception) {
            Log.w(TAG, "AI Horde model discovery skipped", e)
            null
        }
    }

    private fun downloadBitmap(url: String): Bitmap? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", CLIENT_AGENT)
            .get()
            .build()
        client.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return null
            val bytes = res.body?.bytes() ?: return null
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }

    private fun safeJson(raw: String): JSONObject? = try {
        val t = raw.trim()
        if (t.startsWith("{")) JSONObject(t) else null
    } catch (_: Exception) {
        null
    }
}
