package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CustomThemePreset
import com.example.model.ThemeNavStyle
import com.example.model.ThemeSurfaceStyle
import com.example.model.ThemeTypographyStyle
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantNavyCard
import com.example.ui.theme.AerovantNavySurface
import com.example.ui.theme.AerovantTextMuted
import com.example.ui.theme.AerovantTextPrimary

private val STUDIO_COLOR_PALETTE: List<Pair<String, Long>> = listOf(
    "Electric Blue" to 0xFF3B82F6,
    "Cyan Glow" to 0xFF06B6D4,
    "Royal Violet" to 0xFF8B5CF6,
    "Luxury Gold" to 0xFFD4AF37,
    "Emerald" to 0xFF10B981,
    "Rose Neon" to 0xFFEC4899,
    "Crimson" to 0xFFEF4444,
    "Sunset Orange" to 0xFFF97316,
    "Lime Volt" to 0xFF84CC16,
    "Deep Navy" to 0xFF070B19,
    "Obsidian" to 0xFF09090D,
    "Pearl White" to 0xFFF8FAFC
)

/**
 * Ultra & Ultra Pro (plus Owner Master) Custom Theme Studio Dialog.
 * Supports custom colors, backgrounds, card radius, surface styles, navigation styles,
 * typography styles, live preview, and saving multiple presets to Firestore.
 */
@Composable
fun CustomThemeStudioDialog(
    savedPresets: List<CustomThemePreset>,
    onSavePreset: (CustomThemePreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onApplySavedPreset: (CustomThemePreset) -> Unit,
    onDismiss: () -> Unit
) {
    var editingId by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("My Studio Theme") }
    var primaryHex by remember { mutableLongStateOf(0xFF3B82F6) }
    var secondaryHex by remember { mutableLongStateOf(0xFF8B5CF6) }
    var accentHex by remember { mutableLongStateOf(0xFF06B6D4) }
    var backgroundHex by remember { mutableLongStateOf(0xFF070B19) }
    var cardHex by remember { mutableLongStateOf(0xFF0F172E) }
    var isDark by remember { mutableStateOf(true) }
    var cornerDp by remember { mutableFloatStateOf(18f) }
    var surfaceStyle by remember { mutableStateOf(ThemeSurfaceStyle.GLASSMORPHISM) }
    var navStyle by remember { mutableStateOf(ThemeNavStyle.PILL_GLOW) }
    var typoStyle by remember { mutableStateOf(ThemeTypographyStyle.FUTURISTIC) }

    val draftPreset = CustomThemePreset(
        id = editingId,
        name = name.ifBlank { "My Studio Theme" },
        primaryHex = primaryHex,
        secondaryHex = secondaryHex,
        accentHex = accentHex,
        backgroundHex = backgroundHex,
        cardHex = cardHex,
        isDark = isDark,
        cardCornerDp = cornerDp.toInt(),
        surfaceStyleId = surfaceStyle.name,
        navStyleId = navStyle.id,
        typographyStyleId = typoStyle.id
    )
    val previewSpec = remember(draftPreset) { draftPreset.toThemeSpec() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 20.dp)
                .testTag("custom_theme_studio_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = AerovantNavyCard,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = AerovantElectricBlue)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "Ultra Custom Theme Studio",
                                color = AerovantTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                "Exclusive to Ultra, Ultra Pro & Owner Master",
                                color = AerovantTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = AerovantTextMuted)
                    }
                }

                // Live Preview Banner
                val previewTokens = previewSpec.resolveTokens()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(previewTokens.cardCornerDp.dp))
                        .background(Brush.linearGradient(previewTokens.heroGradient))
                        .border(1.5.dp, previewTokens.accent, RoundedCornerShape(previewTokens.cardCornerDp.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = draftPreset.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${surfaceStyle.name.replace('_', ' ')} • ${navStyle.label} • ${typoStyle.label} • ${cornerDp.toInt()}dp",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            previewTokens.swatches.forEach { sw ->
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(sw)
                                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("Theme Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_theme_name_input")
                )

                ColorSwatchPickerRow("Primary Color", primaryHex) { primaryHex = it }
                ColorSwatchPickerRow("Secondary Gradient", secondaryHex) { secondaryHex = it }
                ColorSwatchPickerRow("Accent Highlight", accentHex) { accentHex = it }
                ColorSwatchPickerRow("Background Base", backgroundHex) {
                    backgroundHex = it
                    cardHex = if (it == 0xFFF8FAFC) 0xFFFFFFFF else 0xFF121A2F
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Dark Mode Variant", color = AerovantTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = isDark,
                        onCheckedChange = {
                            isDark = it
                            backgroundHex = if (it) 0xFF070B19 else 0xFFF8FAFC
                            cardHex = if (it) 0xFF0F172E else 0xFFFFFFFF
                        }
                    )
                }

                Column {
                    Text("Card Corner Radius: ${cornerDp.toInt()}dp", color = AerovantTextPrimary, fontSize = 12.sp)
                    Slider(
                        value = cornerDp,
                        onValueChange = { cornerDp = it },
                        valueRange = 8f..28f
                    )
                }

                Text("Surface & Card Style", color = AerovantTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeSurfaceStyle.entries.forEach { st ->
                        FilterChip(
                            selected = surfaceStyle == st,
                            onClick = { surfaceStyle = st },
                            label = { Text(st.name.replace('_', ' '), fontSize = 11.sp) }
                        )
                    }
                }

                Text("Navigation Bar Style", color = AerovantTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeNavStyle.entries.forEach { ns ->
                        FilterChip(
                            selected = navStyle == ns,
                            onClick = { navStyle = ns },
                            label = { Text(ns.label, fontSize = 11.sp) }
                        )
                    }
                }

                Text("Typography Style", color = AerovantTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeTypographyStyle.entries.forEach { ts ->
                        FilterChip(
                            selected = typoStyle == ts,
                            onClick = { typoStyle = ts },
                            label = { Text(ts.label, fontSize = 11.sp) }
                        )
                    }
                }

                Button(
                    onClick = { onSavePreset(draftPreset) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_custom_theme_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save & Apply Custom Theme", fontWeight = FontWeight.Bold)
                }

                if (savedPresets.isNotEmpty()) {
                    Text(
                        "Saved Account Presets (${savedPresets.size})",
                        color = AerovantTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    savedPresets.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AerovantNavySurface)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        editingId = preset.id
                                        name = preset.name
                                        primaryHex = preset.primaryHex
                                        secondaryHex = preset.secondaryHex
                                        accentHex = preset.accentHex
                                        backgroundHex = preset.backgroundHex
                                        cardHex = preset.cardHex
                                        isDark = preset.isDark
                                        cornerDp = preset.cardCornerDp.toFloat()
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.primaryHex))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(preset.name, color = AerovantTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        if (preset.isDark) "Dark • ${preset.cardCornerDp}dp" else "Light • ${preset.cardCornerDp}dp",
                                        color = AerovantTextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onApplySavedPreset(preset) }) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = "Apply", tint = Color(preset.accentHex))
                                }
                                IconButton(onClick = { onDeletePreset(preset.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchPickerRow(
    label: String,
    selectedHex: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = AerovantTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            STUDIO_COLOR_PALETTE.forEach { (swatchName, hex) ->
                val isSelected = selectedHex == hex
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                        .testTag("studio_swatch_${swatchName.lowercase().replace(' ', '_')}")
                )
            }
        }
    }
}
