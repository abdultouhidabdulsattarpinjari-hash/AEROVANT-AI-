package com.example.model

import com.example.data.AdvancedBusinessAITools
import com.example.data.AdvancedStudioAITools
import com.example.data.ToolRegistry

/**
 * The 4 primary Dashboard categories organizing the 191 AI Tools.
 */
enum class DashboardToolCategory(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val accentHex: Long,
    val expectedCount: Int
) {
    PRODUCTIVITY(
        id = "productivity",
        displayName = "Productivity",
        subtitle = "Planning, Docs, Research & Dev",
        accentHex = 0xFF38BDF8,
        expectedCount = 21
    ),
    CREATOR(
        id = "creator",
        displayName = "Creator",
        subtitle = "YouTube, Social & Viral Content",
        accentHex = 0xFFA855F7,
        expectedCount = 40
    ),
    BUSINESS(
        id = "business",
        displayName = "Business",
        subtitle = "Strategy, Sales, Ops & Finance",
        accentHex = 0xFFF59E0B,
        expectedCount = 72
    ),
    STUDIO(
        id = "studio",
        displayName = "Studio",
        subtitle = "Video, Photo, Audio & Brand",
        accentHex = 0xFF10B981,
        expectedCount = 69
    )
}

/**
 * Authoritative 202 AI Tools catalog for the Main Dashboard screen,
 * organized cleanly into Productivity (21), Creator (40), Business (72), and Studio (69).
 *
 * Every entry maps 1:1 to a real, executable [ToolDefinition] in [ToolRegistry].
 */
object DashboardCatalog {

    const val TOTAL_DASHBOARD_TOOLS = 191

    private val productivityAdvancedIds: List<String> = listOf(
        "adv_research_verifier",
        "adv_presentation_builder",
        "adv_document_workspace",
        "adv_code_debugger",
        "adv_multi_agent_orchestrator"
    )

    private val businessAdvancedIds: List<String> = listOf(
        "adv_ecommerce_optimizer",
        "adv_customer_support_kb",
        "adv_data_dashboard_builder",
        "adv_global_tax_compliance_planner",
        "adv_algorithmic_trading_strategy",
        "adv_blockchain_smart_contract_auditor"
    )

    val productivityTools: List<ToolDefinition> by lazy {
        val advanced = productivityAdvancedIds.mapNotNull { ToolRegistry.getToolById(it) }
        ToolRegistry.personalTools + advanced
    }

    val creatorTools: List<ToolDefinition> by lazy {
        ToolRegistry.socialMediaTools + ToolRegistry.youtubeTools
    }

    val businessTools: List<ToolDefinition> by lazy {
        val advanced = businessAdvancedIds.mapNotNull { ToolRegistry.getToolById(it) }
        ToolRegistry.businessTools + advanced
    }

    val studioTools: List<ToolDefinition> by lazy {
        ToolRegistry.studioTools
    }

    val all88Tools: List<ToolDefinition> by lazy {
        productivityTools + creatorTools + businessTools + studioTools
    }

    val toolsByCategory: Map<DashboardToolCategory, List<ToolDefinition>> by lazy {
        mapOf(
            DashboardToolCategory.PRODUCTIVITY to productivityTools,
            DashboardToolCategory.CREATOR to creatorTools,
            DashboardToolCategory.BUSINESS to businessTools,
            DashboardToolCategory.STUDIO to studioTools
        )
    }

    private val toolCategoryLookup: Map<String, DashboardToolCategory> by lazy {
        buildMap {
            toolsByCategory.forEach { (category, tools) ->
                tools.forEach { tool -> put(tool.id, category) }
            }
        }
    }

    fun toolsForCategory(category: DashboardToolCategory): List<ToolDefinition> =
        toolsByCategory[category].orEmpty()

    fun categoryForTool(tool: ToolDefinition): DashboardToolCategory =
        toolCategoryLookup[tool.id] ?: when (tool.category) {
            ToolCategory.PERSONAL -> DashboardToolCategory.PRODUCTIVITY
            ToolCategory.SOCIAL_MEDIA, ToolCategory.YOUTUBE -> DashboardToolCategory.CREATOR
            ToolCategory.BUSINESS -> DashboardToolCategory.BUSINESS
            ToolCategory.STUDIOS -> DashboardToolCategory.STUDIO
            ToolCategory.ADVANCED -> DashboardToolCategory.PRODUCTIVITY
        }

    fun searchTools(
        query: String,
        selectedCategory: DashboardToolCategory? = null
    ): List<ToolDefinition> {
        val base = if (selectedCategory == null) all88Tools else toolsForCategory(selectedCategory)
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return base
        return base.filter { tool ->
            tool.name.lowercase().contains(trimmed) ||
                tool.description.lowercase().contains(trimmed) ||
                tool.category.displayName.lowercase().contains(trimmed) ||
                categoryForTool(tool).displayName.lowercase().contains(trimmed)
        }
    }
}
