package com.example.ui.theme

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.model.AerovantPremiumTheme
import com.example.model.ThemePaletteTokens
import com.example.model.ThemeSurfaceStyle

/**
 * Reactive palette backing AEROVANT AI Tools' 10 Premium Themes across every screen,
 * dialog, and Canvas chart. Updated smoothly via animated colors inside [AerovantTheme].
 * Note: The Theme Store Live Preview uses explicit local [ThemePaletteTokens] and never
 * mutates [AerovantDynamicPalette] until the user explicitly confirms "Apply Theme".
 */
@Stable
object AerovantDynamicPalette {
    private val defaultTokens = AerovantPremiumTheme.MIDNIGHT_PRO.darkTokens

    var background by mutableStateOf(defaultTokens.background)
    var card by mutableStateOf(defaultTokens.card)
    var surface by mutableStateOf(defaultTokens.surface)
    var border by mutableStateOf(defaultTokens.border)

    var primary by mutableStateOf(defaultTokens.primary)
    var primaryDark by mutableStateOf(defaultTokens.primaryDark)
    var secondary by mutableStateOf(defaultTokens.secondary)
    var secondaryDark by mutableStateOf(defaultTokens.secondaryDark)
    var accent by mutableStateOf(defaultTokens.accent)
    var accentLight by mutableStateOf(defaultTokens.accentLight)

    var textPrimary by mutableStateOf(defaultTokens.textPrimary)
    var textSecondary by mutableStateOf(defaultTokens.textSecondary)
    var textMuted by mutableStateOf(defaultTokens.textMuted)

    var heroGradient by mutableStateOf(defaultTokens.heroGradient)
    var borderGradient by mutableStateOf(defaultTokens.borderGradient)
    var surfaceStyle by mutableStateOf(defaultTokens.surfaceStyle)
    var cardCornerDp by mutableIntStateOf(defaultTokens.cardCornerDp)
    var isDark by mutableStateOf(defaultTokens.isDark)

    fun applyTokens(tokens: ThemePaletteTokens) {
        background = tokens.background
        card = tokens.card
        surface = tokens.surface
        border = tokens.border
        primary = tokens.primary
        primaryDark = tokens.primaryDark
        secondary = tokens.secondary
        secondaryDark = tokens.secondaryDark
        accent = tokens.accent
        accentLight = tokens.accentLight
        textPrimary = tokens.textPrimary
        textSecondary = tokens.textSecondary
        textMuted = tokens.textMuted
        heroGradient = tokens.heroGradient
        borderGradient = tokens.borderGradient
        surfaceStyle = tokens.surfaceStyle
        cardCornerDp = tokens.cardCornerDp
        isDark = tokens.isDark
    }
}

// Reactive Theme Tokens (automatically adapt to all 10 AEROVANT Premium Themes)
val AerovantDeepNavy: Color get() = AerovantDynamicPalette.background
val AerovantNavyCard: Color get() = AerovantDynamicPalette.card
val AerovantNavySurface: Color get() = AerovantDynamicPalette.surface
val AerovantNavyBorder: Color get() = AerovantDynamicPalette.border

val AerovantElectricBlue: Color get() = AerovantDynamicPalette.primary
val AerovantElectricBlueDark: Color get() = AerovantDynamicPalette.primaryDark
val AerovantViolet: Color get() = AerovantDynamicPalette.secondary
val AerovantVioletDark: Color get() = AerovantDynamicPalette.secondaryDark
val AerovantCyan: Color get() = AerovantDynamicPalette.accent
val AerovantCyanLight: Color get() = AerovantDynamicPalette.accentLight

val AerovantTextPrimary: Color get() = AerovantDynamicPalette.textPrimary
val AerovantTextSecondary: Color get() = AerovantDynamicPalette.textSecondary
val AerovantTextMuted: Color get() = AerovantDynamicPalette.textMuted

// Semantic Status Colors (consistent across all themes for clear visual feedback)
val AerovantEmerald = Color(0xFF10B981)
val AerovantAmber = Color(0xFFF59E0B)
val AerovantRose = Color(0xFFF43F5E)

// Static Light Reference Constants
val AerovantLightBg = Color(0xFFF8FAFC)
val AerovantLightCard = Color(0xFFFFFFFF)
val AerovantLightBorder = Color(0xFFE2E8F0)
val AerovantLightTextPrimary = Color(0xFF0F172A)
val AerovantLightTextSecondary = Color(0xFF475569)
