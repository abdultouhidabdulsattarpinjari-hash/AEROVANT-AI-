package com.example.util

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.net.URI
import java.net.URLDecoder

enum class ScannedKeyProvider(
    val displayName: String,
    val badgeLabel: String
) {
    FREEMODEL("FreeModel.in (Free APIs)", "FreeModel"),
    HUGGING_FACE("Hugging Face (FLUX / Wan)", "HuggingFace"),
    POLLINATIONS("Pollinations (Seedream / Seedance)", "Pollinations"),
    CUSTOM_THIRD_PARTY("Custom Third-Party API", "Custom API")
}

data class ParsedScannedKey(
    val key: String,
    val provider: ScannedKeyProvider,
    val suggestedServiceName: String,
    val maskedPreview: String,
    val sourceFormat: String
)

/**
 * Parses QR code and barcode payloads (raw keys, Bearer strings, .env lines,
 * dashboard URLs with query/fragment tokens, or JSON bundles) into validated
 * FreeModel, Hugging Face, Pollinations, or Custom Third-Party API keys.
 */
object ApiKeyQrParser {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val mapAdapter: JsonAdapter<Map<String, Any?>> by lazy {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        moshi.adapter(type)
    }

    private val PLACEHOLDER_PREFIXES = listOf("YOUR_", "REPLACE_", "EXAMPLE_", "DUMMY_", "INSERT_")

    private val TOKEN_REGEX = Regex("""(fm_[A-Za-z0-9._-]{8,}|hf_[A-Za-z0-9_-]{8,}|sk-or-v1-[A-Za-z0-9_-]{10,}|sk-or-[A-Za-z0-9_-]{10,}|sk-ant-[A-Za-z0-9_-]{10,}|sk-proj-[A-Za-z0-9_-]{10,}|gsk_[A-Za-z0-9_-]{10,}|AIza[A-Za-z0-9_-]{20,}|(?:sk|pk)_[A-Za-z0-9_-]{8,}|sk-[A-Za-z0-9_-]{12,})""")

    fun parsePayload(
        rawPayload: String?,
        preferredProvider: ScannedKeyProvider? = null
    ): List<ParsedScannedKey> {
        val trimmed = rawPayload?.trim().orEmpty()
        if (trimmed.isBlank()) return emptyList()

        val collected = linkedMapOf<String, ParsedScannedKey>()

        fun addCandidate(rawKey: String, hintName: String? = null, sourceFormat: String) {
            val cleaned = sanitizeRawToken(rawKey)
            if (!isPlausibleApiKey(cleaned)) return
            val detected = classifyKey(cleaned, hintName, preferredProvider)
            if (!collected.containsKey(cleaned)) {
                collected[cleaned] = ParsedScannedKey(
                    key = cleaned,
                    provider = detected.first,
                    suggestedServiceName = detected.second,
                    maskedPreview = maskSecret(cleaned),
                    sourceFormat = sourceFormat
                )
            }
        }

        // 1. JSON payload (single object or multi-key bundle)
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            val parsedMap = runCatching { mapAdapter.fromJson(trimmed) }.getOrNull()
            if (parsedMap != null) {
                val explicitName = (parsedMap["provider"] as? String)
                    ?: (parsedMap["service"] as? String)
                    ?: (parsedMap["name"] as? String)
                    ?: (parsedMap["label"] as? String)

                parsedMap.forEach { (k, v) ->
                    val strVal = (v as? String)?.trim().orEmpty()
                    if (strVal.length >= 10 && isKeyLikeFieldName(k)) {
                        addCandidate(strVal, hintName = explicitName ?: k, sourceFormat = "JSON")
                    } else if (v is Map<*, *>) {
                        v.forEach { (nestedKey, nestedVal) ->
                            val nestedStr = (nestedVal as? String)?.trim().orEmpty()
                            if (nestedStr.length >= 10 && isKeyLikeFieldName(nestedKey.toString())) {
                                addCandidate(
                                    nestedStr,
                                    hintName = explicitName ?: k,
                                    sourceFormat = "JSON"
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. URL / Deep link query or fragment params (e.g. https://freemodel.in/...?api_key=fm_...)
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("aerovant://", ignoreCase = true)
        ) {
            runCatching {
                val uri = URI(trimmed)
                val paramSources = listOfNotNull(uri.rawQuery, uri.rawFragment)
                val hostHint = uri.host
                for (segment in paramSources) {
                    segment.split("&").forEach { pair ->
                        val idx = pair.indexOf('=')
                        if (idx > 0) {
                            val paramName = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                            val paramVal = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                            if (isKeyLikeFieldName(paramName) || TOKEN_REGEX.containsMatchIn(paramVal)) {
                                addCandidate(paramVal, hintName = hostHint ?: paramName, sourceFormat = "QR URL")
                            }
                        }
                    }
                }
            }
        }

        // 3. Multi-line .env or key=value pairs (e.g. FREEMODEL_API_KEY=fm_...)
        trimmed.lines().forEach { line ->
            val cleanLine = line.trim()
            if (cleanLine.isNotEmpty() && !cleanLine.startsWith("#")) {
                val eqIdx = cleanLine.indexOf('=')
                if (eqIdx > 0 && eqIdx < 48 && !cleanLine.startsWith("http", ignoreCase = true)) {
                    val left = cleanLine.substring(0, eqIdx).trim()
                    val right = cleanLine.substring(eqIdx + 1).trim()
                    if (isKeyLikeFieldName(left) || TOKEN_REGEX.containsMatchIn(right)) {
                        addCandidate(right, hintName = left, sourceFormat = ".env / Key-Value")
                    }
                }
            }
        }

        // 4. Regex scan for well-known key prefixes anywhere in text
        TOKEN_REGEX.findAll(trimmed).forEach { match ->
            addCandidate(match.value, hintName = null, sourceFormat = "Detected Prefix")
        }

        // 5. Fallback: Single clean bare token (or Bearer <token>) scanned from a barcode/QR
        if (collected.isEmpty()) {
            val bare = sanitizeRawToken(trimmed)
            if (isPlausibleApiKey(bare) && !bare.contains(" ") && !bare.contains("://")) {
                addCandidate(bare, hintName = null, sourceFormat = "Barcode / Raw Key")
            }
        }

        return collected.values.toList()
    }

    fun maskSecret(secret: String): String {
        val clean = secret.trim()
        if (clean.length <= 8) return "••••"
        val head = clean.take(6)
        val tail = clean.takeLast(4)
        return "$head••••$tail"
    }

    fun sanitizeRawToken(raw: String): String {
        var cleaned = raw.trim()
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()
        if (cleaned.startsWith("Bearer ", ignoreCase = true)) {
            cleaned = cleaned.substring(7).trim()
        }
        return cleaned
            .removeSurrounding("\"")
            .removeSurrounding("'")
            .trim()
    }

    private fun isKeyLikeFieldName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains("key") ||
            lower.contains("token") ||
            lower.contains("secret") ||
            lower.contains("auth") ||
            lower.contains("freemodel") ||
            lower.contains("openrouter") ||
            lower.contains("openai") ||
            lower.contains("huggingface") ||
            lower.contains("pollinations")
    }

    private fun isPlausibleApiKey(candidate: String): Boolean {
        if (candidate.length < 10 || candidate.length > 512) return false
        if (candidate.any { it.isWhitespace() }) return false
        if (candidate.startsWith("http://", ignoreCase = true) ||
            candidate.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        if (PLACEHOLDER_PREFIXES.any { candidate.startsWith(it, ignoreCase = true) }) return false
        return true
    }

    private fun classifyKey(
        key: String,
        hintName: String?,
        preferredProvider: ScannedKeyProvider?
    ): Pair<ScannedKeyProvider, String> {
        val lowerHint = hintName.orEmpty().lowercase()

        // Strong prefix detection first
        if (key.startsWith("fm_")) {
            return ScannedKeyProvider.FREEMODEL to "FreeModel.in"
        }
        if (key.startsWith("hf_")) {
            return ScannedKeyProvider.HUGGING_FACE to "Hugging Face"
        }
        if (key.startsWith("sk-or-")) {
            return ScannedKeyProvider.CUSTOM_THIRD_PARTY to "OpenRouter"
        }
        if (key.startsWith("sk-ant-")) {
            return ScannedKeyProvider.CUSTOM_THIRD_PARTY to "Anthropic"
        }
        if (key.startsWith("sk-proj-") || key.startsWith("sk-")) {
            return ScannedKeyProvider.CUSTOM_THIRD_PARTY to "OpenAI / Compatible"
        }
        if (key.startsWith("gsk_")) {
            return ScannedKeyProvider.CUSTOM_THIRD_PARTY to "Groq"
        }
        if (key.startsWith("AIza")) {
            return ScannedKeyProvider.CUSTOM_THIRD_PARTY to "Google AI Studio"
        }
        if (key.startsWith("sk_") || key.startsWith("pk_")) {
            return if (preferredProvider == ScannedKeyProvider.CUSTOM_THIRD_PARTY) {
                ScannedKeyProvider.CUSTOM_THIRD_PARTY to formatServiceLabel(hintName, "Custom API")
            } else {
                ScannedKeyProvider.POLLINATIONS to "Pollinations (Seedream / Seedance)"
            }
        }

        // Hint-based detection if barcode has generic string
        if (lowerHint.contains("freemodel")) {
            return ScannedKeyProvider.FREEMODEL to "FreeModel.in"
        }
        if (lowerHint.contains("hugging") || lowerHint.contains("hf_")) {
            return ScannedKeyProvider.HUGGING_FACE to "Hugging Face"
        }
        if (lowerHint.contains("pollinations") || lowerHint.contains("seedream") || lowerHint.contains("seedance")) {
            return ScannedKeyProvider.POLLINATIONS to "Pollinations (Seedream / Seedance)"
        }

        val fallbackProvider = preferredProvider ?: ScannedKeyProvider.CUSTOM_THIRD_PARTY
        val serviceName = when (fallbackProvider) {
            ScannedKeyProvider.FREEMODEL -> "FreeModel.in"
            ScannedKeyProvider.HUGGING_FACE -> "Hugging Face"
            ScannedKeyProvider.POLLINATIONS -> "Pollinations"
            ScannedKeyProvider.CUSTOM_THIRD_PARTY -> formatServiceLabel(hintName, "Custom Third-Party API")
        }
        return fallbackProvider to serviceName
    }

    private fun formatServiceLabel(rawHint: String?, fallback: String): String {
        val cleaned = rawHint
            ?.replace("_API_KEY", "", ignoreCase = true)
            ?.replace("_API_TOKEN", "", ignoreCase = true)
            ?.replace("_KEY", "", ignoreCase = true)
            ?.replace("_TOKEN", "", ignoreCase = true)
            ?.replace("_", " ")
            ?.trim()
            .orEmpty()
        if (cleaned.isBlank() || cleaned.equals("api", ignoreCase = true) || cleaned.equals("key", ignoreCase = true)) {
            return fallback
        }
        return cleaned.split(" ").filter { it.isNotBlank() }.joinToString(" ") { part ->
            part.replaceFirstChar { ch -> ch.uppercase() }
        }
    }
}
