package com.example.videoeditor

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UserWallet
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet

@Composable
fun EffectsAndVfxStudioPanel(
    project: VideoProject,
    viewModel: VideoEditorViewModel
) {
    val colorScheme = MaterialTheme.colorScheme
    var subTab by remember { mutableStateOf("Effects") }
    var showAllEffects by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Effects", "VFX", "Filters", "Adjust").forEach { tab ->
                val selected = subTab == tab
                Surface(
                    onClick = { subTab = tab },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) AerovantViolet.copy(alpha = 0.25f) else colorScheme.surfaceVariant,
                    border = if (selected) BorderStroke(1.dp, AerovantViolet) else null,
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(tab, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (selected) AerovantCyan else colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (subTab == "Effects" || subTab == "VFX") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("2D VFX Effects (Canvas & Filters)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                Text(
                    text = if (showAllEffects) "Show Top 5" else "See All (${VfxEffectPreset.entries.size}) >",
                    fontSize = 11.sp,
                    color = AerovantCyan,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showAllEffects = !showAllEffects }.padding(6.dp)
                )
            }
            val list = if (showAllEffects) VfxEffectPreset.entries else VfxEffectPreset.entries.filter { it.isPrimaryCard || it == VfxEffectPreset.NONE }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.name }) { preset ->
                    val selected = project.activeVfx == preset
                    val grad = when (preset) {
                        VfxEffectPreset.FIRE -> listOf(Color(0xFFEA580C), Color(0xFFFACC15))
                        VfxEffectPreset.SMOKE -> listOf(Color(0xFF475569), Color(0xFF94A3B8))
                        VfxEffectPreset.NEON -> listOf(AerovantCyan, AerovantViolet)
                        VfxEffectPreset.SNOW -> listOf(Color(0xFF38BDF8), Color(0xFFE0F2FE))
                        VfxEffectPreset.RAIN -> listOf(Color(0xFF1D4ED8), Color(0xFF0EA5E9))
                        else -> listOf(AerovantElectricBlue, AerovantViolet)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { viewModel.applyVfxPreset(preset) }.testTag("vfx_preset_${preset.name}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(grad))
                                .border(if (selected) 2.5.dp else 1.dp, if (selected) AerovantCyan else Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(preset.displayName.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(preset.displayName, fontSize = 11.sp, color = if (selected) AerovantCyan else colorScheme.onSurfaceVariant, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }

        if (subTab == "Effects" || subTab == "Filters" || subTab == "Adjust") {
            Text("Color Grading & Chroma Key", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ColorWheelStatTile("Shadows", project.colorGrade.shadows, listOf(AerovantViolet, AerovantCyan)) {
                    viewModel.updateColorGrade { g -> g.copy(shadows = if (g.shadows > 0.2f) -0.25f else g.shadows + 0.15f) }
                }
                ColorWheelStatTile("Midtones", project.colorGrade.midtones, listOf(AerovantEmerald, AerovantAmber)) {
                    viewModel.updateColorGrade { g -> g.copy(midtones = if (g.midtones > 0.2f) -0.2f else g.midtones + 0.15f) }
                }
                ColorWheelStatTile("Highlights", project.colorGrade.highlights, listOf(AerovantCyan, AerovantRose)) {
                    viewModel.updateColorGrade { g -> g.copy(highlights = if (g.highlights > 0.2f) -0.2f else g.highlights + 0.15f) }
                }
                ColorWheelStatTile("Contrast", project.colorGrade.contrast - 1f, listOf(Color.White, AerovantViolet)) {
                    viewModel.updateColorGrade { g -> g.copy(contrast = if (g.contrast > 1.3f) 0.9f else g.contrast + 0.15f) }
                }
            }

            if (subTab == "Adjust" || subTab == "Filters") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Saturation (${String.format("%.2f", project.colorGrade.saturation)}x)", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    Slider(
                        value = project.colorGrade.saturation,
                        onValueChange = { v -> viewModel.updateColorGrade { it.copy(saturation = v) } },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(thumbColor = AerovantCyan, activeTrackColor = AerovantCyan)
                    )
                    Text("Brightness (${String.format("%.2f", project.colorGrade.brightness)})", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    Slider(
                        value = project.colorGrade.brightness,
                        onValueChange = { v -> viewModel.updateColorGrade { it.copy(brightness = v) } },
                        valueRange = -0.6f..0.6f,
                        colors = SliderDefaults.colors(thumbColor = AerovantViolet, activeTrackColor = AerovantViolet)
                    )
                    Text("Film Vignette (${(project.colorGrade.vignette * 100).toInt()}%)", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                    Slider(
                        value = project.colorGrade.vignette,
                        onValueChange = { v -> viewModel.updateColorGrade { it.copy(vignette = v) } },
                        valueRange = 0f..0.9f,
                        colors = SliderDefaults.colors(thumbColor = AerovantAmber, activeTrackColor = AerovantAmber)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Green Screen / Chroma Key Overlay", fontSize = 12.sp, color = colorScheme.onSurface)
                        Switch(
                            checked = project.colorGrade.chromaKeyEnabled,
                            onCheckedChange = { enabled -> viewModel.updateColorGrade { it.copy(chromaKeyEnabled = enabled) } }
                        )
                    }
                }
            }
        }

        Text("Transitions", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TransitionPreset.entries, key = { it.name }) { tr ->
                val selected = project.activeTransition == tr
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.applyTransitionPreset(tr) },
                    label = { Text(tr.displayName, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AerovantElectricBlue,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}

@Composable
private fun ColorWheelStatTile(
    label: String,
    value: Float,
    colors: List<Color>,
    onTap: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onTap).padding(4.dp)
    ) {
        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(52.dp)) {
                drawArc(
                    brush = Brush.sweepGradient(colors),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(String.format("%.1f", value), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
    }
}

@Composable
fun CreatorAndAudioStudioPanel(
    project: VideoProject,
    userWallet: UserWallet?,
    aiOutput: String,
    aiBusy: Boolean,
    viewModel: VideoEditorViewModel
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var subtitleDraft by remember { mutableStateOf("") }
    var captionsEnabled by remember { mutableStateOf(true) }

    val srtImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                val count = viewModel.importSrtText(text)
                Toast.makeText(context, "Imported $count SRT captions", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Failed to read .srt file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val srtExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportSrtText().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                Toast.makeText(context, "Saved SRT subtitle file!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Audio Waveform & Mix", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(modifier = Modifier.fillMaxWidth().height(44.dp)) {
                    val bars = 38
                    val step = size.width / bars
                    for (i in 0 until bars) {
                        val amp = (0.25f + 0.7f * kotlin.math.abs(kotlin.math.sin(i * 0.55f))) * project.audioSettings.masterVolume
                        val barH = size.height * amp
                        drawLine(
                            color = if (i % 3 == 0) AerovantCyan else AerovantViolet,
                            start = Offset(i * step + step / 2f, (size.height - barH) / 2f),
                            end = Offset(i * step + step / 2f, (size.height + barH) / 2f),
                            strokeWidth = (step * 0.55f).coerceAtLeast(3f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                Text("Master Volume ${(project.audioSettings.masterVolume * 100).toInt()}% • Music ${(project.audioSettings.musicVolume * 100).toInt()}%", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                Slider(
                    value = project.audioSettings.masterVolume,
                    onValueChange = { v -> viewModel.updateAudioSettings { it.copy(masterVolume = v) } },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = AerovantCyan, activeTrackColor = AerovantCyan)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Voice Auto-Ducking", fontSize = 12.sp, color = colorScheme.onSurface)
                    Switch(
                        checked = project.audioSettings.duckingEnabled,
                        onCheckedChange = { d -> viewModel.updateAudioSettings { it.copy(duckingEnabled = d) } }
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Captions & SRT Subtitles (${project.subtitles.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
            Switch(checked = captionsEnabled, onCheckedChange = { captionsEnabled = it })
        }

        if (captionsEnabled) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = subtitleDraft,
                    onValueChange = { subtitleDraft = it },
                    placeholder = { Text("Create amazing content...", fontSize = 12.sp) },
                    modifier = Modifier.weight(1f).testTag("video_subtitle_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AerovantCyan)
                )
                Button(
                    onClick = {
                        viewModel.addSubtitleCue(subtitleDraft)
                        subtitleDraft = ""
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Subtitles, contentDescription = "Add caption cue", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { srtImportLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import .SRT", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { srtExportLauncher.launch("${project.title.replace(" ", "_")}.srt") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export .SRT", fontSize = 12.sp)
                }
            }
        }

        Text("YouTube & AI Video Tools (2 Cr)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val prompts = listOf(
                "Auto Captions" to "Generate 5 short timestamped caption lines + catchy intro hook.",
                "Script & Hooks" to "Write a crisp 30-second YouTube/Reels script with 3 hook options.",
                "Title & SEO Tags" to "Generate 5 high-CTR YouTube titles, description & 15 hashtags.",
                "Thumbnail Copy" to "Give 5 bold 2-4 word YouTube thumbnail text ideas."
            )
            items(prompts) { (label, prompt) ->
                OutlinedButton(
                    onClick = { viewModel.runAiCreatorTool(prompt, userWallet) },
                    enabled = !aiBusy,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AerovantCyan, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(label, fontSize = 12.sp)
                }
            }
        }

        if (aiOutput.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, AerovantCyan.copy(alpha = 0.45f))
            ) {
                Text(aiOutput, fontSize = 12.sp, color = colorScheme.onSurface, lineHeight = 18.sp, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
fun ExportVideoStudioPanel(
    project: VideoProject,
    userWallet: UserWallet?,
    hasOwnerMasterAccess: Boolean,
    exportConfig: ExportConfig,
    exportState: VideoExportUiState,
    hardwareCap: HardwareVideoCapability,
    viewModel: VideoEditorViewModel,
    onUpgradePlan: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val canRemoveWatermark = VideoEditorViewModel.canRemoveWatermark(userWallet, hasOwnerMasterAccess)
    val estBytes = VideoEditorMediaEngine.estimateOutputBytes(project.totalDurationMs(), exportConfig)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Export Settings", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colorScheme.onSurface)
            Text("Est: ${VideoEditorMediaEngine.formatReadableSize(estBytes)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AerovantCyan)
        }
        Text(
            text = "Device Encoder: ${hardwareCap.codecSummary}",
            fontSize = 11.sp,
            color = colorScheme.onSurfaceVariant
        )

        Text("Resolution", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ExportResolution.entries, key = { it.name }) { res ->
                val unsupported = (res == ExportResolution.K2 && !hardwareCap.supports2K) ||
                    (res == ExportResolution.K4 && !hardwareCap.supports4K)
                val selected = exportConfig.resolution == res
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (unsupported) {
                            Toast.makeText(context, "${res.label} not supported by device encoder; capped safely at 1080P.", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.updateExportConfig(userWallet, hasOwnerMasterAccess, { it.copy(resolution = res) }, onUpgradePlan)
                        }
                    },
                    label = { Text(if (unsupported) "${res.label} (N/A)" else res.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AerovantElectricBlue,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Text("Frame Rate (FPS)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(24, 30, 60).forEach { fps ->
                val selected = exportConfig.fps == fps
                FilterChip(
                    selected = selected,
                    onClick = {
                        viewModel.updateExportConfig(userWallet, hasOwnerMasterAccess, { it.copy(fps = fps) }, onUpgradePlan)
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("$fps FPS", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AerovantViolet,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Text("Bitrate", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportBitrateTier.entries.forEach { tier ->
                val selected = exportConfig.bitrateTier == tier
                FilterChip(
                    selected = selected,
                    onClick = {
                        viewModel.updateExportConfig(userWallet, hasOwnerMasterAccess, { it.copy(bitrateTier = tier) }, onUpgradePlan)
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text(tier.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AerovantElectricBlue,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Text("Aspect Ratio", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AspectRatioPreset.entries.forEach { ratio ->
                val selected = exportConfig.aspectRatio == ratio
                FilterChip(
                    selected = selected,
                    onClick = {
                        viewModel.setAspectRatio(ratio)
                        viewModel.updateExportConfig(userWallet, hasOwnerMasterAccess, { it.copy(aspectRatio = ratio) }, onUpgradePlan)
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text(ratio.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AerovantCyan,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, if (canRemoveWatermark) AerovantEmerald.copy(alpha = 0.45f) else AerovantAmber.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Diamond, contentDescription = "Pro watermark removal", tint = AerovantAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Remove Watermark", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                        Text(
                            text = if (canRemoveWatermark) "Unlocked for your Pro/Owner plan" else "Free tier includes 'Aerovant AI' watermark",
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = canRemoveWatermark && exportConfig.removeWatermarkRequested,
                    onCheckedChange = { checked ->
                        viewModel.updateExportConfig(
                            wallet = userWallet,
                            hasOwnerMasterAccess = hasOwnerMasterAccess,
                            transform = { it.copy(removeWatermarkRequested = checked) },
                            onRequiresProForWatermark = onUpgradePlan
                        )
                    },
                    modifier = Modifier.testTag("video_export_remove_watermark_switch")
                )
            }
        }

        when (exportState) {
            is VideoExportUiState.Exporting -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(exportState.statusMessage, fontSize = 12.sp, color = AerovantCyan, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(
                        progress = { exportState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = AerovantCyan,
                        trackColor = colorScheme.surfaceVariant
                    )
                    OutlinedButton(
                        onClick = { viewModel.cancelExport() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, tint = AerovantRose, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cancel Export", color = AerovantRose)
                    }
                }
            }

            is VideoExportUiState.Completed -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AerovantEmerald.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AerovantEmerald)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Saved to Movies/AerovantEditor (${VideoEditorMediaEngine.formatReadableSize(exportState.record.sizeBytes)})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = colorScheme.onSurface
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, Uri.parse(exportState.record.outputUriString))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Exported Video"))
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AerovantEmerald)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share MP4", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { viewModel.resetExportState() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit Again", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            is VideoExportUiState.Failed -> {
                Text("Export Error: ${exportState.error}", fontSize = 12.sp, color = AerovantRose)
                Button(
                    onClick = { viewModel.startExport(userWallet, hasOwnerMasterAccess) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("video_export_start_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) { Text("Retry Export", color = Color.White, fontWeight = FontWeight.Bold) }
            }

            VideoExportUiState.Idle -> {
                Button(
                    onClick = { viewModel.startExport(userWallet, hasOwnerMasterAccess) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("video_export_start_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Text(
                        text = "Export ${exportConfig.resolution.label} MP4",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
