package com.example.model

enum class ToolCategory(val displayName: String, val icon: String) {
    SOCIAL_MEDIA("Social Media", "share"),
    BUSINESS("Business", "business_center"),
    PERSONAL("Personal", "person"),
    YOUTUBE("YouTube", "smart_display"),
    ADVANCED("Advanced AI", "psychology"),
    STUDIOS("AI Studios", "auto_awesome")
}

enum class ToolStatus {
    WORKING,
    BETA,
    MAINTENANCE,
    DISABLED
}

enum class InputType {
    TEXT,
    MULTILINE,
    SELECT,
    NUMBER
}

data class ToolInputField(
    val id: String,
    val label: String,
    val placeholder: String = "",
    val type: InputType = InputType.TEXT,
    val options: List<String> = emptyList(),
    val defaultValue: String = "",
    val isRequired: Boolean = true
)

data class ToolDefinition(
    val id: String,
    val name: String,
    val category: ToolCategory,
    val description: String,
    val creditCost: Int = 5,
    val inputs: List<ToolInputField>,
    val systemPrompt: String,
    val userPromptTemplate: String,
    val status: ToolStatus = ToolStatus.WORKING,
    val isFeatured: Boolean = false,
    val isStudioMedia: Boolean = false
)
