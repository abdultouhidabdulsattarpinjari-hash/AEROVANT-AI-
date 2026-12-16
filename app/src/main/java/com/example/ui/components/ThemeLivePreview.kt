package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AerovantPremiumTheme
import com.example.model.AerovantThemeSpec
import com.example.model.ThemePaletteTokens
import com.example.model.ThemeSurfaceStyle
import com.example.ui.theme.accessibleOnColor
import com.example.ui.theme.toMaterialColorScheme

/**
 * Isolated, interactive Live Preview of the complete AEROVANT interface rendered strictly
 * with [previewTokens]. Selecting or interacting here never modifies the live app theme
 * until the user explicitly taps "Apply Theme".
 */
@Composable
fun ThemeLivePreviewPanel(
    previewTheme: AerovantPremiumTheme,
    previewTokens: ThemePaletteTokens,
    isApplied: Boolean,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    ThemeLivePreviewPanel(
        displayName = previewTheme.displayName,
        description = previewTheme.description,
        previewTokens = previewTokens,
        isApplied = isApplied,
        isUnlocked = isUnlocked,
        modifier = modifier
    )
}

@Composable
fun ThemeLivePreviewPanel(
    previewSpec: AerovantThemeSpec,
    previewTokens: ThemePaletteTokens,
    isApplied: Boolean,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    ThemeLivePreviewPanel(
        displayName = previewSpec.displayName,
        description = "${previewSpec.collection.displayName} • ${previewSpec.description}",
        previewTokens = previewTokens,
        isApplied = isApplied,
        isUnlocked = isUnlocked,
        modifier = modifier
    )
}

@Composable
private fun ThemeLivePreviewPanel(
    displayName: String,
    description: String,
    previewTokens: ThemePaletteTokens,
    isApplied: Boolean,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier
) {
    var samplePrompt by remember { mutableStateOf("") }
    var activeNavIndex by remember { mutableIntStateOf(0) }
    val corner = previewTokens.cardCornerDp.dp
    val heroTextColor = if (
        previewTokens.surfaceStyle == ThemeSurfaceStyle.PLATINUM_LIGHT && !previewTokens.isDark ||
        previewTokens.surfaceStyle == ThemeSurfaceStyle.PASTEL_SOFT && !previewTokens.isDark ||
        previewTokens.surfaceStyle == ThemeSurfaceStyle.HOLOGRAPHIC_PRISM && !previewTokens.isDark
    ) {
        previewTokens.textPrimary
    } else {
        Color.White
    }

    MaterialTheme(colorScheme = previewTokens.toMaterialColorScheme()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .testTag("theme_live_preview")
                .shadow(
                    elevation = if (previewTokens.isDark) 14.dp else 8.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = previewTokens.primary.copy(alpha = 0.25f),
                    spotColor = previewTokens.accent.copy(alpha = 0.25f)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(previewTokens.background)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(previewTokens.borderGradient),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            // Live Preview Meta Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                previewTokens.surface.copy(alpha = 0.95f),
                                previewTokens.card.copy(alpha = 0.95f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Live preview mode",
                        tint = previewTokens.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LIVE PREVIEW • ${displayName.uppercase()}",
                        color = previewTokens.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        isApplied -> previewTokens.primary.copy(alpha = 0.2f)
                        isUnlocked -> previewTokens.accent.copy(alpha = 0.2f)
                        else -> previewTokens.secondary.copy(alpha = 0.22f)
                    }
                ) {
                    Text(
                        text = when {
                            isApplied -> "ACTIVE"
                            isUnlocked -> "PREVIEW ONLY"
                            else -> "LOCKED PREVIEW"
                        },
                        color = when {
                            isApplied -> previewTokens.primary
                            isUnlocked -> previewTokens.accent
                            else -> previewTokens.secondary
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Simulated App Interior
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Preview App Header + Credits Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(previewTokens.heroGradient)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = heroTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AEROVANT AI",
                                color = previewTokens.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = description,
                                color = previewTokens.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = previewTokens.surface,
                        border = BorderStroke(1.dp, previewTokens.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = previewTokens.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "1,250 cr",
                                color = previewTokens.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 2. Preview Dashboard Hero Banner (styled distinctively per theme surface style)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(corner))
                        .background(Brush.linearGradient(previewTokens.heroGradient))
                        .border(
                            width = if (previewTokens.surfaceStyle == ThemeSurfaceStyle.GLASSMORPHISM ||
                                previewTokens.surfaceStyle == ThemeSurfaceStyle.HOLOGRAPHIC_PRISM ||
                                previewTokens.surfaceStyle == ThemeSurfaceStyle.METALLIC_GOLD
                            ) 1.5.dp else 1.dp,
                            brush = Brush.horizontalGradient(previewTokens.borderGradient),
                            shape = RoundedCornerShape(corner)
                        )
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "DASHBOARD WORKSPACE",
                            color = heroTextColor.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "100+ AI Tools Ready to Create",
                            color = heroTextColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Button(
                                onClick = { activeNavIndex = 1 },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = previewTokens.primary,
                                    contentColor = accessibleOnColor(previewTokens.primary)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Launch AI", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { activeNavIndex = 3 },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, heroTextColor.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = heroTextColor),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Open Chat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 3. Preview Feature Cards Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreviewMiniToolCard(
                        title = "AI Chat",
                        subtitle = "Fast Reasoning",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        accent = previewTokens.primary,
                        tokens = previewTokens,
                        modifier = Modifier.weight(1f)
                    )
                    PreviewMiniToolCard(
                        title = "Code Studio",
                        subtitle = "Debug & Build",
                        icon = Icons.Default.Code,
                        accent = previewTokens.secondary,
                        tokens = previewTokens,
                        modifier = Modifier.weight(1f)
                    )
                    PreviewMiniToolCard(
                        title = "Student Zone",
                        subtitle = "Notes & Quiz",
                        icon = Icons.Default.School,
                        accent = previewTokens.accent,
                        tokens = previewTokens,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 4. Preview Interactive Input Field + Send Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = samplePrompt,
                        onValueChange = { samplePrompt = it },
                        placeholder = {
                            Text(
                                text = "Preview input in $displayName...",
                                color = previewTokens.textMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = previewTokens.primary,
                            unfocusedBorderColor = previewTokens.border,
                            focusedContainerColor = previewTokens.surface,
                            unfocusedContainerColor = previewTokens.card,
                            focusedTextColor = previewTokens.textPrimary,
                            unfocusedTextColor = previewTokens.textPrimary,
                            cursorColor = previewTokens.accent
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(previewTokens.borderGradient))
                            .clickable { samplePrompt = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Preview send prompt",
                            tint = accessibleOnColor(previewTokens.primary),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 5. Preview Bottom Navigation Bar
                val navItems = listOf(
                    "Home" to Icons.Default.Home,
                    "Tools" to Icons.Default.Build,
                    "Favs" to Icons.Default.Favorite,
                    "Chat" to Icons.AutoMirrored.Filled.Chat,
                    "Profile" to Icons.Default.Person
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = previewTokens.card,
                    border = BorderStroke(1.dp, previewTokens.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navItems.forEachIndexed { idx, (label, icon) ->
                            val isSelected = activeNavIndex == idx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) previewTokens.primary.copy(alpha = 0.16f)
                                        else Color.Transparent
                                    )
                                    .clickable { activeNavIndex = idx }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) previewTokens.primary else previewTokens.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    color = if (isSelected) previewTokens.primary else previewTokens.textMuted,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // 6. Preview Theme Palette Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Palette:",
                            color = previewTokens.textMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        previewTokens.swatches.forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, previewTokens.border, CircleShape)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = previewTokens.textMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (previewTokens.isDark) "Dark Aesthetic" else "Light Aesthetic",
                            color = previewTokens.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMiniToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tokens: ThemePaletteTokens,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape((tokens.cardCornerDp - 4).coerceAtLeast(10).dp)
    val cardBg = if (tokens.surfaceStyle == ThemeSurfaceStyle.GLASSMORPHISM) {
        tokens.surface.copy(alpha = 0.72f)
    } else {
        tokens.card
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(cardBg)
            .border(1.dp, tokens.border, shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = title,
            color = tokens.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = tokens.textSecondary,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
