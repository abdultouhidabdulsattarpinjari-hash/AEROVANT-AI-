package com.example.model

import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" or "model"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelName: String = "gemini-4-hydrogen",
    val isStreaming: Boolean = false
)

data class AiModelInfo(
    val id: String,
    val displayName: String,
    val provider: String,
    val description: String,
    val isDefault: Boolean = false,
    val supportsVision: Boolean = true,
    val isFreeModelGateway: Boolean = false
)

object AvailableFreeModelCatalog {
    const val BASE_URL = "https://freemodel.in/v1"
    const val FALLBACK_BASE_URL = "https://api.freemodel.app/v1"

    val freeModels = listOf(
        AiModelInfo(
            id = "deepseek-v4.1-flash-1017",
            displayName = "DeepSeek V4.1 Flash",
            provider = "FreeModel • DeepSeek",
            description = "Free API • High-speed MoE reasoning & coding (1M context)",
            supportsVision = false,
            isFreeModelGateway = true
        ),
        AiModelInfo(
            id = "gpt-6.2-astra",
            displayName = "GPT-6.2 Astra",
            provider = "FreeModel • OpenAI",
            description = "Free API • Frontier general intelligence & structured reasoning",
            supportsVision = true,
            isFreeModelGateway = true
        ),
        AiModelInfo(
            id = "gpt-6-luna",
            displayName = "GPT-6 Luna",
            provider = "FreeModel • OpenAI",
            description = "Free API • Fast everyday chat, writing & assistant tasks",
            supportsVision = true,
            isFreeModelGateway = true
        ),
        AiModelInfo(
            id = "grok-4.7",
            displayName = "Grok 4.7",
            provider = "FreeModel • xAI",
            description = "Free API • Sharp analytical reasoning & real-time style synthesis",
            supportsVision = false,
            isFreeModelGateway = true
        ),
        AiModelInfo(
            id = "claude-haiku-5.5",
            displayName = "Claude Haiku 5.5",
            provider = "FreeModel • Anthropic",
            description = "Free API • Crisp writing, coding & fast study explanations",
            supportsVision = true,
            isFreeModelGateway = true
        ),
        AiModelInfo(
            id = "glm-5.3-flash",
            displayName = "GLM-5.3 Flash",
            provider = "FreeModel • Zhipu AI",
            description = "Free API • Bilingual multilingual & technical coding speedster",
            supportsVision = false,
            isFreeModelGateway = true
        ),
        AiModelInfo(
            id = "qwen3.8-omni-flash",
            displayName = "Qwen 3.8 Omni Flash",
            provider = "FreeModel • Alibaba",
            description = "Free API • Multimodal vision, OCR, JSON & fast tool reasoning",
            supportsVision = true,
            isFreeModelGateway = true
        )
    )

    private val freeIds = freeModels.map { it.id }.toSet()

    fun isBuiltInFreeModelId(modelId: String): Boolean = modelId in freeIds
}

object AvailableAiModels {
    val models = listOf(
        AiModelInfo(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            provider = "Firebase AI",
            description = "Flagship fast efficiency model with adaptive reasoning",
            isDefault = true
        ),
        AiModelInfo(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite",
            provider = "Firebase AI",
            description = "Sub-second low latency inference for instant replies"
        ),
        AiModelInfo(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            provider = "Firebase AI",
            description = "High-capacity reasoning and comprehensive analysis"
        )
    )

    fun allModelsWithFreeGateway(dynamicFreeModels: List<AiModelInfo> = emptyList()): List<AiModelInfo> {
        val merged = linkedMapOf<String, AiModelInfo>()
        models.forEach { merged[it.id] = it }
        AvailableFreeModelCatalog.freeModels.forEach { merged[it.id] = it }
        dynamicFreeModels.forEach { model ->
            if (!merged.containsKey(model.id)) {
                merged[model.id] = model
            }
        }
        return merged.values.toList()
    }
}

