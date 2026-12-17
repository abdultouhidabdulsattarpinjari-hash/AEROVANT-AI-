package com.example.videoeditor

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.vector.ImageVector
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
fun VideoEditorStudioScreen(
    userWallet: UserWallet?,
    hasOwnerMasterAccess: Boolean,
    viewModel: VideoEditorViewModel,
    initialTab: EditorWorkspaceTab = EditorWorkspaceTab.TIMELINE,
    onUpgradePlan: () -> Unit,
    onExitStudio: () -> Unit
) {
    BackHandler { onExitStudio() }

    val colorScheme = MaterialTheme.colorScheme
    val project by viewModel.activeProject.collectAsState()
    val selectedClipId by viewModel.selectedClipId.collectAsState()
    val playheadMs by viewModel.playheadMs.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val timelineZoom by viewModel.timelineZoom.collectAsState()
    val exportConfig by viewModel.exportConfig.collectAsState()
    val exportState by viewModel.exportState.collectAsState()
    val hardwareCap by viewModel.hardwareCap.collectAsState()
    val aiOutput by viewModel.aiAssistantOutput.collectAsState()
    val aiBusy by viewModel.aiAssistantBusy.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var newTextDraft by remember { mutableStateOf("Amazing Video") }

    val addVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris: List<Uri> ->
        viewModel.addImportedUris(uris, TrackType.VIDEO)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        // Top Bar
        Surface(color = colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onExitStudio, modifier = Modifier.testTag("studio_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Save draft & exit", tint = colorScheme.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (activeTab) {
                                EditorWorkspaceTab.TIMELINE -> "Video Editor"
                                EditorWorkspaceTab.EFFECTS_VFX -> "Effects & VFX"
                                EditorWorkspaceTab.CREATOR_AUDIO -> "YouTube Creator"
                                EditorWorkspaceTab.EXPORT -> "Export Video"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = project.title,
                            fontSize = 11.sp,
                            color = AerovantCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = { activeTab = EditorWorkspaceTab.EXPORT },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantViolet),
                    modifier = Modifier.heightIn(min = 40.dp).testTag("studio_top_export_button")
                ) {
                    Text("Export", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                }
            }
        }

        // Scrollable Studio Body
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            // Live Preview Stage
            item {
                val aspectMod = if (isFullscreenPreview) {
                    Modifier.fillMaxWidth().height(340.dp)
                } else {
                    Modifier.fillMaxWidth().aspectRatio(project.aspectRatio.ratioValue.coerceIn(0.8f, 1.85f))
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .then(aspectMod)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF0E7490))
                            )
                        )
                        .border(1.dp, AerovantCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable { viewModel.togglePlayback() }
                ) {
                    // Live 2D VFX preview indicator
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (project.activeVfx == VfxEffectPreset.NEON) {
                            drawCircle(
                                color = AerovantCyan.copy(alpha = 0.65f),
                                radius = minOf(size.width, size.height) * 0.28f,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f)
                            )
                        } else if (project.activeVfx == VfxEffectPreset.SNOW || project.activeVfx == VfxEffectPreset.RAIN) {
                            for (i in 0 until 14) {
                                drawCircle(Color.White.copy(alpha = 0.5f), radius = 3.5f, center = Offset((i * 59f) % size.width, ((i * 83f + playheadMs / 15f) % size.height)))
                            }
                        }
                    }

                    // Active Text & Sticker Layers at playhead
                    val activeText = project.clips.firstOrNull {
                        it.trackType == TrackType.TEXT && playheadMs in it.startMs..(it.startMs + it.durationMs)
                    }
                    if (activeText != null) {
                        Text(
                            text = activeText.textContent,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    val activeSticker = project.clips.firstOrNull {
                        it.trackType == TrackType.STICKER && playheadMs in it.startMs..(it.startMs + it.durationMs)
                    }
                    if (activeSticker != null) {
                        Text(
                            text = activeSticker.stickerEmoji,
                            fontSize = 26.sp,
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                        )
                    }

                    val activeSubtitle = project.subtitles.firstOrNull { playheadMs in it.startMs..it.endMs }
                    if (activeSubtitle != null) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                        ) {
                            Text(
                                text = activeSubtitle.text,
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Top-right badge (Watermark / Resolution)
                    val watermarkActive = !VideoEditorViewModel.canRemoveWatermark(userWallet, hasOwnerMasterAccess) || !exportConfig.removeWatermarkRequested
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                    ) {
                        Text(
                            text = if (watermarkActive) "${exportConfig.resolution.label} • AEROVANT AI" else exportConfig.resolution.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AerovantCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Center Play Circle
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                            .align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = { isFullscreenPreview = !isFullscreenPreview },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                    ) {
                        Icon(Icons.Default.Fullscreen, contentDescription = "Toggle fullscreen preview", tint = Color.White)
                    }
                }
            }

            // Playback Transport & Frame Navigation
            item {
                val totalMs = project.totalDurationMs()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${VideoEditorMediaEngine.formatTimecode(playheadMs)} / ${VideoEditorMediaEngine.formatTimecode(totalMs)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.stepFrame(forward = false) }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous frame", tint = colorScheme.onSurface)
                        }
                        IconButton(onClick = { viewModel.togglePlayback() }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = AerovantCyan
                            )
                        }
                        IconButton(onClick = { viewModel.stepFrame(forward = true) }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next frame", tint = colorScheme.onSurface)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.undo() }, enabled = canUndo, modifier = Modifier.testTag("studio_undo_button")) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (canUndo) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        }
                        IconButton(onClick = { viewModel.redo() }, enabled = canRedo, modifier = Modifier.testTag("studio_redo_button")) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (canRedo) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        }
                    }
                }
                Slider(
                    value = playheadMs.toFloat(),
                    onValueChange = { viewModel.seekTo(it.toLong()) },
                    valueRange = 0f..totalMs.coerceAtLeast(1000L).toFloat(),
                    modifier = Modifier.padding(horizontal = 14.dp),
                    colors = SliderDefaults.colors(thumbColor = AerovantCyan, activeTrackColor = AerovantCyan)
                )
            }

            // Active Tab Content
            when (activeTab) {
                EditorWorkspaceTab.TIMELINE -> {
                    item {
                        TimelineTracksSection(
                            project = project,
                            selectedClipId = selectedClipId,
                            timelineZoom = timelineZoom,
                            viewModel = viewModel,
                            onAddVideo = {
                                addVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            onAddText = { showAddTextDialog = true }
                        )
                    }
                }

                EditorWorkspaceTab.EFFECTS_VFX -> {
                    item { EffectsAndVfxStudioPanel(project = project, viewModel = viewModel) }
                }

                EditorWorkspaceTab.CREATOR_AUDIO -> {
                    item {
                        CreatorAndAudioStudioPanel(
                            project = project,
                            userWallet = userWallet,
                            aiOutput = aiOutput,
                            aiBusy = aiBusy,
                            viewModel = viewModel
                        )
                    }
                }

                EditorWorkspaceTab.EXPORT -> {
                    item {
                        ExportVideoStudioPanel(
                            project = project,
                            userWallet = userWallet,
                            hasOwnerMasterAccess = hasOwnerMasterAccess,
                            exportConfig = exportConfig,
                            exportState = exportState,
                            hardwareCap = hardwareCap,
                            viewModel = viewModel,
                            onUpgradePlan = onUpgradePlan
                        )
                    }
                }
            }
        }

        // Bottom Studio Mode Strip
        Surface(color = colorScheme.surface, tonalElevation = 8.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StudioBottomNavItem(Icons.Default.ContentCut, "Edit", activeTab == EditorWorkspaceTab.TIMELINE) {
                    activeTab = EditorWorkspaceTab.TIMELINE
                }
                StudioBottomNavItem(Icons.Default.AutoAwesome, "Effects", activeTab == EditorWorkspaceTab.EFFECTS_VFX) {
                    activeTab = EditorWorkspaceTab.EFFECTS_VFX
                }
                StudioBottomNavItem(Icons.Default.MusicNote, "YouTube", activeTab == EditorWorkspaceTab.CREATOR_AUDIO) {
                    activeTab = EditorWorkspaceTab.CREATOR_AUDIO
                }
                StudioBottomNavItem(Icons.Default.Upload, "Export", activeTab == EditorWorkspaceTab.EXPORT) {
                    activeTab = EditorWorkspaceTab.EXPORT
                }
            }
        }
    }

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            title = { Text("Add Text Layer") },
            text = {
                OutlinedTextField(
                    value = newTextDraft,
                    onValueChange = { newTextDraft = it },
                    label = { Text("Overlay Text") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addTextLayer(newTextDraft)
                    showAddTextDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TimelineTracksSection(
    project: VideoProject,
    selectedClipId: String?,
    timelineZoom: Float,
    viewModel: VideoEditorViewModel,
    onAddVideo: () -> Unit,
    onAddText: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val trackGroups = listOf(
        TrackType.VIDEO to Icons.Default.Movie,
        TrackType.AUDIO to Icons.Default.MusicNote,
        TrackType.TEXT to Icons.Default.TextFields,
        TrackType.STICKER to Icons.Default.EmojiEmotions,
        TrackType.EFFECT to Icons.Default.AutoAwesome
    )

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Snap + Zoom Controls
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = project.snapEnabled,
                    onClick = { viewModel.toggleSnap() },
                    label = { Text(if (project.snapEnabled) "Snap: ON" else "Snap: OFF", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        val next = if (timelineZoom >= 2f) 0.75f else timelineZoom + 0.5f
                        viewModel.setTimelineZoom(next)
                    },
                    label = { Text("Zoom ${String.format("%.1f", timelineZoom)}x", fontSize = 11.sp) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onAddVideo, modifier = Modifier.heightIn(min = 40.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Clip", fontSize = 11.sp)
                }
                OutlinedButton(onClick = onAddText, modifier = Modifier.heightIn(min = 40.dp)) {
                    Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Text", fontSize = 11.sp)
                }
            }
        }

        // Multi-Track Lanes
        trackGroups.forEach { (trackType, icon) ->
            val trackClips = project.clips.filter {
                it.trackType == trackType ||
                    (trackType == TrackType.VIDEO && (it.trackType == TrackType.IMAGE || it.trackType == TrackType.OVERLAY)) ||
                    (trackType == TrackType.AUDIO && (it.trackType == TrackType.VOICEOVER || it.trackType == TrackType.MUSIC))
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colorScheme.surfaceVariant,
                    modifier = Modifier.width(64.dp).height(46.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(icon, contentDescription = trackType.label, tint = AerovantCyan, modifier = Modifier.size(16.dp))
                        Text(trackType.label, fontSize = 10.sp, color = colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(8.dp))
                LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (trackClips.isEmpty()) {
                        item {
                            Surface(
                                onClick = {
                                    when (trackType) {
                                        TrackType.STICKER -> viewModel.addStickerLayer("⭐")
                                        TrackType.TEXT -> onAddText()
                                        else -> onAddVideo()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.surface,
                                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text("+ Add ${trackType.label}", fontSize = 11.sp, color = colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        items(trackClips, key = { it.id }) { clip ->
                            val isSelected = clip.id == selectedClipId
                            val trackColor = when (clip.trackType) {
                                TrackType.AUDIO, TrackType.MUSIC, TrackType.VOICEOVER -> AerovantViolet
                                TrackType.TEXT -> AerovantElectricBlue
                                TrackType.STICKER -> AerovantAmber
                                else -> AerovantCyan
                            }
                            Surface(
                                onClick = { viewModel.selectClip(clip.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = trackColor.copy(alpha = if (isSelected) 0.35f else 0.18f),
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, trackColor),
                                modifier = Modifier
                                    .width(((clip.durationMs / 1000f) * 24f * timelineZoom).dp.coerceIn(78.dp, 240.dp))
                                    .height(46.dp)
                                    .testTag("timeline_clip_${clip.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (clip.stickerEmoji.isNotBlank()) "${clip.stickerEmoji} ${clip.title}" else clip.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${clip.durationMs / 1000}s • ${clip.speed}x${if (clip.reversed) " Rev" else ""}",
                                        fontSize = 9.sp,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clip Editing Toolbar (Trim / Split / Merge / Speed / Freeze / Reverse / Rotate / Duplicate / Delete)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimelineActionChip(Icons.Default.ContentCut, "Split") { viewModel.splitSelectedClipAtPlayhead() }
            TimelineActionChip(Icons.Default.Tune, "Trim -1s") { viewModel.trimSelectedClip(-1000L) }
            TimelineActionChip(Icons.Default.Add, "Trim +1s") { viewModel.trimSelectedClip(1000L) }
            TimelineActionChip(Icons.Default.MergeType, "Merge") { viewModel.mergeSelectedWithNext() }
            TimelineActionChip(Icons.Default.ContentCopy, "Duplicate") { viewModel.duplicateSelectedClip() }
            TimelineActionChip(Icons.Default.Speed, "1.5x") { viewModel.setSelectedClipSpeed(1.5f) }
            TimelineActionChip(Icons.Default.Layers, "Freeze") { viewModel.insertFreezeFrameFromSelected() }
            TimelineActionChip(Icons.Default.RotateRight, "Rotate") { viewModel.rotateSelectedClip90() }
            TimelineActionChip(Icons.Default.AutoAwesome, "Reverse") { viewModel.toggleSelectedReverse() }
            TimelineActionChip(Icons.Default.Delete, "Delete") { viewModel.deleteSelectedClip() }
        }
    }
}

@Composable
private fun TimelineActionChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = AerovantCyan, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
        }
    }
}

@Composable
private fun StudioBottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = if (selected) AerovantCyan else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = color)
    }
}
