package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AerovantThemeCollection(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String
) {
    FLAGSHIP("flagship", "Flagship Pro", "SIGNATURE", "10 iconic AEROVANT core aesthetics"),
    FUNNY_PRO("funny_pro", "Funny Pro", "PRO+", "Playful comedy, cartoon pop & creator humor"),
    FASHION_PRO("fashion_pro", "Fashion Pro", "PRO+", "Runway haute couture, editorial & streetwear"),
    CRICKET_PRO("cricket_pro", "Cricket Pro", "PRO+", "Stadium lights, royal blues & championship gold"),
    FOOTBALL_PRO("football_pro", "Football Pro", "PRO+", "Pitch greens, European nights & arena energy"),
    LUXURY("luxury", "Luxury", "PRO", "Precious metals, marble & obsidian elegance"),
    GAMING("gaming", "Gaming", "PRO", "High-contrast esports, mecha & arcade neon"),
    NATURE("nature", "Nature", "PRO", "Organic botanical, aurora & coastal tones"),
    TECHNOLOGY("technology", "Technology", "PRO", "Silicon telemetry, neural grids & crisp darks"),
    MINIMAL("minimal", "Minimal", "PRO", "Clean editorial spacing & refined monochrome"),
    HOLOGRAPHIC("holographic", "Holographic", "PRO", "Iridescent prism gradients & pearl shimmers"),
    CINEMATIC("cinematic", "Cinematic", "PRO", "Widescreen noir, teal-orange & premiere tones"),
    BUSINESS("business", "Business", "PRO", "Executive boardroom clarity & corporate polish"),
    STUDENT("student", "Student", "PRO", "Low-glare study focus & academic notebooks"),
    CREATIVE("creative", "Creative", "PRO", "Expressive studio pigments & Bauhaus bolds"),
    SEASONAL("seasonal", "Seasonal", "PRO", "Festive radiance, monsoon, winter & spring"),
    CUSTOM("custom", "Custom Studio", "ULTRA", "Build & save your own themes (Ultra / Ultra Pro)")
}

enum class ThemeNavStyle(val id: String, val label: String) {
    PILL_GLOW("pill_glow", "Floating Pill"),
    GLASS_DOCK("glass_dock", "Frosted Glass"),
    SHARP_RAIL("sharp_rail", "Precision Rail"),
    SOFT_CAPSULE("soft_capsule", "Soft Capsule");

    companion object {
        fun fromId(id: String?): ThemeNavStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PILL_GLOW
    }
}

enum class ThemeTypographyStyle(val id: String, val label: String) {
    FUTURISTIC("futuristic", "Futuristic Sans"),
    EDITORIAL("editorial", "Editorial Display"),
    PLAYFUL("playful", "Playful Rounded"),
    TECHNICAL("technical", "Precision Mono-Mix");

    companion object {
        fun fromId(id: String?): ThemeTypographyStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FUTURISTIC
    }
}

data class AerovantThemeSpec(
    val id: String,
    val displayName: String,
    val collection: AerovantThemeCollection,
    val shortTagline: String,
    val description: String,
    val isPremium: Boolean,
    val isCustom: Boolean = false,
    val defaultIsDark: Boolean,
    val surfaceStyle: ThemeSurfaceStyle,
    val cardCornerDp: Int,
    val navStyle: ThemeNavStyle = ThemeNavStyle.PILL_GLOW,
    val typographyStyle: ThemeTypographyStyle = ThemeTypographyStyle.FUTURISTIC,
    val referenceAssetId: String = "ref_theme_original_01",
    val darkTokens: ThemePaletteTokens,
    val lightTokens: ThemePaletteTokens
) {
    fun resolveTokens(
        appearanceMode: AerovantThemeAppearanceMode = AerovantThemeAppearanceMode.AUTO,
        isSystemDark: Boolean = true
    ): ThemePaletteTokens {
        val useDark = when (appearanceMode) {
            AerovantThemeAppearanceMode.AUTO -> defaultIsDark
            AerovantThemeAppearanceMode.DARK -> true
            AerovantThemeAppearanceMode.LIGHT -> false
            AerovantThemeAppearanceMode.SYSTEM -> isSystemDark
        }
        return if (useDark) darkTokens else lightTokens
    }
}

@Keep
@IgnoreExtraProperties
data class CustomThemePreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "My Custom Theme",
    val primaryHex: Long = 0xFF3B82F6,
    val secondaryHex: Long = 0xFF8B5CF6,
    val accentHex: Long = 0xFF06B6D4,
    val backgroundHex: Long = 0xFF070B19,
    val cardHex: Long = 0xFF0F172E,
    val isDark: Boolean = true,
    val cardCornerDp: Int = 18,
    val surfaceStyleId: String = ThemeSurfaceStyle.STANDARD.name,
    val navStyleId: String = ThemeNavStyle.PILL_GLOW.id,
    val typographyStyleId: String = ThemeTypographyStyle.FUTURISTIC.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toThemeSpec(): AerovantThemeSpec {
        val style = runCatching { ThemeSurfaceStyle.valueOf(surfaceStyleId) }
            .getOrDefault(ThemeSurfaceStyle.STANDARD)
        val primary = Color(primaryHex)
        val secondary = Color(secondaryHex)
        val accent = Color(accentHex)
        val darkBg = if (isDark) Color(backgroundHex) else Color(0xFF0B0F1A)
        val darkCard = if (isDark) Color(cardHex) else Color(0xFF151C2F)
        val lightBg = if (!isDark) Color(backgroundHex) else Color(0xFFF5F7FC)
        val lightCard = if (!isDark) Color(cardHex) else Color(0xFFFFFFFF)
        val safeCorner = cardCornerDp.coerceIn(8, 28)
        val themeKey = "custom_${id.ifBlank { "preview" }}"

        val dark = ThemePaletteTokens(
            themeId = themeKey,
            isDark = true,
            surfaceStyle = style,
            background = darkBg,
            card = darkCard,
            surface = blendColor(darkCard, primary, 0.14f),
            border = blendColor(darkCard, accent, 0.34f),
            primary = primary,
            primaryDark = blendColor(primary, Color.Black, 0.25f),
            secondary = secondary,
            secondaryDark = blendColor(secondary, Color.Black, 0.25f),
            accent = accent,
            accentLight = blendColor(accent, Color.White, 0.28f),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFCBD5E1),
            textMuted = Color(0xFF94A3B8),
            heroGradient = listOf(darkCard, primary, accent),
            borderGradient = listOf(primary, secondary, accent),
            swatches = listOf(darkBg, primary, secondary, accent),
            cardCornerDp = safeCorner
        )
        val light = ThemePaletteTokens(
            themeId = themeKey,
            isDark = false,
            surfaceStyle = style,
            background = lightBg,
            card = lightCard,
            surface = blendColor(lightBg, primary, 0.10f),
            border = blendColor(lightBg, primary, 0.26f),
            primary = blendColor(primary, Color.Black, 0.12f),
            primaryDark = blendColor(primary, Color.Black, 0.32f),
            secondary = blendColor(secondary, Color.Black, 0.12f),
            secondaryDark = blendColor(secondary, Color.Black, 0.32f),
            accent = blendColor(accent, Color.Black, 0.14f),
            accentLight = accent,
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF334155),
            textMuted = Color(0xFF64748B),
            heroGradient = listOf(blendColor(primary, Color.Black, 0.18f), primary, secondary),
            borderGradient = listOf(primary, accent),
            swatches = listOf(lightBg, primary, secondary, accent),
            cardCornerDp = safeCorner
        )

        return AerovantThemeSpec(
            id = themeKey,
            displayName = name.ifBlank { "Custom Studio Theme" },
            collection = AerovantThemeCollection.CUSTOM,
            shortTagline = "Ultra Custom Studio",
            description = "Personalized custom theme saved to your AEROVANT account.",
            isPremium = true,
            isCustom = true,
            defaultIsDark = isDark,
            surfaceStyle = style,
            cardCornerDp = safeCorner,
            navStyle = ThemeNavStyle.fromId(navStyleId),
            typographyStyle = ThemeTypographyStyle.fromId(typographyStyleId),
            referenceAssetId = "ref_custom_studio_user",
            darkTokens = dark,
            lightTokens = light
        )
    }
}

private fun blendColor(a: Color, b: Color, ratio: Float): Color {
    val t = ratio.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
        alpha = a.alpha + (b.alpha - a.alpha) * t
    )
}

private fun buildThemeSpec(
    id: String,
    name: String,
    collection: AerovantThemeCollection,
    tagline: String,
    description: String,
    darkBgHex: Long,
    primaryHex: Long,
    secondaryHex: Long,
    accentHex: Long,
    lightBgHex: Long,
    defaultIsDark: Boolean = true,
    surfaceStyle: ThemeSurfaceStyle = ThemeSurfaceStyle.STANDARD,
    cardCornerDp: Int = 18,
    navStyle: ThemeNavStyle = ThemeNavStyle.PILL_GLOW,
    typographyStyle: ThemeTypographyStyle = ThemeTypographyStyle.FUTURISTIC
): AerovantThemeSpec {
    val darkBg = Color(darkBgHex)
    val primary = Color(primaryHex)
    val secondary = Color(secondaryHex)
    val accent = Color(accentHex)
    val lightBg = Color(lightBgHex)

    val darkCard = blendColor(darkBg, Color.White, 0.06f)
    val darkSurface = blendColor(darkBg, primary, 0.13f)
    val darkBorder = blendColor(darkSurface, accent, 0.28f)
    val darkHeroStart = blendColor(darkBg, primary, 0.30f)

    val lightPrimary = blendColor(primary, Color.Black, 0.14f)
    val lightSecondary = blendColor(secondary, Color.Black, 0.14f)
    val lightAccent = blendColor(accent, Color.Black, 0.16f)
    val lightSurface = blendColor(lightBg, primary, 0.08f)
    val lightBorder = blendColor(lightBg, primary, 0.22f)

    val swatches = if (defaultIsDark) {
        listOf(darkBg, primary, secondary, accent)
    } else {
        listOf(lightBg, primary, secondary, accent)
    }

    val darkTokens = ThemePaletteTokens(
        themeId = id,
        isDark = true,
        surfaceStyle = surfaceStyle,
        background = darkBg,
        card = if (surfaceStyle == ThemeSurfaceStyle.GLASSMORPHISM) darkCard.copy(alpha = 0.84f) else darkCard,
        surface = if (surfaceStyle == ThemeSurfaceStyle.GLASSMORPHISM) darkSurface.copy(alpha = 0.82f) else darkSurface,
        border = darkBorder,
        primary = primary,
        primaryDark = blendColor(primary, Color.Black, 0.28f),
        secondary = secondary,
        secondaryDark = blendColor(secondary, Color.Black, 0.28f),
        accent = accent,
        accentLight = blendColor(accent, Color.White, 0.26f),
        textPrimary = blendColor(Color(0xFFF8FAFC), accent, 0.04f),
        textSecondary = blendColor(Color(0xFFCBD5E1), accent, 0.12f),
        textMuted = blendColor(Color(0xFF8A96AD), primary, 0.10f),
        heroGradient = listOf(darkHeroStart, primary, secondary),
        borderGradient = listOf(primary, accent, secondary),
        swatches = swatches,
        cardCornerDp = cardCornerDp
    )

    val lightTokens = ThemePaletteTokens(
        themeId = id,
        isDark = false,
        surfaceStyle = surfaceStyle,
        background = lightBg,
        card = Color(0xFFFFFFFF),
        surface = lightSurface,
        border = lightBorder,
        primary = lightPrimary,
        primaryDark = blendColor(primary, Color.Black, 0.34f),
        secondary = lightSecondary,
        secondaryDark = blendColor(secondary, Color.Black, 0.34f),
        accent = lightAccent,
        accentLight = accent,
        textPrimary = blendColor(Color(0xFF0F172A), darkBg, 0.18f),
        textSecondary = Color(0xFF475569),
        textMuted = Color(0xFF64748B),
        heroGradient = listOf(blendColor(primary, Color.Black, 0.20f), lightPrimary, lightSecondary),
        borderGradient = listOf(lightPrimary, lightAccent),
        swatches = swatches,
        cardCornerDp = cardCornerDp
    )

    return AerovantThemeSpec(
        id = id,
        displayName = name,
        collection = collection,
        shortTagline = tagline,
        description = description,
        isPremium = id != "midnight_pro",
        defaultIsDark = defaultIsDark,
        surfaceStyle = surfaceStyle,
        cardCornerDp = cardCornerDp,
        navStyle = navStyle,
        typographyStyle = typographyStyle,
        referenceAssetId = "ref_theme_${id}",
        darkTokens = darkTokens,
        lightTokens = lightTokens
    )
}

/**
 * Master catalog of 108 original, distinct AEROVANT themes across 16 collections
 * (10 Flagship + 8 Funny Pro + 8 Fashion Pro + 8 Cricket Pro + 8 Football Pro +
 *  66 across 11 additional curated collections).
 */
object AerovantThemeCatalog {

    private val flagshipSpecs: List<AerovantThemeSpec> = AerovantPremiumTheme.allThemes.map { core ->
        val navStyle = when (core.surfaceStyle) {
            ThemeSurfaceStyle.GLASSMORPHISM -> ThemeNavStyle.GLASS_DOCK
            ThemeSurfaceStyle.CARBON_SHADOW -> ThemeNavStyle.SHARP_RAIL
            ThemeSurfaceStyle.PASTEL_SOFT, ThemeSurfaceStyle.PLATINUM_LIGHT -> ThemeNavStyle.SOFT_CAPSULE
            else -> ThemeNavStyle.PILL_GLOW
        }
        val typoStyle = when (core) {
            AerovantPremiumTheme.LUXURY_GOLD, AerovantPremiumTheme.PLATINUM_WHITE -> ThemeTypographyStyle.EDITORIAL
            AerovantPremiumTheme.CRIMSON_SHADOW, AerovantPremiumTheme.HOLOGRAPHIC_X -> ThemeTypographyStyle.TECHNICAL
            AerovantPremiumTheme.LAVENDER_DREAM -> ThemeTypographyStyle.PLAYFUL
            else -> ThemeTypographyStyle.FUTURISTIC
        }
        AerovantThemeSpec(
            id = core.id,
            displayName = core.displayName,
            collection = AerovantThemeCollection.FLAGSHIP,
            shortTagline = core.shortTagline,
            description = core.description,
            isPremium = core.isPremium,
            defaultIsDark = core.defaultIsDark,
            surfaceStyle = core.surfaceStyle,
            cardCornerDp = core.cardCornerDp,
            navStyle = navStyle,
            typographyStyle = typoStyle,
            referenceAssetId = "ref_theme_${core.id}",
            darkTokens = core.darkTokens,
            lightTokens = core.lightTokens
        )
    }

    private val extendedSpecs: List<AerovantThemeSpec> = listOf(
        // ==================== A. FUNNY PRO COLLECTION (8) ====================
        buildThemeSpec("funny_pro", "Funny Pro", AerovantThemeCollection.FUNNY_PRO, "Bold Comedy Pop", "Energetic sunshine yellow, cobalt pop and punchline cards.", 0xFF141026, 0xFFFFC107, 0xFFFF5252, 0xFF00E5FF, 0xFFFFFBF0, true, ThemeSurfaceStyle.ROSE_NEON_GLOW, 24, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("comedy_studio", "Comedy Studio", AerovantThemeCollection.FUNNY_PRO, "Stage Spotlight", "Stand-up brick club crimson, warm stage gold and mic chrome.", 0xFF1B0C12, 0xFFFF6D00, 0xFFE91E63, 0xFFFFD54F, 0xFFFFF6F0, true, ThemeSurfaceStyle.METALLIC_GOLD, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("meme_creator", "Meme Creator", AerovantThemeCollection.FUNNY_PRO, "Viral Neon Punch", "Electric lime, cyber magenta and punchy meme studio borders.", 0xFF0E141B, 0xFF76FF03, 0xFFFF2E93, 0xFF00E5FF, 0xFFF4FFF0, true, ThemeSurfaceStyle.ROYAL_NEON, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("cartoon_humor", "Cartoon Humor", AerovantThemeCollection.FUNNY_PRO, "Comic Ink & Pop", "Crisp comic-book sky blue, tangerine bursts and bold ink contrast.", 0xFF10192B, 0xFF29B6F6, 0xFFFF7043, 0xFFFFEE58, 0xFFF3FAFF, false, ThemeSurfaceStyle.PASTEL_SOFT, 26, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("color_pop", "Color Pop", AerovantThemeCollection.FUNNY_PRO, "Confetti Spectrum", "Joyful turquoise, hot coral and sunshine accents.", 0xFF121024, 0xFF00BFA5, 0xFFFF4081, 0xFFFFD740, 0xFFF7FEFC, false, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 24, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("creative_fun", "Creative Fun", AerovantThemeCollection.FUNNY_PRO, "Doodle Studio", "Playful tangerine, grape violet and aqua sketch highlights.", 0xFF160E21, 0xFFFF8A00, 0xFF9C27B0, 0xFF26C6DA, 0xFFFFF8F2, true, ThemeSurfaceStyle.PASTEL_SOFT, 22, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("neon_comedy", "Neon Comedy", AerovantThemeCollection.FUNNY_PRO, "Late Night Laughs", "Glowing neon magenta, electric cyan and midnight club velvet.", 0xFF0D081C, 0xFFFF1744, 0xFFAA00FF, 0xFF18FFFF, 0xFFFFF2F6, true, ThemeSurfaceStyle.ROSE_NEON_GLOW, 20, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("playful_premium", "Playful Premium", AerovantThemeCollection.FUNNY_PRO, "Cheerful Executive", "Refined berry pink, warm apricot and playful rounded glass.", 0xFF1A0F1F, 0xFFEC407A, 0xFFFFAB40, 0xFF69F0AE, 0xFFFFF5F8, false, ThemeSurfaceStyle.GLASSMORPHISM, 26, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),

        // ==================== B. FASHION PRO COLLECTION (8) ====================
        buildThemeSpec("fashion_pro", "Fashion Pro", AerovantThemeCollection.FASHION_PRO, "Editorial Chic", "Couture obsidian, champagne rose and gallery white typography.", 0xFF0F0C12, 0xFFD4A373, 0xFFC2185B, 0xFFF5E6CA, 0xFFFAF6F2, true, ThemeSurfaceStyle.METALLIC_GOLD, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("luxury_runway", "Luxury Runway", AerovantThemeCollection.FASHION_PRO, "Paris Catwalk", "Jet runway black, burnished gold spotlight and silk ivory.", 0xFF09080A, 0xFFE6BE8A, 0xFFB8860B, 0xFFFFF0DB, 0xFFFBF8F3, true, ThemeSurfaceStyle.METALLIC_GOLD, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("royal_fashion", "Royal Fashion", AerovantThemeCollection.FASHION_PRO, "Velvet Couture", "Deep burgundy plum, imperial gold trim and lilac sheen.", 0xFF190814, 0xFFAD1457, 0xFFD4AF37, 0xFFF48FB1, 0xFFFCF3F7, true, ThemeSurfaceStyle.ROYAL_NEON, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("designer_studio", "Designer Studio", AerovantThemeCollection.FASHION_PRO, "Atelier Blueprint", "Warm taupe charcoal, terracotta silk and muted sage.", 0xFF171412, 0xFFC86D51, 0xFF8D99AE, 0xFFE9C46A, 0xFFF8F4F0, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 18, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("vogue_black", "Vogue Black", AerovantThemeCollection.FASHION_PRO, "Monochrome Icon", "Pure pitch black, crisp silver-white and crimson editorial dot.", 0xFF050506, 0xFFE5E7EB, 0xFFDC2626, 0xFF9CA3AF, 0xFFF8F8F9, true, ThemeSurfaceStyle.CARBON_SHADOW, 12, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("platinum_fashion", "Platinum Fashion", AerovantThemeCollection.FASHION_PRO, "Pearl & Silver", "Luminous pearl white, sterling platinum and blush quartz.", 0xFF14151A, 0xFF94A3B8, 0xFFF472B6, 0xFFCBD5E1, 0xFFF9F9FB, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("minimal_fashion", "Minimal Fashion", AerovantThemeCollection.FASHION_PRO, "Milan Atelier", "Alabaster cream, espresso ink and soft sand borders.", 0xFF161311, 0xFF8C6239, 0xFF5C4033, 0xFFDDB892, 0xFFFAF7F2, false, ThemeSurfaceStyle.PASTEL_SOFT, 20, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("streetwear_pro", "Streetwear Pro", AerovantThemeCollection.FASHION_PRO, "Hype Drop", "Asphalt concrete, safety orange and acid volt accents.", 0xFF0E0F12, 0xFFFF5500, 0xFFC6FF00, 0xFFE2E8F0, 0xFFF5F5F4, true, ThemeSurfaceStyle.CARBON_SHADOW, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),

        // ==================== C. CRICKET PRO COLLECTION (8) ====================
        buildThemeSpec("cricket_pro", "Cricket Pro", AerovantThemeCollection.CRICKET_PRO, "Champions Blue", "Electric India-inspired cricket blue, stadium gold and turf cyan.", 0xFF051329, 0xFF1D6CE0, 0xFFFFB300, 0xFF00E5FF, 0xFFF0F7FF, true, ThemeSurfaceStyle.STANDARD, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("stadium_night", "Stadium Night", AerovantThemeCollection.CRICKET_PRO, "Floodlight Pitch", "Midnight sky blue, bright floodlight white and pitch emerald.", 0xFF040D1A, 0xFF00C853, 0xFF38BDF8, 0xFFFFEA00, 0xFFF0FDF8, true, ThemeSurfaceStyle.EMERALD_GLOW, 16, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("royal_cricket", "Royal Cricket", AerovantThemeCollection.CRICKET_PRO, "Trophy Heritage", "Regal sapphire indigo, trophy brass gold and crisp ivory.", 0xFF090E24, 0xFF3949AB, 0xFFFFC107, 0xFF64B5F6, 0xFFF4F6FF, true, ThemeSurfaceStyle.METALLIC_GOLD, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("blue_striker", "Blue Striker", AerovantThemeCollection.CRICKET_PRO, "Powerplay Pace", "Turbo royal cobalt, fiery orange seam and sky highlights.", 0xFF061630, 0xFF2962FF, 0xFFFF6D00, 0xFF40C4FF, 0xFFEFF6FF, true, ThemeSurfaceStyle.ROYAL_NEON, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("championship_gold", "Championship Gold", AerovantThemeCollection.CRICKET_PRO, "World Cup Glory", "Deep trophy navy, radiant champion gold and laurel amber.", 0xFF0C101C, 0xFFFFB800, 0xFF2563EB, 0xFFFFE082, 0xFFFFFBF0, true, ThemeSurfaceStyle.METALLIC_GOLD, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("cricket_analytics", "Cricket Analytics", AerovantThemeCollection.CRICKET_PRO, "Wagon Wheel HUD", "Dark telemetry slate, Hawk-Eye cyan and run-rate emerald.", 0xFF08121A, 0xFF06B6D4, 0xFF10B981, 0xFFF59E0B, 0xFFF0FAFC, true, ThemeSurfaceStyle.GLASSMORPHISM, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("cricket_arena", "Cricket Arena", AerovantThemeCollection.CRICKET_PRO, "Boundary Roar", "Deep turf dark, leather ball crimson and boundary orange.", 0xFF091612, 0xFFDC2626, 0xFF16A34A, 0xFFFBBF24, 0xFFF4FBF7, true, ThemeSurfaceStyle.CARBON_SHADOW, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("cricket_neon", "Cricket Neon", AerovantThemeCollection.CRICKET_PRO, "T20 Electric", "Ultraviolet night sky, glowing neon sky-blue and volt yellow.", 0xFF090920, 0xFF00E5FF, 0xFFFFEA00, 0xFFFF2E93, 0xFFF2FCFF, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 20, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.FUTURISTIC),

        // ==================== D. FOOTBALL PRO COLLECTION (8) ====================
        buildThemeSpec("football_pro", "Football Pro", AerovantThemeCollection.FOOTBALL_PRO, "Matchday Elite", "Lush pitch emerald, floodlight white and striker lime.", 0xFF051810, 0xFF16A34A, 0xFF22D3EE, 0xFFA3E635, 0xFFF0FDF4, true, ThemeSurfaceStyle.EMERALD_GLOW, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("stadium_elite", "Stadium Elite", AerovantThemeCollection.FOOTBALL_PRO, "VIP Box View", "Executive turf charcoal, platinum trim and spotlight cyan.", 0xFF0B1117, 0xFF10B981, 0xFF60A5FA, 0xFFE2E8F0, 0xFFF4F8FB, true, ThemeSurfaceStyle.GLASSMORPHISM, 16, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("football_night", "Football Night", AerovantThemeCollection.FOOTBALL_PRO, "Under The Lights", "Deep European night navy, starlight cyan and gold crest.", 0xFF050B1C, 0xFF3B82F6, 0xFFEAB308, 0xFF38BDF8, 0xFFF1F5FD, true, ThemeSurfaceStyle.STANDARD, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("champions_blue", "Champions Blue", AerovantThemeCollection.FOOTBALL_PRO, "Starball Glory", "Iconic midnight indigo, electric star blue and silver sheen.", 0xFF060B24, 0xFF2563EB, 0xFF818CF8, 0xFFE0E7FF, 0xFFF0F4FF, true, ThemeSurfaceStyle.ROYAL_NEON, 20, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("royal_football", "Royal Football", AerovantThemeCollection.FOOTBALL_PRO, "Galactico White", "Crisp royal white, sovereign gold and deep royal violet.", 0xFF110F1E, 0xFFD4AF37, 0xFF6366F1, 0xFF38BDF8, 0xFFFAF9F5, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("football_arena", "Football Arena", AerovantThemeCollection.FOOTBALL_PRO, "Derby Intensity", "Stadium iron black, derby scarlet and pitch green.", 0xFF100C0D, 0xFFEF4444, 0xFF22C55E, 0xFFFACC15, 0xFFFCF5F5, true, ThemeSurfaceStyle.CARBON_SHADOW, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("green_pitch", "Green Pitch", AerovantThemeCollection.FOOTBALL_PRO, "Fresh Turf", "Vibrant daylight turf green, chalk white and mint breeze.", 0xFF061B12, 0xFF059669, 0xFF84CC16, 0xFF34D399, 0xFFECFDF5, false, ThemeSurfaceStyle.EMERALD_GLOW, 20, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("football_neon", "Football Neon", AerovantThemeCollection.FOOTBALL_PRO, "Futsal Glow", "Cyber pitch dark, hyper volt lime and neon magenta.", 0xFF090E14, 0xFFCCFF00, 0xFF00E5FF, 0xFFFF1744, 0xFFF7FFE6, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),

        // ==================== E. LUXURY COLLECTION (6) ====================
        buildThemeSpec("obsidian_diamond", "Obsidian Diamond", AerovantThemeCollection.LUXURY, "Faceted Brilliance", "Pure obsidian black with cool diamond ice highlights.", 0xFF060709, 0xFFE2E8F0, 0xFF38BDF8, 0xFFF8FAFC, 0xFFF7F9FC, true, ThemeSurfaceStyle.CARBON_SHADOW, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("champagne_noir", "Champagne Noir", AerovantThemeCollection.LUXURY, "Velvet Soiree", "Charcoal velvet with warm champagne and bronze glow.", 0xFF120F0C, 0xFFE3C08D, 0xFFC28E5C, 0xFFFFF3E0, 0xFFFDF9F3, true, ThemeSurfaceStyle.METALLIC_GOLD, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("velvet_sapphire", "Velvet Sapphire", AerovantThemeCollection.LUXURY, "Crown Jewel", "Deep royal sapphire velvet paired with starlight gold.", 0xFF070C20, 0xFF1E40AF, 0xFFF59E0B, 0xFF93C5FD, 0xFFF2F6FF, true, ThemeSurfaceStyle.ROYAL_NEON, 20, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("imperial_marble", "Imperial Marble", AerovantThemeCollection.LUXURY, "Carrara & Gold", "Alabaster marble surfaces with veined grey and 24K gold accents.", 0xFF161513, 0xFFC9A227, 0xFF64748B, 0xFFE5C158, 0xFFFAF9F6, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("rose_gold_atelier", "Rose Gold Atelier", AerovantThemeCollection.LUXURY, "Copper Rose", "Espresso dark with brushed rose-gold metallic surfaces.", 0xFF160E10, 0xFFE5989B, 0xFFB5838D, 0xFFFFCDB2, 0xFFFFF6F5, true, ThemeSurfaceStyle.METALLIC_GOLD, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("onyx_sovereign", "Onyx Sovereign", AerovantThemeCollection.LUXURY, "Imperial Emerald", "Matte onyx stone with sovereign emerald and gold trim.", 0xFF070C0A, 0xFF047857, 0xFFD97706, 0xFF6EE7B7, 0xFFF2FAF6, true, ThemeSurfaceStyle.METALLIC_GOLD, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),

        // ==================== F. GAMING COLLECTION (6) ====================
        buildThemeSpec("cyber_arena", "Cyber Arena", AerovantThemeCollection.GAMING, "Esports Battle", "Neon acid cyan, hot magenta and angled cyber-HUD frames.", 0xFF08091A, 0xFF00F0FF, 0xFFFF007F, 0xFFFCEE09, 0xFFF2FDFF, true, ThemeSurfaceStyle.ROSE_NEON_GLOW, 12, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("hyper_mecha", "Hyper Mecha", AerovantThemeCollection.GAMING, "Titanium Mech", "Gunmetal armor, reactor orange and tactical HUD teal.", 0xFF0F1216, 0xFFFF5722, 0xFF00BCD4, 0xFFFFAB40, 0xFFF5F7F9, true, ThemeSurfaceStyle.CARBON_SHADOW, 12, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("stealth_tactical", "Stealth Tactical", AerovantThemeCollection.GAMING, "Night Ops", "Matte military slate, night-vision green and radar amber.", 0xFF0A0F0C, 0xFF4ADE80, 0xFFFACC15, 0xFF86EFAC, 0xFFF3FAF5, true, ThemeSurfaceStyle.CARBON_SHADOW, 12, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("plasma_arcade", "Plasma Arcade", AerovantThemeCollection.GAMING, "Retro Synth", "Deep arcade violet, plasma pink and laser aqua.", 0xFF120521, 0xFFFF2E93, 0xFF7C3AED, 0xFF00F5D4, 0xFFFCF2FF, true, ThemeSurfaceStyle.ROYAL_NEON, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("overclock_amber", "Overclock Amber", AerovantThemeCollection.GAMING, "Turbo Core", "Carbon chassis, glowing overclock amber and crimson heat.", 0xFF100C08, 0xFFFF9100, 0xFFFF3D00, 0xFFFFD180, 0xFFFFF8F0, true, ThemeSurfaceStyle.CARBON_SHADOW, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("quantum_esports", "Quantum Esports", AerovantThemeCollection.GAMING, "Pro League", "Ultra-dark indigo, electric cobalt and hyper mint.", 0xFF060A18, 0xFF38BDF8, 0xFF818CF8, 0xFF34D399, 0xFFF0F8FF, true, ThemeSurfaceStyle.GLASSMORPHISM, 16, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.TECHNICAL),

        // ==================== G. NATURE COLLECTION (6) ====================
        buildThemeSpec("forest_canopy", "Forest Canopy", AerovantThemeCollection.NATURE, "Deep Woodland", "Mossy pine shadow, fern green and sunlit amber.", 0xFF07140D, 0xFF2E7D32, 0xFF81C784, 0xFFDCE775, 0xFFF2FBF4, true, ThemeSurfaceStyle.EMERALD_GLOW, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("aurora_borealis", "Aurora Borealis", AerovantThemeCollection.NATURE, "Northern Lights", "Arctic night sky with glowing aurora green and violet curtains.", 0xFF06101B, 0xFF2DD4BF, 0xFFA855F7, 0xFF34D399, 0xFFF0FDFA, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 22, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("desert_dune", "Desert Dune", AerovantThemeCollection.NATURE, "Sahara Sunset", "Warm canyon umber, terracotta sunset and golden sand.", 0xFF1A110B, 0xFFE07A5F, 0xFFF2CC8F, 0xFFD97706, 0xFFFDF6EE, false, ThemeSurfaceStyle.PASTEL_SOFT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("sakura_dawn", "Sakura Dawn", AerovantThemeCollection.NATURE, "Cherry Blossom", "Soft blossom pink, petal white and spring plum.", 0xFF1A0E16, 0xFFF472B6, 0xFFC084FC, 0xFFFDA4AF, 0xFFFFF5F8, false, ThemeSurfaceStyle.PASTEL_SOFT, 26, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("glacier_mist", "Glacier Mist", AerovantThemeCollection.NATURE, "Alpine Ice", "Crisp glacial blue, frosted snow glass and arctic teal.", 0xFF08141E, 0xFF38BDF8, 0xFF94A3B8, 0xFF67E8F9, 0xFFF0F9FF, false, ThemeSurfaceStyle.GLASSMORPHISM, 24, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("coral_reef", "Coral Reef", AerovantThemeCollection.NATURE, "Tropical Lagoon", "Deep lagoon teal, vibrant reef coral and turquoise foam.", 0xFF041A21, 0xFFFF6B6B, 0xFF06B6D4, 0xFF4ECDC4, 0xFFF0FCFC, true, ThemeSurfaceStyle.GLASSMORPHISM, 22, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.PLAYFUL),

        // ==================== H. TECHNOLOGY COLLECTION (6) ====================
        buildThemeSpec("silicon_matrix", "Silicon Matrix", AerovantThemeCollection.TECHNOLOGY, "Neural Code", "Terminal black, phosphor matrix green and clean cyan.", 0xFF040D08, 0xFF00E676, 0xFF00B0FF, 0xFF69F0AE, 0xFFF0FFF6, true, ThemeSurfaceStyle.CARBON_SHADOW, 12, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("quantum_circuit", "Quantum Circuit", AerovantThemeCollection.TECHNOLOGY, "Qubit Blue", "Deep wafer navy, sapphire laser and electric violet.", 0xFF060B1E, 0xFF2563EB, 0xFF7C3AED, 0xFF22D3EE, 0xFFF1F5FF, true, ThemeSurfaceStyle.STANDARD, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("neural_cobalt", "Neural Cobalt", AerovantThemeCollection.TECHNOLOGY, "AI Synapses", "Cobalt core blue, glowing ice cyan and crisp white.", 0xFF071126, 0xFF0EA5E9, 0xFF6366F1, 0xFF7DD3FC, 0xFFF0F7FF, true, ThemeSurfaceStyle.GLASSMORPHISM, 16, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("carbon_terminal", "Carbon Terminal", AerovantThemeCollection.TECHNOLOGY, "Dev Shell", "Jet developer charcoal, crisp amber logs and teal cursor.", 0xFF0B0D10, 0xFF14B8A6, 0xFFF59E0B, 0xFF5EEAD4, 0xFFF6F8FA, true, ThemeSurfaceStyle.CARBON_SHADOW, 12, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("optic_fiber", "Optic Fiber", AerovantThemeCollection.TECHNOLOGY, "Light Speed", "Deep prism obsidian, photonic cyan and magenta pulses.", 0xFF090918, 0xFF06B6D4, 0xFFEC4899, 0xFF818CF8, 0xFFF4F8FF, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 16, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("aero_telemetry", "Aero Telemetry", AerovantThemeCollection.TECHNOLOGY, "Avionics HUD", "Cockpit slate blue, avionics sky and caution amber.", 0xFF0A131E, 0xFF38BDF8, 0xFFFBBF24, 0xFF4ADE80, 0xFFF2F7FC, true, ThemeSurfaceStyle.STANDARD, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),

        // ==================== I. MINIMAL COLLECTION (6) ====================
        buildThemeSpec("nordic_chalk", "Nordic Chalk", AerovantThemeCollection.MINIMAL, "Scandi Calm", "Matte chalk white, birch slate and calm Nordic blue.", 0xFF13171D, 0xFF4A6FA5, 0xFF6B8E9B, 0xFF8FA9C4, 0xFFF8F9FA, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 20, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("warm_linen", "Warm Linen", AerovantThemeCollection.MINIMAL, "Paper Tactile", "Soft woven linen cream, warm clay and charcoal ink.", 0xFF181512, 0xFF9C6644, 0xFF7F5539, 0xFFDDB892, 0xFFFAF6F0, false, ThemeSurfaceStyle.PASTEL_SOFT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("slate_mono", "Slate Mono", AerovantThemeCollection.MINIMAL, "Pure Balance", "Architectural cool slate with disciplined high-contrast white.", 0xFF0E1116, 0xFF94A3B8, 0xFF64748B, 0xFFCBD5E1, 0xFFF4F6F8, true, ThemeSurfaceStyle.CARBON_SHADOW, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("swiss_grid", "Swiss Grid", AerovantThemeCollection.MINIMAL, "International Style", "Crisp gallery white, Swiss signal red and jet typography.", 0xFF111111, 0xFFE11D48, 0xFF1F2937, 0xFFFB7185, 0xFFFAFAFA, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 10, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("graphite_pure", "Graphite Pure", AerovantThemeCollection.MINIMAL, "Stealth Minimal", "Smooth matte graphite with subtle electric ice accent.", 0xFF111214, 0xFF60A5FA, 0xFFA1A1AA, 0xFF93C5FD, 0xFFF5F5F6, true, ThemeSurfaceStyle.CARBON_SHADOW, 16, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("ivory_editorial", "Ivory Editorial", AerovantThemeCollection.MINIMAL, "Magazine Print", "Fine book ivory, forest ink and refined brass highlights.", 0xFF141715, 0xFF2D6A4F, 0xFFB08968, 0xFF52B788, 0xFFFDFCF7, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 18, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),

        // ==================== J. HOLOGRAPHIC COLLECTION (6) ====================
        buildThemeSpec("prism_nova", "Prism Nova", AerovantThemeCollection.HOLOGRAPHIC, "Refracted Light", "Refracted prism cyan, ultraviolet and solar rose glow.", 0xFF0A0B1B, 0xFF22D3EE, 0xFFA855F7, 0xFFF472B6, 0xFFF6F7FF, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 22, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("iridescent_pearl", "Iridescent Pearl", AerovantThemeCollection.HOLOGRAPHIC, "Mother of Pearl", "Luminous light pearl base with pastel aqua-pink iridescence.", 0xFF151624, 0xFF6366F1, 0xFFEC4899, 0xFF06B6D4, 0xFFF8FAFF, false, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 24, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("chromatic_wave", "Chromatic Wave", AerovantThemeCollection.HOLOGRAPHIC, "Liquid Chrome", "Deep liquid indigo with chromatic teal and gold shimmer.", 0xFF090E20, 0xFF14B8A6, 0xFF8B5CF6, 0xFFFACC15, 0xFFF2FAFF, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 22, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("opal_frost", "Opal Frost", AerovantThemeCollection.HOLOGRAPHIC, "Frosted Gem", "Frosted crystal surfaces with lavender-mint opal shine.", 0xFF101624, 0xFF818CF8, 0xFF34D399, 0xFFF9A8D4, 0xFFF5F8FF, false, ThemeSurfaceStyle.GLASSMORPHISM, 24, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("cyber_spectrum", "Cyber Spectrum", AerovantThemeCollection.HOLOGRAPHIC, "Laser Prism", "Hyper-dark prism base with razor electric blue-pink-lime.", 0xFF070814, 0xFF3B82F6, 0xFFF43F5E, 0xFFA3E635, 0xFFF4F6FF, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 18, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("nebula_foil", "Nebula Foil", AerovantThemeCollection.HOLOGRAPHIC, "Cosmic Metallic", "Deep cosmos purple with rose-gold and aqua foil borders.", 0xFF0E081C, 0xFFC084FC, 0xFFF472B6, 0xFF38BDF8, 0xFFFAF5FF, true, ThemeSurfaceStyle.HOLOGRAPHIC_PRISM, 22, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.FUTURISTIC),

        // ==================== K. CINEMATIC COLLECTION (6) ====================
        buildThemeSpec("noir_cinema", "Noir Cinema", AerovantThemeCollection.CINEMATIC, "Silver Screen", "Classic 35mm black-and-silver noir with warm tungsten lamp.", 0xFF08080A, 0xFFD4D4D8, 0xFFF59E0B, 0xFFFAFAFA, 0xFFF7F7F8, true, ThemeSurfaceStyle.CARBON_SHADOW, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("imax_amber", "IMAX Amber", AerovantThemeCollection.CINEMATIC, "Blockbuster Grade", "Deep cinema teal shadows with rich amber blockbuster highlights.", 0xFF071318, 0xFFF97316, 0xFF0EA5E9, 0xFFFBBF24, 0xFFFFF8F2, true, ThemeSurfaceStyle.METALLIC_GOLD, 16, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("scifi_teal", "Sci-Fi Teal", AerovantThemeCollection.CINEMATIC, "Orbital Deck", "Deep spacecraft teal, glowing cyan holo-panels and amber alerts.", 0xFF04141A, 0xFF06B6D4, 0xFF3B82F6, 0xFFF59E0B, 0xFFEDFAFC, true, ThemeSurfaceStyle.GLASSMORPHISM, 16, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("velvet_premiere", "Velvet Premiere", AerovantThemeCollection.CINEMATIC, "Red Carpet", "Curtain velvet crimson, marquee gold and spotlight ivory.", 0xFF17070B, 0xFFBE123C, 0xFFEAB308, 0xFFFDA4AF, 0xFFFFF4F6, true, ThemeSurfaceStyle.METALLIC_GOLD, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("retro_anamorphic", "Retro Anamorphic", AerovantThemeCollection.CINEMATIC, "Lens Flare 80s", "Anamorphic blue flare, sunset violet and warm magenta.", 0xFF0D0A1E, 0xFF38BDF8, 0xFFD946EF, 0xFFFB7185, 0xFFF5F3FF, true, ThemeSurfaceStyle.ROYAL_NEON, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("director_cut", "Director Cut", AerovantThemeCollection.CINEMATIC, "Colorist Suite", "Calibrated neutral dark studio with precision cyan scopes.", 0xFF0E1014, 0xFF3B82F6, 0xFF10B981, 0xFF38BDF8, 0xFFF5F7FA, true, ThemeSurfaceStyle.CARBON_SHADOW, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),

        // ==================== L. PROFESSIONAL BUSINESS COLLECTION (6) ====================
        buildThemeSpec("executive_navy", "Executive Navy", AerovantThemeCollection.BUSINESS, "C-Suite Classic", "Authoritative deep navy, crisp azure and metallic silver.", 0xFF081224, 0xFF1D4ED8, 0xFF0284C7, 0xFF94A3B8, 0xFFF3F6FB, true, ThemeSurfaceStyle.STANDARD, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("boardroom_slate", "Boardroom Slate", AerovantThemeCollection.BUSINESS, "Enterprise Crisp", "Clean light architectural grey, navy text and steel blue.", 0xFF111827, 0xFF1E40AF, 0xFF475569, 0xFF0284C7, 0xFFF8FAFC, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("capital_emerald", "Capital Emerald", AerovantThemeCollection.BUSINESS, "Wealth & Growth", "Private-banking pine emerald, warm gold and crisp ivory.", 0xFF061611, 0xFF059669, 0xFFD97706, 0xFF34D399, 0xFFF2FAF6, true, ThemeSurfaceStyle.EMERALD_GLOW, 16, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("sterling_trust", "Sterling Trust", AerovantThemeCollection.BUSINESS, "Fintech Clean", "Pure crisp white, trust indigo and calm teal indicators.", 0xFF0F172A, 0xFF4F46E5, 0xFF0D9488, 0xFF6366F1, 0xFFF7F9FC, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 18, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("advisory_charcoal", "Advisory Charcoal", AerovantThemeCollection.BUSINESS, "Consulting Elite", "Refined dark graphite, warm copper accent and ivory ink.", 0xFF121316, 0xFFC27803, 0xFF64748B, 0xFFF59E0B, 0xFFF9F8F6, true, ThemeSurfaceStyle.CARBON_SHADOW, 14, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("venture_cobalt", "Venture Cobalt", AerovantThemeCollection.BUSINESS, "Startup Deck", "Modern SaaS cobalt blue, crisp violet and clean white cards.", 0xFF0B1026, 0xFF2563EB, 0xFF7C3AED, 0xFF06B6D4, 0xFFF4F7FF, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),

        // ==================== M. STUDENT COLLECTION (6) ====================
        buildThemeSpec("campus_focus", "Campus Focus", AerovantThemeCollection.STUDENT, "Study Clarity", "Eye-friendly soft blue-white paper with deep study indigo.", 0xFF0E1526, 0xFF3B82F6, 0xFF10B981, 0xFF60A5FA, 0xFFF3F8FF, false, ThemeSurfaceStyle.PASTEL_SOFT, 20, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("study_matcha", "Study Matcha", AerovantThemeCollection.STUDENT, "Calm Revision", "Soothing matcha sage and warm cream for long study sessions.", 0xFF0D1712, 0xFF4D7C0F, 0xFF15803D, 0xFF84CC16, 0xFFF6FAF2, false, ThemeSurfaceStyle.PASTEL_SOFT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("chalkboard_classic", "Chalkboard Classic", AerovantThemeCollection.STUDENT, "Classroom Dark", "Matte slate green chalkboard with crisp chalk white and amber.", 0xFF0C1A15, 0xFFEAB308, 0xFF34D399, 0xFFFDE68A, 0xFFF4FAF7, true, ThemeSurfaceStyle.EMERALD_GLOW, 16, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("exam_clarity", "Exam Clarity", AerovantThemeCollection.STUDENT, "Zero Distraction", "Ultra-clean paper daylight with high-contrast cobalt highlights.", 0xFF121620, 0xFF1D4ED8, 0xFF0891B2, 0xFF3B82F6, 0xFFFFFFFF, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 16, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.TECHNICAL),
        buildThemeSpec("library_amber", "Library Amber", AerovantThemeCollection.STUDENT, "Warm Desk Lamp", "Low-blue-light warm espresso dark with amber reading glow.", 0xFF17120C, 0xFFD97706, 0xFF92400E, 0xFFFCD34D, 0xFFFDF8EE, true, ThemeSurfaceStyle.METALLIC_GOLD, 18, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("notebook_sky", "Notebook Sky", AerovantThemeCollection.STUDENT, "Fresh Notes", "Airy sky pastel cards with playful highlighter coral accents.", 0xFF0C1826, 0xFF0284C7, 0xFFF97316, 0xFF38BDF8, 0xFFF0F9FF, false, ThemeSurfaceStyle.PASTEL_SOFT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),

        // ==================== N. CREATIVE COLLECTION (6) ====================
        buildThemeSpec("studio_gouache", "Studio Gouache", AerovantThemeCollection.CREATIVE, "Painter Palette", "Ultramarine pigment, coral gouache and buttercream paper.", 0xFF121324, 0xFF4338CA, 0xFFFB7185, 0xFFFBBF24, 0xFFFFFBF4, false, ThemeSurfaceStyle.PASTEL_SOFT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("synthwave_canvas", "Synthwave Canvas", AerovantThemeCollection.CREATIVE, "Sunset Grid", "Electric dusk purple, sunset orange and laser magenta.", 0xFF130724, 0xFFFF5E7E, 0xFFFF9F1C, 0xFF00F5D4, 0xFFFFF4FA, true, ThemeSurfaceStyle.ROSE_NEON_GLOW, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("bauhaus_bold", "Bauhaus Bold", AerovantThemeCollection.CREATIVE, "Primary Geometry", "Crisp gallery cream with bold primary blue, red and yellow.", 0xFF141418, 0xFF1D4ED8, 0xFFDC2626, 0xFFEAB308, 0xFFFAF8F2, false, ThemeSurfaceStyle.PLATINUM_LIGHT, 10, ThemeNavStyle.SHARP_RAIL, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("ink_and_ochre", "Ink & Ochre", AerovantThemeCollection.CREATIVE, "Artisan Print", "Deep sumi ink dark with warm ochre gold and sage highlights.", 0xFF12110E, 0xFFCA8A04, 0xFF15803D, 0xFFFDE047, 0xFFFAF7EE, true, ThemeSurfaceStyle.METALLIC_GOLD, 18, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("watercolor_mist", "Watercolor Mist", AerovantThemeCollection.CREATIVE, "Airy Wash", "Translucent pastel sky, lilac wash and soft mint touches.", 0xFF121726, 0xFF8B5CF6, 0xFF06B6D4, 0xFF34D399, 0xFFF5FAFF, false, ThemeSurfaceStyle.GLASSMORPHISM, 26, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("pop_collage", "Pop Collage", AerovantThemeCollection.CREATIVE, "Zine Energy", "Vibrant cobalt, bubblegum pink and electric lemon punch.", 0xFF120C22, 0xFFEC4899, 0xFF3B82F6, 0xFFFACC15, 0xFFFFF6FA, true, ThemeSurfaceStyle.ROSE_NEON_GLOW, 20, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),

        // ==================== O. SEASONAL COLLECTION (6) ====================
        buildThemeSpec("diwali_radiance", "Diwali Radiance", AerovantThemeCollection.SEASONAL, "Festival of Lights", "Festive royal maroon, diya flame gold and marigold saffron.", 0xFF1B090F, 0xFFFF9800, 0xFFE91E63, 0xFFFFD54F, 0xFFFFF8EE, true, ThemeSurfaceStyle.METALLIC_GOLD, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("monsoon_indigo", "Monsoon Indigo", AerovantThemeCollection.SEASONAL, "Rainy Glass", "Stormcloud indigo, raindrop cyan and fresh petrichor teal.", 0xFF081421, 0xFF0EA5E9, 0xFF14B8A6, 0xFF7DD3FC, 0xFFF0F8FC, true, ThemeSurfaceStyle.GLASSMORPHISM, 22, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.FUTURISTIC),
        buildThemeSpec("winter_frost", "Winter Frost", AerovantThemeCollection.SEASONAL, "Snowfall Crystal", "Crisp winter ice white, frosty silver and pine blue.", 0xFF0B1524, 0xFF0284C7, 0xFF6366F1, 0xFF7DD3FC, 0xFFF2F9FF, false, ThemeSurfaceStyle.GLASSMORPHISM, 24, ThemeNavStyle.GLASS_DOCK, ThemeTypographyStyle.EDITORIAL),
        buildThemeSpec("spring_blossom", "Spring Blossom", AerovantThemeCollection.SEASONAL, "Fresh Bloom", "Sunlit meadow mint, cherry coral and soft daffodil.", 0xFF101B16, 0xFF10B981, 0xFFF472B6, 0xFFFBBF24, 0xFFF5FFF9, false, ThemeSurfaceStyle.PASTEL_SOFT, 24, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("summer_citrus", "Summer Citrus", AerovantThemeCollection.SEASONAL, "Solar Zest", "Bright tangerine zest, coastal aqua and sunny lime.", 0xFF181108, 0xFFFF6D00, 0xFF00BFA5, 0xFFFFD600, 0xFFFFFAF0, false, ThemeSurfaceStyle.PASTEL_SOFT, 22, ThemeNavStyle.SOFT_CAPSULE, ThemeTypographyStyle.PLAYFUL),
        buildThemeSpec("autumn_ember", "Autumn Ember", AerovantThemeCollection.SEASONAL, "Maple Glow", "Roasted chestnut dark, maple rust orange and golden leaf.", 0xFF180E0A, 0xFFEA580C, 0xFFD97706, 0xFFFDBA74, 0xFFFFF6F0, true, ThemeSurfaceStyle.METALLIC_GOLD, 20, ThemeNavStyle.PILL_GLOW, ThemeTypographyStyle.EDITORIAL)
    )

    val allThemes: List<AerovantThemeSpec> = flagshipSpecs + extendedSpecs
    val defaultTheme: AerovantThemeSpec = flagshipSpecs.first()

    private val byId: Map<String, AerovantThemeSpec> = allThemes.associateBy { it.id.lowercase() }

    fun findById(id: String?, customPresets: List<CustomThemePreset> = emptyList()): AerovantThemeSpec {
        if (id.isNullOrBlank()) return defaultTheme
        val key = id.lowercase()
        byId[key]?.let { return it }
        if (key.startsWith("custom_")) {
            val presetId = key.removePrefix("custom_")
            customPresets.firstOrNull { it.id.equals(presetId, ignoreCase = true) }
                ?.let { return it.toThemeSpec() }
        }
        return defaultTheme
    }

    fun findOrNull(id: String?): AerovantThemeSpec? =
        if (id.isNullOrBlank()) null else byId[id.lowercase()]

    fun themesInCollection(collection: AerovantThemeCollection): List<AerovantThemeSpec> =
        allThemes.filter { it.collection == collection }

    fun searchThemes(query: String, collection: AerovantThemeCollection? = null): List<AerovantThemeSpec> {
        val base = if (collection == null) allThemes else themesInCollection(collection)
        val q = query.trim()
        if (q.isEmpty()) return base
        return base.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.shortTagline.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true) ||
                it.collection.displayName.contains(q, ignoreCase = true)
        }
    }
}

/**
 * Extended Theme Entitlement Policy supporting:
 * - Free tier (Midnight Pro + any rewarded-ad unlocked standard themes)
 * - ₹9 One-Day Plan (24h Pro theme access, strict auto-expiry)
 * - All 6 Pro subscriptions (Pro Lite, Pro, Pro Plus, Ultra, Ultra Pro, Advanced)
 * - Ultra & Ultra Pro exclusive Custom Theme Studio entitlement
 * - Rewarded Ads theme unlock (10 completed ads = 1 standard theme, max 10 ads/day, admin configurable)
 */
object ExtendedThemeEntitlementPolicy {
    val paidPlanIds: Set<String> = setOf(
        SubscriptionTier.ONE_DAY.id,
        SubscriptionTier.PRO_LITE.id,
        SubscriptionTier.PRO.id,
        SubscriptionTier.PRO_PLUS.id,
        SubscriptionTier.ULTRA.id,
        SubscriptionTier.ULTRA_PRO.id,
        SubscriptionTier.ADVANCED.id
    )

    val ultraCustomPlanIds: Set<String> = setOf(
        SubscriptionTier.ULTRA.id,
        SubscriptionTier.ULTRA_PRO.id
    )

    fun isPaidPlan(planId: String?): Boolean =
        !planId.isNullOrBlank() && paidPlanIds.contains(planId.lowercase())

    fun isSubscriptionExpired(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (wallet == null || wallet.isOwner) return false
        return wallet.subscriptionExpiresAtMs > 0L && wallet.subscriptionExpiresAtMs <= nowMs
    }

    fun hasProThemeCollectionAccess(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (wallet == null) return false
        if (wallet.isOwner) return true
        return isPaidPlan(wallet.planId) && !isSubscriptionExpired(wallet, nowMs)
    }

    fun hasUltraCustomStudioAccess(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (wallet == null) return false
        if (wallet.isOwner) return true
        return ultraCustomPlanIds.contains(wallet.planId.lowercase()) && !isSubscriptionExpired(wallet, nowMs)
    }

    fun isThemeUnlocked(
        theme: AerovantThemeSpec,
        wallet: UserWallet?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!theme.isPremium) return true
        if (theme.isCustom || theme.collection == AerovantThemeCollection.CUSTOM) {
            return hasUltraCustomStudioAccess(wallet, nowMs)
        }
        if (hasProThemeCollectionAccess(wallet, nowMs)) return true
        if (wallet != null && wallet.unlockedThemeIds.any { it.equals(theme.id, ignoreCase = true) }) {
            return true
        }
        return false
    }

    fun unlockedThemeCount(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Int {
        if (hasProThemeCollectionAccess(wallet, nowMs)) return AerovantThemeCatalog.allThemes.size
        val earned = wallet?.unlockedThemeIds
            ?.map { it.lowercase() }
            ?.filter { it != "midnight_pro" && AerovantThemeCatalog.findOrNull(it) != null }
            ?.distinct()
            ?.size ?: 0
        return 1 + earned
    }

    fun remainingAdsToUnlockTheme(
        wallet: UserWallet?,
        requiredAdsPerTheme: Int = 10
    ): Int {
        val required = requiredAdsPerTheme.coerceIn(1, 50)
        val progress = (wallet?.themeRewardAdsProgress ?: 0L).toInt().coerceAtLeast(0)
        return (required - (progress % required)).let { if (it == 0) required else it }
    }

    fun remainingDailyRewardAds(
        wallet: UserWallet?,
        todayDate: String = StreakRewardPolicy.todayDateString(),
        dailyMaxAds: Int = 10
    ): Int {
        val cap = dailyMaxAds.coerceIn(1, 50)
        val watchedToday = if (wallet?.lastThemeRewardAdDate == todayDate) {
            wallet.themeRewardAdsWatchedToday.toInt().coerceAtLeast(0)
        } else {
            0
        }
        return (cap - watchedToday).coerceAtLeast(0)
    }

    fun resolveActiveThemeSpec(
        wallet: UserWallet?,
        customPresets: List<CustomThemePreset> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): AerovantThemeSpec {
        if (wallet == null) return AerovantThemeCatalog.defaultTheme
        val selected = AerovantThemeCatalog.findById(wallet.selectedThemeId, customPresets)
        if (isThemeUnlocked(selected, wallet, nowMs)) {
            return selected
        }
        return AerovantThemeCatalog.defaultTheme
    }
}
