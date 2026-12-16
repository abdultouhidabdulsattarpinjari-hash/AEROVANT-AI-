package com.example.data

import android.content.Context
import com.example.util.ApiKeyQrParser
import com.example.util.ScannedKeyProvider
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class CustomApiKeyEntry(
    val id: String,
    val serviceName: String,
    val maskedKey: String,
    val secretKey: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class KeyImportOutcome(
    val provider: ScannedKeyProvider,
    val serviceName: String,
    val message: String
)

/**
 * Local key vault for custom third-party API keys (e.g., OpenRouter, OpenAI,
 * Anthropic, Groq, or custom inference gateways) imported via QR/Barcode scanner
 * or manual entry, plus unified dispatch to FreeModel / Hugging Face / Pollinations.
 */
object CustomApiKeysRepository {

    private const val PREFS_NAME = "aerovant_custom_api_keys_prefs"
    private const val KEY_ENTRIES_JSON = "custom_third_party_keys_json"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val listAdapter: JsonAdapter<List<Map<String, Any?>>> by lazy {
        val mapType = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        val listType = Types.newParameterizedType(List::class.java, mapType)
        moshi.adapter(listType)
    }

    fun getAllCustomKeys(context: Context?): List<CustomApiKeyEntry> {
        if (context == null) return emptyList()
        return try {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ENTRIES_JSON, null)
                ?: return emptyList()
            deserializeEntries(raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveCustomThirdPartyKey(
        context: Context,
        serviceName: String,
        rawKey: String
    ): Result<CustomApiKeyEntry> {
        val cleanedKey = ApiKeyQrParser.sanitizeRawToken(rawKey)
        if (cleanedKey.length < 8 || cleanedKey.any { it.isWhitespace() }) {
            return Result.failure(IllegalArgumentException("Please provide a valid API key (minimum 8 characters, no spaces)."))
        }
        val cleanService = serviceName.trim().ifBlank { "Custom Third-Party API" }
        val entryId = cleanService.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "custom_api" }

        val entry = CustomApiKeyEntry(
            id = entryId,
            serviceName = cleanService,
            maskedKey = ApiKeyQrParser.maskSecret(cleanedKey),
            secretKey = cleanedKey,
            updatedAtMs = System.currentTimeMillis()
        )

        val current = getAllCustomKeys(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.id == entryId }
        if (existingIdx >= 0) {
            current[existingIdx] = entry
        } else {
            current.add(0, entry)
        }

        persistEntries(context, current)
        return Result.success(entry)
    }

    fun deleteCustomThirdPartyKey(context: Context, entryId: String) {
        val updated = getAllCustomKeys(context).filterNot { it.id == entryId }
        persistEntries(context, updated)
    }

    fun clearAllCustomThirdPartyKeys(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ENTRIES_JSON)
            .apply()
    }

    fun importKeyToTarget(
        context: Context,
        targetProvider: ScannedKeyProvider,
        serviceName: String,
        rawKey: String
    ): Result<KeyImportOutcome> {
        val cleaned = ApiKeyQrParser.sanitizeRawToken(rawKey)
        return when (targetProvider) {
            ScannedKeyProvider.FREEMODEL -> {
                FreeModelApiRepository.saveCustomKey(context, cleaned).map {
                    KeyImportOutcome(
                        provider = ScannedKeyProvider.FREEMODEL,
                        serviceName = "FreeModel.in",
                        message = "FreeModel.in API key imported! All 7 free APIs are ready."
                    )
                }
            }
            ScannedKeyProvider.HUGGING_FACE -> {
                HuggingFaceMediaRepository.saveCustomToken(context, cleaned).map {
                    KeyImportOutcome(
                        provider = ScannedKeyProvider.HUGGING_FACE,
                        serviceName = "Hugging Face",
                        message = "Hugging Face token imported! Wan MP4 & FLUX.1 unlocked."
                    )
                }
            }
            ScannedKeyProvider.POLLINATIONS -> {
                FreeMediaApiRepository.saveCustomPollinationsKey(context, cleaned).map {
                    KeyImportOutcome(
                        provider = ScannedKeyProvider.POLLINATIONS,
                        serviceName = "Pollinations",
                        message = "Pollinations key imported! Seedream & Seedance cloud active."
                    )
                }
            }
            ScannedKeyProvider.CUSTOM_THIRD_PARTY -> {
                saveCustomThirdPartyKey(context, serviceName, cleaned).map { saved ->
                    KeyImportOutcome(
                        provider = ScannedKeyProvider.CUSTOM_THIRD_PARTY,
                        serviceName = saved.serviceName,
                        message = "${saved.serviceName} API key (${saved.maskedKey}) saved!"
                    )
                }
            }
        }
    }

    private fun persistEntries(context: Context, entries: List<CustomApiKeyEntry>) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES_JSON, serializeEntries(entries))
            .apply()
    }

    internal fun serializeEntries(entries: List<CustomApiKeyEntry>): String {
        val payload = entries.map { item ->
            mapOf(
                "id" to item.id,
                "serviceName" to item.serviceName,
                "maskedKey" to item.maskedKey,
                "secretKey" to item.secretKey,
                "updatedAtMs" to item.updatedAtMs
            )
        }
        return listAdapter.toJson(payload)
    }

    internal fun deserializeEntries(rawJson: String): List<CustomApiKeyEntry> {
        return try {
            val list = listAdapter.fromJson(rawJson) ?: return emptyList()
            list.mapNotNull { row ->
                val id = (row["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val serviceName = (row["serviceName"] as? String)?.ifBlank { "Custom API" } ?: "Custom API"
                val secretKey = (row["secretKey"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val maskedKey = (row["maskedKey"] as? String)?.ifBlank { ApiKeyQrParser.maskSecret(secretKey) }
                    ?: ApiKeyQrParser.maskSecret(secretKey)
                val updatedAtMs = (row["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                CustomApiKeyEntry(
                    id = id,
                    serviceName = serviceName,
                    maskedKey = maskedKey,
                    secretKey = secretKey,
                    updatedAtMs = updatedAtMs
                )
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
