package com.example.model

import androidx.compose.ui.graphics.Color

enum class ThemeSurfaceStyle {
    STANDARD,
    ROYAL_NEON,
    METALLIC_GOLD,
    PLATINUM_LIGHT,
    EMERALD_GLOW,
    GLASSMORPHISM,
    ROSE_NEON_GLOW,
    CARBON_SHADOW,
    PASTEL_SOFT,
    HOLOGRAPHIC_PRISM
}

enum class AerovantThemeAppearanceMode(val id: String, val label: String) {
    AUTO("auto", "Theme Default"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String?): AerovantThemeAppearanceMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

data class ThemePaletteTokens(
    val themeId: String,
    val isDark: Boolean,
    val surfaceStyle: ThemeSurfaceStyle,
    val background: Color,
    val card: Color,
    val surface: Color,
    val border: Color,
    val primary: Color,
    val primaryDark: Color,
    val secondary: Color,
    val secondaryDark: Color,
    val accent: Color,
    val accentLight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val heroGradient: List<Color>,
    val borderGradient: List<Color>,
    val swatches: List<Color>,
    val cardCornerDp: Int = 18
)

enum class AerovantPremiumTheme(
    val id: String,
    val displayName: String,
    val shortTagline: String,
    val description: String,
    val isPremium: Boolean,
    val defaultIsDark: Boolean,
    val surfaceStyle: ThemeSurfaceStyle,
    val cardCornerDp: Int,
    val darkTokens: ThemePaletteTokens,
    val lightTokens: ThemePaletteTokens
) {
    MIDNIGHT_PRO(
        id = "midnight_pro",
        displayName = "Midnight Pro",
        shortTagline = "Deep Navy & Cyan",
        description = "Deep navy, electric blue and cyan.",
        isPremium = false,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.STANDARD,
        cardCornerDp = 18,
        darkTokens = ThemePaletteTokens(
            themeId = "midnight_pro",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.STANDARD,
            background = Color(0xFF070B19),
            card = Color(0xFF0F172E),
            surface = Color(0xFF131D3B),
            border = Color(0xFF1E2D5A),
            primary = Color(0xFF3B82F6),
            primaryDark = Color(0xFF1D4ED8),
            secondary = Color(0xFF8B5CF6),
            secondaryDark = Color(0xFF6D28D9),
            accent = Color(0xFF06B6D4),
            accentLight = Color(0xFF22D3EE),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFF94A3B8),
            textMuted = Color(0xFF64748B),
            heroGradient = listOf(Color(0xFF0E1D46), Color(0xFF1D4ED8), Color(0xFF06B6D4)),
            borderGradient = listOf(Color(0xFF3B82F6), Color(0xFF06B6D4)),
            swatches = listOf(Color(0xFF070B19), Color(0xFF131D3B), Color(0xFF3B82F6), Color(0xFF06B6D4)),
            cardCornerDp = 18
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "midnight_pro",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.STANDARD,
            background = Color(0xFFF1F5FB),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFE5EEFC),
            border = Color(0xFFC7D8F4),
            primary = Color(0xFF2563EB),
            primaryDark = Color(0xFF1D4ED8),
            secondary = Color(0xFF7C3AED),
            secondaryDark = Color(0xFF5B21B6),
            accent = Color(0xFF0891B2),
            accentLight = Color(0xFF06B6D4),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            textMuted = Color(0xFF64748B),
            heroGradient = listOf(Color(0xFF1E3A8A), Color(0xFF2563EB), Color(0xFF0891B2)),
            borderGradient = listOf(Color(0xFF2563EB), Color(0xFF06B6D4)),
            swatches = listOf(Color(0xFF070B19), Color(0xFF131D3B), Color(0xFF3B82F6), Color(0xFF06B6D4)),
            cardCornerDp = 18
        )
    ),

    ROYAL_VIOLET(
        id = "royal_violet",
        displayName = "Royal Violet",
        shortTagline = "Purple Elegance",
        description = "Deep purple, violet and neon accents.",
        isPremium = true,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.ROYAL_NEON,
        cardCornerDp = 20,
        darkTokens = ThemePaletteTokens(
            themeId = "royal_violet",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.ROYAL_NEON,
            background = Color(0xFF0D061A),
            card = Color(0xFF180D2E),
            surface = Color(0xFF231342),
            border = Color(0xFF432578),
            primary = Color(0xFF9333EA),
            primaryDark = Color(0xFF6B21A8),
            secondary = Color(0xFFD946EF),
            secondaryDark = Color(0xFFA21CAF),
            accent = Color(0xFFC084FC),
            accentLight = Color(0xFFE879F9),
            textPrimary = Color(0xFFFAF5FF),
            textSecondary = Color(0xFFC4B5FD),
            textMuted = Color(0xFF8B7AB8),
            heroGradient = listOf(Color(0xFF2E1065), Color(0xFF7E22CE), Color(0xFFD946EF)),
            borderGradient = listOf(Color(0xFFA855F7), Color(0xFFE879F9)),
            swatches = listOf(Color(0xFF0D061A), Color(0xFF231342), Color(0xFF9333EA), Color(0xFFE879F9)),
            cardCornerDp = 20
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "royal_violet",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.ROYAL_NEON,
            background = Color(0xFFF6F1FF),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFEDE4FF),
            border = Color(0xFFD8C2FF),
            primary = Color(0xFF7E22CE),
            primaryDark = Color(0xFF581C87),
            secondary = Color(0xFFC026D3),
            secondaryDark = Color(0xFF86198F),
            accent = Color(0xFF9333EA),
            accentLight = Color(0xFFA855F7),
            textPrimary = Color(0xFF1E1036),
            textSecondary = Color(0xFF4C3A6B),
            textMuted = Color(0xFF7A6899),
            heroGradient = listOf(Color(0xFF4C1D95), Color(0xFF7E22CE), Color(0xFFC026D3)),
            borderGradient = listOf(Color(0xFF9333EA), Color(0xFFD946EF)),
            swatches = listOf(Color(0xFF0D061A), Color(0xFF231342), Color(0xFF9333EA), Color(0xFFE879F9)),
            cardCornerDp = 20
        )
    ),

    LUXURY_GOLD(
        id = "luxury_gold",
        displayName = "Luxury Gold",
        shortTagline = "Golden Premium",
        description = "Black, metallic gold and elegant highlights.",
        isPremium = true,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.METALLIC_GOLD,
        cardCornerDp = 16,
        darkTokens = ThemePaletteTokens(
            themeId = "luxury_gold",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.METALLIC_GOLD,
            background = Color(0xFF080705),
            card = Color(0xFF14110A),
            surface = Color(0xFF1F1A0F),
            border = Color(0xFF4A3B18),
            primary = Color(0xFFEAB308),
            primaryDark = Color(0xFFB45309),
            secondary = Color(0xFFF59E0B),
            secondaryDark = Color(0xFF92400E),
            accent = Color(0xFFFDE047),
            accentLight = Color(0xFFFEF08A),
            textPrimary = Color(0xFFFFFBEB),
            textSecondary = Color(0xFFD6C596),
            textMuted = Color(0xFF9A8B63),
            heroGradient = listOf(Color(0xFF1C1608), Color(0xFF78510B), Color(0xFFEAB308)),
            borderGradient = listOf(Color(0xFFFDE047), Color(0xFFB45309), Color(0xFFFACC15)),
            swatches = listOf(Color(0xFF080705), Color(0xFF261E0D), Color(0xFFEAB308), Color(0xFFFDE047)),
            cardCornerDp = 16
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "luxury_gold",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.METALLIC_GOLD,
            background = Color(0xFFFDFBF5),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFF7F0DC),
            border = Color(0xFFE4D19E),
            primary = Color(0xFFB45309),
            primaryDark = Color(0xFF78350F),
            secondary = Color(0xFFD97706),
            secondaryDark = Color(0xFF92400E),
            accent = Color(0xFFCA8A04),
            accentLight = Color(0xFFEAB308),
            textPrimary = Color(0xFF1F1A0D),
            textSecondary = Color(0xFF5C4E2B),
            textMuted = Color(0xFF8C7B52),
            heroGradient = listOf(Color(0xFF451A03), Color(0xFFB45309), Color(0xFFEAB308)),
            borderGradient = listOf(Color(0xFFD97706), Color(0xFFFACC15)),
            swatches = listOf(Color(0xFF080705), Color(0xFF261E0D), Color(0xFFEAB308), Color(0xFFFDE047)),
            cardCornerDp = 16
        )
    ),

    PLATINUM_WHITE(
        id = "platinum_white",
        displayName = "Platinum White",
        shortTagline = "Clean & Modern",
        description = "Clean white, silver and subtle blue.",
        isPremium = true,
        defaultIsDark = false,
        surfaceStyle = ThemeSurfaceStyle.PLATINUM_LIGHT,
        cardCornerDp = 22,
        darkTokens = ThemePaletteTokens(
            themeId = "platinum_white",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.PLATINUM_LIGHT,
            background = Color(0xFF11151C),
            card = Color(0xFF1B212C),
            surface = Color(0xFF252D3B),
            border = Color(0xFF3E4A5E),
            primary = Color(0xFF60A5FA),
            primaryDark = Color(0xFF3B82F6),
            secondary = Color(0xFF94A3B8),
            secondaryDark = Color(0xFF64748B),
            accent = Color(0xFF38BDF8),
            accentLight = Color(0xFF7DD3FC),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFCBD5E1),
            textMuted = Color(0xFF94A3B8),
            heroGradient = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF3B82F6)),
            borderGradient = listOf(Color(0xFFCBD5E1), Color(0xFF60A5FA)),
            swatches = listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF2563EB)),
            cardCornerDp = 22
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "platinum_white",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.PLATINUM_LIGHT,
            background = Color(0xFFF4F7FB),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFE9EFF7),
            border = Color(0xFFCBD5E1),
            primary = Color(0xFF2563EB),
            primaryDark = Color(0xFF1D4ED8),
            secondary = Color(0xFF64748B),
            secondaryDark = Color(0xFF475569),
            accent = Color(0xFF0284C7),
            accentLight = Color(0xFF38BDF8),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            textMuted = Color(0xFF64748B),
            heroGradient = listOf(Color(0xFFE2E8F0), Color(0xFFDBEAFE), Color(0xFFBFDBFE)),
            borderGradient = listOf(Color(0xFF94A3B8), Color(0xFF3B82F6)),
            swatches = listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF2563EB)),
            cardCornerDp = 22
        )
    ),

    EMERALD_ELITE(
        id = "emerald_elite",
        displayName = "Emerald Elite",
        shortTagline = "Green Power",
        description = "Deep emerald and mint green.",
        isPremium = true,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.EMERALD_GLOW,
        cardCornerDp = 18,
        darkTokens = ThemePaletteTokens(
            themeId = "emerald_elite",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.EMERALD_GLOW,
            background = Color(0xFF04130E),
            card = Color(0xFF0A221A),
            surface = Color(0xFF103226),
            border = Color(0xFF1C5742),
            primary = Color(0xFF10B981),
            primaryDark = Color(0xFF047857),
            secondary = Color(0xFF14B8A6),
            secondaryDark = Color(0xFF0F766E),
            accent = Color(0xFF34D399),
            accentLight = Color(0xFF6EE7B7),
            textPrimary = Color(0xFFECFDF5),
            textSecondary = Color(0xFFA7F3D0),
            textMuted = Color(0xFF5FA88E),
            heroGradient = listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF34D399)),
            borderGradient = listOf(Color(0xFF10B981), Color(0xFF6EE7B7)),
            swatches = listOf(Color(0xFF04130E), Color(0xFF103226), Color(0xFF10B981), Color(0xFF6EE7B7)),
            cardCornerDp = 18
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "emerald_elite",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.EMERALD_GLOW,
            background = Color(0xFFF0FDF7),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFDCFCEB),
            border = Color(0xFFA7F3D0),
            primary = Color(0xFF059669),
            primaryDark = Color(0xFF047857),
            secondary = Color(0xFF0D9488),
            secondaryDark = Color(0xFF0F766E),
            accent = Color(0xFF10B981),
            accentLight = Color(0xFF34D399),
            textPrimary = Color(0xFF06291D),
            textSecondary = Color(0xFF285C49),
            textMuted = Color(0xFF548A76),
            heroGradient = listOf(Color(0xFF065F46), Color(0xFF059669), Color(0xFF10B981)),
            borderGradient = listOf(Color(0xFF059669), Color(0xFF34D399)),
            swatches = listOf(Color(0xFF04130E), Color(0xFF103226), Color(0xFF10B981), Color(0xFF6EE7B7)),
            cardCornerDp = 18
        )
    ),

    OCEAN_GLASS(
        id = "ocean_glass",
        displayName = "Ocean Glass",
        shortTagline = "Ocean Breeze",
        description = "Ocean blue, cyan and glassmorphism.",
        isPremium = true,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.GLASSMORPHISM,
        cardCornerDp = 24,
        darkTokens = ThemePaletteTokens(
            themeId = "ocean_glass",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.GLASSMORPHISM,
            background = Color(0xFF031324),
            card = Color(0xCC0A2642),
            surface = Color(0xCC11385E),
            border = Color(0xFF2A73A8),
            primary = Color(0xFF0EA5E9),
            primaryDark = Color(0xFF0369A1),
            secondary = Color(0xFF06B6D4),
            secondaryDark = Color(0xFF0E7490),
            accent = Color(0xFF38BDF8),
            accentLight = Color(0xFF7DD3FC),
            textPrimary = Color(0xFFF0F9FF),
            textSecondary = Color(0xFFBAE6FD),
            textMuted = Color(0xFF6CA5C7),
            heroGradient = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF22D3EE)),
            borderGradient = listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9), Color(0xFF22D3EE)),
            swatches = listOf(Color(0xFF031324), Color(0xFF0E3A5E), Color(0xFF0EA5E9), Color(0xFF67E8F9)),
            cardCornerDp = 24
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "ocean_glass",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.GLASSMORPHISM,
            background = Color(0xFFEFF9FF),
            card = Color(0xE6FFFFFF),
            surface = Color(0xFFDDF2FE),
            border = Color(0xFF93D5FB),
            primary = Color(0xFF0284C7),
            primaryDark = Color(0xFF0369A1),
            secondary = Color(0xFF0891B2),
            secondaryDark = Color(0xFF0E7490),
            accent = Color(0xFF0EA5E9),
            accentLight = Color(0xFF38BDF8),
            textPrimary = Color(0xFF082F49),
            textSecondary = Color(0xFF2B5B7A),
            textMuted = Color(0xFF5B87A6),
            heroGradient = listOf(Color(0xFF0369A1), Color(0xFF0284C7), Color(0xFF06B6D4)),
            borderGradient = listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            swatches = listOf(Color(0xFF031324), Color(0xFF0E3A5E), Color(0xFF0EA5E9), Color(0xFF67E8F9)),
            cardCornerDp = 24
        )
    ),

    ROSE_NEON(
        id = "rose_neon",
        displayName = "Rose Neon",
        shortTagline = "Pink Passion",
        description = "Rose pink and magenta.",
        isPremium = true,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.ROSE_NEON_GLOW,
        cardCornerDp = 20,
        darkTokens = ThemePaletteTokens(
            themeId = "rose_neon",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.ROSE_NEON_GLOW,
            background = Color(0xFF170511),
            card = Color(0xFF260B1E),
            surface = Color(0xFF38122C),
            border = Color(0xFF6E2252),
            primary = Color(0xFFF43F5E),
            primaryDark = Color(0xFFBE123C),
            secondary = Color(0xFFEC4899),
            secondaryDark = Color(0xFFBE185D),
            accent = Color(0xFFFB7185),
            accentLight = Color(0xFFF9A8D4),
            textPrimary = Color(0xFFFFF1F6),
            textSecondary = Color(0xFFFBCFE8),
            textMuted = Color(0xFFB36D93),
            heroGradient = listOf(Color(0xFF500724), Color(0xFFDB2777), Color(0xFFF43F5E)),
            borderGradient = listOf(Color(0xFFF43F5E), Color(0xFFEC4899), Color(0xFFF472B6)),
            swatches = listOf(Color(0xFF170511), Color(0xFF38122C), Color(0xFFF43F5E), Color(0xFFEC4899)),
            cardCornerDp = 20
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "rose_neon",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.ROSE_NEON_GLOW,
            background = Color(0xFFFFF1F5),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFFFE4EC),
            border = Color(0xFFFBCFE8),
            primary = Color(0xFFE11D48),
            primaryDark = Color(0xFFBE123C),
            secondary = Color(0xFFDB2777),
            secondaryDark = Color(0xFF9D174D),
            accent = Color(0xFFF43F5E),
            accentLight = Color(0xFFFB7185),
            textPrimary = Color(0xFF3B0820),
            textSecondary = Color(0xFF7A2D4F),
            textMuted = Color(0xFFA85E7E),
            heroGradient = listOf(Color(0xFF9F1239), Color(0xFFE11D48), Color(0xFFDB2777)),
            borderGradient = listOf(Color(0xFFE11D48), Color(0xFFEC4899)),
            swatches = listOf(Color(0xFF170511), Color(0xFF38122C), Color(0xFFF43F5E), Color(0xFFEC4899)),
            cardCornerDp = 20
        )
    ),

    CRIMSON_SHADOW(
        id = "crimson_shadow",
        displayName = "Crimson Shadow",
        shortTagline = "Bold & Strong",
        description = "Graphite, black and crimson.",
        isPremium = true,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.CARBON_SHADOW,
        cardCornerDp = 14,
        darkTokens = ThemePaletteTokens(
            themeId = "crimson_shadow",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.CARBON_SHADOW,
            background = Color(0xFF0A0A0C),
            card = Color(0xFF141418),
            surface = Color(0xFF1E1E24),
            border = Color(0xFF3D2024),
            primary = Color(0xFFDC2626),
            primaryDark = Color(0xFF991B1B),
            secondary = Color(0xFFEF4444),
            secondaryDark = Color(0xFFB91C1C),
            accent = Color(0xFFF87171),
            accentLight = Color(0xFFFCA5A5),
            textPrimary = Color(0xFFFAFAFA),
            textSecondary = Color(0xFFD4D4D8),
            textMuted = Color(0xFF71717A),
            heroGradient = listOf(Color(0xFF18181B), Color(0xFF7F1D1D), Color(0xFFDC2626)),
            borderGradient = listOf(Color(0xFFDC2626), Color(0xFF52525B)),
            swatches = listOf(Color(0xFF0A0A0C), Color(0xFF27272A), Color(0xFFDC2626), Color(0xFFF87171)),
            cardCornerDp = 14
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "crimson_shadow",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.CARBON_SHADOW,
            background = Color(0xFFF8F6F6),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFF1EBEB),
            border = Color(0xFFE2CECE),
            primary = Color(0xFFB91C1C),
            primaryDark = Color(0xFF7F1D1D),
            secondary = Color(0xFFDC2626),
            secondaryDark = Color(0xFF991B1B),
            accent = Color(0xFFEF4444),
            accentLight = Color(0xFFF87171),
            textPrimary = Color(0xFF18181B),
            textSecondary = Color(0xFF52525B),
            textMuted = Color(0xFF71717A),
            heroGradient = listOf(Color(0xFF27272A), Color(0xFF991B1B), Color(0xFFDC2626)),
            borderGradient = listOf(Color(0xFFB91C1C), Color(0xFF71717A)),
            swatches = listOf(Color(0xFF0A0A0C), Color(0xFF27272A), Color(0xFFDC2626), Color(0xFFF87171)),
            cardCornerDp = 14
        )
    ),

    LAVENDER_DREAM(
        id = "lavender_dream",
        displayName = "Lavender Dream",
        shortTagline = "Soft Elegance",
        description = "Soft lavender and pastel violet.",
        isPremium = true,
        defaultIsDark = false,
        surfaceStyle = ThemeSurfaceStyle.PASTEL_SOFT,
        cardCornerDp = 24,
        darkTokens = ThemePaletteTokens(
            themeId = "lavender_dream",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.PASTEL_SOFT,
            background = Color(0xFF171326),
            card = Color(0xFF231D38),
            surface = Color(0xFF2F274A),
            border = Color(0xFF544780),
            primary = Color(0xFFA78BFA),
            primaryDark = Color(0xFF7C3AED),
            secondary = Color(0xFFC4B5FD),
            secondaryDark = Color(0xFF8B5CF6),
            accent = Color(0xFFDDD6FE),
            accentLight = Color(0xFFEDE9FE),
            textPrimary = Color(0xFFF5F3FF),
            textSecondary = Color(0xFFDDD6FE),
            textMuted = Color(0xFFA294C9),
            heroGradient = listOf(Color(0xFF3B2D66), Color(0xFF6D52B5), Color(0xFFA78BFA)),
            borderGradient = listOf(Color(0xFFC4B5FD), Color(0xFFA78BFA)),
            swatches = listOf(Color(0xFFF5F3FF), Color(0xFFDDD6FE), Color(0xFFA78BFA), Color(0xFF7C3AED)),
            cardCornerDp = 24
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "lavender_dream",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.PASTEL_SOFT,
            background = Color(0xFFF4F0FF),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFECE5FF),
            border = Color(0xFFD6C7FF),
            primary = Color(0xFF7C3AED),
            primaryDark = Color(0xFF5B21B6),
            secondary = Color(0xFF8B5CF6),
            secondaryDark = Color(0xFF6D28D9),
            accent = Color(0xFF9333EA),
            accentLight = Color(0xFFA78BFA),
            textPrimary = Color(0xFF1E163B),
            textSecondary = Color(0xFF4F407A),
            textMuted = Color(0xFF7C6EA6),
            heroGradient = listOf(Color(0xFFEDE9FE), Color(0xFFDDD6FE), Color(0xFFC4B5FD)),
            borderGradient = listOf(Color(0xFFA78BFA), Color(0xFF7C3AED)),
            swatches = listOf(Color(0xFFF5F3FF), Color(0xFFDDD6FE), Color(0xFFA78BFA), Color(0xFF7C3AED)),
            cardCornerDp = 24
        )
    ),

    HOLOGRAPHIC_X(
        id = "holographic_x",
        displayName = "Holographic X",
        shortTagline = "Future Vibes",
        description = "Premium iridescent holographic gradients.",
        isPremium = true,
        defaultIsDark = true,
        surfaceStyle = ThemeSurfaceStyle.HOLOGRAPHIC_PRISM,
        cardCornerDp = 22,
        darkTokens = ThemePaletteTokens(
            themeId = "holographic_x",
            isDark = true,
            surfaceStyle = ThemeSurfaceStyle.HOLOGRAPHIC_PRISM,
            background = Color(0xFF0A0C18),
            card = Color(0xFF14182D),
            surface = Color(0xFF1E2340),
            border = Color(0xFF4B5699),
            primary = Color(0xFF38BDF8),
            primaryDark = Color(0xFF6366F1),
            secondary = Color(0xFFC084FC),
            secondaryDark = Color(0xFF9333EA),
            accent = Color(0xFF22D3EE),
            accentLight = Color(0xFFF472B6),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFD6DCFA),
            textMuted = Color(0xFF8C96C2),
            heroGradient = listOf(
                Color(0xFF06B6D4),
                Color(0xFF6366F1),
                Color(0xFFA855F7),
                Color(0xFFEC4899)
            ),
            borderGradient = listOf(
                Color(0xFF22D3EE),
                Color(0xFFA855F7),
                Color(0xFFEC4899),
                Color(0xFFFACC15)
            ),
            swatches = listOf(Color(0xFF22D3EE), Color(0xFF6366F1), Color(0xFFEC4899), Color(0xFFFACC15)),
            cardCornerDp = 22
        ),
        lightTokens = ThemePaletteTokens(
            themeId = "holographic_x",
            isDark = false,
            surfaceStyle = ThemeSurfaceStyle.HOLOGRAPHIC_PRISM,
            background = Color(0xFFF5F6FF),
            card = Color(0xFFFFFFFF),
            surface = Color(0xFFECEEFF),
            border = Color(0xFFC8CEFA),
            primary = Color(0xFF4F46E5),
            primaryDark = Color(0xFF3730A3),
            secondary = Color(0xFFA855F7),
            secondaryDark = Color(0xFF7E22CE),
            accent = Color(0xFF0891B2),
            accentLight = Color(0xFFEC4899),
            textPrimary = Color(0xFF11142D),
            textSecondary = Color(0xFF424A75),
            textMuted = Color(0xFF6D76A3),
            heroGradient = listOf(
                Color(0xFFE0F2FE),
                Color(0xFFEDE9FE),
                Color(0xFFFCE7F3),
                Color(0xFFFEF9C3)
            ),
            borderGradient = listOf(
                Color(0xFF06B6D4),
                Color(0xFF8B5CF6),
                Color(0xFFEC4899),
                Color(0xFFEAB308)
            ),
            swatches = listOf(Color(0xFF22D3EE), Color(0xFF6366F1), Color(0xFFEC4899), Color(0xFFFACC15)),
            cardCornerDp = 22
        )
    );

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

    companion object {
        val allThemes: List<AerovantPremiumTheme> = entries.toList()

        fun fromId(id: String?): AerovantPremiumTheme =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MIDNIGHT_PRO

        fun findOrNull(id: String?): AerovantPremiumTheme? =
            if (id.isNullOrBlank()) null else entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

data class ThemeEntitlementResolution(
    val effectiveTheme: AerovantPremiumTheme,
    val savedPremiumTheme: AerovantPremiumTheme?,
    val hasPremiumAccess: Boolean,
    val isSubscriptionExpired: Boolean,
    val didFallbackToFree: Boolean,
    val didRestorePremiumTheme: Boolean,
    val statusMessage: String? = null
)

/**
 * Authoritative client-side mirror of the Firebase backend Theme Entitlement rules.
 * Evaluates strictly against the authenticated Firestore [UserWallet] — never local storage.
 */
object ThemeEntitlementPolicy {
    val paidPlanIds: Set<String> = setOf(
        SubscriptionTier.PRO_LITE.id,
        SubscriptionTier.PRO.id,
        SubscriptionTier.PRO_PLUS.id,
        SubscriptionTier.ULTRA.id,
        SubscriptionTier.ULTRA_PRO.id,
        SubscriptionTier.ADVANCED.id
    )

    fun isPaidPlan(planId: String?): Boolean {
        if (planId.isNullOrBlank()) return false
        return paidPlanIds.contains(planId.lowercase())
    }

    fun isSubscriptionExpired(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (wallet == null || wallet.isOwner) return false
        return wallet.subscriptionExpiresAtMs > 0L && wallet.subscriptionExpiresAtMs <= nowMs
    }

    fun hasPremiumThemeAccess(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (wallet == null) return false
        if (wallet.isOwner) return true
        return isPaidPlan(wallet.planId) && !isSubscriptionExpired(wallet, nowMs)
    }

    fun isThemeUnlocked(
        theme: AerovantPremiumTheme,
        wallet: UserWallet?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!theme.isPremium) return true
        return hasPremiumThemeAccess(wallet, nowMs)
    }

    fun unlockedThemeCount(wallet: UserWallet?, nowMs: Long = System.currentTimeMillis()): Int {
        return if (hasPremiumThemeAccess(wallet, nowMs)) AerovantPremiumTheme.allThemes.size else 1
    }

    /**
     * Resolves the effective active theme for the given Firestore [wallet].
     * - Free or expired accounts always resolve to [AerovantPremiumTheme.MIDNIGHT_PRO].
     * - If an expired account previously used a premium theme, that theme is preserved in
     *   [ThemeEntitlementResolution.savedPremiumTheme] so it restores upon valid renewal.
     * - If a renewed paid account was reverted on expiry and has a saved premium theme, it
     *   automatically restores that saved premium theme.
     */
    fun resolveThemeForWallet(
        wallet: UserWallet?,
        nowMs: Long = System.currentTimeMillis()
    ): ThemeEntitlementResolution {
        if (wallet == null) {
            return ThemeEntitlementResolution(
                effectiveTheme = AerovantPremiumTheme.MIDNIGHT_PRO,
                savedPremiumTheme = null,
                hasPremiumAccess = false,
                isSubscriptionExpired = false,
                didFallbackToFree = false,
                didRestorePremiumTheme = false
            )
        }

        val expired = isSubscriptionExpired(wallet, nowMs)
        val hasAccess = hasPremiumThemeAccess(wallet, nowMs)
        val selected = AerovantPremiumTheme.fromId(wallet.selectedThemeId)
        val savedPremium = AerovantPremiumTheme.findOrNull(wallet.savedPremiumThemeId)
            ?.takeIf { it.isPremium }

        if (hasAccess) {
            if (wallet.themeRevertedOnExpiry && selected == AerovantPremiumTheme.MIDNIGHT_PRO && savedPremium != null) {
                return ThemeEntitlementResolution(
                    effectiveTheme = savedPremium,
                    savedPremiumTheme = savedPremium,
                    hasPremiumAccess = true,
                    isSubscriptionExpired = false,
                    didFallbackToFree = false,
                    didRestorePremiumTheme = true,
                    statusMessage = "Welcome back! Restored your saved ${savedPremium.displayName} theme."
                )
            }
            val updatedSaved = if (selected.isPremium) selected else savedPremium
            return ThemeEntitlementResolution(
                effectiveTheme = selected,
                savedPremiumTheme = updatedSaved,
                hasPremiumAccess = true,
                isSubscriptionExpired = false,
                didFallbackToFree = false,
                didRestorePremiumTheme = false
            )
        }

        // No active paid access (Free tier or expired paid subscription)
        if (selected.isPremium) {
            return ThemeEntitlementResolution(
                effectiveTheme = AerovantPremiumTheme.MIDNIGHT_PRO,
                savedPremiumTheme = selected,
                hasPremiumAccess = false,
                isSubscriptionExpired = expired,
                didFallbackToFree = true,
                didRestorePremiumTheme = false,
                statusMessage = "Subscription expired. Switched to Midnight Pro — ${selected.displayName} is saved for renewal."
            )
        }

        return ThemeEntitlementResolution(
            effectiveTheme = AerovantPremiumTheme.MIDNIGHT_PRO,
            savedPremiumTheme = savedPremium,
            hasPremiumAccess = false,
            isSubscriptionExpired = expired,
            didFallbackToFree = false,
            didRestorePremiumTheme = false
        )
    }
}
