package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.model.AerovantPremiumTheme
import com.example.model.AerovantThemeAppearanceMode
import com.example.model.AerovantThemeCatalog
import com.example.model.AerovantThemeSpec
import com.example.model.ThemePaletteTokens

// Legacy types preserved for backwards compatibility with existing references
enum class AestheticMode(val id: String, val label: String, val isDark: Boolean) {
    DARK_CYBER("dark_cyber", "Dark Cyber", true),
    AMOLED_MIDNIGHT("amoled_midnight", "AMOLED Black", true),
    NEON_CYBERPUNK("neon_cyberpunk", "Neon Cyberpunk", true),
    LIGHT_MINIMAL("light_minimal", "Light Minimal", false),
    SOFT_CREAM("soft_cream", "Soft Cream", false)
}

data class ThemeAccent(val id: String, val label: String, val color: Color)

val ThemeAccentOptions = listOf(
    ThemeAccent("electric_blue", "Electric Blue", Color(0xFF3B82F6)),
    ThemeAccent("cyan_glow", "Cyan Neon", Color(0xFF06B6D4)),
    ThemeAccent("emerald", "Emerald Mint", Color(0xFF10B981)),
    ThemeAccent("violet", "Royal Violet", Color(0xFF8B5CF6)),
    ThemeAccent("amber", "Solar Amber", Color(0xFFF59E0B)),
    ThemeAccent("rose", "Cyber Rose", Color(0xFFF43F5E))
)

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

val LocalAerovantTheme = compositionLocalOf { AerovantPremiumTheme.MIDNIGHT_PRO }
val LocalAerovantThemeSpec = compositionLocalOf { AerovantThemeCatalog.defaultTheme }
val LocalAerovantThemeTokens = compositionLocalOf { AerovantPremiumTheme.MIDNIGHT_PRO.darkTokens }

/**
 * Computes an accessible foreground ink color for any background accent color.
 */
fun accessibleOnColor(bg: Color): Color =
    if (bg.luminance() > 0.44f) Color(0xFF090D16) else Color(0xFFFFFFFF)

/**
 * Converts a [ThemePaletteTokens] bundle into a full Material 3 [ColorScheme].
 */
fun ThemePaletteTokens.toMaterialColorScheme(): ColorScheme {
    val onPrimaryColor = accessibleOnColor(primary)
    val onSecondaryColor = accessibleOnColor(secondary)
    val onTertiaryColor = accessibleOnColor(accent)

    return if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimaryColor,
            primaryContainer = surface,
            onPrimaryContainer = accentLight,
            secondary = secondary,
            onSecondary = onSecondaryColor,
            secondaryContainer = surface,
            onSecondaryContainer = textPrimary,
            tertiary = accent,
            onTertiary = onTertiaryColor,
            tertiaryContainer = card,
            onTertiaryContainer = accentLight,
            background = background,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = surface,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = surface,
            error = AerovantRose,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimaryColor,
            primaryContainer = surface,
            onPrimaryContainer = primaryDark,
            secondary = secondary,
            onSecondary = onSecondaryColor,
            secondaryContainer = surface,
            onSecondaryContainer = secondaryDark,
            tertiary = accent,
            onTertiary = onTertiaryColor,
            tertiaryContainer = surface,
            onTertiaryContainer = textPrimary,
            background = background,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = surface,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = border,
            error = AerovantRose,
            onError = Color.White
        )
    }
}

@Composable
fun AerovantTheme(
    selectedThemeSpec: AerovantThemeSpec? = null,
    selectedTheme: AerovantPremiumTheme = AerovantPremiumTheme.MIDNIGHT_PRO,
    appearanceMode: AerovantThemeAppearanceMode = AerovantThemeAppearanceMode.AUTO,
    darkTheme: Boolean = true,
    themeMode: AppThemeMode? = null,
    aestheticMode: AestheticMode = AestheticMode.DARK_CYBER,
    accentColorId: String = "electric_blue",
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val effectiveMode = when {
        appearanceMode != AerovantThemeAppearanceMode.AUTO -> appearanceMode
        themeMode == AppThemeMode.DARK -> AerovantThemeAppearanceMode.DARK
        themeMode == AppThemeMode.LIGHT -> AerovantThemeAppearanceMode.LIGHT
        themeMode == AppThemeMode.SYSTEM -> AerovantThemeAppearanceMode.SYSTEM
        else -> AerovantThemeAppearanceMode.AUTO
    }

    val resolvedSpec = selectedThemeSpec ?: AerovantThemeCatalog.findById(selectedTheme.id)
    val targetTokens = resolvedSpec.resolveTokens(
        appearanceMode = effectiveMode,
        isSystemDark = isSystemDark
    )

    val animSpec = tween<Color>(durationMillis = 360)
    val animatedBg = animateColorAsState(targetTokens.background, animSpec, label = "theme_bg").value
    val animatedCard = animateColorAsState(targetTokens.card, animSpec, label = "theme_card").value
    val animatedSurface = animateColorAsState(targetTokens.surface, animSpec, label = "theme_surface").value
    val animatedBorder = animateColorAsState(targetTokens.border, animSpec, label = "theme_border").value
    val animatedPrimary = animateColorAsState(targetTokens.primary, animSpec, label = "theme_primary").value
    val animatedPrimaryDark = animateColorAsState(targetTokens.primaryDark, animSpec, label = "theme_primary_dark").value
    val animatedSecondary = animateColorAsState(targetTokens.secondary, animSpec, label = "theme_secondary").value
    val animatedSecondaryDark = animateColorAsState(targetTokens.secondaryDark, animSpec, label = "theme_secondary_dark").value
    val animatedAccent = animateColorAsState(targetTokens.accent, animSpec, label = "theme_accent").value
    val animatedAccentLight = animateColorAsState(targetTokens.accentLight, animSpec, label = "theme_accent_light").value
    val animatedTextPrimary = animateColorAsState(targetTokens.textPrimary, animSpec, label = "theme_text_primary").value
    val animatedTextSecondary = animateColorAsState(targetTokens.textSecondary, animSpec, label = "theme_text_secondary").value
    val animatedTextMuted = animateColorAsState(targetTokens.textMuted, animSpec, label = "theme_text_muted").value

    val animatedTokens = targetTokens.copy(
        background = animatedBg,
        card = animatedCard,
        surface = animatedSurface,
        border = animatedBorder,
        primary = animatedPrimary,
        primaryDark = animatedPrimaryDark,
        secondary = animatedSecondary,
        secondaryDark = animatedSecondaryDark,
        accent = animatedAccent,
        accentLight = animatedAccentLight,
        textPrimary = animatedTextPrimary,
        textSecondary = animatedTextSecondary,
        textMuted = animatedTextMuted
    )

    // Synchronize reactive global palette tokens during composition so every screen transitions smoothly
    AerovantDynamicPalette.applyTokens(animatedTokens)

    val colorScheme = animatedTokens.toMaterialColorScheme()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = animatedBg.toArgb()
                window.navigationBarColor = animatedBg.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !targetTokens.isDark
                controller.isAppearanceLightNavigationBars = !targetTokens.isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalAerovantTheme provides AerovantPremiumTheme.fromId(resolvedSpec.id),
        LocalAerovantThemeSpec provides resolvedSpec,
        LocalAerovantThemeTokens provides animatedTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AerovantTypography,
            content = content
        )
    }
}
