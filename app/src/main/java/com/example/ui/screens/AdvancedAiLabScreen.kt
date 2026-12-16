package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import android.widget.Toast
import com.example.data.ToolRegistry
import com.example.model.SubscriptionTier
import com.example.model.ToolDefinition
import com.example.model.UserWallet
import com.example.ui.components.AnimatedRollingMetricText
import com.example.ui.components.AnimatedRollingNumberText
import com.example.ui.components.ToolOpenLaunchAura
import com.example.ui.components.ToolSharedElementKey
import com.example.ui.components.ToolSharedElementPart
import com.example.ui.components.rememberButtonClickTrigger
import com.example.ui.components.sharedToolBounds
import com.example.ui.components.sharedToolTitle
import com.example.ui.components.springPressScale
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantDeepNavy
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary
import com.example.ui.theme.AerovantViolet

private data class BannerPromptDocumentation(
    val title: String,
    val category: String,
    val description: String,
    val prompt: String
)

private val aerovantBannerDocumentation = listOf(
    BannerPromptDocumentation(
        title = "100 New Advanced AI Tools Banner",
        category = "New Features",
        description = "Showcases Business & Studio AI workflows, agent graphs, and neural nodes.",
        prompt = "A futuristic, sleek 3D neon glassmorphism banner showcasing advanced AI workflows. Holographic floating UI cards displaying Business Analytics, Creator Studio editing, code generation, and AI voice waveforms. Deep obsidian background with electric blue and purple lighting, ultra-modern tech aesthetic, 8k resolution, cinematic lighting."
    ),
    BannerPromptDocumentation(
        title = "Voice Cloning & Audio Studio Banner",
        category = "Voice AI",
        description = "Showcases real-time voice sample recording, duration counter, and preview playback.",
        prompt = "A professional sound engineering studio interface floating in a digital space. Glowing audio waveforms, sound recording microphone, audio duration timer, and a voice synthesis neural network node graph. Clean futuristic UI design, dark mode with cyan and emerald green accents, high-end production quality."
    ),
    BannerPromptDocumentation(
        title = "Aerovant AI Core Dashboard (191 Tools)",
        category = "Core Dashboard",
        description = "Showcases Productivity, Creator, Business, and Studio tool hubs.",
        prompt = "An all-in-one AI command center dashboard displayed on a transparent holographic tablet. Four distinct glowing category hubs for Productivity, Creator, Business, and Studio tools. Premium dark theme with polished metallic borders and vibrant gradient highlights, professional software showcase banner."
    ),
    BannerPromptDocumentation(
        title = "Owner Master & Pro Entitlements Banner",
        category = "Security & Access",
        description = "Showcases secure authentication, lifetime VIP access, and zero-trust backend.",
        prompt = "A secure digital vault door opening with golden biometric laser scanning and encrypted neural shield animations. Premium VIP badge, zero-trust cloud security visualization, deep obsidian and gold luxury color palette, elite cybersecurity aesthetic."
    )
)

private enum class AdvancedDomainFilter(val id: String, val label: String) {
    ALL("all", "All Advanced"),
    AI_AGENTS("ai_agents", "AI & Agents"),
    ENGINEERING("engineering", "Engineering & Code"),
    SECURITY_WEB3("security_web3", "Security & Web3"),
    STRATEGY_FINANCE("strategy_finance", "Strategy & Finance"),
    DEEP_TECH("deep_tech", "Deep Tech & Science")
}

private data class AdvancedWorkflowPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accent: Color,
    val toolId: String,
    val prefillInputs: Map<String, String>
)

private val advancedWorkflowPresets = listOf(
    AdvancedWorkflowPreset(
        id = "wf_deep_reason",
        title = "First-Principles Deep Solver",
        subtitle = "Decompose hard technical or product decisions with trade-offs & edge cases.",
        badge = "DEEP REASONING",
        accent = AerovantViolet,
        toolId = "adv_deep_reasoning_engine",
        prefillInputs = mapOf(
            "depth" to "First-Principles Deep Dive",
            "constraints" to "Production reliability, clear milestones, measurable ROI"
        )
    ),
    AdvancedWorkflowPreset(
        id = "wf_sys_arch",
        title = "Full-Stack System Blueprint",
        subtitle = "Generate architecture, database schema, API contracts & scaling strategy.",
        badge = "ARCHITECTURE",
        accent = AerovantCyan,
        toolId = "adv_fullstack_system_architect",
        prefillInputs = mapOf(
            "scale_tier" to "Growth (10k–250k users)",
            "stack_pref" to "Kotlin Compose, Firebase Firestore, Cloud Functions"
        )
    ),
    AdvancedWorkflowPreset(
        id = "wf_prompt_pro",
        title = "Production Prompt Lab",
        subtitle = "Upgrade rough ideas into strict JSON-schema prompts with eval cases.",
        badge = "PROMPT PRO",
        accent = AerovantEmerald,
        toolId = "adv_prompt_engineer_pro",
        prefillInputs = mapOf(
            "output_format" to "Strict JSON Schema",
            "target_model" to "General Reasoning LLM"
        )
    ),
    AdvancedWorkflowPreset(
        id = "wf_unit_econ",
        title = "SaaS Unit Economics Model",
        subtitle = "Calculate margins, AI token cost ceilings, LTV:CAC & 12-month forecast.",
        badge = "FINANCE",
        accent = AerovantAmber,
        toolId = "adv_financial_unit_economics",
        prefillInputs = mapOf(
            "horizon" to "12-Month Launch Forecast"
        )
    )
)

private fun domainForAdvancedTool(toolId: String): AdvancedDomainFilter = when (toolId) {
    "adv_deep_reasoning_engine",
    "adv_prompt_engineer_pro",
    "adv_multi_agent_orchestrator",
    "adv_neural_network_architecture_designer",
    "adv_research_verifier" -> AdvancedDomainFilter.AI_AGENTS

    "adv_fullstack_system_architect",
    "adv_code_debugger",
    "adv_sql_nosql_optimizer",
    "adv_database_assistant",
    "adv_api_doc_gen",
    "adv_app_prototype_planner",
    "adv_data_dashboard_builder" -> AdvancedDomainFilter.ENGINEERING

    "adv_cyber_threat_analyzer",
    "adv_blockchain_smart_contract_auditor",
    "adv_contract_risk_reviewer" -> AdvancedDomainFilter.SECURITY_WEB3

    "adv_financial_unit_economics",
    "adv_presentation_builder",
    "adv_document_workspace",
    "adv_form_survey_builder",
    "adv_ecommerce_optimizer",
    "adv_customer_support_kb",
    "adv_global_tax_compliance_planner",
    "adv_algorithmic_trading_strategy" -> AdvancedDomainFilter.STRATEGY_FINANCE

    else -> AdvancedDomainFilter.DEEP_TECH
}

@Composable
fun AdvancedAiLabScreen(
    userWallet: UserWallet?,
    favoriteToolIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onLaunchWorkflowPreset: (ToolDefinition, Map<String, String>) -> Unit,
    onNavigateToPlans: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val playClick = rememberButtonClickTrigger()
    val allAdvancedTools = remember { ToolRegistry.advancedAiTools }
    val tier = SubscriptionTier.fromId(userWallet?.planId ?: "free")
    val isUnlimitedTier = userWallet?.isOwner == true || tier == SubscriptionTier.ULTRA_PRO

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedDomainId by rememberSaveable { mutableStateOf(AdvancedDomainFilter.ALL.id) }

    val selectedDomain = remember(selectedDomainId) {
        AdvancedDomainFilter.entries.firstOrNull { it.id == selectedDomainId } ?: AdvancedDomainFilter.ALL
    }

    val filteredTools by remember(searchQuery, selectedDomain) {
        derivedStateOf {
            val q = searchQuery.trim()
            allAdvancedTools.filter { tool ->
                val matchesDomain = selectedDomain == AdvancedDomainFilter.ALL ||
                    domainForAdvancedTool(tool.id) == selectedDomain
                val matchesQuery = q.isBlank() ||
                    tool.name.contains(q, ignoreCase = true) ||
                    tool.description.contains(q, ignoreCase = true)
                matchesDomain && matchesQuery
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("advanced_ai_lab_screen")
    ) {
        val isWide = maxWidth >= 600.dp
        val columns = if (isWide) 2 else 1
        val toolRows = remember(filteredTools, columns) { filteredTools.chunked(columns) }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            // 1. Atmospheric Header
            item(key = "advanced_lab_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    AerovantViolet.copy(alpha = 0.22f),
                                    AerovantElectricBlue.copy(alpha = 0.10f),
                                    colorScheme.background
                                )
                            )
                        )
                ) {
                    ToolOpenLaunchAura(
                        toolKey = "advanced_ai_lab_header",
                        accentColor = AerovantViolet,
                        secondaryColor = AerovantCyan,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    playClick()
                                    onBack()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.surface)
                                    .testTag("advanced_lab_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Dashboard",
                                    tint = colorScheme.onSurface
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isUnlimitedTier) AerovantViolet.copy(alpha = 0.6f) else AerovantAmber.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clickable { onNavigateToPlans() }
                                    .testTag("advanced_lab_credits_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = "Credits",
                                        tint = if (isUnlimitedTier) AerovantViolet else AerovantAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (userWallet?.isOwner == true) {
                                        Text(
                                            text = "OWNER • UNLIMITED",
                                            color = colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    } else {
                                        AnimatedRollingNumberText(
                                            value = userWallet?.creditsBalance ?: 0,
                                            suffix = " Cr • ${tier.displayName}",
                                            color = colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AerovantViolet.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Psychology,
                                        contentDescription = null,
                                        tint = AerovantCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    AnimatedRollingNumberText(
                                        value = allAdvancedTools.size,
                                        suffix = " ADVANCED AI TOOLS",
                                        color = AerovantCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "AI Advanced Lab",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colorScheme.onBackground,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Deep reasoning, system architecture, prompt engineering, database tuning, security audits, financial modeling & frontier deep-tech tools.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Quick-Launch Pro Workflow Presets
            item(key = "advanced_lab_workflows") {
                Column(
                    modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AerovantViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "PRO WORKFLOW PRESETS",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        advancedWorkflowPresets.forEach { preset ->
                            val targetTool = remember(preset.toolId) {
                                ToolRegistry.getToolById(preset.toolId)
                            }
                            if (targetTool != null) {
                                val presetInteraction = remember(preset.id) { MutableInteractionSource() }
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                                    border = BorderStroke(1.dp, preset.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .width(248.dp)
                                        .springPressScale(presetInteraction)
                                        .clickable(
                                            interactionSource = presetInteraction,
                                            indication = androidx.compose.material3.ripple()
                                        ) {
                                            onLaunchWorkflowPreset(targetTool, preset.prefillInputs)
                                        }
                                        .testTag("advanced_preset_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = preset.accent.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = preset.badge,
                                                    color = preset.accent,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Launch ${preset.title}",
                                                tint = preset.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = preset.title,
                                            color = colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            color = colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Banner Prompts & Developer Documentation
            item(key = "advanced_lab_banner_prompts") {
                val clipboardManager = LocalClipboardManager.current
                val context = LocalContext.current

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = AerovantCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "BANNER PROMPTS & DEVELOPER DOCUMENTATION",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        )
                    }

                    aerovantBannerDocumentation.forEach { docItem ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AerovantCyan.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = docItem.category.uppercase(),
                                            color = AerovantCyan,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = AerovantEmerald.copy(alpha = 0.18f),
                                        modifier = Modifier
                                            .clickable {
                                                clipboardManager.setText(AnnotatedString(docItem.prompt))
                                                Toast.makeText(context, "Copied prompt: ${docItem.title}", Toast.LENGTH_SHORT).show()
                                            }
                                            .testTag("copy_banner_prompt_${docItem.title.take(6).lowercase().replace(' ', '_')}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = "Copy Prompt",
                                                tint = AerovantEmerald,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "Copy Banner Prompt",
                                                color = AerovantEmerald,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = docItem.title,
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )

                                Text(
                                    text = docItem.description,
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colorScheme.background
                                ) {
                                    Text(
                                        text = docItem.prompt,
                                        color = colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Search & Domain Filter Chips
            item(key = "advanced_lab_search_filters") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search 35 advanced tools (reasoning, SQL, security, architecture...)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Advanced Tools",
                                tint = AerovantCyan
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear search",
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AerovantViolet,
                            unfocusedBorderColor = colorScheme.outline.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("advanced_lab_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdvancedDomainFilter.entries.forEach { domain ->
                            val count = if (domain == AdvancedDomainFilter.ALL) {
                                allAdvancedTools.size
                            } else {
                                allAdvancedTools.count { domainForAdvancedTool(it.id) == domain }
                            }
                            FilterChip(
                                selected = selectedDomain == domain,
                                onClick = {
                                    playClick()
                                    selectedDomainId = domain.id
                                },
                                label = {
                                    AnimatedRollingMetricText(
                                        text = "${domain.label} ($count)",
                                        fontSize = 11.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AerovantViolet,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("advanced_domain_${domain.id}")
                            )
                        }
                    }
                }
            }

            // 4. Advanced Tools List / Adaptive Grid
            if (toolRows.isEmpty()) {
                item(key = "advanced_empty") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "No matching advanced tools found. Try clearing your search or selecting All Advanced.",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(toolRows, key = { row -> row.joinToString("_") { it.id } }) { rowTools ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowTools.forEach { tool ->
                            val domain = domainForAdvancedTool(tool.id)
                            val isFav = favoriteToolIds.contains(tool.id)
                            AdvancedToolCard(
                                tool = tool,
                                domain = domain,
                                isFavorite = isFav,
                                isOwner = userWallet?.isOwner == true,
                                onToggleFavorite = { onToggleFavorite(tool.id) },
                                onOpen = { onOpenTool(tool) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowTools.size < columns) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvancedToolCard(
    tool: ToolDefinition,
    domain: AdvancedDomainFilter,
    isFavorite: Boolean,
    isOwner: Boolean,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val domainColor = when (domain) {
        AdvancedDomainFilter.AI_AGENTS -> AerovantViolet
        AdvancedDomainFilter.ENGINEERING -> AerovantCyan
        AdvancedDomainFilter.SECURITY_WEB3 -> AerovantRose
        AdvancedDomainFilter.STRATEGY_FINANCE -> AerovantAmber
        AdvancedDomainFilter.DEEP_TECH -> AerovantEmerald
        AdvancedDomainFilter.ALL -> AerovantElectricBlue
    }
    val domainIcon = when (domain) {
        AdvancedDomainFilter.AI_AGENTS -> Icons.Default.Psychology
        AdvancedDomainFilter.ENGINEERING -> Icons.Default.Terminal
        AdvancedDomainFilter.SECURITY_WEB3 -> Icons.Default.Security
        AdvancedDomainFilter.STRATEGY_FINANCE -> Icons.Default.AutoAwesome
        AdvancedDomainFilter.DEEP_TECH -> Icons.Default.Memory
        AdvancedDomainFilter.ALL -> Icons.Default.AutoAwesome
    }

    val cardInteraction = remember(tool.id) { MutableInteractionSource() }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, domainColor.copy(alpha = 0.32f)),
        modifier = modifier
            .springPressScale(cardInteraction)
            .sharedToolBounds(ToolSharedElementKey(tool.id, ToolSharedElementPart.CONTAINER))
            .clickable(
                interactionSource = cardInteraction,
                indication = androidx.compose.material3.ripple()
            ) { onOpen() }
            .testTag("advanced_tool_card_${tool.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(domainColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = domainIcon,
                            contentDescription = domain.label,
                            tint = domainColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = domainColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = domain.label.uppercase(),
                            color = domainColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                        tint = if (isFavorite) AerovantRose else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = tool.name,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.sharedToolTitle(
                    ToolSharedElementKey(tool.id, ToolSharedElementPart.TITLE)
                )
            )

            Text(
                text = tool.description,
                color = colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isOwner) "Owner • 0 Cr" else "${tool.creditCost} Credits",
                    color = if (isOwner) AerovantViolet else AerovantAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.sharedToolBounds(
                        ToolSharedElementKey(tool.id, ToolSharedElementPart.CREDIT_PILL)
                    )
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = domainColor.copy(alpha = 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Launch",
                            color = domainColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = domainColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
