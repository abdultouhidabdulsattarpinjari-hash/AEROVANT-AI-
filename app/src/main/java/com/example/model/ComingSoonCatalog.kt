package com.example.model

enum class ToolLifecycleStatus(val id: String, val label: String) {
    WORKING("working", "Working"),
    BETA("beta", "Beta"),
    COMING_SOON("coming_soon", "Coming Soon"),
    MAINTENANCE("maintenance", "Maintenance"),
    DISABLED("disabled", "Disabled");

    companion object {
        fun fromId(id: String?): ToolLifecycleStatus =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: COMING_SOON
    }
}

enum class ComingSoonCategory(val id: String, val displayName: String, val badge: String) {
    IMAGE_DESIGN("cs_image_design", "Image & Design", "2027"),
    VIDEO_PRODUCTION("cs_video_production", "Video Production", "2027"),
    VOICE_AUDIO("cs_voice_audio", "Voice & Audio", "2027"),
    GAMING("cs_gaming", "Gaming", "2027"),
    WEBSITE_DESIGN("cs_website_design", "Website & Design", "2027"),
    DEVELOPER("cs_developer", "Developer", "2027"),
    BUSINESS_GROWTH("cs_business_growth", "Business Growth", "2027"),
    FASHION("cs_fashion", "Fashion", "2027"),
    DOCUMENT_OFFICE("cs_document_office", "Document & Office", "2027"),
    RESEARCH("cs_research", "Research", "2027"),
    PRODUCTIVITY("cs_productivity", "Productivity", "2027"),
    CREATOR_PUBLISHING("cs_creator_publishing", "Creator & Publishing", "2027")
}

data class ComingSoonToolSpec(
    val id: String,
    val name: String,
    val category: ComingSoonCategory,
    val summary: String,
    val requiredCapability: AiCapability,
    val status: ToolLifecycleStatus = ToolLifecycleStatus.COMING_SOON,
    val plannedLaunchYear: Int = 2027,
    val plannedWindow: String = "2027 Roadmap"
)

enum class AiCapability(val id: String, val label: String) {
    TEXT("text", "Text & Reasoning"),
    VISION("vision", "Vision & Multimodal"),
    IMAGE("image", "Image Generation"),
    VIDEO("video", "Video Generation"),
    AUDIO("audio", "Voice & Audio")
}

data class AiProviderSpec(
    val id: String,
    val displayName: String,
    val capabilities: Set<AiCapability>,
    val routingRole: String,
    val serverEnvKeyName: String,
    val serverAdapterImplemented: Boolean,
    val notes: String
)

/**
 * Capability-based AI Provider Registry (10 Providers).
 * Strict policy: Never route unsupported media requests to text-only models.
 * All API keys remain strictly server-side in backend secrets/environment variables.
 */
object AiProviderRegistry {
    val allProviders: List<AiProviderSpec> = listOf(
        AiProviderSpec(
            id = "gemini",
            displayName = "Google Gemini",
            capabilities = setOf(AiCapability.TEXT, AiCapability.VISION, AiCapability.IMAGE, AiCapability.AUDIO),
            routingRole = "Primary Text, Vision, Study & Structured JSON Engine",
            serverEnvKeyName = "GEMINI_API_KEY / Firebase AI Logic",
            serverAdapterImplemented = true,
            notes = "Active via Firebase AI Logic & Cloud Function adapter."
        ),
        AiProviderSpec(
            id = "openrouter",
            displayName = "OpenRouter",
            capabilities = setOf(AiCapability.TEXT, AiCapability.VISION),
            routingRole = "Multi-Model Fallback & High-Speed Text Routing",
            serverEnvKeyName = "OPENROUTER_API_KEY",
            serverAdapterImplemented = true,
            notes = "Configured on backend Cloud Function adapter."
        ),
        AiProviderSpec(
            id = "kie_ai",
            displayName = "KIE.ai",
            capabilities = setOf(AiCapability.VIDEO, AiCapability.IMAGE, AiCapability.AUDIO),
            routingRole = "Asynchronous Video, Audio & Cinematic Media Jobs",
            serverEnvKeyName = "KIE_AI_API_KEY",
            serverAdapterImplemented = true,
            notes = "Async job polling required; verify commercial quotas before launch."
        ),
        AiProviderSpec(
            id = "groq",
            displayName = "Groq",
            capabilities = setOf(AiCapability.TEXT, AiCapability.AUDIO),
            routingRole = "Ultra-Low-Latency Text & Whisper Audio Transcription",
            serverEnvKeyName = "GROQ_API_KEY",
            serverAdapterImplemented = true,
            notes = "Requires server-side GROQ_API_KEY secret."
        ),
        AiProviderSpec(
            id = "mistral",
            displayName = "Mistral AI",
            capabilities = setOf(AiCapability.TEXT, AiCapability.VISION),
            routingRole = "Multilingual European & Code Reasoning",
            serverEnvKeyName = "MISTRAL_API_KEY",
            serverAdapterImplemented = true,
            notes = "Requires server-side MISTRAL_API_KEY secret."
        ),
        AiProviderSpec(
            id = "huggingface",
            displayName = "Hugging Face",
            capabilities = setOf(AiCapability.TEXT, AiCapability.IMAGE, AiCapability.VIDEO, AiCapability.AUDIO),
            routingRole = "Open-Weights Image, Video & Audio Inference",
            serverEnvKeyName = "HF_API_TOKEN",
            serverAdapterImplemented = true,
            notes = "Capability-checked inference endpoints; requires HF_API_TOKEN."
        ),
        AiProviderSpec(
            id = "cerebras",
            displayName = "Cerebras",
            capabilities = setOf(AiCapability.TEXT),
            routingRole = "High-Throughput Text & Code Synthesis",
            serverEnvKeyName = "CEREBRAS_API_KEY",
            serverAdapterImplemented = true,
            notes = "Text-only; never receives image/video/audio payloads."
        ),
        AiProviderSpec(
            id = "openai",
            displayName = "OpenAI",
            capabilities = setOf(AiCapability.TEXT, AiCapability.VISION, AiCapability.IMAGE, AiCapability.AUDIO),
            routingRole = "Premium Reasoning, Vision & Speech Synthesis",
            serverEnvKeyName = "OPENAI_API_KEY",
            serverAdapterImplemented = true,
            notes = "Requires server-side OPENAI_API_KEY secret."
        ),
        AiProviderSpec(
            id = "anthropic",
            displayName = "Anthropic Claude",
            capabilities = setOf(AiCapability.TEXT, AiCapability.VISION),
            routingRole = "Long-Document Analysis, Coding & Research Safety",
            serverEnvKeyName = "ANTHROPIC_API_KEY",
            serverAdapterImplemented = true,
            notes = "Requires server-side ANTHROPIC_API_KEY secret."
        ),
        AiProviderSpec(
            id = "deepseek",
            displayName = "DeepSeek",
            capabilities = setOf(AiCapability.TEXT),
            routingRole = "Deep Reasoning & Mathematical Problem Solving",
            serverEnvKeyName = "DEEPSEEK_API_KEY",
            serverAdapterImplemented = true,
            notes = "Text-only; never receives unsupported media requests."
        )
    )

    fun selectCompatibleProviders(capability: AiCapability): List<AiProviderSpec> =
        allProviders.filter { it.capabilities.contains(capability) }
}

data class LaunchRoadmapPhase(
    val step: Int,
    val window: String,
    val milestone: String
)

/**
 * Official Product & Tool Launch Schedule — 2027.
 * Public Google Play Store Launch Target: 2 December 2027 (subject to Google Play review).
 */
object OfficialLaunchSchedule2027 {
    const val OFFICIAL_LAUNCH_YEAR = 2027
    const val OFFICIAL_PUBLIC_LAUNCH_DATE = "2 December 2027"
    const val TARGET_PLATFORM = "Google Play Store"

    val timeline: List<LaunchRoadmapPhase> = listOf(
        LaunchRoadmapPhase(1, "January–March 2027", "Core development and architecture"),
        LaunchRoadmapPhase(2, "April–June 2027", "AI tools, backend and payment integration"),
        LaunchRoadmapPhase(3, "July–August 2027", "Premium themes, icon store and Student Zone"),
        LaunchRoadmapPhase(4, "September 2027", "New tools and advanced AI features"),
        LaunchRoadmapPhase(5, "October 2027", "Full application testing and bug fixing"),
        LaunchRoadmapPhase(6, "November 2027", "Beta testing, security review and Play Store preparation"),
        LaunchRoadmapPhase(7, "2 December 2027", "Planned public Google Play Store launch")
    )
}

/**
 * All 120 New Coming Soon Tools across 12 categories (10 tools each).
 * HONEST STATUS RULE: All 120 tools remain strictly COMING_SOON until actually
 * implemented, verified with compatible AI providers, and published by Admin/Owner.
 */
object ComingSoonCatalog {

    private fun buildCategory(
        category: ComingSoonCategory,
        capability: AiCapability,
        items: List<Pair<String, String>>
    ): List<ComingSoonToolSpec> = items.mapIndexed { idx, (name, summary) ->
        val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        ComingSoonToolSpec(
            id = "${category.id}_${idx + 1}_$slug",
            name = name,
            category = category,
            summary = summary,
            requiredCapability = capability,
            status = ToolLifecycleStatus.COMING_SOON,
            plannedLaunchYear = OfficialLaunchSchedule2027.OFFICIAL_LAUNCH_YEAR,
            plannedWindow = "2027 Roadmap"
        )
    }

    val allTools: List<ComingSoonToolSpec> = buildList {
        addAll(
            buildCategory(
                ComingSoonCategory.IMAGE_DESIGN, AiCapability.IMAGE, listOf(
                    "Photo Restoration" to "Restore faded or damaged portraits with detail recovery.",
                    "Background Replacement" to "Swap backgrounds cleanly while matching scene lighting.",
                    "Photo Colorizer" to "Colorize monochrome heritage photos with natural skin tones.",
                    "Product Photography" to "Generate studio-lit ecommerce backdrops for product shots.",
                    "Poster Designer" to "Design event and marketing poster layouts automatically.",
                    "Flyer Designer" to "Create print-ready promotional flyers for local campaigns.",
                    "Business Card Designer" to "Generate minimalist and executive business card concepts.",
                    "Invitation Card Maker" to "Craft wedding, celebration and corporate invitation cards.",
                    "Book Cover Designer" to "Produce high-impact book and ebook cover artwork.",
                    "Photo Collage Creator" to "Arrange curated multi-frame visual story collages."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.VIDEO_PRODUCTION, AiCapability.VIDEO, listOf(
                    "Video Background Remover" to "Isolate video subjects cleanly without a green screen.",
                    "Video Quality Enhancer" to "Upscale clarity and stabilize low-resolution video clips.",
                    "Video Noise Cleaner" to "Remove grain and low-light sensor noise from footage.",
                    "Scene Transition Generator" to "Create smooth cinematic transitions between scenes.",
                    "B-Roll Generator" to "Generate contextual cutaway B-roll sequences for edits.",
                    "Storyboard Creator" to "Turn scripts into frame-by-frame visual shot storyboards.",
                    "Color Grading Assistant" to "Apply filmic LUT profiles and scene-matched color balance.",
                    "Aspect Ratio Converter" to "Reframe 16:9, 9:16 and 1:1 videos with smart subject tracking.",
                    "Highlight Extractor" to "Detect peak moments from long-form videos for shorts.",
                    "Brand Intro Creator" to "Produce animated logo intros and channel stingers."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.VOICE_AUDIO, AiCapability.AUDIO, listOf(
                    "Voice Cleaner" to "Remove room echo, hum and background hiss from recordings.",
                    "Audio Enhancer" to "Master vocal warmth and broadcast loudness levels.",
                    "Podcast Studio" to "Multi-track podcast cleanup, leveling and episode packaging.",
                    "Podcast Show Notes" to "Generate timestamps, summaries and guest highlights.",
                    "Sound Effect Generator" to "Synthesize custom Foley and cinematic SFX from prompts.",
                    "Voiceover Studio" to "Create expressive multilingual voiceovers with pacing control.",
                    "Audio Translator" to "Translate spoken audio across languages with timing cues.",
                    "Audio Summarizer" to "Condense long recordings and meetings into key takeaways.",
                    "Dialogue Generator" to "Produce multi-speaker dramatic or educational audio scripts.",
                    "Audio Quality Analyzer" to "Inspect clipping, noise floor and LUFS compliance."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.GAMING, AiCapability.IMAGE, listOf(
                    "Gaming Branding Creator" to "Build original esports team identity kits and mottos.",
                    "Gaming Thumbnail Designer" to "Create high-CTR stream and gameplay thumbnails.",
                    "Team Logo Maker" to "Design original copyright-safe squad emblems and crests.",
                    "Tournament Poster Maker" to "Produce matchday brackets and tournament promo posters.",
                    "Commentary Script Writer" to "Draft play-by-play esports casting and recap scripts.",
                    "Stream Overlay Designer" to "Generate custom webcam frames and live HUD overlays.",
                    "Highlight Caption Generator" to "Write punchy titles and captions for clutch gaming clips.",
                    "Gaming Community Manager" to "Plan Discord announcements, polls and community challenges.",
                    "Gaming Event Planner" to "Organize scrim schedules, rulesets and tournament timelines.",
                    "Gaming Profile Banner Designer" to "Create original channel headers and esports banners."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.WEBSITE_DESIGN, AiCapability.TEXT, listOf(
                    "Landing Page Designer" to "Architect high-converting hero, social proof and CTA sections.",
                    "UI Component Generator" to "Produce accessible Material 3 and web UI component specs.",
                    "UX Review Assistant" to "Audit user flows for friction, clarity and conversion leaks.",
                    "Color Palette Maker" to "Generate WCAG-contrast-checked brand color token systems.",
                    "Accessibility Checker" to "Review contrast, labels, focus order and screen reader copy.",
                    "Sitemap Generator" to "Plan clean multi-page information architectures for websites.",
                    "Wireframe Creator" to "Outline low-fidelity structural layouts for web and mobile.",
                    "Design System Builder" to "Define spacing, elevation, typography and token guidelines.",
                    "Website Content Planner" to "Map SEO-focused landing copy across core pages.",
                    "Website Performance Report Assistant" to "Interpret Core Web Vitals and prioritize speed fixes."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.DEVELOPER, AiCapability.TEXT, listOf(
                    "SQL Query Explainer" to "Break down complex joins, indexes and query plans.",
                    "Regex Assistant" to "Build, test and explain regular expressions safely.",
                    "Git Commit Writer" to "Generate Conventional Commits and clear PR descriptions.",
                    "Code Documentation Assistant" to "Write KDoc, JSDoc and README architecture guides.",
                    "API Testing Planner" to "Design edge-case contract tests for REST and GraphQL APIs.",
                    "JSON Formatter & Validator" to "Validate schemas, diff payloads and clean JSON structures.",
                    "XML Assistant" to "Inspect Android manifests, vector drawables and XML configs.",
                    "Code Refactoring Assistant" to "Suggest cleaner modular patterns without changing behavior.",
                    "Unit Test Explainer" to "Clarify failing assertions and propose deterministic tests.",
                    "Technical Architecture Planner" to "Draft scalable system diagrams and ADR trade-offs."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.BUSINESS_GROWTH, AiCapability.TEXT, listOf(
                    "Brand Strategy Creator" to "Define positioning, messaging pillars and audience promise.",
                    "Pricing Strategy Assistant" to "Model subscription tiers, margins and value metrics.",
                    "Sales Presentation Writer" to "Build persuasive pitch decks and objection-handling slides.",
                    "Customer Feedback Analyzer" to "Cluster user reviews into actionable product themes.",
                    "Business SOP Generator" to "Create repeatable standard operating procedures for teams.",
                    "Process Mapper" to "Document end-to-end operational workflows and handoffs.",
                    "Competitor SWOT Analyzer" to "Compare strengths, weaknesses, opportunities and threats.",
                    "Customer Onboarding Writer" to "Craft welcome sequences and activation checklists.",
                    "Business Naming Evaluator" to "Score brand name memorability, clarity and domain fit.",
                    "Business Growth Planner" to "Plan quarterly acquisition, retention and revenue milestones."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.FASHION, AiCapability.IMAGE, listOf(
                    "Outfit Color Coordinator" to "Match seasonal palettes, fabrics and accessory accents.",
                    "Fashion Moodboard Creator" to "Curate original runway inspiration boards and textures.",
                    "Clothing Pattern Concept Maker" to "Explore original garment silhouettes and drape concepts.",
                    "Fashion Collection Planner" to "Organize capsule drops, colorways and release calendars.",
                    "Fashion Brand Identity Creator" to "Develop luxury or streetwear brand storytelling kits.",
                    "Lookbook Designer" to "Structure editorial lookbook layouts and styling notes.",
                    "Accessories Design Studio" to "Ideate original bags, eyewear and jewelry collections.",
                    "Campaign Planner" to "Plan seasonal shoot briefs, locations and launch assets.",
                    "Textile Pattern Designer" to "Generate original geometric and botanical fabric repeats.",
                    "Style Inspiration Board" to "Compile personal wardrobe capsules and styling pairings."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.DOCUMENT_OFFICE, AiCapability.TEXT, listOf(
                    "PDF Merger" to "Combine multi-part reports into one structured PDF package.",
                    "PDF Splitter" to "Extract selected page ranges into clean standalone PDFs.",
                    "PDF Page Organizer" to "Reorder, rotate and label pages inside large documents.",
                    "PDF Form Assistant" to "Guide accurate completion of structured application forms.",
                    "Document Comparison" to "Highlight semantic differences between contract revisions.",
                    "Table Extractor" to "Extract structured rows and columns into CSV/Sheets format.",
                    "Invoice Organizer" to "Categorize business invoices and GST summaries neatly.",
                    "Format Converter" to "Convert Markdown, HTML, DOCX and clean text formats.",
                    "Report Visualizer" to "Turn dense executive tables into readable summary charts.",
                    "Document Template Creator" to "Build reusable contracts, briefs and meeting templates."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.RESEARCH, AiCapability.TEXT, listOf(
                    "Fact Checking Assistant" to "Cross-check claims and flag missing primary citations.",
                    "Source Comparison" to "Compare methodologies and findings across multiple papers.",
                    "Knowledge Graph Creator" to "Map entities, links and structured topic hierarchies.",
                    "Research Timeline Maker" to "Organize historical developments chronologically.",
                    "Concept Relationship Mapper" to "Visualize cause-and-effect links across complex topics.",
                    "Scientific Diagram Explainer" to "Explain labeled biology, physics and chemistry diagrams.",
                    "Glossary Generator" to "Extract domain terminology with crisp student-friendly definitions.",
                    "Literature Review Planner" to "Structure themes, gaps and reading queues for research.",
                    "Citation Organizer" to "Format APA, MLA, IEEE and Chicago reference lists.",
                    "Knowledge Base Search" to "Query personal research notes with semantic synthesis."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.PRODUCTIVITY, AiCapability.TEXT, listOf(
                    "Habit Tracker Assistant" to "Design realistic micro-habits and cue-routine loops.",
                    "Daily Reflection Assistant" to "Guided morning focus and evening gratitude journaling.",
                    "Routine Builder" to "Craft balanced weekday study, work and recovery schedules.",
                    "Decision Matrix Creator" to "Weigh multi-criteria choices objectively with scoring.",
                    "Personal Knowledge Organizer" to "Tag and synthesize scattered notes into clean topics.",
                    "Goal Milestone Tracker" to "Break annual ambitions into weekly measurable checkpoints.",
                    "Time Blocking Planner" to "Map deep-work calendar blocks around energy peaks.",
                    "Smart Checklist Generator" to "Build step-by-step checklists for launches and trips.",
                    "Reminder Message Writer" to "Draft polite follow-ups and deadline reminder messages.",
                    "Weekly Review Assistant" to "Summarize wins, blockers and priorities for next week."
                )
            )
        )
        addAll(
            buildCategory(
                ComingSoonCategory.CREATOR_PUBLISHING, AiCapability.TEXT, listOf(
                    "Newsletter Designer" to "Structure engaging weekly issues with crisp subject lines.",
                    "Magazine Layout Creator" to "Plan feature spreads, pull quotes and visual pacing.",
                    "Comic Storyboard Creator" to "Script panel-by-panel dialogue and visual framing cues.",
                    "Digital Sticker Maker" to "Generate original expressive creator sticker packs.",
                    "Podcast Cover Designer" to "Design bold square show artwork legible at small sizes.",
                    "Press Release Writer" to "Draft journalist-ready product launch press releases.",
                    "Media Kit Creator" to "Assemble audience stats, rate cards and sponsor packages.",
                    "Creator Portfolio Builder" to "Showcase top case studies, videos and testimonials.",
                    "Brand Collaboration Proposal Maker" to "Pitch authentic sponsorship packages to brands.",
                    "Publishing Checklist Generator" to "Verify SEO, rights, thumbnails and metadata pre-publish."
                )
            )
        )
    }

    fun byCategory(category: ComingSoonCategory): List<ComingSoonToolSpec> =
        allTools.filter { it.category == category }

    fun effectiveStatus(tool: ComingSoonToolSpec, overrides: Map<String, String>): ToolLifecycleStatus {
        val raw = overrides[tool.id] ?: return tool.status
        return ToolLifecycleStatus.fromId(raw)
    }
}
