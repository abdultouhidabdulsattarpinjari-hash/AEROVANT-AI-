package com.example.model

enum class AppStartupPhase {
    INITIALIZING,
    READY,
    FAILED
}

data class FeatureAvailabilitySnapshot(
    val coreToolsCount: Int = 0,
    val studentToolsCount: Int = 0,
    val comingSoonToolsCount: Int = 0,
    val themesCount: Int = 0,
    val iconsCount: Int = 0,
    val officialLaunchDate: String = OfficialLaunchSchedule2027.OFFICIAL_PUBLIC_LAUNCH_DATE,
    val guestModeEnabled: Boolean = false,
    val iconStoreEnabled: Boolean = true,
    val remoteConfigSynced: Boolean = false
)

data class AppStartupState(
    val phase: AppStartupPhase = AppStartupPhase.INITIALIZING,
    val progress: Float = 0.08f,
    val statusText: String = AahadSplashContent.LOADING_TEXT,
    val errorMessage: String? = null,
    val availability: FeatureAvailabilitySnapshot = FeatureAvailabilitySnapshot()
)

enum class SplashShowcaseIconType {
    CHAT_BOT,
    IMAGE_GEN,
    VIDEO_GEN,
    MUSIC_STUDIO,
    PHOTO_EDITOR,
    YOUTUBE_SEO,
    STORY_WRITER,
    SOCIAL_MEDIA,
    BUSINESS_AI,
    STUDENT_ZONE,
    PRODUCTIVITY_AI,
    DEVELOPER_AI,
    DOCUMENT_PDF,
    RESEARCH_AI,
    PRESENTATION_BUILDER
}

data class SplashShowcaseTool(
    val id: String,
    val title: String,
    val iconType: SplashShowcaseIconType,
    val accentHex: Long,
    val isPlannedShowcase: Boolean = true
)

/**
 * Authoritative brand copy and planned tool showcase catalog for the AAHAD 07 Loading Screen.
 * Strictly avoids quality descriptors ("4K", "Ultra HD", "Premium Professional", "Image Quality").
 */
object AahadSplashContent {
    const val COMPANY_NAME = "AAHAD 07"
    const val TAGLINE = "Innovation Beyond Limits"
    const val COMING_SOON_BADGE = "COMING SOON"
    const val LAUNCH_DATE_LABEL = "OFFICIAL LAUNCH DATE"
    const val DEFAULT_LAUNCH_DATE = "2 DECEMBER 2027"
    const val SHOWCASE_SUBTITLE = "Explore the Future of AI"
    const val PLANNED_FEATURES_NOTE = "Planned Features"
    const val LOADING_TEXT = "Preparing Your AI Experience..."

    val FORBIDDEN_DISPLAY_TERMS: List<String> = listOf(
        "4K",
        "Ultra HD",
        "Premium Professional",
        "Image Quality"
    )

    val showcaseTools: List<SplashShowcaseTool> = listOf(
        SplashShowcaseTool("chat_assistant", "AI Chat Assistant", SplashShowcaseIconType.CHAT_BOT, 0xFF38BDF8),
        SplashShowcaseTool("image_generator", "AI Image Generator", SplashShowcaseIconType.IMAGE_GEN, 0xFF60A5FA),
        SplashShowcaseTool("video_generator", "AI Video Generator", SplashShowcaseIconType.VIDEO_GEN, 0xFFA855F7),
        SplashShowcaseTool("music_studio", "AI Music Studio", SplashShowcaseIconType.MUSIC_STUDIO, 0xFFF59E0B),
        SplashShowcaseTool("photo_editor", "AI Photo Editor", SplashShowcaseIconType.PHOTO_EDITOR, 0xFFE879F9),
        SplashShowcaseTool("youtube_seo", "YouTube SEO Tools", SplashShowcaseIconType.YOUTUBE_SEO, 0xFFEF4444),
        SplashShowcaseTool("story_script", "AI Story & Script Writer", SplashShowcaseIconType.STORY_WRITER, 0xFF818CF8),
        SplashShowcaseTool("social_media", "Social Media Tools", SplashShowcaseIconType.SOCIAL_MEDIA, 0xFF22D3EE),
        SplashShowcaseTool("business_ai", "Business AI Tools", SplashShowcaseIconType.BUSINESS_AI, 0xFF60A5FA),
        SplashShowcaseTool("student_zone", "Student Zone – 55+ Tools", SplashShowcaseIconType.STUDENT_ZONE, 0xFF38BDF8),
        SplashShowcaseTool("productivity_ai", "Productivity AI", SplashShowcaseIconType.PRODUCTIVITY_AI, 0xFFC084FC),
        SplashShowcaseTool("developer_ai", "Developer AI", SplashShowcaseIconType.DEVELOPER_AI, 0xFF38BDF8),
        SplashShowcaseTool("document_pdf", "AI Document & PDF Tools", SplashShowcaseIconType.DOCUMENT_PDF, 0xFFF87171),
        SplashShowcaseTool("research_ai", "AI Research Assistant", SplashShowcaseIconType.RESEARCH_AI, 0xFF60A5FA),
        SplashShowcaseTool("presentation_builder", "AI Presentation Builder", SplashShowcaseIconType.PRESENTATION_BUILDER, 0xFF93C5FD)
    )

    fun allDisplayedStrings(): List<String> = buildList {
        add(COMPANY_NAME)
        add(TAGLINE)
        add(COMING_SOON_BADGE)
        add(LAUNCH_DATE_LABEL)
        add(DEFAULT_LAUNCH_DATE)
        add(SHOWCASE_SUBTITLE)
        add(PLANNED_FEATURES_NOTE)
        add(LOADING_TEXT)
        addAll(showcaseTools.map { it.title })
    }
}
